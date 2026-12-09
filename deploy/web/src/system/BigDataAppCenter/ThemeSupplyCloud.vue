<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import DemoAnalysisPage from './DemoAnalysisPage.vue'

const route = useRoute()
// 供应链与协同效能 → 演示版「门户访问与工具效能」
const themeId = computed(() => String(route.query.themeId || 'theme_portal_ops'))
</script>

<template>
  <DemoAnalysisPage :theme-id="themeId" />
</template>
