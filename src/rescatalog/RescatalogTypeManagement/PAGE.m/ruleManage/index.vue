<template>
  <div class="data-rule-page">
    <!-- 顶部搜索区 -->
    <div class="top-search">
        <el-form :inline="true" class="filter-form">
          <el-form-item label="数据元:">
            <el-input placeholder="数据对象类型"></el-input>
          </el-form-item>
          <el-form-item label="入库任务:">
            <el-select placeholder="规则状态" clearable style="width:100px"></el-select>
          </el-form-item>
        </el-form>
      <div class="top-buttons">
        <el-button>查询</el-button>
        <el-button type="primary">新增规则</el-button>
      </div>
    </div>


    <div class="main-container">
      <!-- 左侧主体区域 -->
      <div class="left-area">
        <!-- 条件筛选表单 -->
        <el-form :inline="true" class="filter-form">
          <el-form-item label="基础名称:">
            <el-input placeholder="规则名称"></el-input>
          </el-form-item>
          <el-form-item label="所属数据源:">
            <el-select placeholder="目标数据表" clearable style="width:180px"></el-select>
          </el-form-item>
          <el-form-item label="目执行报表:">
            <el-select placeholder="入库状态" clearable style="width:180px"></el-select>
          </el-form-item>


          <el-form-item label="规则状态:">
            <el-input placeholder="入库触发方式"></el-input>
          </el-form-item>
          <el-form-item label="入库任务:">
            <el-input placeholder="执标发方式"></el-input>
          </el-form-item>
          <el-form-item label="执行策略:">
            <el-input placeholder="负责人"></el-input>
          </el-form-item>


          <el-form-item label="执行策略:">
            <el-input placeholder="负责人"></el-input>
          </el-form-item>
          <el-form-item label="负责人:">
            <el-select placeholder="负责" clearable style="width:100px"></el-select>
          </el-form-item>
          <el-form-item>
            <el-button type="primary">查询</el-button>
          </el-form-item>
        </el-form>


        <!-- 表格 -->
        <el-table :data="tableData" border stripe style="width: 100%">
          <el-table-column label="名段名称" prop="colName" />
          <el-table-column label="规则类型" prop="ruleType1" />
          <el-table-column label="规则类型" prop="ruleType2" />
          <el-table-column label="校验规则" prop="checkRule" />
          <el-table-column label="质量阈值" prop="qualityThreshold" />
          <el-table-column label="异常处理" prop="exceptionHandle" />
          <el-table-column label="状态" prop="status" />
          <!-- ✅操作列固定宽度，防止撑开溢出 -->
          <el-table-column label="操作" width="180" align="center">
            <template #default="{ row }">
              <!-- 垂直排列，紧凑布局，完全限制在单元格内 -->
              <div class="table-btn-wrap">
                <el-button size="small" :type="row.btn1Type">{{ row.btn1Text }}</el-button>
                <el-button size="small" :type="row.btn2Type">{{ row.btn2Text }}</el-button>
              </div>
            </template>
          </el-table-column>
        </el-table>


        <!-- 分页 -->
        <div class="pagination-bar">
          <span>1</span>
          <el-pagination
            :page-size="25"
            :current-page="1"
            layout="prev, pager, next"
          />
          <span>前往</span>
          <el-input v-model="pageNum" style="width:60px"></el-input>
          <span>页</span>
        </div>
      </div>


      <!-- 右侧预览面板 -->
      <div class="right-panel">
        <div class="panel-block">
          <div class="panel-title">入库校验预览</div>
          <div class="score-header">
            <span>数据质量评分</span>
            <span class="score">98.6 <el-icon><ArrowDown /></el-icon></span>
          </div>
          <div class="preview-list">
            <div class="preview-item">
              <el-checkbox></el-checkbox>
              <span>通过248条</span>
              <span>98.6条</span>
            </div>
            <div class="preview-item">
              <el-checkbox></el-checkbox>
              <span>通过</span>
              <span>异常3条</span>
            </div>
            <div class="preview-item" v-for="(item, idx) in previewList" :key="idx">
              <el-checkbox></el-checkbox>
              <span>{{ item.label }}</span>
              <span>{{ item.value }}</span>
            </div>
          </div>
        </div>

        <div class="panel-block">
          <div class="panel-title">入库校验预览</div>
          <el-collapse>
            <el-collapse-item title="间接血缘"></el-collapse-item>
            <el-collapse-item title="字段血缘"></el-collapse-item>
            <el-collapse-item title="字段映射"></el-collapse-item>
            <el-collapse-item title="任务依赖"></el-collapse-item>
          </el-collapse>
        </div>
      </div>
    </div>
  </div>
</template>


<script setup lang="ts">
import { ref } from 'vue'
import { ArrowDown } from '@element-plus/icons-vue'


const pageNum = ref(1)


const tableData = ref([
  {
    colName: '非空校验',
    ruleType1: '非空校验',
    ruleType2: '≤0.5%',
    checkRule: '错误率 ≤0.5%',
    qualityThreshold: '重复数',
    exceptionHandle: '10',
    status: '',
    btn1Type: 'success',
    btn1Text: '尝值校验',
    btn2Type: 'danger',
    btn2Text: '拦截入库'
  },
  {
    colName: '格式校验',
    ruleType1: '格式校验',
    ruleType2: '≤0.5%',
    checkRule: '重复数 ≤10%',
    qualityThreshold: '≤10',
    exceptionHandle: '10',
    status: '',
    btn1Type: 'primary',
    btn1Text: '拦截入库',
    btn2Type: 'warning',
    btn2Text: '拦截入库'
  },
  {
    colName: '值域校验',
    ruleType1: '重复校验',
    ruleType2: '≤0.5%',
    checkRule: '错误率 ≤0.5%',
    qualityThreshold: '重复数',
    exceptionHandle: '10',
    status: '',
    btn1Type: 'primary',
    btn1Text: '拦截入库',
    btn2Type: 'warning',
    btn2Text: '告警放行'
  },
  {
    colName: '关联校验',
    ruleType1: '空值校验',
    ruleType2: '≤0.5%',
    checkRule: '错误率 ≤10%',
    qualityThreshold: '≤10',
    exceptionHandle: '10',
    status: '',
    btn1Type: 'primary',
    btn1Text: '拦截入库',
    btn2Type: 'warning',
    btn2Text: '告警放行'
  },
  {
    colName: '关联校验',
    ruleType1: '关联校验',
    ruleType2: '≤0.5%',
    checkRule: '重复数 ≤10%',
    qualityThreshold: '<10',
    exceptionHandle: '10',
    status: '',
    btn1Type: 'success',
    btn1Text: '入库入库',
    btn2Type: 'warning',
    btn2Text: '告警放行'
  },
  {
    colName: '空联校验',
    ruleType1: '空值校验',
    ruleType2: '≤0.5%',
    checkRule: '错误率 ≤10%',
    qualityThreshold: '<10',
    exceptionHandle: '10',
    status: '',
    btn1Type: 'success',
    btn1Text: '自动修正',
    btn2Type: 'warning',
    btn2Text: '自动修正'
  },
  {
    colName: '空联校验',
    ruleType1: '空值校验',
    ruleType2: '≤0.5%',
    checkRule: '错误率 ≤10%',
    qualityThreshold: '<10',
    exceptionHandle: '10',
    status: '',
    btn1Type: 'success',
    btn1Text: '人工复核',
    btn2Type: 'warning',
    btn2Text: '人工复核'
  }
])


const previewList = ref([
  { label: '来源来源', value: '248‑18条' },
  { label: '下游报表', value: '240‑28882' },
  { label: '下游报表', value: '400‑28885' },
  { label: '下游报表', value: '350‑79586' },
  { label: '下游报表', value: '386‑26335' },
  { label: '下游报表', value: '320‑20335' },
  { label: '下游报表', value: '336‑26585' },
  { label: '最源报表', value: '286‑43895' }
])
</script>


<style scoped>
.data-rule-page {
  box-sizing: border-box;
  padding: 16px;
  height: calc(100vh - 119px);
  overflow: hidden;
  display: flex;
  flex-direction: column;
}
.top-search {
  display: flex;
  gap: 10px;
  align-items: center;
  flex-wrap: wrap;
  margin-bottom: 12px;
  padding: 12px 16px;
  background-color: var(--default-box-color);
  border: 1px solid var(--default-border);
  border-radius: calc(var(--custom-radius) / 3 + 2px);
  flex-shrink: 0;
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
  flex:1;
  overflow:hidden;
}
.left-area {
  flex: 1;
  min-width: 0;
  padding: 12px 16px;
  background-color: var(--default-box-color);
  border: 1px solid var(--default-border);
  border-radius: calc(var(--custom-radius) / 3 + 2px);
  overflow-y:auto;
  height:100%;
}
.filter-form {
  margin-bottom: 12px;
}

/* ✅表格操作按钮容器，垂直紧凑，不溢出单元格 */
.table-btn-wrap {
  display: flex;
  gap:4px;
  align-items: center;
  justify-content: start;
}

.right-panel {
  width: 360px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  gap: 12px;
  overflow-y:auto;
  height:100%;
}
.panel-block {
  padding: 12px;
  background-color: var(--default-box-color);
  border: 1px solid var(--default-border);
  border-radius: calc(var(--custom-radius) / 3 + 2px);
}
.panel-title {
  margin-bottom: 10px;
  font-size: 15px;
  font-weight: 500;
  color: var(--art-gray-900);
}
.score-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
  color:var(--art-gray-600);
}
.score {
  font-size: 24px;
  font-weight: bold;
  color: var(--art-gray-900);
}
.preview-list {
  max-height: 320px;
  overflow-y: auto;
}
.preview-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 4px 0;
  color: var(--art-gray-600);
}
.pagination-bar {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-top: 12px;
  padding: 10px 16px;
  color:var(--art-gray-600);
  background-color: var(--default-box-color);
  border: 1px solid var(--default-border);
  border-radius: calc(var(--custom-radius) / 3 + 2px);
}
</style>