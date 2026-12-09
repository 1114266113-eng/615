<script setup lang="ts">
  import { onMounted } from 'vue'
  import DashboardConfiguratorView from './demo3/views/DashboardConfiguratorView.vue'
  import { analysisStore } from './demo3/stores/analysisStore'
  import './demo3/demo3.css'

  const store = analysisStore as any
  onMounted(() => {
    store.ensureInitialized()
  })
</script>

<template>
  <div class="bdac-demo3">
    <div v-if="store.loadError" class="demo3-init">
      <ElResult icon="error" title="配置数据加载失败" :sub-title="store.loadError">
        <template #extra>
          <ElButton type="primary" @click="store.ensureInitialized()">重新加载</ElButton>
        </template>
      </ElResult>
    </div>
    <div v-else-if="!store.initialized" v-loading="true" class="demo3-init" element-loading-text="正在加载配置数据..."></div>
    <DashboardConfiguratorView v-else />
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
  .demo3-init {
    height: 100%;
    display: flex;
    align-items: center;
    justify-content: center;
  }
</style>
