<script setup lang="ts">
  import EvaluationPage from './EvaluationPage.vue'
  import { manualConfig } from './configs'
</script>

<template>
  <EvaluationPage :config="manualConfig" />
</template>
