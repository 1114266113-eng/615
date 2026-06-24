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
      <!-- <el-button
        type="primary"
        circle
        @click="addNewNode"
        tooltip="添加节点"
      >
        <el-icon><Plus /></el-icon>
      </el-button> -->
    </div>

    <div v-if="filteredNodes.length === 0" class="node-list-empty">
      <el-empty description="暂无节点"
        image-size="80"
      >
        <el-button type="primary" @click="addNewNode">
          添加节点
        </el-button>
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
            <div class="node-item-title">{{ node.name }}</div>
            <div class="node-item-actions">
              <div class="node-item-type">{{ node.type }}</div>
              
                <!-- <el-icon   @click.stop="handleDeleteNode(node)"><Delete /></el-icon> -->
              
            </div>
          </div>
          <div v-if="node.description" class="node-item-desc">
            {{ node.description }}</div>
        </div>
      </el-scrollbar>
      
      <div class="node-list-pagination">
        <el-pagination
          v-model:current-page="currentPage"
          v-model:page-size="pageSize"
          :pager-count="3"
          size="small"
          :page-sizes="[10, 20, 50, 100]"
          layout="prev, pager, next, jumper"
          :total="filteredNodes.length"
          @size-change="handleSizeChange"
          @current-change="handleCurrentChange"
        />
      </div>
    </template>
  </div>
</template>

<script setup lang="ts">
// 导入必要的库和类型
import { ref, computed, watch } from 'vue';
import { Search, Plus, Close, Delete } from '@element-plus/icons-vue';



// 定义组件的Props
interface NodeItem {
  id: string | number;
  elementId: string | number;
  name: string;
  type: string;
  description?: string;
  // 其他节点属性
}

interface Props {
  nodes: NodeItem[];
  visible: boolean;
  searchQuery: string;
  selectedNodeId?: string | number;
  loading?: boolean;
}

const props = withDefaults(defineProps<Props>(), {
  searchQuery: '',
  selectedNodeId: undefined,
  loading: false,
  nodes: []
});


// 定义组件的Emits
const emit = defineEmits<{
  'update:searchQuery': [value: string];
  'selectNode': [node: NodeItem]; // 修改为传递整个node对象
  'addNode': [];
  'deleteNode': [node: NodeItem]; // 删除节点事件
  'close': [];
}>();

// 内部搜索查询状态，用于双向绑定
const internalSearchQuery = ref(props.searchQuery);

// 分页相关状态
const currentPage = ref(1);
const pageSize = ref(10);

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
    return props.nodes;
  }

  const query = internalSearchQuery.value.toLowerCase().trim();
  return props.nodes.filter(node => 
    node.name.toLowerCase().includes(query) ||String(node.elementId).toLowerCase().includes(query)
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

// 添加新节点
const addNewNode = () => {
  emit('addNode');
};

// 关闭节点列表
const closeNodeList = () => {
  emit('close');
};

// 删除节点
const handleDeleteNode = (node: NodeItem) => {
  emit('deleteNode', node);
};

// 处理每页显示数量变化
const handleSizeChange = (newSize: number) => {
  pageSize.value = newSize;
  currentPage.value = 1; // 重置为第一页
};

// 处理当前页码变化
const handleCurrentChange = (newPage: number) => {
  currentPage.value = newPage;
};
</script>

<style scoped>
/* 节点列表样式 */
.node-list-panel {
  position: absolute;
  top: 80px;
  left: 20px;
  width: 320px;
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