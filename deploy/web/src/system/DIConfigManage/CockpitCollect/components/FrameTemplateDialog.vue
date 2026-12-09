<script setup lang="ts">
  import { reactive, ref, watch } from 'vue'
  import { ElMessage } from 'element-plus'
  import { Delete, Plus } from '@element-plus/icons-vue'

  const props = defineProps<{ modelValue: boolean }>()
  const emit = defineEmits<{ 'update:modelValue': [value: boolean] }>()

  interface FrameField {
    name: string
    offset: string
    length: string
    type: string
    scale: string
    unit: string
    target: string
  }

  const form = reactive({
    name: '飞控遥测帧-52B',
    syncWord: 'EB 90',
    frameLength: 52,
    byteOrder: '小端',
    checksum: 'CRC16-CCITT',
    sampleHex: 'EB 90 00 34 00 00 30 39 00 00 01 91 3C 5D 8E 44 1F 40 00 FA 00 48'
  })

  const rows = ref<FrameField[]>([])

  const defaultRows = (): FrameField[] => [
    { name: '同步字', offset: '0', length: '2', type: 'uint16', scale: '1', unit: '-', target: 'frame_sync' },
    { name: '帧长', offset: '2', length: '2', type: 'uint16', scale: '1', unit: 'B', target: 'frame_len' },
    { name: '帧计数', offset: '4', length: '4', type: 'uint32', scale: '1', unit: '-', target: 'frame_seq' },
    { name: '时标', offset: '8', length: '8', type: 'uint64', scale: '1', unit: 'μs', target: 'ts' },
    { name: '俯仰角', offset: '16', length: '2', type: 'int16', scale: '0.01', unit: '°', target: 'pitch' },
    { name: '滚转角', offset: '18', length: '2', type: 'int16', scale: '0.01', unit: '°', target: 'roll' },
    { name: '航向角', offset: '20', length: '2', type: 'uint16', scale: '0.01', unit: '°', target: 'yaw' }
  ]

  watch(
    () => props.modelValue,
    (visible) => {
      if (visible) rows.value = defaultRows()
    },
    { immediate: true }
  )

  const addRow = () => {
    rows.value.push({
      name: '',
      offset: '',
      length: '2',
      type: 'int16',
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
    if (rows.value.some((row) => !row.name || !row.offset)) {
      ElMessage.warning('字段名和偏移不能为空')
      return
    }
    ElMessage.success('帧模板已保存（演示数据，未接后端）')
    close()
  }
</script>

<template>
  <el-dialog
    :model-value="modelValue"
    title="帧模板配置"
    width="1000px"
    top="6vh"
    append-to-body
    destroy-on-close
    :close-on-click-modal="false"
    @update:model-value="close"
  >
    <el-form :model="form" label-width="92px" label-position="left">
      <div class="ft-grid">
        <el-form-item label="模板名称">
          <el-input v-model="form.name" placeholder="如：飞控遥测帧-52B" />
        </el-form-item>
        <el-form-item label="同步字">
          <el-input v-model="form.syncWord" placeholder="EB 90" />
        </el-form-item>
        <el-form-item label="帧长">
          <el-input-number v-model="form.frameLength" :min="2" :max="65535" controls-position="right" style="width: 100%" />
        </el-form-item>
        <el-form-item label="字节序">
          <el-select v-model="form.byteOrder" style="width: 100%">
            <el-option label="小端" value="小端" />
            <el-option label="大端" value="大端" />
          </el-select>
        </el-form-item>
        <el-form-item label="校验方式">
          <el-select v-model="form.checksum" style="width: 100%">
            <el-option label="CRC16-CCITT" value="CRC16-CCITT" />
            <el-option label="CRC32" value="CRC32" />
            <el-option label="无" value="无" />
          </el-select>
        </el-form-item>
      </div>

      <div class="ft-section">
        <span>字段映射</span>
        <el-button type="primary" size="small" :icon="Plus" @click="addRow">添加字段</el-button>
      </div>

      <el-table :data="rows" border size="small" max-height="320">
        <el-table-column type="index" label="#" width="46" align="center" />
        <el-table-column label="字段名" min-width="110">
          <template #default="{ row }"><el-input v-model="row.name" size="small" /></template>
        </el-table-column>
        <el-table-column label="偏移" width="82">
          <template #default="{ row }"><el-input v-model="row.offset" size="small" /></template>
        </el-table-column>
        <el-table-column label="长度" width="82">
          <template #default="{ row }"><el-input v-model="row.length" size="small" /></template>
        </el-table-column>
        <el-table-column label="类型" width="100">
          <template #default="{ row }">
            <el-select v-model="row.type" size="small">
              <el-option label="uint16" value="uint16" />
              <el-option label="int16" value="int16" />
              <el-option label="uint32" value="uint32" />
              <el-option label="int32" value="int32" />
              <el-option label="uint64" value="uint64" />
              <el-option label="float" value="float" />
              <el-option label="double" value="double" />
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

      <div class="ft-section" style="margin-top: 14px">
        <span>报文样例（十六进制）</span>
      </div>
      <el-input v-model="form.sampleHex" type="textarea" :rows="3" />
    </el-form>

    <template #footer>
      <div class="ft-footer">
        <el-button @click="close">取消</el-button>
        <el-button type="primary" @click="save">保存模板</el-button>
      </div>
    </template>
  </el-dialog>
</template>

<style scoped>
  .ft-grid {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 0 18px;
  }

  .ft-section {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin: 6px 0 10px;
    font-size: 13px;
    font-weight: 600;
    color: var(--art-gray-900);
  }

  .ft-footer {
    display: flex;
    justify-content: flex-end;
    gap: 8px;
  }
</style>
