## Task 9: 路由注册

**Files:**
- Modify: `yu-picture-frontend/src/router/index.ts`

- [ ] **Step 1: 追加 Tag/Category ManagePage 到 import 列表**

在 index.ts 中找到并修改 import 部分：

```ts
import TagManagePage from '@/pages/admin/TagManagePage.vue'
import CategoryManagePage from '@/pages/admin/CategoryManagePage.vue'
```

- [ ] **Step 2: 在 routes 数组中追加两条**

建议放在 `/admin/spaceUserManage/:id` 后面、`/add_picture` 之前，与其他 admin 路由并排：

```ts
{
  path: '/admin/tagManage',
  name: '标签管理',
  component: TagManagePage,
},
{
  path: '/admin/categoryManage',
  name: '分类管理',
  component: CategoryManagePage,
},
```

- [ ] **Step 3: 类型校验与构建**

```bash
cd yu-picture-frontend && npx vue-tsc --noEmit
```

期望：通过

- [ ] **Step 4: 提交**

```bash
git add yu-picture-frontend/src/router/index.ts
git -c user.name="Chenblue" -c user.email="noreply@anthropic.com" commit -m "feat(frontend): 注册标签管理 / 分类管理路由"
```

---

