<script setup lang="ts">
  import EvaluationPage from './EvaluationPage.vue'
  import { reportConfig } from './configs'
</script>

<template>
  <EvaluationPage :config="reportConfig" />
</template>
