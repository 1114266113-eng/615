<template>
  <div class="library-page">
    <section class="art-card lib-header">
      <div>
        <h2 class="lib-title">分析业务组件库</h2>
        <p class="lib-desc">提供标准化态势感知、异常预警、模式发现与趋势诊断组件，可在「页面配置工作台」中直接选配进固定模板区块。</p>
      </div>
      <div class="lib-filters">
        <el-radio-group v-model="selectedCat" size="small">
          <el-radio-button value="全部">全部 ({{ components.length }})</el-radio-button>
          <el-radio-button value="态势感知类">态势感知类</el-radio-button>
          <el-radio-button value="异常预警类">异常预警类</el-radio-button>
          <el-radio-button value="模式发现类">模式发现类</el-radio-button>
          <el-radio-button value="趋势诊断类">趋势诊断类</el-radio-button>
        </el-radio-group>
      </div>
    </section>

    <div class="lib-grid">
      <div v-for="comp in filteredComponents" :key="comp.id" class="art-card lib-card">
        <div class="lc-top">
          <span class="lc-name">{{ comp.name }}</span>
          <el-tag size="small" style="background:#eaf7f8;border-color:#c2e8eb;color:#2b9097;">
            {{ comp.category }}
          </el-tag>
        </div>

        <p class="lc-desc">{{ comp.desc }}</p>

        <div class="lc-meta">
          <div><span class="m-key">适用领域：</span>{{ comp.domain }}</div>
          <div><span class="m-key">支持形态：</span>{{comp.chartOptions.map(o => o.label).join(' / ')}}</div>
          <div class="m-tags">
            <span class="m-key">默认元数据：</span>
            <el-tag v-for="m in comp.defaultMetadata" :key="m" size="small" type="info" style="margin: 2px 4px 2px 0;">
              {{ m }}
            </el-tag>
          </div>
        </div>

        <div class="lc-footer">
          <el-button size="small" class="btn-outline-primary" @click="openMountDialog(comp)">
            装配到分析页面
          </el-button>
        </div>
      </div>
    </div>

    <!-- 装配到分析页面弹窗 -->
    <el-dialog v-model="mountDialogVisible" title="装配组件到页面模板区块" width="460px">
      <el-form label-width="100px" v-if="pendingComp">
        <el-form-item label="所选组件">
          <strong>{{ pendingComp.name }}</strong>
        </el-form-item>
        <el-form-item label="目标分析页面">
          <el-select v-model="mountTargetThemeId" style="width: 100%" @change="resetMountSlot">
            <el-option v-for="t in store.themes" :key="t.id" :label="t.name" :value="t.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="目标固定区块">
          <el-select v-model="mountTargetSlotKey" style="width: 100%">
            <el-option v-for="s in targetThemeSlots" :key="s.slotKey" :label="s.slotLabel" :value="s.slotKey" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="mountDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmMount">确认装配并前往配置台</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { COMPONENT_LIBRARY } from '../analysisData'
import { analysisStore } from '../analysisStore'
import { CONFIGURATOR_PATH } from '../nav'

const router = useRouter()
const store = analysisStore
const components = COMPONENT_LIBRARY
const selectedCat = ref('全部')

const mountDialogVisible = ref(false)
const pendingComp = ref(null)
const mountTargetThemeId = ref(store.themes[0]?.id || '')
const mountTargetSlotKey = ref(store.themes[0]?.slots[0]?.slotKey || 'slot_1')

const filteredComponents = computed(() =>
  selectedCat.value === '全部' ? components : components.filter(c => c.category === selectedCat.value)
)

const targetThemeSlots = computed(() => store.getThemeById(mountTargetThemeId.value).slots)

const openMountDialog = (comp) => {
  pendingComp.value = comp
  mountTargetThemeId.value = store.activeConfigThemeId
  mountTargetSlotKey.value = store.getThemeById(mountTargetThemeId.value).slots[0]?.slotKey || 'slot_1'
  mountDialogVisible.value = true
}

const resetMountSlot = () => {
  mountTargetSlotKey.value = targetThemeSlots.value[0]?.slotKey || 'slot_1'
}

const confirmMount = () => {
  if (!pendingComp.value) return
  store.changeSlotComponent(mountTargetThemeId.value, mountTargetSlotKey.value, pendingComp.value.id)
  store.activeConfigThemeId = mountTargetThemeId.value
  mountDialogVisible.value = false
  ElMessage.success(`已将「${pendingComp.value.name}」装配至对应区块`)
  router.push({ path: CONFIGURATOR_PATH, query: { themeId: mountTargetThemeId.value } })
}
</script>

<style scoped>
.library-page {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.lib-header {
  padding: 14px 16px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 10px;
}

.lib-title {
  margin: 0 0 4px;
  font-size: 16px;
  font-weight: 500;
  color: #323251;
}

.lib-desc {
  margin: 0;
  font-size: 13px;
  color: #7987a1;
}

.lib-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 10px;
}

@media (max-width: 1200px) {
  .lib-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}

.lib-card {
  padding: 14px 16px;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  gap: 10px;
}

.lc-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.lc-name {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
}

.lc-desc {
  margin: 0;
  font-size: 13px;
  color: #606266;
  line-height: 1.5;
}

.lc-meta {
  font-size: 12px;
  color: #606266;
  line-height: 1.7;
}

.m-key {
  color: #909399;
}

.lc-footer {
  display: flex;
  justify-content: flex-end;
  padding-top: 6px;
  border-top: 1px solid var(--el-border-color-lighter);
}
</style>
