<template>
  <div id="homePage">
    <section class="home-hero">
      <div class="hero-copy">
        <span class="eyebrow">CHENBLUE COLLECTION</span>
        <h1>发现值得收藏的高清画面</h1>
        <p>按主题、标签和灵感场景浏览图片，让每一次搜索都像翻开一本视觉杂志。</p>
        <div class="hero-stats">
          <div>
            <strong>{{ total }}</strong>
            <span>张作品</span>
          </div>
          <div>
            <strong>{{ categoryList.length }}</strong>
            <span>个分类</span>
          </div>
          <div>
            <strong>{{ tagList.length }}</strong>
            <span>个标签</span>
          </div>
        </div>
      </div>
      <div class="search-panel">
        <span class="panel-label">快速检索</span>
        <div class="search-control">
          <a-input
            v-model:value="searchParams.searchText"
            placeholder="搜索图片、场景或关键词"
            size="large"
            allow-clear
            @pressEnter="doSearch"
          />
          <a-button type="primary" size="large" @click="doSearch">搜索</a-button>
        </div>
        <div class="search-meta">
          <span>{{ total }} 张图片</span>
          <span>{{ selectedCategory === 'all' ? '全部分类' : selectedCategory }}</span>
        </div>
      </div>
    </section>

    <!-- Hot tags / categories: injected right under the hero -->
    <section v-if="hotTagList.length || hotCategoryList.length" class="hot-cloud">
      <div class="hot-block">
        <span class="hot-label">热门标签</span>
        <a-space :size="[8, 8]" wrap>
          <a-checkable-tag
            v-for="tag in hotTagList"
            :key="tag.id"
            :checked="tag.name ? selectedTagList[tagList.indexOf(tag.name)] : false"
            @change="doSearch"
          >
            <a-tag :color="tag.color || undefined" class="hot-tag">
              {{ tag.name }}
              <span class="hot-count">{{ tag.useCount ?? 0 }}</span>
            </a-tag>
          </a-checkable-tag>
        </a-space>
      </div>

      <div class="hot-block">
        <span class="hot-label">热门分类</span>
        <a-space :size="[8, 8]" wrap>
          <a-tag
            v-for="cat in hotCategoryList"
            :key="cat.id"
            :color="cat.color || undefined"
            class="hot-cat"
            @click="selectedCategory = cat.name; doSearch()"
          >
            {{ cat.name }}
            <span class="hot-count">{{ cat.useCount ?? 0 }}</span>
          </a-tag>
        </a-space>
      </div>
    </section>

    <section class="filter-panel">
      <div class="filter-row">
        <span class="filter-label">分类</span>
        <a-tabs v-model:active-key="selectedCategory" @change="doSearch">
          <a-tab-pane key="all" tab="全部" />
          <a-tab-pane v-for="category in categoryList" :tab="category" :key="category" />
        </a-tabs>
      </div>
      <div class="tag-bar">
        <span class="filter-label">标签</span>
        <a-space :size="[8, 8]" wrap>
          <a-checkable-tag
            v-for="(tag, index) in tagList"
            :key="tag"
            v-model:checked="selectedTagList[index]"
            @change="doSearch"
          >
            {{ tag }}
          </a-checkable-tag>
        </a-space>
      </div>
    </section>

    <div class="gallery-heading">
      <div>
        <span class="eyebrow">GALLERY</span>
        <h2>精选图集</h2>
      </div>
      <span class="gallery-count">{{ total }} items</span>
    </div>

    <!-- 图片列表 -->
    <PictureList :dataList="dataList" :loading="loading" :showOp="true" />
    <!-- 分页 -->
    <div class="pagination-wrap">
      <a-pagination
        v-model:current="searchParams.current"
        v-model:pageSize="searchParams.pageSize"
        :total="total"
        @change="onPageChange"
      />
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import {
  listPictureTagCategoryUsingGet,
  listPictureVoByPageUsingPost,
} from '@/api/pictureController.ts'
import { message } from 'ant-design-vue'
import PictureList from '@/components/PictureList.vue' // 定义数据

// 定义数据
const dataList = ref<API.PictureVO[]>([])
const total = ref(0)
const loading = ref(true)

// 搜索条件
const searchParams = reactive<API.PictureQueryRequest>({
  current: 1,
  pageSize: 12,
  sortField: 'createTime',
  sortOrder: 'descend',
})

const getErrorMessage = (error: unknown) => {
  return error instanceof Error ? error.message : String(error)
}

// 获取数据
const fetchData = async () => {
  loading.value = true
  try {
    // 转换搜索参数
    const params = {
      ...searchParams,
      tags: [] as string[],
    }
    if (selectedCategory.value !== 'all') {
      params.category = selectedCategory.value
    }
    // [true, false, false] => ['java']
    selectedTagList.value.forEach((useTag, index) => {
      if (useTag) {
        params.tags.push(tagList.value[index])
      }
    })
    const res = await listPictureVoByPageUsingPost(params)
    if (res.data.code === 0 && res.data.data) {
      dataList.value = res.data.data.records ?? []
      total.value = res.data.data.total ?? 0
    } else {
      message.error('获取数据失败，' + res.data.message)
    }
  } catch (error) {
    dataList.value = []
    total.value = 0
    message.error('获取数据失败，' + getErrorMessage(error))
  } finally {
    loading.value = false
  }
}

// 页面加载时获取数据，请求一次
onMounted(() => {
  fetchData()
})

// 分页参数
const onPageChange = (page: number, pageSize: number) => {
  searchParams.current = page
  searchParams.pageSize = pageSize
  fetchData()
}

// 搜索
const doSearch = () => {
  // 重置搜索条件
  searchParams.current = 1
  fetchData()
}

// 标签和分类列表
const categoryList = ref<string[]>([])
const selectedCategory = ref<string>('all')
const tagList = ref<string[]>([])
const selectedTagList = ref<boolean[]>([])
const hotTagList = ref<API.TagVO[]>([])
const hotCategoryList = ref<API.CategoryVO[]>([])

/**
 * 获取标签和分类选项
 * @param values
 */
const getTagCategoryOptions = async () => {
  try {
    const res = await listPictureTagCategoryUsingGet()
    if (res.data.code === 0 && res.data.data) {
      tagList.value = res.data.data.tagList ?? []
      categoryList.value = res.data.data.categoryList ?? []
      hotTagList.value = res.data.data.hotTagList ?? []
      hotCategoryList.value = res.data.data.hotCategoryList ?? []
    } else {
      message.error('获取标签分类列表失败，' + res.data.message)
    }
  } catch (error) {
    message.error('获取标签分类列表失败，' + getErrorMessage(error))
  }
}

onMounted(() => {
  getTagCategoryOptions()
})
</script>

<style scoped>
#homePage {
  width: min(100%, 1680px);
  margin-bottom: 32px;
  margin-inline: auto;
}

.home-hero {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 460px;
  gap: 48px;
  align-items: center;
  min-height: 360px;
  padding: 56px 64px;
  overflow: hidden;
  background:
    linear-gradient(120deg, rgba(15, 25, 23, 0.98), rgba(29, 59, 56, 0.96)),
    #14201e;
  border: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: 8px;
  box-shadow: 0 24px 70px rgba(31, 35, 33, 0.18);
}

.hero-copy h1 {
  max-width: 780px;
  margin: 14px 0 16px;
  color: #f8fbf7;
  font-size: 64px;
  font-weight: 800;
  line-height: 1.08;
  letter-spacing: 0;
}

.hero-copy p {
  max-width: 620px;
  margin: 0;
  color: rgba(248, 251, 247, 0.74);
  font-size: 18px;
  line-height: 1.8;
}

.eyebrow {
  color: #d96a4f;
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 0;
}

.hero-stats {
  display: flex;
  gap: 34px;
  margin-top: 38px;
}

.hero-stats div {
  display: grid;
  gap: 4px;
}

.hero-stats strong {
  color: #ffffff;
  font-size: 28px;
  line-height: 1;
}

.hero-stats span {
  color: rgba(248, 251, 247, 0.58);
  font-size: 13px;
}

.search-panel {
  padding: 24px;
  background: #fff;
  border: 1px solid rgba(255, 255, 255, 0.72);
  border-radius: 8px;
  box-shadow: 0 22px 50px rgba(0, 0, 0, 0.22);
}

.panel-label {
  display: block;
  margin-bottom: 12px;
  color: #52605b;
  font-size: 13px;
  font-weight: 700;
}

.search-meta {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  margin-top: 12px;
  color: #7a807d;
  font-size: 13px;
}

.filter-panel {
  margin-top: 24px;
  padding: 20px 24px;
  background: rgba(255, 255, 255, 0.82);
  border: 1px solid rgba(31, 35, 33, 0.08);
  border-radius: 8px;
  box-shadow: 0 12px 34px rgba(31, 35, 33, 0.06);
}

.filter-row,
.tag-bar {
  display: grid;
  grid-template-columns: 64px minmax(0, 1fr);
  gap: 20px;
  align-items: start;
}

.filter-row {
  margin-bottom: 12px;
}

.filter-label {
  padding-top: 10px;
  color: #2b302e;
  font-size: 13px;
  font-weight: 700;
}

.gallery-heading {
  display: flex;
  align-items: end;
  justify-content: space-between;
  gap: 16px;
  margin: 36px 0 20px;
}

.gallery-heading h2 {
  margin: 4px 0 0;
  color: #1d201f;
  font-size: 34px;
  font-weight: 800;
  letter-spacing: 0;
}

.gallery-count {
  color: #7a807d;
  font-size: 13px;
}

.pagination-wrap {
  display: flex;
  justify-content: flex-end;
  margin-top: 28px;
}

.search-control {
  display: flex;
  gap: 0;
}

.search-control :deep(.ant-input) {
  min-width: 0;
  border-color: rgba(31, 35, 33, 0.12);
  border-radius: 8px 0 0 8px;
  box-shadow: none;
}

.search-control :deep(.ant-btn-primary) {
  flex: 0 0 84px;
  background: #1f6f78;
  border-color: #1f6f78;
  border-radius: 0 8px 8px 0;
  box-shadow: none;
}

#homePage :deep(.ant-tabs-nav) {
  margin: 0;
}

#homePage :deep(.ant-tabs-tab) {
  padding: 10px 0;
  color: #6d7470;
  font-weight: 600;
}

#homePage :deep(.ant-tabs-tab-active .ant-tabs-tab-btn) {
  color: #1f6f78;
}

#homePage :deep(.ant-tabs-ink-bar) {
  background: #c24b35;
}

#homePage :deep(.ant-tag-checkable) {
  margin: 0;
  padding: 4px 11px;
  color: #5f6763;
  background: rgba(255, 255, 255, 0.72);
  border: 1px solid rgba(31, 35, 33, 0.1);
  border-radius: 8px;
}

#homePage :deep(.ant-tag-checkable-checked) {
  color: #fff;
  background: #1f6f78;
  border-color: #1f6f78;
}

@media (max-width: 900px) {
  .home-hero {
    grid-template-columns: 1fr;
    padding-top: 20px;
  }

  .hero-copy h1 {
    font-size: 42px;
  }
}

@media (max-width: 640px) {
  .search-panel {
    width: 100%;
    min-width: 0;
    padding: 14px;
    overflow: hidden;
  }

  .filter-row,
  .tag-bar {
    grid-template-columns: 1fr;
    gap: 8px;
  }

  .filter-label {
    padding-top: 0;
  }

  .gallery-heading {
    align-items: start;
    flex-direction: column;
  }
}

.hot-cloud {
  margin-top: 24px;
  padding: 20px 24px;
  background: rgba(255, 255, 255, 0.82);
  border: 1px solid rgba(31, 35, 33, 0.08);
  border-radius: 8px;
  box-shadow: 0 12px 34px rgba(31, 35, 33, 0.06);
}
.hot-block {
  display: grid;
  grid-template-columns: 96px minmax(0, 1fr);
  gap: 20px;
  align-items: start;
}
.hot-block + .hot-block {
  margin-top: 12px;
}
.hot-label {
  padding-top: 10px;
  color: #2b302e;
  font-size: 13px;
  font-weight: 700;
}
.hot-count {
  margin-left: 6px;
  font-size: 11px;
  font-weight: 600;
  color: rgba(0, 0, 0, 0.45);
}
#homePage :deep(.hot-tag .ant-tag) {
  margin: 0;
}
#homePage :deep(.hot-cat) {
  cursor: pointer;
}
@media (max-width: 640px) {
  .hot-block {
    grid-template-columns: 1fr;
    gap: 8px;
  }
  .hot-label {
    padding-top: 0;
  }
}
</style>
