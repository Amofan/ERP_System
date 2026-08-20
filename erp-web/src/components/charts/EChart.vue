<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import * as echarts from 'echarts/core'
import { BarChart, LineChart, PieChart } from 'echarts/charts'
import { GridComponent, LegendComponent, TitleComponent, TooltipComponent } from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'
import type { EChartsOption } from 'echarts'

echarts.use([BarChart, LineChart, PieChart, GridComponent, LegendComponent, TitleComponent, TooltipComponent, CanvasRenderer])
const props = defineProps<{ option: EChartsOption; label: string }>()
const series = computed(() => {
  const configured = props.option.series
  if (!configured) return []
  return Array.isArray(configured) ? configured : [configured]
})
const seriesNames = computed(() => series.value
  .map((item) => String(item.name ?? ''))
  .filter(Boolean)
  .join(','))
const seriesTypes = computed(() => series.value
  .map((item) => String(item.type ?? ''))
  .filter(Boolean)
  .join(','))
const root = ref<HTMLDivElement>()
let chart: echarts.ECharts | undefined
let observer: ResizeObserver | undefined
onMounted(() => {
  if (!root.value) return
  chart = echarts.init(root.value)
  chart.setOption(props.option)
  observer = new ResizeObserver(() => chart?.resize())
  observer.observe(root.value)
})
watch(() => props.option, (option) => chart?.setOption(option, true), { deep: true })
onBeforeUnmount(() => { observer?.disconnect(); chart?.dispose() })
</script>
<template><div ref="root" class="echart-root" role="img" :aria-label="label" :data-series-names="seriesNames || undefined" :data-series-types="seriesTypes || undefined" /></template>
<style scoped>.echart-root { width: 100%; height: 100%; min-height: 180px; }</style>
