<script lang="ts" setup>
import { ref, reactive } from "vue";
import { Fold, Expand, Search, RefreshLeft } from "@element-plus/icons-vue";
import { getRescatalogType } from "@/api/rescatalog/rescatalogType";
import request from "@/utils/http";

interface TreeNode {
  id: number | string;
  text: string;
  children?: TreeNode[];
  data?: any;
}

const isExpanded = ref(true);
const toggleExpand = () => {
  isExpanded.value = !isExpanded.value;
};

const treeData = ref<TreeNode[]>([]);
const filterWord = ref("");
const selectedNode = ref<string>("");
const loading = ref(false);

const searchForm = reactive({
  in_db_config_name: "",
  created_user_name: "",
  date_time_start: "",
  date_time_end: "",
});

const tableData = ref<any[]>([]);
const currentPage = ref(1);
const pageSize = ref(10);
const total = ref(0);

const formatTreeData: any = (data: any[]) => {
  return data.map((item) => ({
    ...item,
    text: item.data.text,
    children: item.children ? formatTreeData(item.children) : [],
  }));
};

const loadTreeData = () => {
  getRescatalogType(filterWord.value, "A").then((res) => {
    treeData.value = [
      { id: "A", text: "全部资料集", children: formatTreeData(res) },
    ];
  });
};

loadTreeData();

const loadTableData = async () => {
  loading.value = true;
  try {
    const params: any = {
      rescatalog_type_id: selectedNode.value === "A" ? "" : selectedNode.value,
      ...searchForm,
      start: currentPage.value,
      limit: pageSize.value,
    };
    const res: any = await request.get({
      url: "/data/GridData.json",
      params: { dataId: "StructuredGather.selectConfigRecord", ...params },
    });
    tableData.value = res?.data || [];
    total.value = res?.count || 0;
  } catch (e) {
    console.error("加载采集记录失败:", e);
  } finally {
    loading.value = false;
  }
};

const handleNodeClick = (data: TreeNode) => {
  selectedNode.value = String(data.data?.id || data.id || "");
  currentPage.value = 1;
  loadTableData();
};

const handleSearch = () => {
  currentPage.value = 1;
  loadTableData();
};

const handleReset = () => {
  Object.assign(searchForm, {
    in_db_config_name: "",
    created_user_name: "",
    date_time_start: "",
    date_time_end: "",
  });
  currentPage.value = 1;
  loadTableData();
};

const handleCurrentChange = (val: number) => {
  currentPage.value = val;
  loadTableData();
};

const formatDuration = (val: number | undefined) => {
  if (val == null) return "-";
  if (val < 1000) return `${val} ms`;
  return `${(val / 1000).toFixed(2)} s`;
};

// 初始加载
loadTableData();
</script>

<template>
  <ss:HViewPort
    v-loading="loading"
    class="h-gather-record-container"
    :gap="10"
    layout="border"
    :border="false"
  >
    <template #west>
      <div :attrs="{ width: isExpanded ? 260 : 60 }" style="height: 100%">
        <header :style="{
          padding: isExpanded ? '0px 12px 5px' : '30px 12px 5px',
          marginBottom: '5px',
          borderBottom: '1px solid var(--default-border)',
          color: 'var(--color-g-900)'
        }">
          资源目录树
          <div class="icon-wrapper" @click="toggleExpand">
            <el-icon>
              <Fold v-if="isExpanded" />
              <Expand v-else />
            </el-icon>
          </div>
        </header>
        <div v-show="isExpanded" style="height: calc(100% - 30px)">
          <ss:HTreePanel
            :treeData="treeData"
            :treeProps="{ label: 'text', children: 'children' }"
            node-key="id"
            default-expand-all
            :highlight-current="true"
            @node-click="handleNodeClick"
          />
        </div>
      </div>
    </template>
    <div class="main-content">
      <ss:HViewPort
        class="h-hbox-container"
        :border="false"
        layout="vbox"
        :gap="10"
      >
        <template #cell-0>
          <div :style="{ height: '130px' }">
            <ss:HFormPanel :model="searchForm">
              <ss:HTextField
                label="采集任务"
                label-width="100px"
                v-model="searchForm.in_db_config_name"
                placeholder="请输入采集任务名称"
                clearable
              />
              <ss:HTextField
                label="创建人"
                label-width="100px"
                v-model="searchForm.created_user_name"
                placeholder="请输入创建人"
                clearable
              />
              <ss:HDateField
                label="采集时间起"
                label-width="100px"
                v-model="searchForm.date_time_start"
                placeholder="开始日期"
              />
              <ss:HDateField
                label="采集时间止"
                label-width="100px"
                v-model="searchForm.date_time_end"
                placeholder="结束日期"
              />
              <ss:HFormItem class="form-btn-wrapper" label-width="0px">
                <ss:HButton type="primary" @click="handleSearch">
                  <ss:HIcon><Search /></ss:HIcon>
                  查询
                </ss:HButton>
                <ss:HButton @click="handleReset">
                  <ss:HIcon><RefreshLeft /></ss:HIcon>
                  重置
                </ss:HButton>
              </ss:HFormItem>
            </ss:HFormPanel>
          </div>
        </template>
        <template #cell-1>
          <div
            class="cell-inner middle"
            style="border: 1px solid var(--default-border)"
            :attrs="{ flex: 2 }"
          >
            <ss:HGridPanel :data="tableData" border stripe>
              <ss:HGridColumn type="index" label="序号" width="60" align="center" />
              <ss:HGridColumn
                prop="rescatalog_name"
                label="资料集名称"
                min-width="150"
                show-overflow-tooltip
              >
                <template #default="{ row }">
                  {{ row.rescatalog_name || "-" }}
                </template>
              </ss:HGridColumn>
              <ss:HGridColumn
                prop="in_db_config_name"
                label="采集任务"
                min-width="150"
                show-overflow-tooltip
              />
              <ss:HGridColumn
                prop="source_connect_name"
                label="源库"
                min-width="130"
                show-overflow-tooltip
              >
                <template #default="{ row }">
                  {{ row.source_connect_name || "-" }}
                </template>
              </ss:HGridColumn>
              <ss:HGridColumn
                prop="source_table_name"
                label="源表"
                min-width="140"
                show-overflow-tooltip
              >
                <template #default="{ row }">
                  {{ row.source_table_name || "-" }}
                </template>
              </ss:HGridColumn>
              <ss:HGridColumn
                prop="target_connect_name"
                label="目标库"
                min-width="130"
                show-overflow-tooltip
              >
                <template #default="{ row }">
                  {{ row.target_connect_name || "-" }}
                </template>
              </ss:HGridColumn>
              <ss:HGridColumn
                prop="target_table_name"
                label="目标表"
                min-width="140"
                show-overflow-tooltip
              >
                <template #default="{ row }">
                  {{ row.target_table_name || "-" }}
                </template>
              </ss:HGridColumn>
              <ss:HGridColumn
                prop="data_count"
                label="总数据条数"
                width="110"
                align="right"
              />
              <ss:HGridColumn
                prop="success_data_count"
                label="成功条数"
                width="110"
                align="right"
              >
                <template #default="{ row }">
                  <span
                    :style="{
                      color: row.success_data_count === row.data_count ? '#67C23A' : '#E6A23C',
                      fontWeight: 500,
                    }"
                  >
                    {{ row.success_data_count ?? 0 }}
                  </span>
                </template>
              </ss:HGridColumn>
              <ss:HGridColumn label="成功率" width="100" align="center">
                <template #default="{ row }">
                  <span v-if="row.data_count > 0">
                    {{ ((row.success_data_count / row.data_count) * 100).toFixed(1) }}%
                  </span>
                  <span v-else>-</span>
                </template>
              </ss:HGridColumn>
              <ss:HGridColumn
                prop="duration_time"
                label="耗时"
                width="110"
                align="right"
              >
                <template #default="{ row }">
                  {{ formatDuration(row.duration_time) }}
                </template>
              </ss:HGridColumn>
              <ss:HGridColumn
                prop="date_time"
                label="采集时间"
                width="170"
              />
              <ss:HGridColumn
                prop="created_user_name"
                label="创建人"
                width="120"
              />
              <template #paging>
                <ss:HPagination
                  v-model:current-page="currentPage"
                  v-model:page-size="pageSize"
                  :page-sizes="[10, 20, 50, 100]"
                  :total="total"
                  layout="total, prev, pager, next, jumper"
                  @current-change="handleCurrentChange"
                />
              </template>
            </ss:HGridPanel>
          </div>
        </template>
      </ss:HViewPort>
    </div>
  </ss:HViewPort>
</template>

<style scoped lang="scss">
.h-gather-record-container {
  padding: 15px;
  box-sizing: border-box;
  height: calc(-160px + 100vh) !important;
  background-color: transparent;
}

.h-gather-record-container :deep(.h-layout-border-center) {
  padding: 0px;
}

.h-gather-record-container :deep(.h-panel-body) {
  background-color: transparent;
}

header {
  position: relative;
}

.icon-wrapper {
  width: fit-content;
  padding: 4px;
  border-radius: 4px;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  border: 1px solid transparent;
  position: absolute;
  top: 0px;
  right: 0px;
  transition: all .3s ease-in-out;

  &:hover {
    border-color: #333;

    .el-icon {
      transform: scale(1.2);
    }
  }

  .el-icon {
    transition: all .3s ease-in-out;
  }
}

.main-content {
  height: 100%;

  :deep() {
    .h-vbox-cell {
      background-color: var(--el-bg-color);
      padding: 15px 15px 0px;
    }

    .el-table--fit {
      height: 100%;
    }
  }
}

.form-btn-wrapper {
  margin-left: auto;
}
</style>
