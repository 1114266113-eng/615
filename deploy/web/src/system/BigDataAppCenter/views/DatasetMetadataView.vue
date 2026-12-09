<template>
  <div class="h-layout-border">
    <!-- 左侧资源目录树面板 (320px，完全复刻 design.md 规范) -->
    <aside class="h-tree-panel">
      <div class="tree-title">分析元数据目录树</div>

      <div class="tree-actions">
        <el-button size="small" class="btn-outline-primary" @click="expandAll(true)">全部展开</el-button>
        <el-button size="small" class="btn-outline-primary" @click="expandAll(false)">全部折叠</el-button>
      </div>

      <el-input v-model="treeKeyword" placeholder="搜索分类名称..." clearable style="margin-bottom: 10px;" />

      <el-tree ref="treeRef" :data="treeData" node-key="id" default-expand-all highlight-current
        :filter-node-method="filterTreeNode" @node-click="onTreeNodeClick" />
    </aside>

    <!-- 右侧上下双面板 -->
    <div class="right-stack">
      <!-- 右上：可用分析数据集列表 -->
      <section class="h-panel">
        <div class="h-panel-header">
          <h3 class="h-panel-title">可用分析数据集列表</h3>
          <span class="panel-count">共 {{ filteredDatasets.length }} 个数据集（点击行切换下方元数据与样本预览）</span>
        </div>
        <div class="h-panel-body">
          <el-table :data="filteredDatasets" highlight-current-row :current-row-key="activeDataset.id" row-key="id"
            @row-click="onSelectDataset" style="width: 100%">
            <el-table-column prop="status" label="状态" width="90" align="center">
              <template #default="{ row }">
                <el-tag type="success" size="small">{{ row.status }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="code" label="资料集编码" min-width="180" />
            <el-table-column prop="name" label="资料集名称" min-width="210" />
            <el-table-column prop="domain" label="所属分析域" width="120" />
            <el-table-column prop="recordCount" label="记录数" width="95" align="center" />
            <el-table-column prop="summary" label="资料集摘要" min-width="240" show-overflow-tooltip />
            <el-table-column label="操作" width="130" align="center">
              <template #default="{ row }">
                <el-button size="small" type="primary" @click.stop="applyDatasetToBoard(row)">
                  应用到看板
                </el-button>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </section>

      <!-- 右下：元数据字段字典与样本数据预览 -->
      <section class="h-panel">
        <div class="h-panel-header">
          <h3 class="h-panel-title">
            <span>数据集元数据与样本预览：{{ activeDataset.name }}</span>
          </h3>
          <el-radio-group v-model="bottomTab" size="small">
            <el-radio-button value="metadata">元数据字段字典</el-radio-button>
            <el-radio-button value="samples">样本数据预览</el-radio-button>
          </el-radio-group>
        </div>

        <div class="h-panel-body">
          <el-table v-if="bottomTab === 'metadata'" :data="activeMetadataFields" style="width: 100%">
            <el-table-column prop="key" label="元数据名称" width="140" />
            <el-table-column prop="code" label="字段编码" width="140" />
            <el-table-column prop="type" label="数据类型" width="100" align="center">
              <template #default="{ row }">
                <el-tag size="small" type="info">{{ row.type }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="range" label="值域约束" min-width="220" />
            <el-table-column prop="source" label="来源系统" width="150" />
            <el-table-column prop="definition" label="业务口径定义" min-width="240" />
          </el-table>

          <el-table v-else :data="activeSampleRows" style="width: 100%">
            <el-table-column v-for="col in sampleColumns" :key="col" :prop="col" :label="col" min-width="130"
              show-overflow-tooltip />
          </el-table>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { DATASET_CATALOG, METADATA_DOMAINS, DATASET_SAMPLES } from '../analysisData'
import { analysisStore } from '../analysisStore'
import { themePath } from '../nav'

const router = useRouter()
const treeRef = ref(null)
const treeKeyword = ref('')
const selectedDomainFilter = ref('全部')
const activeDataset = ref(DATASET_CATALOG[0])
const bottomTab = ref('metadata')

const treeData = [
  {
    id: 'all',
    label: '全部分析主题域',
    children: [
      { id: '适航审查域', label: '适航审查域 (3)' },
      { id: '扩展元数据域', label: '扩展元数据域 (二期扩建)' },
      { id: '制造过程域', label: '制造过程域 (1)' },
      { id: '供应链与采购域', label: '供应链与采购域 (1)' },
      { id: '共性资源效能域', label: '共性资源效能域 (1)' }
    ]
  }
]

watch(treeKeyword, (val) => {
  treeRef.value?.filter(val)
})

const filterTreeNode = (value, data) => {
  if (!value) return true
  return data.label.includes(value)
}

const expandAll = (expanded) => {
  const nodes = treeRef.value?.store?.nodesMap
  if (!nodes) return
  Object.values(nodes).forEach(n => { n.expanded = expanded })
}

const onTreeNodeClick = (node) => {
  selectedDomainFilter.value = node.id === 'all' ? '全部' : node.id
}

const filteredDatasets = computed(() => {
  if (selectedDomainFilter.value === '全部' || selectedDomainFilter.value === '扩展元数据域') {
    return DATASET_CATALOG
  }
  return DATASET_CATALOG.filter(d => d.domain === selectedDomainFilter.value)
})

const onSelectDataset = (row) => {
  activeDataset.value = row
}

const activeMetadataFields = computed(() => {
  if (activeDataset.value.domain !== '适航审查域') {
    return METADATA_DOMAINS.find(d => d.domain === activeDataset.value.domain)?.items || []
  }
  const air = METADATA_DOMAINS.find(d => d.domain === '适航审查域')?.items || []
  const ext = METADATA_DOMAINS.find(d => d.domain === '扩展元数据域')?.items || []
  return activeDataset.value.id === 'ds_air_v2' ? [...air, ...ext] : air
})

const activeSampleRows = computed(() => DATASET_SAMPLES[activeDataset.value.id] || [])
const sampleColumns = computed(() => {
  const first = activeSampleRows.value[0]
  return first ? Object.keys(first) : []
})

const applyDatasetToBoard = (ds) => {
  let targetThemeId = 'theme_airworthiness'
  if (ds.domain === '制造过程域') targetThemeId = 'theme_manufacturing'
  else if (ds.domain === '供应链与采购域' || ds.domain === '共性资源效能域') targetThemeId = 'theme_supply_cloud'

  analysisStore.applyThemeDataSource(targetThemeId, ds.id, ds.defaultMetadata)
  ElMessage.success(`已将「${ds.name}」应用到对应主题看板`)
  router.push(themePath(targetThemeId))
}
</script>

<style scoped>
.tree-title {
  font-size: 16px;
  font-weight: 400;
  line-height: 24px;
  color: #323251;
  margin-bottom: 10px;
}

.tree-actions {
  display: flex;
  gap: 8px;
  margin-bottom: 10px;
}

.right-stack {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.panel-count {
  font-size: 12px;
  color: #7987a1;
}
</style>
