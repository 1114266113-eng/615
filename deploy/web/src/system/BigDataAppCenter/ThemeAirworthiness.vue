<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import DemoAnalysisPage from './DemoAnalysisPage.vue'

const route = useRoute()
// 适航预审查分析 → 演示版「工程评审与变更闭环」
const themeId = computed(() => String(route.query.themeId || 'theme_eng_review'))
</script>

<template>
  <DemoAnalysisPage :theme-id="themeId" />
</template>
