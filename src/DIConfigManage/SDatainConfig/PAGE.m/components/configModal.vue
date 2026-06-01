<script lang="ts" setup>
import { visible, handleClose } from "./configModal";
</script>
<template>
  <ss:HDialog
    v-model="visible"
    title="元数据基本信息"
    width="900px"
    :close-on-click-modal="false"
    @close="handleClose"
  >
    <div style="height: 365px;">
      <ss:HFormPanel label-width="110px">
        <ss:HTextField
          label-width="100px"
          label="配置名称"
          placeholder="请输入配置名称"
          clearable
        />
        <ss:HComboField
          label-width="100px"
          label="目标资源"
          placeholder="请选择目标资源"
          clearable
        ></ss:HComboField>
        <ss:HComboField
          label-width="100px"
          label="源数据库分类"
          placeholder="请选择源数据库分类"
          clearable
        ></ss:HComboField>
        <ss:HComboField
          label-width="100px"
          label="源数据库连接"
          placeholder="请选择源数据库连接"
          clearable
        ></ss:HComboField>
        <ss:HComboField
          label-width="100px"
          label="数据表名"
          placeholder="请选择数据表名"
          clearable
        ></ss:HComboField>
        <ss:HComboField
          label-width="100px"
          label="是否增量"
          placeholder="请选择是否增量"
          clearable
        ></ss:HComboField>
        <ss:HComboField
          label-width="100px"
          style="width: 796px"
          label="增量字段"
          placeholder="请选择增量字段"
          clearable
        ></ss:HComboField>
        <ss:HComboField
          label-width="100px"
          style="width: 796px"
          label="使用特殊模式"
          placeholder="请选择使用特殊模式"
          clearable
        ></ss:HComboField>
        <ss:HTextField
          label-width="100px"
          style="width: 796px"
          label="备注"
          type="textarea"
          placeholder="请输入备注"
          clearable
          :row="3"
        />
      </ss:HFormPanel>
    </div>
    <div class="toolbar">
      <ss:HButton size="small" type="primary">自动填充映射</ss:HButton>
      <ss:HButton size="small" type="danger">删除</ss:HButton>
      <ss:HButton size="small" type="primary">增加</ss:HButton>
      <ss:HButton size="small" type="primary">检测映射匹配情况</ss:HButton>
    </div>
    <div style="height: 200px">
      <ss:HGridPanel>
        <ss:HGridColumn prop="metadata_name" label="目的字段中文名" width="120" />
        <ss:HGridColumn prop="metadata_name" label="目的字段英文名" width="200" />
        <ss:HGridColumn prop="metadata_name" label="源字段中文名" width="120" />
        <ss:HGridColumn prop="metadata_name" label="源字段英文名" width="120" />
        <ss:HGridColumn prop="metadata_name" label="源字段类型" width="200" />
        <ss:HGridColumn
          prop="metadata_name"
          label="源字段长度	"
          width="200"
        />
        <ss:HGridColumn prop="metadata_name" label="目的字段类型" width="200" />
        <ss:HGridColumn prop="metadata_name" label="目的字段长度" width="120" />
       
      </ss:HGridPanel>
    </div>
    <template #footer>
      <ss:HButton>关闭</ss:HButton>
      <ss:HButton type="primary">保存</ss:HButton>
    </template>
  </ss:HDialog>
</template>
<style>
.toolbar{
    margin-bottom: 10px;
}
</style>