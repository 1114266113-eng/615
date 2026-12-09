<template>
  <div class="app-result-page">
    <!-- 结果页：引导式分析的终点（7.2.2.3.2），也是 7.2.2.3.3 看板/接口/报告的承载页 -->
    <div class="arp-bar">
      <div class="arp-left">
        <el-tag size="small" type="primary" effect="plain">结果页</el-tag>
        <strong>{{ app?.name || '应用' }}</strong>
        <span class="arp-meta">
        </span>
      </div>
      <div class="arp-right">
        <el-button size="small" class="btn-outline-primary" @click="exportReport">导出报告</el-button>
        <el-button size="small" class="btn-outline-primary"
          @click="router.push(`/bdac_app/runtime/${appId}`)">返回引导式分析</el-button>
        <el-button size="small" @click="router.push('/bdac_analysis/bdac_app_portal')">返回应用门户</el-button>
      </div>
    </div>

    <component :is="resultComponent" v-if="resultComponent" v-bind="resultProps" class="arp-body" />
    <div v-else class="arp-empty">
      <p>该应用尚未配置结果页产物。</p>
      <el-button size="small" type="primary" @click="router.push('/bdac_analysis/bdac_app_configurator')">前往配置台</el-button>
    </div>
  </div>
</template>

<script setup>
import { computed, defineAsyncComponent, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { analysisStore } from '#bdac-demo/stores/analysisStore'

const route = useRoute()
const router = useRouter()
const store = analysisStore
onMounted(() => store.ensureInitialized())

const appId = computed(() => String(route.params.appId || ''))
const app = computed(() => store.apps.find(a => a.id === appId.value) || null)

const ThemeDashboard = defineAsyncComponent(() => import('#bdac-demo/views/ThemeDashboardView.vue'))

// 专项业务应用的结果页即其专属页面；主题分析应用的结果页即该应用的主题看板
const SPECIFIC_RESULTS = {
  app_std_recommend: defineAsyncComponent(() => import('#bdac-demo/views/apps/StdRecommendAppView.vue')),
  app_rd_portrait: defineAsyncComponent(() => import('#bdac-demo/views/apps/RdPortraitAppView.vue')),
}

const resultComponent = computed(() => {
  const id = appId.value
  if (SPECIFIC_RESULTS[id]) return SPECIFIC_RESULTS[id]
  if (app.value?.appType === 'dashboard' && (app.value?.resultThemeId || app.value?.themeId)) return ThemeDashboard
  return null
})

const resultProps = computed(() => {
  const id = appId.value
  if (SPECIFIC_RESULTS[id]) return {}
  const themeId = app.value?.resultThemeId || app.value?.themeId || ''
  return themeId ? { themeId } : {}
})

// 7.2.2.3.3：结果页支持导出报告（筛选口径由承载页自身的口径面板控制，这里不重复造筛选条）
const exportReport = () => {
  const a = app.value
  if (!a) return
  const lines = [
    `# ${a.name} · 分析报告`,
    '',
    `- 应用版本：${a.version}`,
    `- 业务场景：${a.scenario || '—'}`,
    `- 使用角色：${a.persona || '—'}`,
    `- 输入条件：${a.inputs || '—'}`,
    `- 输出产物：${(a.outputs || []).join(' / ') || '—'}`,
    `- 结果形式：${(a.artifacts || []).join(' / ') || '—'}`,
    `- 访问权限：${a.permission || '—'}`,
    `- 生成时间：${new Date().toLocaleString('zh-CN', { hour12: false })}`,
    '',
    '本报告由应用结果页生成，数据口径以页面内的筛选面板为准，可随决策建议单一并归档。',
  ]
  const blob = new Blob(['\ufeff' + lines.join('\n')], { type: 'text/plain;charset=utf-8' })
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = `${a.name}_分析报告.txt`
  link.click()
  URL.revokeObjectURL(url)
  ElMessage.success('已导出分析报告')
}
</script>

<style scoped>
.app-result-page { display: flex; flex-direction: column; gap: 8px; min-height: var(--art-full-height); }
.arp-bar {
  display: flex; align-items: center; justify-content: space-between; gap: 12px; flex-wrap: wrap;
  padding: 8px 12px; border: 1px solid var(--el-border-color-lighter); border-radius: 6px;
  background: #fafbfc; font-size: 12.5px; color: #606266;
}
.arp-left { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.arp-left strong { color: #323251; font-size: 13.5px; }
.arp-meta { font-size: 11.5px; color: #909399; }
.arp-right { display: flex; gap: 8px; }
.arp-body { flex: 1 0 auto; }
.arp-empty { flex: 1; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 10px; font-size: 13px; color: #909399; }
</style>
