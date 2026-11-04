#!/bin/bash
# deploy 用户的 SSH 强制命令（写在 /home/deploy/.ssh/authorized_keys 的 command= 里）。
# 部署密钥只能执行 "release <40 位提交号>"，别的命令一律拒绝；不能登录 shell。
#
# 服务器上的位置：/opt/cnblue-picture/bin/entry.sh（root 所有）
set -euo pipefail
read -r ACTION SHA EXTRA <<< "${SSH_ORIGINAL_COMMAND:-}"
if [ "${ACTION:-}" = "release" ] && [[ "${SHA:-}" =~ ^[0-9a-f]{40}$ ]] && [ -z "${EXTRA:-}" ]; then
  exec sudo -n /opt/cnblue-picture/bin/release.sh "$SHA"
fi
echo "只允许：release <40 位提交号>" >&2
exit 1
