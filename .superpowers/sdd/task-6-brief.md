## Task 6: 前端 API 客户端

**Files:**
- Create: `yu-picture-frontend/src/api/tagController.ts`
- Create: `yu-picture-frontend/src/api/categoryController.ts`
- Modify: `yu-picture-frontend/src/api/typings.d.ts`

- [ ] **Step 1: 编写 tagController.ts**

```typescript
// @ts-ignore
/* eslint-disable */
import request from '@/request'

/** addTag POST /api/tag/add */
export async function addTagUsingPost(body: API.TagAddRequest, options?: { [key: string]: any }) {
  return request<API.BaseResponseBoolean_>('/api/tag/add', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    data: body,
    ...(options || {}),
  })
}

/** editTag POST /api/tag/edit */
export async function editTagUsingPost(body: API.TagEditRequest, options?: { [key: string]: any }) {
  return request<API.BaseResponseBoolean_>('/api/tag/edit', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    data: body,
    ...(options || {}),
  })
}

/** deleteTag POST /api/tag/delete */
export async function deleteTagUsingPost(body: API.DeleteRequest, options?: { [key: string]: any }) {
  return request<API.BaseResponseBoolean_>('/api/tag/delete', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    data: body,
    ...(options || {}),
  })
}

/** listTagByPage POST /api/tag/list/page */
export async function listTagByPageUsingPost(body: API.TagQueryRequest, options?: { [key: string]: any }) {
  return request<API.BaseResponsePageTagVO_>('/api/tag/list/page', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    data: body,
    ...(options || {}),
  })
}

/** listAllTags GET /api/tag/list/all */
export async function listAllTagsUsingGet(options?: { [key: string]: any }) {
  return request<API.BaseResponseListTagVO_>('/api/tag/list/all', {
    method: 'GET',
    ...(options || {}),
  })
}
```

- [ ] **Step 2: 编写 categoryController.ts**

```typescript
// @ts-ignore
/* eslint-disable */
import request from '@/request'

/** addCategory POST /api/category/add */
export async function addCategoryUsingPost(body: API.CategoryAddRequest, options?: { [key: string]: any }) {
  return request<API.BaseResponseBoolean_>('/api/category/add', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    data: body,
    ...(options || {}),
  })
}

/** editCategory POST /api/category/edit */
export async function editCategoryUsingPost(body: API.CategoryEditRequest, options?: { [key: string]: any }) {
  return request<API.BaseResponseBoolean_>('/api/category/edit', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    data: body,
    ...(options || {}),
  })
}

/** deleteCategory POST /api/category/delete */
export async function deleteCategoryUsingPost(body: API.DeleteRequest, options?: { [key: string]: any }) {
  return request<API.BaseResponseBoolean_>('/api/category/delete', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    data: body,
    ...(options || {}),
  })
}

/** listCategoryByPage POST /api/category/list/page */
export async function listCategoryByPageUsingPost(body: API.CategoryQueryRequest, options?: { [key: string]: any }) {
  return request<API.BaseResponsePageCategoryVO_>('/api/category/list/page', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    data: body,
    ...(options || {}),
  })
}

/** listAllCategories GET /api/category/list/all */
export async function listAllCategoriesUsingGet(options?: { [key: string]: any }) {
  return request<API.BaseResponseListCategoryVO_>('/api/category/list/all', {
    method: 'GET',
    ...(options || {}),
  })
}
```

- [ ] **Step 3: 在 typings.d.ts 中追加类型**

在 `yu-picture-frontend/src/api/typings.d.ts` 末尾追加以下类型声明：

```typescript
  type TagAddRequest = {
    name?: string
    color?: string
  }

  type TagEditRequest = {
    id?: number
    name?: string
    color?: string
  }

  type TagQueryRequest = {
    current?: number
    pageSize?: number
    sortField?: string
    sortOrder?: string
    name?: string
  }

  type TagVO = {
    id?: number
    name?: string
    color?: string
    createTime?: string
  }

  type CategoryAddRequest = {
    name?: string
    color?: string
  }

  type CategoryEditRequest = {
    id?: number
    name?: string
    color?: string
  }

  type CategoryQueryRequest = {
    current?: number
    pageSize?: number
    sortField?: string
    sortOrder?: string
    name?: string
  }

  type CategoryVO = {
    id?: number
    name?: string
    color?: string
    createTime?: string
  }

  type BaseResponsePageTagVO_ = {
    code?: number
    data?: { records?: TagVO[], total?: number }
    message?: string
  }

  type BaseResponseListTagVO_ = {
    code?: number
    data?: TagVO[]
    message?: string
  }

  type BaseResponsePageCategoryVO_ = {
    code?: number
    data?: { records?: CategoryVO[], total?: number }
    message?: string
  }

  type BaseResponseListCategoryVO_ = {
    code?: number
    data?: CategoryVO[]
    message?: string
  }
```

- [ ] **Step 4: 提交**

```bash
git add yu-picture-frontend/src/api/tagController.ts \
        yu-picture-frontend/src/api/categoryController.ts \
        yu-picture-frontend/src/api/typings.d.ts
git -c user.name="Chenblue" -c user.email="noreply@anthropic.com" commit -m "feat(frontend): Tag/Category 接口类型与 API Client"
```

---

