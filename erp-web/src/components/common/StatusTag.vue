<script setup lang="ts">
import { computed } from 'vue'
import { getStatusMeta } from '@/utils/status'
const props = defineProps<{ status: unknown; module?: string }>()
const meta = computed(() => getStatusMeta(props.status, props.module))
</script>
<template><el-tag :type="meta.type" size="small" effect="light">{{ meta.label }}</el-tag></template>
