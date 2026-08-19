<template>
  <div class="component-manage-page">
    <div class="page-header">
      <h2 class="page-title">构件管理</h2>
      <div class="search-bar">
        <el-select v-model="searchForm.name" placeholder="构件名称" clearable style="width:120px"></el-select>
        <el-select v-model="searchForm.code" placeholder="构件编码" clearable style="width:120px"></el-select>
        <el-select v-model="searchForm.type1" placeholder="构件类型" clearable style="width:120px"></el-select>
        <el-select v-model="searchForm.type2" placeholder="构件类型" clearable style="width:120px"></el-select>
        <el-select v-model="searchForm.package" placeholder="所属构件包" clearable style="width:120px"></el-select>
        <el-button type="primary">
          <el-icon><Search /></el-icon>搜索
        </el-button>
      </div>
      <div class="header-buttons">

        <el-button type="primary">
          <el-icon><Plus /></el-icon>添加
        </el-button>
      </div>
    </div>

    <el-table :data="tableData" border stripe style="width:100%" class="component-table">
      <el-table-column label="构件名称" prop="componentName" />
      <el-table-column label="构件编码" prop="componentCode1" />
      <el-table-column label="构件编码" prop="componentCode2" />
      <el-table-column label="构件类型" prop="componentType1" />
      <el-table-column label="版本号" prop="version1" />
      <el-table-column label="版本号" prop="version2" />
      <el-table-column label="所属构件包" prop="componentPackage" />
      <el-table-column label="上传人" prop="uploadUser" />
      <el-table-column label="时间" prop="uploadTime" />
      <el-table-column label="操作" fixed="right">
        <template #default="{row}">
          <el-button size="small" :type="row.optBtnType">{{row.optText1}}</el-button>
          <el-button size="small" type="danger">{{row.optText2}}</el-button>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script setup lang="ts">
import {reactive, ref} from 'vue'
import {Plus, Search} from '@element-plus/icons-vue'

const searchForm = reactive({
  name: '',
  code: '',
  type1: '',
  type2: '',
  package: ''
})

const tableData = ref([
  {
    componentName: "基础按钮",
    componentCode1: "admin",
    componentCode2: "数据表格",
    componentType1: "COM‑001",
    version1: "COM‑002",
    version2: "树形菜单",
    componentPackage: "图标库 COM.008",
    uploadUser: "",
    uploadTime: "2026‑03‑20 10:30:00",
    optBtnType: "success",
    optText1:"编辑",
    optText2:"删除"
  },
  {
    componentName: "z1",
    componentCode1: "zld",
    componentCode2: "气家事业部",
    componentType1: "COM‑002",
    version1: "COM‑003",
    version2: "表态弹窗",
    componentPackage: "图标库 v1.0.0",
    uploadUser: "",
    uploadTime: "2026‑03‑19 15:30:00",
    optBtnType:"success",
    optText1:"编辑",
    optText2:"删除"
  },
  {
    componentName: "xt",
    componentCode1: "xid",
    componentCode2: "教育事业部",
    componentType1: "COM‑002",
    version1: "COM‑004",
    version2: "表单组件",
    componentPackage: "图标库 v1.0.0",
    uploadUser: "张三",
    uploadTime: "2026‑03‑28 00:34:33",
    optBtnType:"success",
    optText1:"编辑",
    optText2:"删除"
  },
  {
    componentName: "cs3",
    componentCode1: "cs3",
    componentCode2: "教育事业部",
    componentType1: "COM‑004",
    version1: "COM‑005",
    version2: "业务组件",
    componentPackage: "文:3.2 v1.0.0",
    uploadUser: "张三",
    uploadTime: "2026‑03‑19 15:20:42",
    optBtnType:"success",
    optText1:"编辑",
    optText2:"删除"
  },
  {
    componentName: "cs6",
    componentCode1: "cs2",
    componentCode2: "教育事业部",
    componentType1: "COM‑004",
    version1: "COM‑004",
    version2: "布局组件",
    componentPackage: "图标库 v1.0.5",
    uploadUser: "李四",
    uploadTime: "2026‑03‑19 15:20:00",
    optBtnType:"success",
    optText1:"编辑",
    optText2:"删除"
  },
  {
    componentName: "cs51",
    componentCode1: "cs5",
    componentCode2: "总经办",
    componentType1: "COM‑005",
    version1: "COM‑007",
    version2: "导航组件",
    componentPackage: "反馈组件 v1.0.0",
    uploadUser: "",
    uploadTime: "2026‑03‑18 00:05:14",
    optBtnType:"success",
    optText1:"编辑",
    optText2:"删除"
  },
  {
    componentName: "cs71",
    componentCode1: "cs71",
    componentCode2: "气家事业部",
    componentType1: "COM‑007",
    version1: "12:00:50",
    version2: "反馈组件",
    componentPackage: "校验组件 v1.0.0",
    uploadUser: "袁五",
    uploadTime: "2026‑03‑17 10:30:09",
    optBtnType:"success",
    optText1:"编辑",
    optText2:"删除"
  },
  {
    componentName: "tesi2",
    componentCode1: "tesl2",
    componentCode2: "教育事业部",
    componentType1: "COM‑007",
    version1: "14:10:00",
    version2: "通用组件",
    componentPackage: "校验组件 v1.0.0",
    uploadUser: "王五",
    uploadTime: "2026‑03‑18 19:30:37",
    optBtnType:"success",
    optText1:"编辑",
    optText2:"删除"
  },
  {
    componentName: "编目人员",
    componentCode1: "calalinger",
    componentCode2: "总经办",
    componentType1: "COM‑018",
    version1: "14:20:00",
    version2: "基础组件包",
    componentPackage: "数据包 19:10:00",
    uploadUser: "王五",
    uploadTime: "2026‑03‑19 10:25:00",
    optBtnType:"success",
    optText1:"编辑",
    optText2:"删除"
  },
  {
    componentName: "calhin",
    componentCode1: "calhin",
    componentCode2: "研发事业部",
    componentType1: "COM‑017",
    version1: "14:05:00",
    version2: "导航组件包",
    componentPackage: "反馈组件 16:30:00",
    uploadUser: "孙七",
    uploadTime: "2026‑03‑16 11:45:00",
    optBtnType:"success",
    optText1:"编辑",
    optText2:"删除"
  },
  {
    componentName: "zhuli",
    componentCode1: "zhuli",
    componentCode2: "研发事业部",
    componentType1: "COM‑016",
    version1: "11:30:00",
    version2: "通用组件包",
    componentPackage: "校验组件 13:20:00",
    uploadUser: "张三",
    uploadTime: "2026‑03‑14 10:15:00",
    optBtnType:"success",
    optText1:"编辑",
    optText2:"删除"
  }
])
</script>

<style scoped>
.component-manage-page {
  box-sizing: border-box;
  padding: 16px;
  height: calc(100vh - 119px);
  overflow-y: auto;
}
.page-header {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 16px;
  padding-bottom: 12px;
  flex-wrap: wrap;
  border-bottom: 1px solid var(--default-border);
}
.page-title {
  margin: 0;
  font-size: 20px;
  font-weight: 600;
  color: var(--art-gray-900);
}
.search-bar {
  display: flex;
  gap: 8px;
  flex: 1;
  flex-wrap: wrap;
}
.header-buttons {
  display: flex;
  gap: 8px;
}
:deep(.el-table .el-button--small) {
  margin: 0 3px;
}
</style>