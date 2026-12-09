<script setup lang="ts">
  import { reactive, ref } from 'vue'
  import { ElMessage } from 'element-plus'
  import {
    Check,
    CircleCheck,
    Connection,
    Plus,
    Refresh,
    SetUp
  } from '@element-plus/icons-vue'
  import FormDialog from '../components/FormDialog.vue'
  import { INTERFACE_DIALOG, INTERFACE_IMPORT_DIALOG } from '../components/schemas'

  interface InterfaceItem {
    name: string
    channel: string
    dataType: string
    range: string
    frequency: string
    unit: string
    status: string
  }

  const interfaces = ref<InterfaceItem[]>([
    { name: '俯仰角接口', channel: 'FLT-CH01', dataType: '浮点', range: '-90 ~ 90 °', frequency: '50 Hz', unit: '°', status: '启用' },
    { name: '滚转角接口', channel: 'FLT-CH02', dataType: '浮点', range: '-180 ~ 180 °', frequency: '50 Hz', unit: '°', status: '启用' },
    { name: '气压高度接口', channel: 'FLT-CH03', dataType: '整型', range: '0 ~ 20000 m', frequency: '25 Hz', unit: 'm', status: '启用' },
    { name: '脑电接口', channel: 'PHY-CH01', dataType: '浮点', range: '-100 ~ 100 μV', frequency: '256 Hz', unit: 'μV', status: '启用' },
    { name: '眼动坐标接口', channel: 'PHY-CH02', dataType: '浮点', range: '0 ~ 1920 px', frequency: '120 Hz', unit: 'px', status: '启用' },
    { name: '杆量 X 接口', channel: 'BEH-CH01', dataType: '浮点', range: '-1 ~ 1', frequency: '60 Hz', unit: '-', status: '启用' },
    { name: '油门接口', channel: 'BEH-CH02', dataType: '浮点', range: '0 ~ 100 %', frequency: '60 Hz', unit: '%', status: '停用' },
    { name: '告警灯状态接口', channel: 'FLT-CH09', dataType: '布尔', range: '0 / 1', frequency: '10 Hz', unit: '-', status: '草稿' }
  ])

  const form = reactive({
    name: '',
    channel: '',
    dataType: '浮点',
    min: 0,
    max: 100,
    frequency: 50,
    unit: '°'
  })

  const channelOptions = [
    { label: 'FLT-CH01 飞控通道 1', value: 'FLT-CH01' },
    { label: 'FLT-CH02 飞控通道 2', value: 'FLT-CH02' },
    { label: 'PHY-CH01 生理通道 1', value: 'PHY-CH01' },
    { label: 'BEH-CH01 行为通道 1', value: 'BEH-CH01' }
  ]

  const dataTypeOptions = [
    { label: '浮点', value: '浮点' },
    { label: '整型', value: '整型' },
    { label: '布尔', value: '布尔' },
    { label: '字符串', value: '字符串' }
  ]

  const unitOptions = ['°', 'm', 'km/h', 'μV', '%', 'px', '-'].map((item) => ({
    label: item,
    value: item
  }))

  const statusType = (status: string) =>
    status === '启用' ? 'success' : status === '停用' ? 'info' : 'warning'

  const editVisible = ref(false)
  const importVisible = ref(false)
  const currentInterface = ref<Record<string, any>>({})

  const openEdit = (row: InterfaceItem) => {
    currentInterface.value = {
      name: row.name,
      channel: row.channel,
      dataType: row.dataType,
      unit: row.unit,
      frequency: Number(row.frequency.replace(/[^\d]/g, '')) || 0,
      status: row.status,
      min: null,
      max: null,
      remark: `数据范围：${row.range}`
    }
    editVisible.value = true
  }

  const onEditSubmit = () => {
    editVisible.value = false
    ElMessage.success('接口定义已保存（演示数据，未接后端）')
  }

  const onImportSubmit = () => {
    importVisible.value = false
    ElMessage.success('接口清单已导入（演示数据，未接后端）')
  }

  const handleSave = () => {
    if (!form.name || !form.channel) {
      ElMessage.warning('请填写接口名称并选择关联通道')
      return
    }
    ElMessage.success('演示页面：接口已保存（未接后端）')
  }

  const handleReset = () => {
    form.name = ''
    form.channel = ''
    form.dataType = '浮点'
    form.min = 0
    form.max = 100
    form.frequency = 50
    form.unit = '°'
  }

  const notImplemented = () =>
    ElMessage.info('演示页面：该操作为界面占位，后端接口待接入')
</script>

<template>
  <div class="cc-page">
    <div class="cc-head">
      <div>
        <h3>数据接口定义</h3>
        <p>
          按通道定义采集接口的元数据：通道名称、数据类型、数据范围、采样频率与物理单位，
          供报文解析、指标监控与数据查询统一引用。
        </p>
      </div>
      <div class="cc-actions">
        <ss:HButton size="small" type="primary" :icon="Plus" @click="importVisible = true">
          批量导入接口
        </ss:HButton>
        <ss:HButton size="small" :icon="Refresh" @click="notImplemented">刷新</ss:HButton>
      </div>
    </div>

    <div class="cc-stats">
      <div class="cc-stat">
        <div class="cc-stat-icon is-blue">
          <ss:HIcon><SetUp /></ss:HIcon>
        </div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">86</div>
          <div class="cc-stat-label">接口总数</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-green">
          <ss:HIcon><CircleCheck /></ss:HIcon>
        </div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">74</div>
          <div class="cc-stat-label">已启用</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-orange">
          <ss:HIcon><Connection /></ss:HIcon>
        </div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">12</div>
          <div class="cc-stat-label">关联通道</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-purple">
          <ss:HIcon><Check /></ss:HIcon>
        </div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">8</div>
          <div class="cc-stat-label">本月新增</div>
        </div>
      </div>
    </div>

    <div class="cc-split">
      <div class="cc-card">
        <div class="cc-card-head">
          <h4>接口清单</h4>
          <span class="cc-card-sub">共 {{ interfaces.length }} 个</span>
        </div>
        <div class="cc-table">
          <ss:HGridPanel :data="interfaces" border height="100%">
            <ss:HGridColumn prop="name" label="接口名称" min-width="150" show-overflow-tooltip />
            <ss:HGridColumn prop="channel" label="通道名称" width="110" />
            <ss:HGridColumn prop="dataType" label="数据类型" width="90" align="center" />
            <ss:HGridColumn prop="range" label="数据范围" min-width="140" show-overflow-tooltip />
            <ss:HGridColumn prop="frequency" label="采样频率" width="90" align="right" />
            <ss:HGridColumn prop="unit" label="物理单位" width="90" align="center" />
            <ss:HGridColumn prop="status" label="状态" width="80" align="center">
              <template #default="{ row }">
                <ss:HTag size="small" :type="statusType(row.status)">{{ row.status }}</ss:HTag>
              </template>
            </ss:HGridColumn>
            <ss:HGridColumn label="操作" width="80" fixed="right" align="center">
              <template #default="{ row }">
                <ss:HButton size="small" @click="openEdit(row)">编辑</ss:HButton>
              </template>
            </ss:HGridColumn>
          </ss:HGridPanel>
        </div>
      </div>

      <div class="cc-card is-scroll">
        <div class="cc-card-head">
          <h4>新增接口</h4>
          <span class="cc-card-sub">按通道元数据填写</span>
        </div>
        <el-form :model="form" label-width="86px" label-position="left" size="default">
          <el-form-item label="接口名称">
            <el-input v-model="form.name" placeholder="如：俯仰角接口" clearable />
          </el-form-item>
          <el-form-item label="关联通道">
            <el-select v-model="form.channel" placeholder="请选择通道" style="width: 100%">
              <el-option
                v-for="item in channelOptions"
                :key="item.value"
                :label="item.label"
                :value="item.value"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="数据类型">
            <el-select v-model="form.dataType" style="width: 100%">
              <el-option
                v-for="item in dataTypeOptions"
                :key="item.value"
                :label="item.label"
                :value="item.value"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="数据范围">
            <div style="display: flex; gap: 8px; width: 100%">
              <el-input-number v-model="form.min" :controls="false" style="flex: 1" />
              <span style="color: var(--art-gray-500)">~</span>
              <el-input-number v-model="form.max" :controls="false" style="flex: 1" />
            </div>
          </el-form-item>
          <el-form-item label="采样频率">
            <el-input-number v-model="form.frequency" :min="0" :max="2000" style="width: 100%" />
          </el-form-item>
          <el-form-item label="物理单位">
            <el-select v-model="form.unit" style="width: 100%">
              <el-option v-for="item in unitOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item>
          <el-form-item>
            <ss:HButton type="primary" size="small" :icon="Check" @click="handleSave">保存接口</ss:HButton>
            <ss:HButton size="small" :icon="Refresh" @click="handleReset">重置</ss:HButton>
          </el-form-item>
        </el-form>
        <div class="cc-tip" style="margin-top: 6px">
          <b>说明：</b>接口保存后可在「采集方案」「监控指标」中直接引用，修改采样频率会影响解析与存储分片。
        </div>
      </div>
    </div>

    <FormDialog
      v-model="editVisible"
      title="编辑数据接口"
      :sections="INTERFACE_DIALOG"
      :initial="currentInterface"
      submit-text="保存接口"
      @submit="onEditSubmit"
    />
    <FormDialog
      v-model="importVisible"
      title="批量导入接口"
      :sections="INTERFACE_IMPORT_DIALOG"
      submit-text="开始导入"
      @submit="onImportSubmit"
    />
  </div>
</template>

<style scoped src="../common.css"></style>
