<template>
  <div class="picture-list">
    <a-spin :spinning="loading">
      <a-empty v-if="!loading && dataList.length === 0" description="暂无图片" />
      <div v-else class="masonry-grid">
        <article
          v-for="(picture, index) in dataList"
          :key="picture.id ?? `${picture.name}-${index}`"
          class="picture-card"
          :class="{
            'is-featured': index === 0,
            'is-wide': index > 0 && index % 7 === 2,
            'is-tall': index > 0 && index % 9 === 4,
          }"
          @click="doClickPicture(picture)"
        >
          <div class="image-wrap">
            <img
              :alt="picture.name ?? '图片作品'"
              :src="picture.thumbnailUrl ?? picture.url"
              loading="lazy"
            />
            <div v-if="showOp" class="action-layer" @click.stop>
              <a-tooltip title="分享">
                <button
                  type="button"
                  class="icon-action"
                  aria-label="分享"
                  @click="(e) => doShare(picture, e)"
                >
                  <ShareAltOutlined />
                </button>
              </a-tooltip>
              <a-tooltip title="以图搜图">
                <button
                  type="button"
                  class="icon-action"
                  aria-label="以图搜图"
                  @click="(e) => doSearch(picture, e)"
                >
                  <SearchOutlined />
                </button>
              </a-tooltip>
              <a-tooltip v-if="canEdit" title="编辑">
                <button
                  type="button"
                  class="icon-action"
                  aria-label="编辑"
                  @click="(e) => doEdit(picture, e)"
                >
                  <EditOutlined />
                </button>
              </a-tooltip>
              <a-tooltip v-if="canDelete" title="删除">
                <button
                  type="button"
                  class="icon-action danger"
                  aria-label="删除"
                  @click="(e) => doDelete(picture, e)"
                >
                  <DeleteOutlined />
                </button>
              </a-tooltip>
            </div>
          </div>
          <div class="card-body">
            <div class="card-meta-line">
              <span>{{ picture.category ?? '默认' }}</span>
              <span v-if="picture.picFormat">{{ picture.picFormat }}</span>
            </div>
            <h3>{{ picture.name ?? '未命名图片' }}</h3>
            <div v-if="picture.tags?.length" class="tag-row">
              <span v-for="tag in picture.tags" :key="tag">{{ tag }}</span>
            </div>
          </div>
        </article>
      </div>
    </a-spin>
    <ShareModal ref="shareModalRef" :link="shareLink" />
  </div>
</template>

<script setup lang="ts">
import { useRouter } from 'vue-router'
import {
  DeleteOutlined,
  EditOutlined,
  SearchOutlined,
  ShareAltOutlined,
} from '@ant-design/icons-vue'
import { deletePictureUsingPost } from '@/api/pictureController.ts'
import { message } from 'ant-design-vue'
import ShareModal from '@/components/ShareModal.vue'
import { ref } from 'vue'

interface Props {
  dataList?: API.PictureVO[]
  loading?: boolean
  showOp?: boolean
  canEdit?: boolean
  canDelete?: boolean
  onReload?: () => void
}

const props = withDefaults(defineProps<Props>(), {
  dataList: () => [],
  loading: false,
  showOp: false,
  canEdit: false,
  canDelete: false,
})

const router = useRouter()

// 跳转至图片详情页
const doClickPicture = (picture: API.PictureVO) => {
  router.push({
    path: `/picture/${picture.id}`,
  })
}

// 搜索
const doSearch = (picture: API.PictureVO, e: MouseEvent) => {
  // 阻止冒泡
  e.stopPropagation()
  // 打开新的页面
  window.open(`/search_picture?pictureId=${picture.id}`, '_blank', 'noopener,noreferrer')
}

// 编辑
const doEdit = (picture: API.PictureVO, e: MouseEvent) => {
  // 阻止冒泡
  e.stopPropagation()
  // 跳转时一定要携带 spaceId
  router.push({
    path: '/add_picture',
    query: {
      id: picture.id,
      spaceId: picture.spaceId,
    },
  })
}

// 删除数据
const doDelete = async (picture: API.PictureVO, e: MouseEvent) => {
  // 阻止冒泡
  e.stopPropagation()
  const id = picture.id
  if (!id) {
    return
  }
  const res = await deletePictureUsingPost({ id })
  if (res.data.code === 0) {
    message.success('删除成功')
    props.onReload?.()
  } else {
    message.error('删除失败')
  }
}

// ----- 分享操作 ----
const shareModalRef = ref()
// 分享链接
const shareLink = ref<string>()
// 分享
const doShare = (picture: API.PictureVO, e: MouseEvent) => {
  // 阻止冒泡
  e.stopPropagation()
  shareLink.value = `${window.location.protocol}//${window.location.host}/picture/${picture.id}`
  if (shareModalRef.value) {
    shareModalRef.value.openModal()
  }
}
</script>

<style scoped>
.picture-list {
  width: 100%;
}

.masonry-grid {
  display: grid;
  grid-auto-flow: dense;
  grid-auto-rows: 220px;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 24px;
}

.picture-card {
  position: relative;
  width: 100%;
  overflow: hidden;
  color: #1f2422;
  background: #fff;
  border: 1px solid rgba(31, 35, 33, 0.1);
  border-radius: 8px;
  box-shadow: 0 16px 38px rgba(31, 35, 33, 0.1);
  cursor: pointer;
  transition:
    transform 0.2s ease,
    box-shadow 0.2s ease,
    border-color 0.2s ease;
}

.picture-card.is-featured {
  grid-column: span 2;
  grid-row: span 2;
}

.picture-card.is-wide {
  grid-column: span 2;
}

.picture-card.is-tall {
  grid-row: span 2;
}

.picture-card:hover {
  border-color: rgba(31, 111, 120, 0.28);
  box-shadow: 0 24px 58px rgba(31, 35, 33, 0.18);
  transform: translateY(-3px);
}

.image-wrap {
  position: relative;
  width: 100%;
  height: 100%;
  overflow: hidden;
  background: #ecefec;
}

.image-wrap img {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.3s ease;
}

.picture-card:hover .image-wrap img {
  transform: scale(1.035);
}

.action-layer {
  position: absolute;
  right: 10px;
  top: 10px;
  display: flex;
  gap: 8px;
  opacity: 1;
  transform: translateY(0);
  transition:
    opacity 0.18s ease,
    transform 0.18s ease;
}

.picture-card:hover .action-layer {
  opacity: 1;
  transform: translateY(0);
}

.icon-action {
  display: inline-flex;
  width: 34px;
  height: 34px;
  align-items: center;
  justify-content: center;
  color: #1f2422;
  background: rgba(255, 255, 255, 0.92);
  border: 1px solid rgba(31, 35, 33, 0.12);
  border-radius: 50%;
  box-shadow: 0 8px 20px rgba(31, 35, 33, 0.14);
  cursor: pointer;
}

.icon-action:hover {
  color: #fff;
  background: #1f6f78;
  border-color: #1f6f78;
}

.icon-action.danger:hover {
  background: #c24b35;
  border-color: #c24b35;
}

.card-body {
  position: absolute;
  right: 0;
  bottom: 0;
  left: 0;
  padding: 64px 18px 18px;
  color: #fff;
  background: linear-gradient(180deg, transparent, rgba(8, 13, 12, 0.78));
}

.card-meta-line {
  display: flex;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 7px;
  color: rgba(255, 255, 255, 0.78);
  font-size: 12px;
}

.card-body h3 {
  margin: 0;
  overflow: hidden;
  color: #fff;
  font-size: 16px;
  font-weight: 750;
  line-height: 1.4;
  letter-spacing: 0;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.tag-row {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 10px;
}

.tag-row span {
  max-width: 100%;
  padding: 2px 8px;
  overflow: hidden;
  color: rgba(255, 255, 255, 0.86);
  font-size: 12px;
  text-overflow: ellipsis;
  white-space: nowrap;
  background: rgba(255, 255, 255, 0.14);
  border-radius: 8px;
}

@media (max-width: 1380px) {
  .masonry-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}

@media (max-width: 900px) {
  .masonry-grid {
    grid-auto-rows: 210px;
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 560px) {
  .masonry-grid {
    grid-template-columns: 1fr;
  }

  .picture-card.is-featured,
  .picture-card.is-wide,
  .picture-card.is-tall {
    grid-column: span 1;
    grid-row: span 1;
  }
}
</style>
