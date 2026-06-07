<template>
  <!-- 如果是头像且指定了宽高，使用van-image -->
  <van-image
    v-if="isAvatar && (width || height)"
    :src="imageSrc"
    :fit="fit"
    :lazy-load="lazyLoad"
    :round="round"
    :width="width"
    :height="height"
    :class="className"
    :error-icon="'user-circle-o'"
    :loading-icon="'user-circle-o'"
    @error="handleError"
    @load="handleLoad"
  >
    <template #error>
      <div class="image-error">
        <van-icon name="user-circle-o" size="24" />
        <span v-if="showText">图片加载失败</span>
      </div>
    </template>
  </van-image>
  <!-- 否则使用原生img标签，更可靠 -->
  <img
    v-else
    :src="imageSrc"
    :class="[className, { 'image-round': round }]"
    :style="{
      width: width ? (typeof width === 'number' ? `${width}px` : width) : '100%',
      height: height ? (typeof height === 'number' ? `${height}px` : height) : '100%',
      objectFit: fit,
      borderRadius: round ? '50%' : undefined
    }"
    @error="handleError"
    @load="handleLoad"
    :loading="lazyLoad ? 'lazy' : undefined"
  />
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { getImageUrl, DEFAULT_IMAGE, DEFAULT_AVATAR } from '@/utils/image'

interface Props {
  src?: string | null
  fit?: 'contain' | 'cover' | 'fill' | 'none' | 'scale-down'
  lazyLoad?: boolean
  round?: boolean
  width?: string | number
  height?: string | number
  className?: string
  isAvatar?: boolean
  showText?: boolean
}

const props = withDefaults(defineProps<Props>(), {
  fit: 'cover',
  lazyLoad: false,
  round: false,
  isAvatar: false,
  showText: false
})

const isDev = () => {
  try {
    return (import.meta as any).env?.DEV || (import.meta as any).env?.MODE === 'development'
  } catch {
    return false
  }
}

const imageSrc = computed(() => {
  // 如果src为空，直接返回默认URL
  if (!props.src || props.src.trim() === '') {
    return props.isAvatar ? DEFAULT_AVATAR : DEFAULT_IMAGE
  }
  
  const trimmedSrc = props.src.trim()
  
  // 如果是完整URL（http://或https://开头），直接使用
  if (trimmedSrc.startsWith('http://') || trimmedSrc.startsWith('https://')) {
    if (isDev()) {
      console.log('图片URL（完整）:', trimmedSrc)
    }
    return trimmedSrc
  }
  
  // 否则使用getImageUrl处理
  const defaultUrl = props.isAvatar ? DEFAULT_AVATAR : DEFAULT_IMAGE
  const url = getImageUrl(trimmedSrc, defaultUrl)
  
  // 调试信息（开发环境）
  if (isDev()) {
    console.log('图片URL处理:', { original: props.src, processed: url })
  }
  return url
})

const handleLoad = () => {
  if (isDev()) {
    console.log('图片加载成功:', imageSrc.value)
  }
}

const handleError = (event: Event) => {
  const target = event.target as HTMLImageElement
  console.error('图片加载失败:', {
    original: props.src,
    processed: imageSrc.value,
    attemptedUrl: target?.src,
    error: event
  })
  
  // 如果加载失败，尝试使用原始URL（可能是CORS问题）
  if (target && props.src && props.src.startsWith('http')) {
    console.warn('尝试直接使用原始URL:', props.src)
  }
}
</script>

<style scoped>
.image-error {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  width: 100%;
  height: 100%;
  background-color: #f5f5f5;
  color: #999;
  font-size: 0.75rem;
}

.image-error span {
  margin-top: 0.25rem;
}

.image-round {
  border-radius: 50%;
}
</style>

