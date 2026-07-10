<template>
  <div v-if="visible" class="node-list-panel">
     <div class="node-list-panel-hearder"> 
        节点列表
        <div class="node-list-panel-header-close">
          <el-icon @click="closeNodeList"><Close /></el-icon>
        </div>
      </div>
    <div class="node-list-header">
      
      <el-input
        v-model="internalSearchQuery"
        placeholder="搜索节点"
        clearable
      >
        <template #prefix>
          <el-icon><Search /></el-icon>
        </template>
      </el-input>
    </div>

    <div v-if="loading" class="node-list-loading">
      <el-icon class="loading-icon"><Loading /></el-icon>
      <span>加载中...</span>
    </div>

    <div v-else-if="currentPageData.length === 0" class="node-list-empty">
      <el-empty description="暂无节点"
        :image-size="80"
      >
        
      </el-empty>
    </div>

    <template v-else>
      <el-scrollbar class="node-list-content">
        <div
          v-for="node in currentPageData"
          :key="node.elementId"
          :class="['node-item', { 'node-item-selected': node.elementId === selectedNodeId }]"
          @click="selectNode(node)"
        >
          <div class="node-item-header">
            <div class="node-item-title">{{ node.name ?? '-' }}</div>
            <div class="node-item-actions">
              <div class="node-item-type">{{ node.type ?? '-' }}</div>
            </div>
          </div>
          <div v-if="node.description" class="node-item-desc">
            {{ node.description }}</div>
        </div>
      </el-scrollbar>
    </template>

    <div class="node-list-pagination">
      <el-pagination
        v-model:current-page="currentPage"
        v-model:page-size="pageSize"
        :pager-count="3"
        size="small"
        layout="prev, pager, next, jumper"
        :total="nodesTotal"
        @current-change="handleCurrentChange"
      />
    </div>
  </div>
</template>

<script setup lang="ts">
// 导入必要的库和类型
import { ref, computed, watch } from 'vue';
import { Search, Plus, Close, Delete, Loading } from '@element-plus/icons-vue';

// 定义组件的Props
interface NodeItem {
  id: string | number;
  elementId: string | number;
  name: string;
  type: string;
  description?: string;
  // 其他节点属性
}

// Props类型：父组件传入的 nodes 是以页码为 key 的对象 { [skip: number]: NodeItem[] }
interface NodeListDisplayMap {
  [skip: string | number]: NodeItem[];
}

interface Props {
  nodes: NodeListDisplayMap | NodeItem[];
  visible: boolean;
  searchQuery: string;
  selectedNodeId?: string | number;
  loading?: boolean;
  nodesTotal?: number;
  apiSize?: number;
}

const props = withDefaults(defineProps<Props>(), {
  searchQuery: '',
  selectedNodeId: undefined,
  loading: false,
  nodes: () => ({}),
  nodesTotal: 0,
  apiSize: 200,
});

// 定义组件的Emits
const emit = defineEmits<{
  'update:searchQuery': [value: string];
  'selectNode': [node: NodeItem];
  'addNode': [];
  'deleteNode': [node: NodeItem];
  'close': [];
  // 分页加载事件，父组件需要监听此事件以加载更多数据
  'loadMore': [{page: number, pageSize: number}];
  // 重新渲染事件，父组件需要监听此事件以重新渲染节点列表
  'reRender': [currentSkip: number];
}>();

// 内部搜索查询状态，用于双向绑定
const internalSearchQuery = ref(props.searchQuery);

// 分页相关状态
const currentPage = ref(1);
const pageSize = ref(10);

// 累计加载的节点数据（用于前端分页判断是否需要重新请求接口）
const loadedNodes = ref<NodeItem[]>([]);
// 当前已加载到第几页
const loadedPageCount = ref(0);


// 监听 nodes prop 变化，同步到 loadedNodes
// 父组件传入的 nodes 是以 skip（页码偏移量）为 key 的对象 { 0: [...], 200: [...], 400: [...] }
// 需要按 skip 顺序拼接为一个扁平化的节点数组
// 注意：使用 JSON 深拷贝解构出独立对象，避免引用及响应式追踪问题
watch(() => props.nodes, (newNodes) => {
  let flatNodes: NodeItem[] = [];
  let maxSkip = -1;

  // 通过 JSON 深拷贝出独立对象，避免源对象引用影响
  const map = newNodes && typeof newNodes === 'object' && !Array.isArray(newNodes)
    ? JSON.parse(JSON.stringify(newNodes)) as NodeListDisplayMap
    : null;

  if (map) {
    // 判断是否为分页对象（key 为数字的 skip 值）
    // 按 skip 升序排序，确保数据顺序正确
    const sortedKeys = Object.keys(map)
      .map(k => Number(k))
      .filter(k => !isNaN(k))
      .sort((a, b) => a - b);

    sortedKeys.forEach(skip => {
      const pageNodes = map[skip];
      if (Array.isArray(pageNodes) && pageNodes.length > 0) {
        flatNodes = flatNodes.concat(pageNodes);
        if (skip > maxSkip) maxSkip = skip;
      }
    });
  } else if (Array.isArray(newNodes)) {
    // 兼容直接传入数组的情况
    flatNodes = [...newNodes];
  }

  // 同步到 loadedNodes
  loadedNodes.value = flatNodes;
  // 计算当前已加载的页数（每页 apiSize 条），向上取整
  loadedPageCount.value = Math.ceil(flatNodes.length / props.apiSize);
}, { deep: true });

// 监听内部搜索查询变化，通知父组件
watch(internalSearchQuery, (newValue) => {
  emit('update:searchQuery', newValue);
  // 搜索条件变化时重置到第一页
  currentPage.value = 1;
});

// 监听visible变化，重置分页状态
watch(() => props.visible, (newValue) => {
  if (newValue) {
    currentPage.value = 1;
  }
});

// 根据搜索查询过滤节点
const filteredNodes = computed(() => {
  if (!internalSearchQuery.value.trim()) {
    return loadedNodes.value;
  }

  const query = internalSearchQuery.value.toLowerCase().trim();
  return loadedNodes.value.filter(node =>
    node.name.toLowerCase().includes(query) || String(node.elementId).toLowerCase().includes(query)
  );
});

// 计算当前页的节点数据
const currentPageData = computed(() => {
  const start = (currentPage.value - 1) * pageSize.value;
  const end = start + pageSize.value;
  return filteredNodes.value.slice(start, end);
});

// 选择节点
const selectNode = (node: NodeItem) => {
  emit('selectNode', node);
};

// 关闭节点列表
const closeNodeList = () => {
  emit('close');
};


// 处理当前页码变化
const handleCurrentChange = (newPage: number) => {

  const maxAllowPage = Math.ceil(props.nodesTotal / pageSize.value);
  currentPage.value = newPage > maxAllowPage ? maxAllowPage : newPage;
  // 计算需要的数据条数（用户当前看到的页码所需的最后一条数据）
  const requiredCount = newPage * pageSize.value;
  // 计算已加载数据能覆盖的页数（每页 apiSize 条接口数据）
  const coverCount = loadedPageCount.value * props.apiSize;

  // 如果当前页所需数据超出已加载数据的容量，触发接口重新加载
  if (requiredCount > coverCount) {
    emit('loadMore', {page: newPage, pageSize: pageSize.value});
  }

  const currentSkip = Number((((currentPage.value-1)*pageSize.value)/props.apiSize).toFixed(0));
  emit('reRender', currentSkip);
};
</script>

<style scoped>
/* 节点列表样式 */
.node-list-panel {
  position: absolute;
  top: 80px;
  left: 20px;
  width: 340px;
  height: calc(100vh - 120px);
  max-height: 780px;
  background-color: var(--el-bg-color-overlay);
  border-radius: var(--el-border-radius-base);
  box-shadow: var(--el-box-shadow-base);
  display: flex;
  flex-direction: column;
  z-index: 1000;
}

/* 节点列表头部 */
.node-list-header {
  padding: 15px;
  border-bottom: 1px solid var(--el-border-color);
  display: flex;
  align-items: center;
  gap: 8px;
}
.node-list-panel-hearder {
  padding: 15px;
  border-bottom: 1px solid var(--el-border-color);
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.node-list-panel-header-close {
  cursor: pointer;
}

.node-list-header :deep(.el-input) {
  flex: 1;
}

/* 加载中样式 */
.node-list-loading {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 12px;
  color: var(--el-text-color-secondary);
  font-size: 14px;
}

.loading-icon {
  font-size: 32px;
  color: var(--el-color-primary);
  animation: rotating 2s linear infinite;
}

@keyframes rotating {
  from {
    transform: rotate(0deg);
  }
  to {
    transform: rotate(360deg);
  }
}

/* 节点列表内容区域 */
.node-list-content {
  flex: 1;
  padding: 10px;
  overflow: hidden;
}

/* 节点项样式 */
.node-item {
  padding: 12px;
  border-radius: var(--el-border-radius-base);
  cursor: pointer;
  transition: all 0.3s;
  border: 1px solid transparent;
  margin-bottom: 8px;
}

.node-item:hover {
  background-color: var(--el-fill-color-hover);
}

.node-item-selected {
  background-color: var(--el-color-primary-light-9);
  border-color: var(--el-color-primary);
}

/* 节点项头部样式 */
.node-item-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 6px;
}

.node-item-actions {
  display: flex;
  align-items: center;
  gap: 8px;
}

.node-item-title {
  font-weight: 500;
  font-size: 14px;
  color: var(--el-text-color-primary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  max-width: 70%;
}

.node-item-type {
  font-size: 12px;
  color: var(--el-text-color-secondary);
  background-color: var(--el-fill-color);
  padding: 2px 6px;
  border-radius: var(--el-border-radius-small);
  white-space: nowrap;
}

.node-item-delete-btn {
  --el-button-size: 20px;
  font-size: 12px;
}

.node-item-delete-btn:hover {
  opacity: 0.8;
}

/* 节点项描述样式 */
.node-item-desc {
  font-size: 12px;
  color: var(--el-text-color-secondary);
  line-height: 1.4;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}

/* 空状态样式 */
.node-list-empty {
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
}

.node-list-empty :deep(.el-empty__image) {
  width: 60px;
  height: 60px;
}

.node-list-empty :deep(.el-empty__description) {
  margin-top: 10px;
  font-size: 14px;
}

.node-list-empty :deep(.el-button) {
  margin-top: 10px;
}

/* 滚动条样式 */
.node-list-content :deep(.el-scrollbar__wrap) {
  height: 100%;
}

.node-list-content :deep(.el-scrollbar__bar.is-vertical) {
  width: 6px;
  right: 2px;
}

.node-list-content :deep(.el-scrollbar__thumb) {
  border-radius: 3px;
}

/* 分页样式 */
.node-list-pagination {
  margin-top: 16px;
  padding: 12px 15px;
  border-top: 1px solid var(--el-border-color);
  display: flex;
  justify-content: flex-end;
}

.node-list-pagination :deep(.el-pagination) {
  margin: 0;
  color: var(--el-text-color-primary);
}

.node-list-pagination :deep(.el-pager li) {
  color: var(--el-text-color-primary);
}

.node-list-pagination :deep(.el-pager li.is-active) {
  color: var(--el-color-primary);
}
</style>
