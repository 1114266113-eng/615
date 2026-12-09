<script setup lang="ts">
  import DataFlowView from './demo3/views/DataFlowView.vue'
  import './demo3/demo3.css'
</script>

<template>
  <div class="bdac-demo3">
    <DataFlowView />
  </div>
</template>

<style scoped>
  .bdac-demo3 {
    height: calc(100vh - 119px);
    overflow: auto;
    background-color: #fafbfc;
    padding: 10px;
    box-sizing: border-box;
  }
</style>
