<script setup lang="ts">
import { ref, watch } from 'vue'
import { Picture } from '@element-plus/icons-vue'

const props = defineProps<{ src?: string; alt?: string }>()
const failed = ref(false)
watch(() => props.src, () => { failed.value = false })
</script>

<template>
  <div class="product-thumbnail">
    <img v-if="src && !failed" :src="src" :alt="alt ?? ''" @error="failed = true">
    <el-icon v-else aria-label="暂无产品图片"><Picture /></el-icon>
  </div>
</template>

<style scoped>
.product-thumbnail { width: 48px; height: 36px; display: grid; place-items: center; overflow: hidden; color: #98a2b3; background: #f2f4f7; border: 1px solid #e4e7ec; border-radius: 6px; }
.product-thumbnail img { width: 100%; height: 100%; object-fit: cover; }
.product-thumbnail .el-icon { font-size: 18px; }
</style>
