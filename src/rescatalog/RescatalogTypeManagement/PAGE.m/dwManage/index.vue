<template>
  <div class="rescatalog-page">
    <el-container class="page-container">
      <!-- 左侧树区域 -->
      <el-aside width="360px" class="aside-wrap">
        <div class="tree-header">
          <el-button size="small" type="primary">
            <el-icon><Plus /></el-icon>
            新增根分类
          </el-button>
          <el-button size="small">
            <el-icon><DArrowLeft /></el-icon>
            全部展开
          </el-button>
          <el-button size="small">
            <el-icon><DArrowRight /></el-icon>
            全部折叠
          </el-button>
        </div>
        <el-input
          v-model="filterWord"
          placeholder="搜索分类名称..."
          clearable
          class="tree-search"
        >
          <template #prefix>
            <el-icon><Search /></el-icon>
          </template>
        </el-input>
        <div class="tree-wrap">
          <el-tree
            ref="treeRef"
            :data="treeData"
            node-key="id"
            default-expand-all
            highlight-current
            @node-click="handleNodeClick"
          >
            <template #default="{ node, data }">
              <span class="custom-tree-node">
                <span>{{ node.label }}</span>
                <span class="node-actions" v-if="data.id !== 'C'">
                  <el-icon class="action-icon add"><Plus /></el-icon>
                  <el-icon class="action-icon edit"><Edit /></el-icon>
                  <el-icon class="action-icon delete"><Delete /></el-icon>
                </span>
              </span>
            </template>
          </el-tree>
        </div>
      </el-aside>

      <!-- 右侧主内容 -->
      <el-main class="main-wrap">
        <!-- 查询表单 -->
        <el-form :model="searchForm" inline class="search-form">
          <el-form-item label="状态" label-width="100px">
            <el-select
              v-model="searchForm.rescatalog_state"
              placeholder="全部"
              clearable
              style="width:100px"
            >
              <el-option
                v-for="item in statusOptions"
                :key="item.value"
                :label="item.label"
                :value="item.value"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="资料集名称" label-width="100px">
            <el-input
              v-model="searchForm.rescatalog_name"
              placeholder="请输入资料集名称"
              clearable
            />
          </el-form-item>
          <el-form-item label="资料级编码" label-width="100px">
            <el-input
              v-model="searchForm.rescatalog_code"
              placeholder="请输入中文名"
              clearable
            />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" @click="handleSearch">
              <el-icon><Search /></el-icon>
              查询
            </el-button>
            <el-button @click="handleReset">
              <el-icon><RefreshLeft /></el-icon>
              重置
            </el-button>
          </el-form-item>
        </el-form>

        <!-- 表格操作按钮 -->
        <div class="table-buttons">
          <el-button type="primary">
            <el-icon><Plus /></el-icon>
            新增
          </el-button>
          <el-button type="success" plain>
            <el-icon><CircleCheck /></el-icon>
            批量发布
          </el-button>
        </div>

        <!-- 表格 -->
        <el-table
          :data="tableData"
          border
          stripe
          style="width:100%"
          class="re-table"
          @selection-change="handleSelectionChange"
        >
          <el-table-column type="selection" width="55" />
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <el-tag :type="row.rescatalog_state === '20' ? 'success' : 'warning'">
                {{ row.rescatalog_state === '20' ? '已发布' : '审核中' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="资料集名称" prop="rescatalog_name" width="160" show-overflow-tooltip>
            <template #default="{ row }">
              <el-link type="primary">{{ row.rescatalog_name }}</el-link>
            </template>
          </el-table-column>
          <el-table-column label="资料集编码" prop="rescatalog_code" width="160" show-overflow-tooltip />
          <el-table-column label="英文名" prop="rescatalog_en" width="140" show-overflow-tooltip />
          <el-table-column label="资料集摘要" prop="memo" show-overflow-tooltip />
          <el-table-column label="版本号" prop="version" width="100" />
          <el-table-column label="更新时间" prop="last_updated_date" width="160" />
          <el-table-column label="操作" width="140" fixed="right">
            <template #default="{ row }">
              <template v-if="row.rescatalog_state !== '20'">
                <el-tooltip content="发布">
                  <el-icon class="operate-icon"><Upload /></el-icon>
                </el-tooltip>
                <el-icon class="operate-icon edit"><Edit /></el-icon>
                <el-icon class="operate-icon delete"><Delete /></el-icon>
              </template>
              <template v-else>
                <el-icon class="operate-icon" style="color:#c0c4cc;cursor:not-allowed"><Upload /></el-icon>
                <el-icon class="operate-icon edit" style="color:#c0c4cc;cursor:not-allowed"><Edit /></el-icon>
                <el-icon class="operate-icon delete" style="color:#c0c4cc;cursor:not-allowed"><Delete /></el-icon>
              </template>
            </template>
          </el-table-column>
        </el-table>
        <el-pagination
          :total="59"
          :page-size="10"
          layout="total, prev, pager, next, jumper"
          class="page-wrap"
        />
      </el-main>
    </el-container>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive } from "vue";
import {
  Plus,
  DArrowLeft,
  DArrowRight,
  Search,
  Edit,
  Delete,
  RefreshLeft,
  CircleCheck,
  Upload,
} from "@element-plus/icons-vue";

const filterWord = ref("");
const treeRef = ref();
const selectedNode = ref<string | null>("C");

// 左侧树静态数据
const treeData = ref([
  {
    id: "C",
    label: "全部资料集",
    children: [
      {
        id: "ods",
        label: "ODS资源目录",
        children: [
          { id: "weather", label: "气象类" },
          { id: "medical", label: "医疗类" },
          { id: "gov", label: "政务类" },
        ],
      },
    ],
  },
]);

const statusOptions = ref([
  { label: "全部", value: "" },
  { label: "已发布", value: "20" },
  { label: "未发布", value: "00" },
]);

const searchForm = reactive({
  rescatalog_state: "",
  rescatalog_name: "",
  rescatalog_code: "",
});

// 表格静态模拟数据（截图内数据）
const tableData = ref([
  {
    rescatalog_record_id: "1",
    rescatalog_state: "00",
    rescatalog_name: "天气质量小时数据",
    rescatalog_code: "cds_weather",
    rescatalog_en: "",
    memo: "",
    version: "",
    last_updated_date: "2026-08-13",
  },
  {
    rescatalog_record_id: "2",
    rescatalog_state: "00",
    rescatalog_name: "气象雷达原始数据",
    rescatalog_code: "RadarRawD",
    rescatalog_en: "",
    memo: "气象...",
    version: "",
    last_updated_date: "2026-08-07",
  },
  {
    rescatalog_record_id: "3",
    rescatalog_state: "00",
    rescatalog_name: "neo4j医案",
    rescatalog_code: "医案",
    rescatalog_en: "",
    memo: "",
    version: "",
    last_updated_date: "2026-07-11",
  },
  {
    rescatalog_record_id: "4",
    rescatalog_state: "00",
    rescatalog_name: "neo4j病因",
    rescatalog_code: "病因",
    rescatalog_en: "",
    memo: "",
    version: "",
    last_updated_date: "2026-07-11",
  },
  {
    rescatalog_record_id: "5",
    rescatalog_state: "20",
    rescatalog_name: "neo4j病势",
    rescatalog_code: "病势",
    rescatalog_en: "",
    memo: "",
    version: "",
    last_updated_date: "2026-07-11",
  },
  {
    rescatalog_record_id: "6",
    rescatalog_state: "20",
    rescatalog_name: "neo4j疾病",
    rescatalog_code: "疾病",
    rescatalog_en: "",
    memo: "",
    version: "",
    last_updated_date: "2026-07-11",
  },
]);

const handleNodeClick = (data: any) => {
  selectedNode.value = data.id;
};

const handleSearch = () => {
  console.log("查询条件", searchForm);
};
const handleReset = () => {
  searchForm.rescatalog_state = "";
  searchForm.rescatalog_name = "";
  searchForm.rescatalog_code = "";
};
const handleSelectionChange = (rows: any[]) => {
  console.log("选中行", rows);
};
</script>

<style scoped>
.rescatalog-page {
  height: calc(100vh - 119px);
  padding: 15px;
  box-sizing: border-box;
  background-color: transparent;
}
.page-container {
  height: 100%;
}
.aside-wrap {
  border: 1px solid var(--default-border);
  background-color: var(--default-box-color);
  border-radius: calc(var(--custom-radius) / 3 + 2px);
  padding: 10px;
  display: flex;
  flex-direction: column;
}
.tree-header {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  padding-bottom: 10px;
  border-bottom: 1px solid var(--default-border);
  margin-bottom: 10px;
}
.tree-search {
  margin-bottom: 12px;
}
.tree-wrap {
  flex: 1;
  overflow: auto;
}
.custom-tree-node {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-right: 8px;
  font-size: 14px;
}
.node-actions {
  display: none;
  gap: 6px;
}
.custom-tree-node:hover .node-actions {
  display: flex;
}
.action-icon {
  font-size: 14px;
  cursor: pointer;
  padding: 2px;
}
.action-icon.add {
  color: var(--art-success);
}
.action-icon.edit {
  color: var(--theme-color);
}
.action-icon.delete {
  color: var(--art-danger);
}

.main-wrap {
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding: 0 10px;
  min-width: 0;
}
.search-form {
  padding: 12px 16px;
  background-color: var(--default-box-color);
  border: 1px solid var(--default-border);
  border-radius: calc(var(--custom-radius) / 3 + 2px);
}
.table-buttons {
  padding: 8px 10px;
  border: 1px solid var(--default-border);
  border-bottom: none;
  border-radius: calc(var(--custom-radius) / 3 + 2px) calc(var(--custom-radius) / 3 + 2px) 0 0;
  background-color: var(--default-box-color);
  display: flex;
  gap: 8px;
}
.re-table {
  background-color: var(--default-box-color);
}
.operate-icon {
  cursor: pointer;
  margin: 0 4px;
  font-size: 16px;
}
.operate-icon.edit {
  color: var(--theme-color);
}
.operate-icon.delete {
  color: var(--art-danger);
}
.page-wrap {
  margin-top: 10px;
  text-align: right;
}
</style>