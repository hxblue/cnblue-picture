#!/bin/bash
# 在服务器上以 root 身份运行，由 GitHub Actions 通过 SSH 调用（见 deploy/entry.sh）。
# 从标准输入读取 release.tgz（里面是 backend.jar 和 frontend/），装到 releases/<提交号>/，
# 切换 current 链接、重启后端，健康检查不通过就自动切回上一个版本。
#
# 服务器上的位置：/opt/cnblue-picture/bin/release.sh（root 所有，不随仓库自动更新）
# 改了这个文件后需要手动重新安装：
#   sudo install -o root -g root -m 755 deploy/release.sh /opt/cnblue-picture/bin/release.sh
#
# 手动回滚到某个旧版本：
#   ls /opt/cnblue-picture/releases/
#   sudo ln -sfn /opt/cnblue-picture/releases/<旧版本> /opt/cnblue-picture/current
#   sudo systemctl restart cnblue-picture-backend.service
set -euo pipefail

SHA="${1:-}"
[[ "$SHA" =~ ^[0-9a-f]{40}$ ]] || { echo "参数必须是 40 位提交号"; exit 2; }

BASE=/opt/cnblue-picture
REL="$BASE/releases/$SHA"
SERVICE=cnblue-picture-backend.service
KEEP=5

exec 9>"$BASE/release.lock"
flock -n 9 || { echo "已有部署在进行"; exit 3; }

PREV=$(readlink -f "$BASE/current" || true)

rm -rf "$REL"
mkdir -p "$REL"
tar -xzf - -C "$REL" --no-same-owner
[ -f "$REL/backend.jar" ] && [ -f "$REL/frontend/index.html" ] || { echo "发布包缺少 backend.jar 或 frontend/index.html"; rm -rf "$REL"; exit 4; }
chown -R www:www "$REL"

switch_to() {
  ln -sfn "$1" "$BASE/current.tmp"
  mv -Tf "$BASE/current.tmp" "$BASE/current"
  systemctl restart "$SERVICE"
}

# 健康检查：图片列表接口会真正查数据库（tag_category 有缓存，数据库断了也可能返回 code:0）；
# 首页经过 nginx，确认前端文件能读到。
healthy() {
  for _ in $(seq 1 45); do
    sleep 2
    curl -fsS -m 5 -X POST -H 'Content-Type: application/json' -d '{"current":1,"pageSize":1}' \
      http://127.0.0.1:8123/api/picture/list/page/vo 2>/dev/null | grep -q '"code":0' || continue
    curl -fsS -m 5 -H 'Host: 8.163.131.203' http://127.0.0.1/ 2>/dev/null | grep -q 'id="app"' || continue
    return 0
  done
  return 1
}

echo "部署 $SHA"
switch_to "$REL"
if healthy; then
  echo "部署成功：$SHA"
else
  echo "健康检查失败，回滚到 ${PREV:-（没有上一个版本）}"
  [ -n "$PREV" ] && [ -d "$PREV" ] && switch_to "$PREV"
  echo "原因请在服务器上看 $BASE/logs/stdout.log"
  exit 1
fi

# 只保留最近 KEEP 个版本，当前版本和上一个版本始终保留
cd "$BASE/releases"
ls -1t | tail -n +$((KEEP + 1)) | while read -r d; do
  p=$(readlink -f "$d")
  [ "$p" = "$REL" ] || [ "$p" = "$PREV" ] || rm -rf "$d"
done
