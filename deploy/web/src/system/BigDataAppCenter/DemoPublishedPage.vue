<script setup lang="ts">
  import { computed, onMounted, ref } from 'vue'
  import { useRoute } from 'vue-router'
  import AnalysisWidgetRenderer from './demo3/components/AnalysisWidgetRenderer.vue'
  import RdReportResult from './demo3/components/RdReportResult.vue'
  import { analysisStore } from './demo3/stores/analysisStore'
  import { appCenterApi } from './demo3/api/appCenterApi'
  import './demo3/demo3.css'

  const route = useRoute()
  const store = analysisStore as any

  const loading = ref(true)
  const error = ref('')
  const app = ref<any>(null)
  const pageConfig = ref<any>(null)
  const slotResults = ref<Record<string, any>>({})
  const stopped = ref(false)

  /** 菜单路由 /bdac_analysis/app_pub_xxx，最后一段即发布页面应用编码 */
  const appId = computed(() => {
    const last = route.path.split('/').filter(Boolean).pop() || ''
    return last.startsWith('app_pub_') ? last : String(route.query.appId || '')
  })

  const appName = computed(() => app.value?.app_name || app.value?.name || '智慧应用页面')
  const slots = computed(() => pageConfig.value?.result?.slots || [])

  /** 研发过程运行趋势分析报告：结果页只查询 4 张报告表，数据由应用运行态的数据编排生成 */
  const isRdReportApp = computed(() =>
    appId.value === 'app_pub_1f65kk4'
    || String(app.value?.app_name || '').includes('研发过程运行趋势分析'),
  )

  const lookup = (slot: any) => slotResults.value[slot.slotKey] || {}
  const runtimeResultOf = (slot: any) => lookup(slot).result || null
  const slotErrorOf = (slot: any) => lookup(slot).error || ''

  const load = async () => {
    loading.value = true
    error.value = ''
    stopped.value = false
    try {
      await store.ensureInitialized()
      const [appData, cfg] = await Promise.all([
        appCenterApi.appGet({ app_id: appId.value }),
        appCenterApi.pageGet({ app_id: appId.value }),
      ])
      app.value = appData
      pageConfig.value = cfg
      // 已停用的应用不再执行数据编排，直接提示不可访问
      if (appData?.status === '已停用') {
        stopped.value = true
        return
      }
      // 运行态按槽位执行数据编排流程，组件直接渲染结果快照；
      // 研发报告页的数据由应用运行态执行 4 条数据编排生成，这里只查询报告表
      if (appId.value && !isRdReportApp.value) {
        try {
          const analyzed = await appCenterApi.analyze({ app_id: appId.value })
          slotResults.value = analyzed?.slotResults || {}
        } catch (err) {
          console.warn('[发布页面] 数据编排执行失败，组件回退实时取数：', err)
        }
      }
    } catch (err: any) {
      error.value = err?.message || '页面加载失败'
    } finally {
      loading.value = false
    }
  }

  onMounted(load)
</script>

<template>
  <div class="bdac-demo3">
    <div v-if="loading" v-loading="true" class="published-loading"></div>
    <el-result v-else-if="error" icon="error" title="页面加载失败" :sub-title="error">
      <template #extra>
        <el-button type="primary" @click="load">重新加载</el-button>
      </template>
    </el-result>
    <el-result v-else-if="stopped" icon="warning" title="应用已停用"
      sub-title="该应用已停用，当前不可访问。请在「应用与页面配置」中启用后重试。" />
    <div v-else class="published-page">
      <div class="pp-head">
        <div>
          <h2>{{ appName }}</h2>
          <p>{{ app?.description || '由应用与页面配置发布的数据分析页面' }}</p>
        </div>
        <div class="pp-meta">
          <el-tag size="small" type="success" effect="plain">{{ app?.status || '已发布' }}</el-tag>
          <el-tag size="small" effect="plain">{{ app?.version || 'v1.0' }}</el-tag>
          <span>版本 {{ pageConfig?.pageVersion || app?.version }}</span>
        </div>
      </div>

      <RdReportResult v-if="isRdReportApp" :slots="slots" />

      <div v-else-if="slots.length" class="pp-grid">
        <div v-for="slot in slots" :key="slot.slotKey"
          :class="Number(slot.span) === 12 ? 'pp-slot-12' : 'pp-slot-24'">
          <AnalysisWidgetRenderer :slot-config="slot" :preview-mode="true" :active-dataset-id="slot.datasetId"
            :selected-metadata="slot.metadataKeys || []" :runtime-result="runtimeResultOf(slot)" time-range="12m" />
          <div v-if="slotErrorOf(slot)" class="pp-slot-error">数据编排执行失败：{{ slotErrorOf(slot) }}</div>
        </div>
      </div>
      <el-empty v-else description="该页面尚未装配分析组件" />
    </div>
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
  .published-loading {
    height: 100%;
  }
  .published-page {
    display: flex;
    flex-direction: column;
    gap: 10px;
  }
  .pp-head {
    display: flex;
    justify-content: space-between;
    align-items: flex-start;
    gap: 20px;
    padding: 14px 18px;
    background: #fff;
    border: 1px solid var(--el-border-color-lighter);
    border-radius: 6px;
  }
  .pp-head h2 {
    margin: 0 0 6px;
    font-size: 16px;
    color: #303133;
  }
  .pp-head p {
    margin: 0;
    font-size: 12.5px;
    color: #7987a1;
  }
  .pp-meta {
    display: flex;
    align-items: center;
    gap: 8px;
    font-size: 11.5px;
    color: #909399;
  }
  .pp-grid {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 10px;
  }
  .pp-slot-24 {
    grid-column: 1 / -1;
  }
  .pp-slot-error {
    margin-top: 6px;
    font-size: 12px;
    color: #f56c6c;
  }
</style>
