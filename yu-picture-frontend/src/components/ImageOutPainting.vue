<template>
  <a-modal
    class="image-out-painting"
    v-model:visible="visible"
    title="AI 扩图"
    :footer="false"
    @cancel="closeModal"
  >
    <a-row gutter="16">
      <a-col span="12">
        <h4>原始图片</h4>
        <img :src="picture?.url" :alt="picture?.name" style="max-width: 100%" />
      </a-col>
      <a-col span="12">
        <h4>扩图结果</h4>
        <img
          v-if="resultImageUrl"
          :src="resultImageUrl"
          :alt="picture?.name"
          style="max-width: 100%"
        />
      </a-col>
    </a-row>
    <a-alert
      v-if="pictureConstraintMessage"
      :message="pictureConstraintMessage"
      type="warning"
      show-icon
      style="margin-top: 16px; text-align: left"
    />
    <div style="margin-bottom: 16px" />
    <a-flex justify="center" gap="16">
      <a-button
        type="primary"
        :loading="!!taskId"
        :disabled="!!pictureConstraintMessage"
        ghost
        @click="createTask"
      >
        生成图片
      </a-button>
      <a-button v-if="resultImageUrl" type="primary" :loading="uploadLoading" @click="handleUpload">
        应用结果
      </a-button>
    </a-flex>
  </a-modal>
</template>

<script lang="ts" setup>
import { computed, ref } from 'vue'
import {
  createPictureOutPaintingTaskUsingPost,
  getPictureOutPaintingTaskUsingGet,
  uploadPictureByUrlUsingPost,
} from '@/api/pictureController.ts'
import { message } from 'ant-design-vue'

interface Props {
  picture?: API.PictureVO
  spaceId?: API.Id
  onSuccess?: (newPicture: API.PictureVO) => void
}

const props = defineProps<Props>()

const resultImageUrl = ref<string>('')

// 任务 id
const taskId = ref<string>()

const pictureConstraintMessage = computed(() => {
  const width = props.picture?.picWidth
  const height = props.picture?.picHeight
  if (width && height && (width < 512 || width > 4096 || height < 512 || height > 4096)) {
    return `当前图片为 ${width}×${height}，AI 扩图要求原图宽高均在 512~4096 像素之间`
  }
  if (width && height && width * height > 4096 * 4096) {
    return `当前图片为 ${width}×${height}，AI 扩图要求原图总像素不超过 4096×4096`
  }
  return ''
})

/**
 * 创建任务
 */
const createTask = async () => {
  if (!props.picture?.id || pictureConstraintMessage.value) {
    return
  }
  try {
    const res = await createPictureOutPaintingTaskUsingPost({
      pictureId: props.picture.id,
      // 根据需要设置扩图参数
      parameters: {
        xScale: 2,
        yScale: 2,
      },
    })
    const newTaskId = res.data.data?.output?.taskId
    if (res.data.code === 0 && newTaskId) {
      message.success('创建任务成功，请耐心等待，不要退出界面')
      taskId.value = newTaskId
      // 开启轮询
      startPolling()
    } else {
      message.error('图片任务失败，' + (res.data.message ?? '未获取到任务 ID'))
    }
  } catch (error: unknown) {
    const errorMessage = error instanceof Error ? error.message : String(error)
    message.error('图片任务失败，' + errorMessage)
  }
}

// 轮询定时器
let pollingTimer: ReturnType<typeof setInterval> | undefined

// 开始轮询
const startPolling = () => {
  if (!taskId.value) {
    return
  }

  pollingTimer = setInterval(async () => {
    try {
      const res = await getPictureOutPaintingTaskUsingGet({
        taskId: taskId.value,
      })
      if (res.data.code === 0 && res.data.data) {
        const taskResult = res.data.data.output
        if (taskResult?.taskStatus === 'SUCCEEDED' && taskResult.outputImageUrl) {
          message.success('扩图任务执行成功')
          resultImageUrl.value = taskResult.outputImageUrl
          // 清理轮询
          clearPolling()
        } else if (taskResult?.taskStatus === 'FAILED') {
          const failureReason = taskResult.message
            ? `${taskResult.message}${taskResult.code ? `（${taskResult.code}）` : ''}`
            : '请确认图片尺寸、格式和图片地址是否满足要求'
          message.error('扩图任务执行失败：' + failureReason)
          // 清理轮询
          clearPolling()
        }
      } else {
        message.error('查询扩图任务失败，' + (res.data.message ?? '未知错误'))
        clearPolling()
      }
    } catch (error: unknown) {
      console.error('扩图任务轮询失败', error)
      const errorMessage = error instanceof Error ? error.message : String(error)
      message.error('扩图任务轮询失败，' + errorMessage)
      // 清理轮询
      clearPolling()
    }
  }, 3000) // 每 3 秒轮询一次
}

// 清理轮询
const clearPolling = () => {
  if (pollingTimer) {
    clearInterval(pollingTimer)
    pollingTimer = undefined
    taskId.value = undefined
  }
}

// 是否正在上传
const uploadLoading = ref(false)

/**
 * 上传图片
 * @param file
 */
const handleUpload = async () => {
  uploadLoading.value = true
  try {
    const params: API.PictureUploadRequest = {
      fileUrl: resultImageUrl.value,
      spaceId: props.spaceId,
    }
    if (props.picture) {
      params.id = props.picture.id
    }
    const res = await uploadPictureByUrlUsingPost(params)
    if (res.data.code === 0 && res.data.data) {
      message.success('图片上传成功')
      // 将上传成功的图片信息传递给父组件
      props.onSuccess?.(res.data.data)
      // 关闭弹窗
      closeModal()
    } else {
      message.error('图片上传失败，' + res.data.message)
    }
  } catch (error: unknown) {
    console.error('图片上传失败', error)
    const errorMessage = error instanceof Error ? error.message : String(error)
    message.error('图片上传失败，' + errorMessage)
  }
  uploadLoading.value = false
}

// 是否可见
const visible = ref(false)

// 打开弹窗
const openModal = () => {
  resultImageUrl.value = ''
  visible.value = true
}

// 关闭弹窗
const closeModal = () => {
  clearPolling()
  visible.value = false
}

// 暴露函数给父组件
defineExpose({
  openModal,
})
</script>

<style>
.image-out-painting {
  text-align: center;
}
</style>
