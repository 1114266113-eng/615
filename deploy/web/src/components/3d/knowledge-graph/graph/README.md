# Knowledge Graph 组件拆分说明

## 拆分结构

为了提高代码的可读性和可维护性，将原 `KnowledgeGraph.vue` 文件拆分为以下结构：

### 1. 类型定义
- `types.ts` - 包含节点、关系等类型定义

### 2. 组合式函数 (Composables)
- `composables/useHistory.ts` - 历史记录管理
- `composables/useCamera.ts` - 相机控制
- `composables/useLinkHover.ts` - 连线悬停处理
- `composables/useNodeOperations.ts` - 节点操作
- `composables/useData.ts` - 数据处理

### 3. 组件
- `components/KnowledgeGraphMain.vue` - 主组件，整合所有功能

### 4. 入口文件
- `index.ts` - 导出组件和类型，保持与原文件的兼容性

## 使用方法

### 1. 直接使用拆分后的组件

```vue
<template>
  <KnowledgeGraphMain
    :data-url="'/api/graph-data'"
    :node-key="'id'"
    :get-color="getNodeColor"
  />
</template>

<script setup lang="ts">
import { KnowledgeGraphMain } from './graph';

const getNodeColor = (node: any) => {
  // 根据节点类型返回不同颜色
  return node.type === 'file' ? '#409eff' : '#67c23a';
};
</script>
```

### 2. 使用单个组合式函数

```vue
<template>
  <div>
    <button @click="undo">撤销</button>
    <button @click="redo">重做</button>
  </div>
</template>

<script setup lang="ts">
import { useHistory } from './graph/composables/useHistory';

const { historyControl, addHistory, redo, undo } = useHistory();

// 使用历史记录功能
const saveState = () => {
  addHistory({ nodes: [], links: [] });
};
</script>
```

## 功能说明

### 历史记录管理 (`useHistory`)
- 记录操作历史
- 支持撤销/重做功能

### 相机控制 (`useCamera`)
- 相机自动旋转
- 监听用户交互停止旋转

### 连线悬停处理 (`useLinkHover`)
- 显示连线的源节点和目标节点信息
- 支持延迟消失和鼠标悬停信息框

### 节点操作 (`useNodeOperations`)
- 节点选择
- 节点聚焦
- 节点高亮

### 数据处理 (`useData`)
- 数据加载
- 数据格式化
- 标签列表获取

## 注意事项

1. 拆分后的组件保持与原组件相同的API接口，可直接替换使用
2. 所有功能保持不变，只是代码结构更加清晰
3. 原 `KnowledgeGraph.vue` 文件未被修改，如需回滚可直接使用原文件
