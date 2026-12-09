<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import DemoAnalysisPage from './DemoAnalysisPage.vue'

const route = useRoute()
// 制造过程质量分析 → 演示版「研发过程运行趋势分析」
const themeId = computed(() => String(route.query.themeId || 'theme_rd_process'))
</script>

<template>
  <DemoAnalysisPage :theme-id="themeId" />
</template>
