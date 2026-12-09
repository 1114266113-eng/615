<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import DashboardConfiguratorView from './views/DashboardConfiguratorView.vue'
import './demo.css'

const route = useRoute()
const initialThemeId = computed(() => String(route.query.themeId || ''))
</script>

<template>
  <div class="bdac-demo">
    <DashboardConfiguratorView :initial-theme-id="initialThemeId" />
  </div>
</template>
