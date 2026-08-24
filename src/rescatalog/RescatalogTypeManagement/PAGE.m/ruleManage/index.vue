<template>
  <div class="data-rule-page">
    <!-- 顶部搜索区 -->
    <div class="top-search">
      <el-form :inline="true" class="filter-form">
        <el-form-item label="数据元:">
          <el-select v-model="searchForm.dataElement" placeholder="请选择数据元" clearable style="width:180px">
            <el-option label="用户信息" value="user_info" />
            <el-option label="订单信息" value="order_info" />
            <el-option label="产品信息" value="product_info" />
            <el-option label="库存信息" value="inventory_info" />
          </el-select>
        </el-form-item>
        <el-form-item label="入库任务:">
          <el-select v-model="searchForm.taskStatus" placeholder="任务状态" clearable style="width:140px">
            <el-option label="待执行" value="pending" />
            <el-option label="执行中" value="running" />
            <el-option label="已完成" value="completed" />
            <el-option label="失败" value="failed" />
          </el-select>
        </el-form-item>
      </el-form>
      <div class="top-buttons">
        <el-button @click="handleSearch">查询</el-button>
        <el-button type="primary" @click="handleAddRule">新增规则</el-button>
      </div>
    </div>

    <div class="main-container">
      <!-- 左侧主体区域 -->
      <div class="left-area">
        <!-- 条件筛选表单 -->
        <el-form :inline="true" class="filter-form">
          <el-form-item label="规则名称:">
            <el-input v-model="searchForm.ruleName" placeholder="请输入规则名称" clearable style="width:160px" />
          </el-form-item>
          <el-form-item label="所属数据源:">
            <el-select v-model="searchForm.dataSource" placeholder="请选择数据源" clearable style="width:180px">
              <el-option label="MySQL主库" value="mysql_master" />
              <el-option label="MySQL从库" value="mysql_slave" />
              <el-option label="PostgreSQL" value="postgresql" />
              <el-option label="Hive数据仓库" value="hive" />
            </el-select>
          </el-form-item>
          <el-form-item label="目标数据表:">
            <el-select v-model="searchForm.targetTable" placeholder="请选择目标表" clearable style="width:180px">
              <el-option label="user_info" value="user_info" />
              <el-option label="order_detail" value="order_detail" />
              <el-option label="product_catalog" value="product_catalog" />
              <el-option label="inventory_stock" value="inventory_stock" />
            </el-select>
          </el-form-item>
          <el-form-item label="入库状态:">
            <el-select v-model="searchForm.importStatus" placeholder="入库状态" clearable style="width:140px">
              <el-option label="待入库" value="pending" />
              <el-option label="入库中" value="importing" />
              <el-option label="已入库" value="imported" />
              <el-option label="入库失败" value="failed" />
            </el-select>
          </el-form-item>
          <el-form-item label="触发方式:">
            <el-select v-model="searchForm.triggerType" placeholder="触发方式" clearable style="width:140px">
              <el-option label="定时触发" value="scheduled" />
              <el-option label="手动触发" value="manual" />
              <el-option label="事件触发" value="event" />
            </el-select>
          </el-form-item>
          <el-form-item label="执行方式:">
            <el-select v-model="searchForm.execType" placeholder="执行方式" clearable style="width:140px">
              <el-option label="同步执行" value="sync" />
              <el-option label="异步执行" value="async" />
            </el-select>
          </el-form-item>
          <el-form-item label="负责人:">
            <el-select v-model="searchForm.owner" placeholder="负责人" clearable style="width:120px">
              <el-option label="张三" value="zhangsan" />
              <el-option label="李四" value="lisi" />
              <el-option label="王五" value="wangwu" />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" @click="handleSearch">查询</el-button>
            <el-button @click="handleReset">重置</el-button>
          </el-form-item>
        </el-form>

        <!-- 表格 -->
        <el-table :data="tableData" border stripe style="width: 100%">
          <el-table-column label="字段名称" prop="colName" width="120" />
          <el-table-column label="规则类型" prop="ruleType" width="120" />
          <el-table-column label="规则子类型" prop="ruleSubType" width="120" />
          <el-table-column label="校验规则" prop="checkRule" min-width="150" />
          <el-table-column label="质量阈值" prop="qualityThreshold" width="120" />
          <el-table-column label="异常处理" prop="exceptionHandle" width="120" />
          <el-table-column label="状态" prop="status" width="100" align="center">
            <template #default="{ row }">
              <el-tag :type="row.statusType" size="small">{{ row.status }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="200" align="center" fixed="right">
            <template #default="{ row }">
              <div class="table-btn-wrap">
                <el-button size="small" :type="row.btn1Type" @click="handleAction(row, 'edit')">
                  {{ row.btn1Text }}
                </el-button>
                <el-button size="small" :type="row.btn2Type" @click="handleAction(row, 'execute')">
                  {{ row.btn2Text }}
                </el-button>
              </div>
            </template>
          </el-table-column>
        </el-table>

        <!-- 分页 -->
        <div class="pagination-bar">
          <span>共 {{ total }} 条</span>
          <el-pagination
            v-model:current-page="pageNum"
            :page-size="pageSize"
            :total="total"
            layout="prev, pager, next"
            @current-change="handlePageChange"
          />
          <span>前往</span>
          <el-input v-model.number="pageNum" style="width:60px" @change="handlePageChange" />
          <span>页</span>
        </div>
      </div>

      <!-- 右侧预览面板 -->
      <div class="right-panel">
        <div class="panel-block">
          <div class="panel-title">📊 入库校验预览</div>
          <div class="score-header">
            <span>数据质量评分</span>
            <span class="score">98.6 <el-icon><ArrowDown /></el-icon></span>
          </div>
          <div class="preview-list">
            <div class="preview-item">
              <el-checkbox v-model="previewChecked[0]" />
              <span>通过记录数</span>
              <span class="value-highlight">1,248条</span>
            </div>
            <div class="preview-item">
              <el-checkbox v-model="previewChecked[1]" />
              <span>异常记录数</span>
              <span class="value-danger">18条</span>
            </div>
            <div class="preview-item" v-for="(item, idx) in previewList" :key="idx">
              <el-checkbox v-model="previewChecked[idx + 2]" />
              <span>{{ item.label }}</span>
              <span :class="item.valueClass">{{ item.value }}</span>
            </div>
          </div>
        </div>

        <div class="panel-block">
          <div class="panel-title">🔗 数据血缘关系</div>
          <el-collapse>
            <el-collapse-item title="间接血缘（上下游表）">
              <div class="lineage-item">用户信息表 → 订单明细表 → 交易汇总表</div>
            </el-collapse-item>
            <el-collapse-item title="字段血缘（字段映射）">
              <div class="lineage-item">user_id → customer_id → buyer_id</div>
            </el-collapse-item>
            <el-collapse-item title="字段映射（类型转换）">
              <div class="lineage-item">VARCHAR(50) → STRING → TEXT</div>
            </el-collapse-item>
            <el-collapse-item title="任务依赖（调度关系）">
              <div class="lineage-item">ETL任务A → 质量校验任务B → 数据同步任务C</div>
            </el-collapse-item>
          </el-collapse>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive } from 'vue'
import { ArrowDown } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'

// 搜索表单
const searchForm = reactive({
  dataElement: '',
  taskStatus: '',
  ruleName: '',
  dataSource: '',
  targetTable: '',
  importStatus: '',
  triggerType: '',
  execType: '',
  owner: ''
})

// 分页
const pageNum = ref(1)
const pageSize = ref(10)
const total = ref(57)

// 预览复选框
const previewChecked = ref([true, true, false, true, false, true, false, true])

// 表格数据类型
interface RuleRecord {
  colName: string
  ruleType: string
  ruleSubType: string
  checkRule: string
  qualityThreshold: string
  exceptionHandle: string
  status: string
  statusType: 'success' | 'warning' | 'danger' | 'info'
  btn1Type: 'primary' | 'success' | 'warning' | 'danger'
  btn1Text: string
  btn2Type: 'primary' | 'success' | 'warning' | 'danger'
  btn2Text: string
}

// 表格数据
const tableData = ref<RuleRecord[]>([
  {
    colName: 'phone',
    ruleType: '非空校验',
    ruleSubType: '必填校验',
    checkRule: '字段值不能为空',
    qualityThreshold: '空值率 ≤ 0.5%',
    exceptionHandle: '标记异常',
    status: '已启用',
    statusType: 'success',
    btn1Type: 'primary',
    btn1Text: '编辑',
    btn2Type: 'danger',
    btn2Text: '停用'
  },
  {
    colName: 'email',
    ruleType: '格式校验',
    ruleSubType: '正则校验',
    checkRule: '邮箱格式：xxx@xxx.com',
    qualityThreshold: '错误率 ≤ 0.5%',
    exceptionHandle: '拦截入库',
    status: '已启用',
    statusType: 'success',
    btn1Type: 'primary',
    btn1Text: '编辑',
    btn2Type: 'danger',
    btn2Text: '停用'
  },
  {
    colName: 'age',
    ruleType: '值域校验',
    ruleSubType: '范围校验',
    checkRule: '年龄范围：18-65岁',
    qualityThreshold: '异常率 ≤ 1%',
    exceptionHandle: '自动修正',
    status: '已启用',
    statusType: 'success',
    btn1Type: 'primary',
    btn1Text: '编辑',
    btn2Type: 'danger',
    btn2Text: '停用'
  },
  {
    colName: 'id_card',
    ruleType: '唯一性校验',
    ruleSubType: '重复校验',
    checkRule: '身份证号全局唯一',
    qualityThreshold: '重复率 ≤ 0.1%',
    exceptionHandle: '告警放行',
    status: '已停用',
    statusType: 'danger',
    btn1Type: 'success',
    btn1Text: '启用',
    btn2Type: 'warning',
    btn2Text: '告警放行'
  },
  {
    colName: 'order_amount',
    ruleType: '值域校验',
    ruleSubType: '范围校验',
    checkRule: '订单金额：> 0',
    qualityThreshold: '异常率 ≤ 0.5%',
    exceptionHandle: '人工复核',
    status: '已启用',
    statusType: 'success',
    btn1Type: 'primary',
    btn1Text: '编辑',
    btn2Type: 'danger',
    btn2Text: '停用'
  },
  {
    colName: 'user_status',
    ruleType: '枚举校验',
    ruleSubType: '允许值校验',
    checkRule: '状态值：active/inactive/disabled',
    qualityThreshold: '错误率 ≤ 0.2%',
    exceptionHandle: '自动修正',
    status: '已启用',
    statusType: 'success',
    btn1Type: 'primary',
    btn1Text: '编辑',
    btn2Type: 'danger',
    btn2Text: '停用'
  },
  {
    colName: 'create_time',
    ruleType: '格式校验',
    ruleSubType: '日期格式校验',
    checkRule: '格式：YYYY-MM-DD HH:mm:ss',
    qualityThreshold: '错误率 ≤ 0.3%',
    exceptionHandle: '拦截入库',
    status: '已停用',
    statusType: 'warning',
    btn1Type: 'success',
    btn1Text: '启用',
    btn2Type: 'warning',
    btn2Text: '告警放行'
  }
])

// 预览列表
const previewList = ref([
  { label: '来源表记录数', value: '24,518条', valueClass: '' },
  { label: '目标表记录数', value: '24,288条', valueClass: '' },
  { label: '数据一致率', value: '99.1%', valueClass: 'value-highlight' },
  { label: '字段映射完成', value: '45/48', valueClass: '' },
  { label: '清洗处理记录', value: '386条', valueClass: 'value-danger' },
  { label: '转换成功数', value: '24,335条', valueClass: '' },
  { label: '转换失败数', value: '18条', valueClass: 'value-danger' },
  { label: '最终入库数', value: '24,286条', valueClass: 'value-highlight' }
])

// 操作方法
const handleSearch = () => {
  ElMessage.success('查询完成')
  pageNum.value = 1
}

const handleReset = () => {
  Object.keys(searchForm).forEach(key => {
    searchForm[key as keyof typeof searchForm] = ''
  })
  pageNum.value = 1
  ElMessage.info('已重置筛选条件')
}

const handleAddRule = () => {
  ElMessage.info('打开新增规则弹窗')
}

const handleAction = (row: RuleRecord, action: string) => {
  if (action === 'edit') {
    ElMessage.info(`编辑规则：${row.colName}`)
  } else if (action === 'execute') {
    ElMessage.success(`执行规则：${row.colName}`)
  }
}

const handlePageChange = () => {
  // 实际项目中重新请求数据
}

// 删除方法（作为示例，可扩展）
const handleDelete = (row: RuleRecord) => {
  ElMessageBox.confirm(`确认删除规则：${row.colName}？`, '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    const index = tableData.value.findIndex(item => item.colName === row.colName)
    if (index > -1) {
      tableData.value.splice(index, 1)
      total.value -= 1
      ElMessage.success('删除成功')
    }
  }).catch(() => {})
}
</script>

<style scoped>
.data-rule-page {
  box-sizing: border-box;
  padding: 16px;
  height: calc(100vh - 119px);
  overflow: hidden;
  display: flex;
  flex-direction: column;
  background: var(--default-bg-color);
}

.top-search {
  display: flex;
  gap: 10px;
  align-items: center;
  flex-wrap: wrap;
  margin-bottom: 12px;
  padding: 14px 18px;
  background-color: var(--default-box-color);
  border: 1px solid var(--default-border);
  border-radius: calc(var(--custom-radius) / 3 + 2px);
  flex-shrink: 0;
}

.top-search :deep(.el-form-item) {
  margin-bottom: 0;
}

.top-buttons {
  margin-left: auto;
  display: flex;
  gap: 8px;
}

.main-container {
  display: flex;
  align-items: flex-start;
  gap: 16px;
  flex: 1;
  overflow: hidden;
}

.left-area {
  flex: 1;
  min-width: 0;
  padding: 16px 18px;
  background-color: var(--default-box-color);
  border: 1px solid var(--default-border);
  border-radius: calc(var(--custom-radius) / 3 + 2px);
  overflow-y: auto;
  height: 100%;
}

.filter-form {
  margin-bottom: 16px;
}

.filter-form :deep(.el-form-item) {
  margin-bottom: 8px;
}

.table-btn-wrap {
  display: flex;
  gap: 4px;
  align-items: center;
  justify-content: center;
  flex-wrap: wrap;
}

.right-panel {
  width: 380px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  gap: 12px;
  overflow-y: auto;
  height: 100%;
}

.panel-block {
  padding: 14px 16px;
  background-color: var(--default-box-color);
  border: 1px solid var(--default-border);
  border-radius: calc(var(--custom-radius) / 3 + 2px);
}

.panel-title {
  margin-bottom: 12px;
  font-size: 15px;
  font-weight: 500;
  color: var(--art-gray-900);
}

.score-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
  color: var(--art-gray-600);
}

.score {
  font-size: 24px;
  font-weight: bold;
  color: var(--art-gray-900);
  display: flex;
  align-items: center;
  gap: 4px;
}

.preview-list {
  max-height: 320px;
  overflow-y: auto;
}

.preview-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 6px 0;
  color: var(--art-gray-600);
  gap: 8px;
}

.preview-item .value-highlight {
  color: var(--theme-color);
  font-weight: 500;
}

.preview-item .value-danger {
  color: #f56c6c;
  font-weight: 500;
}

.pagination-bar {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-top: 16px;
  padding: 10px 16px;
  color: var(--art-gray-600);
  background-color: var(--default-box-color);
  border: 1px solid var(--default-border);
  border-radius: calc(var(--custom-radius) / 3 + 2px);
}

.lineage-item {
  padding: 8px 4px;
  color: var(--art-gray-600);
  font-size: 13px;
  line-height: 1.6;
}
</style>