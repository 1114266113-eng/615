<script setup lang="ts">
  import { computed, reactive, ref, watch } from 'vue'
  import { ElMessage } from 'element-plus'
  import { Delete, Plus } from '@element-plus/icons-vue'

  const props = defineProps<{ modelValue: boolean }>()
  const emit = defineEmits<{ 'update:modelValue': [value: boolean] }>()

  interface MappingRow {
    field: string
    offset: string
    length: string
    type: string
    scale: string
    unit: string
    target: string
  }

  const form = reactive({
    name: '',
    format: '自定义二进制',
    target: '飞控数据流',
    byteOrder: '小端',
    encoding: 'UTF-8',
    headerRow: 1,
    sample: ''
  })

  const rows = ref<MappingRow[]>([])

  const isBinary = computed(() => form.format === '自定义二进制')

  const defaultRows = (): MappingRow[] => [
    { field: '同步字', offset: '0', length: '2', type: 'uint16', scale: '1', unit: '-', target: 'frame_sync' },
    { field: '帧计数', offset: '4', length: '4', type: 'uint32', scale: '1', unit: '-', target: 'frame_seq' },
    { field: '俯仰角', offset: '16', length: '2', type: 'int16', scale: '0.01', unit: '°', target: 'pitch' },
    { field: '滚转角', offset: '18', length: '2', type: 'int16', scale: '0.01', unit: '°', target: 'roll' }
  ]

  watch(
    () => props.modelValue,
    (visible) => {
      if (!visible) return
      rows.value = defaultRows()
      form.name = ''
      form.format = '自定义二进制'
      form.target = '飞控数据流'
      form.byteOrder = '小端'
      form.encoding = 'UTF-8'
      form.headerRow = 1
      form.sample = ''
    },
    { immediate: true }
  )

  const addRow = () => {
    rows.value.push({
      field: '',
      offset: '',
      length: '',
      type: 'string',
      scale: '1',
      unit: '',
      target: ''
    })
  }

  const removeRow = (index: number) => rows.value.splice(index, 1)

  const close = () => emit('update:modelValue', false)

  const save = () => {
    if (!form.name) {
      ElMessage.warning('请填写模板名称')
      return
    }
    if (rows.value.some((row) => !row.field)) {
      ElMessage.warning('字段名不能为空')
      return
    }
    ElMessage.success('解析模板已保存（演示数据，未接后端）')
    close()
  }
</script>

<template>
  <el-dialog
    :model-value="modelValue"
    title="新建解析模板"
    width="1000px"
    top="6vh"
    append-to-body
    destroy-on-close
    :close-on-click-modal="false"
    @update:model-value="close"
  >
    <el-form :model="form" label-width="92px" label-position="left">
      <div class="pt-grid">
        <el-form-item label="模板名称">
          <el-input v-model="form.name" placeholder="如：飞控遥测帧-52B" />
        </el-form-item>
        <el-form-item label="数据格式">
          <el-select v-model="form.format" style="width: 100%">
            <el-option label="自定义二进制" value="自定义二进制" />
            <el-option label="CSV" value="CSV" />
            <el-option label="Excel" value="Excel" />
            <el-option label="JSON" value="JSON" />
            <el-option label="ACMI" value="ACMI" />
            <el-option label="txt" value="txt" />
          </el-select>
        </el-form-item>
        <el-form-item label="适用数据">
          <el-select v-model="form.target" filterable allow-create style="width: 100%">
            <el-option label="飞控数据流" value="飞控数据流" />
            <el-option label="传感器数据流" value="传感器数据流" />
            <el-option label="生理数据" value="生理数据" />
            <el-option label="仿真场景" value="仿真场景" />
            <el-option label="行为数据" value="行为数据" />
            <el-option label="电子对抗数据" value="电子对抗数据" />
          </el-select>
        </el-form-item>
        <el-form-item label="字符编码">
          <el-select v-model="form.encoding" style="width: 100%">
            <el-option label="UTF-8" value="UTF-8" />
            <el-option label="GBK" value="GBK" />
            <el-option label="GB18030" value="GB18030" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="isBinary" label="字节序">
          <el-select v-model="form.byteOrder" style="width: 100%">
            <el-option label="小端" value="小端" />
            <el-option label="大端" value="大端" />
          </el-select>
        </el-form-item>
        <el-form-item v-else label="表头行">
          <el-input-number v-model="form.headerRow" :min="0" :max="10" controls-position="right" style="width: 100%" />
        </el-form-item>
      </div>

      <div class="pt-section">
        <span>字段映射</span>
        <el-button type="primary" size="small" :icon="Plus" @click="addRow">添加字段</el-button>
      </div>

      <el-table :data="rows" border size="small" max-height="300">
        <el-table-column type="index" label="#" width="46" align="center" />
        <el-table-column label="字段名" min-width="110">
          <template #default="{ row }"><el-input v-model="row.field" size="small" /></template>
        </el-table-column>
        <el-table-column v-if="isBinary" label="偏移" width="82">
          <template #default="{ row }"><el-input v-model="row.offset" size="small" /></template>
        </el-table-column>
        <el-table-column v-if="isBinary" label="长度" width="82">
          <template #default="{ row }"><el-input v-model="row.length" size="small" /></template>
        </el-table-column>
        <el-table-column label="类型" width="110">
          <template #default="{ row }">
            <el-select v-model="row.type" size="small">
              <el-option label="uint16" value="uint16" />
              <el-option label="int16" value="int16" />
              <el-option label="uint32" value="uint32" />
              <el-option label="int32" value="int32" />
              <el-option label="float" value="float" />
              <el-option label="double" value="double" />
              <el-option label="string" value="string" />
            </el-select>
          </template>
        </el-table-column>
        <el-table-column label="系数" width="82">
          <template #default="{ row }"><el-input v-model="row.scale" size="small" /></template>
        </el-table-column>
        <el-table-column label="单位" width="76">
          <template #default="{ row }"><el-input v-model="row.unit" size="small" /></template>
        </el-table-column>
        <el-table-column label="目标字段" min-width="110">
          <template #default="{ row }"><el-input v-model="row.target" size="small" /></template>
        </el-table-column>
        <el-table-column label="操作" width="64" align="center">
          <template #default="{ $index }">
            <el-button type="danger" link :icon="Delete" @click="removeRow($index)" />
          </template>
        </el-table-column>
      </el-table>

      <div class="pt-section" style="margin-top: 14px">
        <span>报文样例</span>
      </div>
      <el-input
        v-model="form.sample"
        type="textarea"
        :rows="3"
        :placeholder="isBinary ? '十六进制报文，如：EB 90 00 34 ...' : '粘贴一段原始报文或样例数据'"
      />
    </el-form>

    <template #footer>
      <div class="pt-footer">
        <el-button @click="close">取消</el-button>
        <el-button type="primary" @click="save">保存模板</el-button>
      </div>
    </template>
  </el-dialog>
</template>

<style scoped>
  .pt-grid {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 0 18px;
  }

  .pt-section {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin: 6px 0 10px;
    font-size: 13px;
    font-weight: 600;
    color: var(--art-gray-900);
  }

  .pt-footer {
    display: flex;
    justify-content: flex-end;
    gap: 8px;
  }
</style>
