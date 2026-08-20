<script setup lang="ts">
import BusinessTablePage from '@/components/common/BusinessTablePage.vue'
import { inventoryConfig } from '@/views/pageConfigs'

const visualConfig = {
  ...inventoryConfig,
  searchFields: inventoryConfig.searchFields.map((field) => field.key === 'status' ? { ...field, label: '库存状态' } : field),
}
</script>

<template><BusinessTablePage :config="visualConfig" /></template>
