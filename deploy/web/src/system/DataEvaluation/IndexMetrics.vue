<script setup lang="ts">
  import EvaluationPage from './EvaluationPage.vue'
  import { metricsConfig } from './configs'
</script>

<template>
  <EvaluationPage :config="metricsConfig" />
</template>
