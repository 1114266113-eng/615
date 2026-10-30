<template>
  <div class="dbconfigcode-container">
    <ss:HViewPort class="h-hbox-demo1-container" :border="false" layout="vbox" :gap="10">
      <template #cell-0>
        <div :style="{ height: '100px' }">
          <ss:HFormPanel :ref="(ref: any) => (formRef = ref)" :form-data="searchForm">
            <ss:HTextField label-width="100px" label="连接名称" v-model="searchForm.connect_name" placeholder="连接名称"
              prop="connect_name" clearable />
            <ss:HTextField label-width="100px" label="存储类型" v-model="searchForm.storage_type" placeholder="全部" prop="storage_type"
              clearable />
            <ss:HFormItem class="form-btn-wrapper">
              <ss:HButton @click="query" type="primary">
                <ss:HIcon>
                  <Search />
                </ss:HIcon>
                查询
              </ss:HButton>
              <ss:HButton @click="reset">
                <ss:HIcon>
                  <RefreshLeft />
                </ss:HIcon>
                重置
              </ss:HButton>
            </ss:HFormItem>
          </ss:HFormPanel>
        </div>
      </template>
      <template #cell-1>
        <div class="cell-inner middle"
          :attrs="{ flex: 2 }">
          <div class="table-header-actions">
            <ss:HButton type="primary mr-10" @click="handleAdd">
              <ss:HIcon>
                <Plus />
              </ss:HIcon>
              新增
            </ss:HButton>
            <!-- <ss:HButton type="primary" @click="handleTestConnection">
              测试连接
            </ss:HButton> -->
          </div>
          <div style="height: calc(100% - 53px); padding: 10px">
            <ss:HGridPanel class="full-table" ref="tableRef" border stripe>
              <ss:HGridColumn type="selection" width="55" />
              <ss:HGridColumn prop="connect_name" label="连接名" show-overflow-tooltip />
              <!-- <ss:HGridColumn prop="connect_method" show-overflow-tooltip label="连接方式" width="150" /> -->
              <ss:HGridColumn prop="storage_type" label="存储类型" show-overflow-tooltip />
              <ss:HGridColumn prop="db_schema" show-overflow-tooltip label="数据库实例" />
              <ss:HGridColumn prop="db_public" show-overflow-tooltip label="模式名" />
              <ss:HGridColumn prop="db_server_ip" show-overflow-tooltip label="服务器IP" />
              <ss:HGridColumn prop="db_server_port" show-overflow-tooltip label="端口" />
              <ss:HGridColumn prop="db_username" show-overflow-tooltip label="用户名" />
              <ss:HGridColumn prop="db_password" show-overflow-tooltip label="密码" />
              <ss:HGridColumn prop="database_driver" show-overflow-tooltip label="驱动" />
              <ss:HGridColumn prop="db_classify" show-overflow-tooltip label="数据库分类" />
              <ss:HGridColumn prop="database_driver_jar" show-overflow-tooltip label="驱动jar包所在路径" />
              <ss:HGridColumn prop="url_config" show-overflow-tooltip label="url连接配置" />
              <ss:HGridColumn label="操作" width="180" fixed="right">
                <template #default="{ row }">
                  <div style="display: flex; align-items: center">
                    <ss:HIcon class="operate-icon edit" @click="handleEdit(row)" title="编辑">
                      <Edit />
                    </ss:HIcon>
                    <ss:HIcon class="operate-icon test" @click="handleTestRowConnection(row)" title="测试连接">
                      <Connection />
                    </ss:HIcon>
                    <ss:HIcon class="operate-icon delete" @click="handleDelete(row)" title="删除">
                      <Delete />
                    </ss:HIcon>
                  </div>
                </template>
              </ss:HGridColumn>
              <template #paging>
                <ss:HGridPaging :ref="(ref: any) => (paging = ref)"
                  dataUrl="/sunsheen_system/service/data/GridData.json?dataId=DbConnect.selectConnect" :pagesize="10" />
              </template>
            </ss:HGridPanel>
          </div>
        </div>
      </template>
    </ss:HViewPort>
    <ss:HDialog v-model="visible" title="数据源连接" width="850px" :close-on-click-modal="false">
      <div style="height: 485px; overflow-y: auto">
        <ss:HFormPanel class="addForm" :ref="(ref: any) => (addFormRef = ref)" :model="addForm" label-width="150px">
          <ss:HRow>
            <ss:HCol :span="24">
              <ss:HTextField label="连接名称" label-width="150px" prop="connect_name" v-model="addForm.connect_name"
                placeholder="名称" style="width: 100%" clearable />
            </ss:HCol>
            <!-- <ss:HCol :span="12">
              <ss:HTextField label="连接方式" label-width="150px" prop="connect_method" v-model="addForm.connect_method"
                placeholder="方式" style="width: 100%" clearable />
            </ss:HCol> -->
          </ss:HRow>
          <ss:HRow>
            <ss:HCol :span="12">
              <ss:HComboField class="modClass" label="数据库类型" label-width="150px" style="width: 100%" prop="database_type"
              v-model="addForm.database_type" :options="dbOptions" placeholder="请选择数据库类型" filterable clearable @change="handleChange" />
            </ss:HCol>
            <ss:HCol :span="12">
              <ss:HTextField label="存储类型" label-width="150px" style="width: 100%" prop="storage_type"
                v-model="addForm.storage_type" placeholder="请输入存储类型" clearable />
            </ss:HCol>
          </ss:HRow>
          <ss:HRow>
            <ss:HCol :span="12">
              <ss:HTextField label="服务器IP" label-width="150px" style="width: 100%" prop="db_server_ip"
                v-model="addForm.db_server_ip" placeholder="请输入服务器IP" clearable />
            </ss:HCol>
            <ss:HCol :span="12">
              <ss:HTextField label="端口" label-width="150px" style="width: 100%" prop="db_server_port"
              v-model="addForm.db_server_port" placeholder="请输入端口" clearable />
            </ss:HCol>
          </ss:HRow>
          <ss:HRow>
             <ss:HCol :span="12">
              <ss:HTextField label="数据库实例" label-width="150px" style="width: 100%" prop="db_schema"
                v-model="addForm.db_schema" placeholder="请输入数据库实例" clearable />
            </ss:HCol>
            <ss:HCol :span="12">
              <ss:HTextField label="用户名" label-width="150px" style="width: 100%" prop="db_username"
                v-model="addForm.db_username" placeholder="请输入用户名" clearable />
            </ss:HCol>
          </ss:HRow>
          <!-- 模式名(schema)：仅 PG / 人大金仓 显示。PG 系「数据库实例」填的是库名，模式名单独配置；
               候选来自后端查询 pg_namespace，也可手工输入，留空则按 db_public → public → db_schema 依次尝试 -->
          <ss:HRow v-if="isPgLike">
            <ss:HCol :span="12">
              <ss:HComboField label="模式名(Schema)" label-width="150px" style="width: 100%" prop="db_public"
                v-model="addForm.db_public" :options="schemaOptions" placeholder="请选择或输入模式名，留空默认 public"
                filterable allow-create default-first-option clearable />
            </ss:HCol>
            <ss:HCol :span="12"></ss:HCol>
          </ss:HRow>
          <ss:HRow>
            <ss:HCol :span="12">
              <ss:HTextField label="密码" label-width="150px" style="width: 100%" prop="db_password"
                v-model="addForm.db_password" placeholder="请输入密码" clearable />
            </ss:HCol>
            <ss:HCol :span="12">
              <ss:HTextField label="数据库分类" label-width="150px" style="width: 100%" prop="db_classify"
                v-model="addForm.db_classify" placeholder="请输入数据库分类" clearable />
            </ss:HCol>
          </ss:HRow>
          <ss:HRow>
            <ss:HCol :span="24">
              <ss:HTextField label="驱动jar包所在路径" label-width="150px" style="width: 100%" prop="database_driver_jar"
                v-model="addForm.database_driver_jar" placeholder="请输入驱动jar包所在路径" clearable />
            </ss:HCol>
          </ss:HRow>
          <ss:HComboField class="modClass" label="驱动类" label-width="150px" style="width: 100%" prop="database_driver"
            v-model="addForm.database_driver" :options="driverOptions" filterable allow-create default-first-option
            placeholder="请选择驱动类" />
          <ss:HComboField class="modClass" label="url连接配置" label-width="150px" style="width: 100%" prop="url_config"
            v-model="addForm.url_config" :options="urlOptions" filterable allow-create default-first-option
            placeholder="请选择url连接配置" />
          <!-- 权限绑定人员：改为弹窗维护（参考人员权限页面：左侧人员列表 + 右侧已选清单），保存时与连接一起写入权限关联表 -->
          <ss:HRow>
            <ss:HCol :span="24">
              <ss:HFormItem label="权限绑定人员" label-width="150px">
                <div class="bind-users">
                  <el-button size="small" @click="openBindDialog">选择人员</el-button>
                  <div class="bind-users__tags">
                    <el-tag v-for="user in selectedUsers" :key="user.user_id" size="small" closable
                      @close="removeBindUser(user.user_id)">
                      {{ user.user_name ? `${user.user_name}（${user.account}）` : user.account }}
                    </el-tag>
                    <span v-if="!selectedUsers.length" class="bind-users__empty">未绑定人员</span>
                  </div>
                </div>
              </ss:HFormItem>
            </ss:HCol>
          </ss:HRow>
        </ss:HFormPanel>
      </div>
      <template #footer>
        <ss:HButton @click="visible = false">取消</ss:HButton>
        <ss:HButton type="primary" @click="handleSave">保存</ss:HButton>
      </template>
    </ss:HDialog>
    <!-- 权限绑定人员弹窗：左侧人员列表（姓名/所属单位查询、分页、勾选）+ 右侧已选人员清单 -->
    <UserBindDialog v-model:visible="bindVisible" :selected-users="selectedUsers" @confirm="handleBindConfirm" />
    <!-- 测试连接弹窗 -->
    <ss:HDialog v-model="testVisible" title="测试连接" width="760px" :close-on-click-modal="false">
      <div style="max-height: 65vh;height:450px; overflow-y: auto">
        <ss:HFormPanel label-width="120px" :model="testForm" class="testForm">
          <ss:HRow>
            <ss:HCol :span="12">
              <ss:HTextField
                label-width="120px"
                label="连接名称"
                prop="name"
                v-model="testForm.name"
                placeholder="连接名称"
                clearable
              />
            </ss:HCol>
            <ss:HCol :span="12">
              <ss:HTextField
                label-width="120px"
                label="存储类型"
                prop="storageType"
                v-model="testForm.storageType"
                placeholder="如 mysql / oracle / postgresql"
                clearable
              />
            </ss:HCol>
          </ss:HRow>
          <ss:HRow>
            <ss:HCol :span="12">
              <ss:HTextField
                label-width="120px"
                label="服务器IP"
                prop="host"
                v-model="testForm.host"
                placeholder="如 127.0.0.1"
                clearable
              />
            </ss:HCol>
            <ss:HCol :span="12">
              <ss:HTextField
                label-width="120px"
                label="端口"
                prop="port"
                v-model="testForm.port"
                placeholder="如 3306"
                clearable
              />
            </ss:HCol>
          </ss:HRow>
          <ss:HRow>
            <ss:HCol :span="12">
              <ss:HTextField
                label-width="120px"
                label="用户名"
                prop="username"
                v-model="testForm.username"
                placeholder="用户名"
                clearable
              />
            </ss:HCol>
            <ss:HCol :span="12">
              <ss:HTextField
                label-width="120px"
                label="密码"
                prop="password"
                v-model="testForm.password"
                placeholder="密码"
                clearable
              />
            </ss:HCol>
          </ss:HRow>
          <ss:HRow>
            <ss:HCol :span="12">
              <ss:HTextField
                label-width="120px"
                label="数据库实例"
                prop="database"
                v-model="testForm.database"
                placeholder="数据库名 / schema"
                clearable
              />
            </ss:HCol>
            <ss:HCol :span="12">
              <ss:HTextField
                label-width="120px"
                label="驱动类"
                prop="driverClassName"
                v-model="testForm.driverClassName"
                placeholder="如 com.mysql.cj.jdbc.Driver"
                clearable
              />
            </ss:HCol>
          </ss:HRow>
          <ss:HTextField
            label-width="120px"
            style="width: 100%"
            label="url连接配置"
            prop="urlPrefix"
            v-model="testForm.urlPrefix"
            placeholder="如 jdbc:mysql://"
            clearable
          />
        </ss:HFormPanel>

        <div v-if="false && testResult" class="test-block">
          <div class="test-block__label">接口响应</div>
          <pre
            class="test-block__json"
            :class="{ 'is-error': testResult && testResult.code !== 1 && testResult.success !== true }"
          >{{ JSON.stringify(testResult, null, 2) }}</pre>
        </div>
      </div>
      <template #footer>
        <ss:HButton @click="testVisible = false">关闭</ss:HButton>
        <ss:HButton type="primary" :loading="testLoading" @click="handleRunTest">执行测试</ss:HButton>
      </template>
    </ss:HDialog>
  </div>
</template>
<script lang="ts" setup>
import {
  searchForm,
  handleEdit,
  handleDelete,
  visible,
  handleSave,
  addForm,
  handleAdd,
  fileList,
  paging,
  query,
  reset,
  formRef,
  driverOptions,
  urlOptions,
  addFormRef,
  dbOptions,
  getDbOptions,
  handleChange,
  schemaOptions,
  isPgLike,
  testVisible,
  testLoading,
  testResult,
  testForm,
  handleTestConnection,
  handleRunTest,
  handleTestRowConnection,
  selectedUsers,
  bindVisible,
  openBindDialog,
  handleBindConfirm,
  removeBindUser,
} from "./index";
import UserBindDialog from "./components/UserBindDialog.vue";
import { onMounted, onBeforeUnmount, ref } from "vue";
import { Upload, Connection } from "@element-plus/icons-vue";

const tableRef = ref();

/**
 * 浏览器缩放 / 窗口尺寸变化后重算表格列宽。
 * HGridPanel 内部为 Element Plus 表格，缩放后表头与数据列容易错位，调用 doLayout 重新同步列宽。
 */
const reflowTable = () => {
  const panel: any = tableRef.value;
  if (!panel) return;
  const table = typeof panel.tableRef === "function" ? panel.tableRef() : panel.tableRef ?? panel;
  table?.doLayout?.();
};

let reflowTimer: ReturnType<typeof setTimeout> | undefined;
const handleWindowResize = () => {
  if (reflowTimer) clearTimeout(reflowTimer);
  reflowTimer = setTimeout(reflowTable, 120);
};

window.addEventListener("resize", handleWindowResize);
onBeforeUnmount(() => {
  window.removeEventListener("resize", handleWindowResize);
  if (reflowTimer) clearTimeout(reflowTimer);
});

onMounted(() => {
  getDbOptions();
});

//import * as oper from ''
</script>
<style lang="scss" scoped>
.dbconfigcode-container {
  padding: 15px;
  box-sizing: border-box;
  height: calc(-119px + 100vh) !important;
  background-color: transparent;
}

.dbconfigcode-container :deep(.h-panel-body) {
  background-color: transparent;
}

.form-btn-wrapper {
  width: 300px;
}

.table-header-actions {
  padding: 10px;
  display: flex;
}

.operate-icon {
  cursor: pointer;
  margin: 0 4px;
  font-size: 16px;
}

.operate-icon.edit {
  color: #409eff;
}

.operate-icon.test {
  color: #67c23a;
}

.operate-icon.delete {
  color: #f56c6c;
}


.addForm {
  :deep() {
    .el-form-item {
      width: fit-content
    }

    .modClass {
      .el-select__wrapper {
        width: 220px;
      }
    }
  }
}

/* ===== 权限绑定人员 ===== */
.bind-users {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  width: 520px;
}

.bind-users__tags {
  flex: 1;
  min-height: 24px;
  max-height: 90px;
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  overflow-y: auto;
}

.bind-users__empty {
  color: #909399;
  font-size: 12px;
  line-height: 24px;
}

/* ===== 测试连接弹窗 ===== */
.testForm {
  :deep() {
    .el-form-item {
      width: fit-content;
    }
  }
}

.test-block {
  margin-top: 16px;
}

.test-block__label {
  font-weight: 600;
  margin-bottom: 6px;
  color: #1f3a52;
  font-size: 13px;
}

.test-block__json {
  background: #f5f7fa;
  border: 1px solid #e4e7ed;
  border-radius: 4px;
  padding: 10px 12px;
  font-family: 'Consolas', 'Monaco', monospace;
  font-size: 12px;
  white-space: pre-wrap;
  word-break: break-all;
  max-height: 280px;
  overflow-y: auto;
  margin: 0;
  color: #303133;
}

.test-block__json.is-error {
  background: #fef0f0;
  border-color: #fbc4c4;
  color: #f56c6c;
}
</style>
