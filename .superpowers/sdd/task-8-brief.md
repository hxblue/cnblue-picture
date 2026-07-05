## Task 8: CategoryManagePage.vue

**Files:**
- Create: `yu-picture-frontend/src/pages/admin/CategoryManagePage.vue`

- [ ] **Step 1: 编写 CategoryManagePage.vue**

代码结构与 `TagManagePage.vue` 几乎一致，仅标签名和 API 切换为 `categoryController.ts`。逐项如下：

```vue
<template>
  <div id="categoryManagePage">
    <a-form layout="inline" :model="searchParams" @finish="doSearch">
      <a-form-item label="名称">
        <a-input v-model:value="searchParams.name" placeholder="输入分类名" allow-clear />
      </a-form-item>
      <a-form-item>
        <a-space>
          <a-button type="primary" html-type="submit">搜索</a-button>
          <a-button type="primary" ghost @click="openCreateModal">新增</a-button>
        </a-space>
      </a-form-item>
    </a-form>
    <div style="margin-bottom: 16px" />
    <a-table
      row-key="id"
      :columns="columns"
      :data-source="dataList"
      :pagination="pagination"
      @change="doTableChange"
    >
      <template #bodyCell="{ column, record }">
        <template v-if="column.dataIndex === 'name'">
          <a-tag :color="record.color || undefined">{{ record.name }}</a-tag>
        </template>
        <template v-else-if="column.dataIndex === 'createTime'">
          {{ dayjs(record.createTime).format('YYYY-MM-DD HH:mm:ss') }}
        </template>
        <template v-else-if="column.key === 'action'">
          <a-space>
            <a @click="openEditModal(record)">编辑</a>
            <a-popconfirm title="确认删除？" @confirm="doDelete(record.id)">
              <a-button danger type="link" size="small">删除</a-button>
            </a-popconfirm>
          </a-space>
        </template>
      </template>
    </a-table>

    <a-modal
      v-model:open="modalOpen"
      :title="editingId ? '编辑分类' : '新增分类'"
      ok-text="保存"
      cancel-text="取消"
      @ok="onSubmit"
      @cancel="closeModal"
      :confirm-loading="submitting"
    >
      <a-form :model="formState" layout="vertical">
        <a-form-item label="分类名" required>
          <a-input v-model:value="formState.name" placeholder="1-32 字符" :maxlength="32" allow-clear />
        </a-form-item>
        <a-form-item label="颜色（可选，十六进制）">
          <a-input v-model:value="formState.color" placeholder="例如 #1677ff，留空使用默认色" allow-clear />
        </a-form-item>
      </a-form>
    </a-modal>
  </div>
</template>

<script lang="ts" setup>
import { computed, onMounted, reactive, ref } from 'vue'
import {
  addCategoryUsingPost,
  deleteCategoryUsingPost,
  editCategoryUsingPost,
  listCategoryByPageUsingPost,
} from '@/api/categoryController.ts'
import { message } from 'ant-design-vue'
import dayjs from 'dayjs'
import type { ColumnsType } from 'ant-design-vue/es/table'

const columns: ColumnsType<API.CategoryVO> = [
  { title: 'ID', dataIndex: 'id', width: 80 },
  { title: '名称', dataIndex: 'name' },
  { title: '创建时间', dataIndex: 'createTime' },
  { title: '操作', key: 'action', width: 160 },
]

const dataList = ref<API.CategoryVO[]>([])
const total = ref(0)

const searchParams = reactive<API.CategoryQueryRequest>({
  current: 1,
  pageSize: 10,
  sortField: 'createTime',
  sortOrder: 'descend',
})

const fetchData = async () => {
  const res = await listCategoryByPageUsingPost({ ...searchParams })
  if (res.data.code === 0 && res.data.data) {
    dataList.value = res.data.data.records ?? []
    total.value = Number(res.data.data.total ?? 0)
  } else {
    message.error('获取分类失败：' + (res.data.message || '未知错误'))
  }
}

onMounted(fetchData)

const pagination = computed(() => ({
  current: searchParams.current,
  pageSize: searchParams.pageSize,
  total: total.value,
  showSizeChanger: true,
  showTotal: (t: number) => `共 ${t} 条`,
}))

const doTableChange = (page: any) => {
  searchParams.current = page.current
  searchParams.pageSize = page.pageSize
  fetchData()
}

const doSearch = () => {
  searchParams.current = 1
  fetchData()
}

const doDelete = async (id: number) => {
  const res = await deleteCategoryUsingPost({ id })
  if (res.data.code === 0) {
    message.success('删除成功')
    fetchData()
  } else {
    message.error('删除失败：' + (res.data.message || '未知错误'))
  }
}

const modalOpen = ref(false)
const submitting = ref(false)
const editingId = ref<number | undefined>(undefined)
const formState = reactive({ name: '', color: '' })

const openCreateModal = () => {
  editingId.value = undefined
  formState.name = ''
  formState.color = ''
  modalOpen.value = true
}

const openEditModal = (record: API.CategoryVO) => {
  editingId.value = record.id
  formState.name = record.name ?? ''
  formState.color = record.color ?? ''
  modalOpen.value = true
}

const closeModal = () => { modalOpen.value = false }

const onSubmit = async () => {
  if (!formState.name || !formState.name.trim()) {
    message.warning('请输入分类名')
    return
  }
  submitting.value = true
  try {
    const api = editingId.value
      ? editCategoryUsingPost({ id: editingId.value, name: formState.name, color: formState.color })
      : addCategoryUsingPost({ name: formState.name, color: formState.color })
    const res = await api
    if (res.data.code === 0) {
      message.success(editingId.value ? '更新成功' : '创建成功')
      closeModal()
      fetchData()
    } else {
      message.error((editingId.value ? '更新失败：' : '创建失败：') + (res.data.message || '未知错误'))
    }
  } finally {
    submitting.value = false
  }
}
</script>
```

- [ ] **Step 2: 提交**

```bash
git add yu-picture-frontend/src/pages/admin/CategoryManagePage.vue
git -c user.name="Chenblue" -c user.email="noreply@anthropic.com" commit -m "feat(frontend): 新增分类管理页面 CategoryManagePage"
```

---

