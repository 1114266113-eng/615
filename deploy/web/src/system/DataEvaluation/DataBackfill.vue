<script setup lang="ts">
  import EvaluationPage from './EvaluationPage.vue'
  import { backfillConfig } from './configs'
</script>

<template>
  <EvaluationPage :config="backfillConfig" />
</template>
