<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import { ElMessage } from 'element-plus'

const props = defineProps<{
  modelValue: boolean
  flowId?: string
  flowName?: string
  /** 被调度对象类型文案：流程 / 应用 */
  targetLabel?: string
  /** 初始化用：已存在的 cron 配置（来自后端表） */
  initial?: {
    cron?: string
    cycle?: string
    enabled?: boolean
    taskName?: string
    startDate?: string
    endDate?: string
    concurrency?: string
    notifyEmail?: string
    timeoutMin?: number
    retryCount?: number
    remark?: string
  }
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', v: boolean): void
  /** 保存成功后把新配置抛出去，调用方写回后端 */
  (e: 'save', payload: any): void
}>()

const visible = computed({
  get: () => props.modelValue,
  set: (v) => emit('update:modelValue', v),
})

/** 表单 */
const form = ref({
  enabled: true,
  taskName: '',
  cycle: 'day', // minute / hour / day / week / month / custom
  cron: '0 0 2 * * ?',
  startDate: '',
  endDate: '',
  concurrency: 'sequential', // sequential / ignore / run_now
  notifyEmail: '',
  timeoutMin: 30,
  retryCount: 2,
  remark: ''
})

watch(
  () => props.modelValue,
  (v) => {
    if (v) {
      form.value = {
        enabled: props.initial?.enabled ?? true,
        taskName: props.initial?.taskName || `${props.flowName || props.flowId || ''}定时任务`,
        cycle: props.initial?.cycle || 'day',
        cron: props.initial?.cron || '0 0 2 * * ?',
        startDate: props.initial?.startDate || '',
        endDate: props.initial?.endDate || '',
        concurrency: props.initial?.concurrency || 'sequential',
        notifyEmail: props.initial?.notifyEmail || '',
        timeoutMin: props.initial?.timeoutMin ?? 30,
        retryCount: props.initial?.retryCount ?? 2,
        remark: props.initial?.remark || ''
      }
    }
  }
)

/** cron 快捷预设 */
const PRESETS = [
  { label: '每 5 分钟', cycle: 'minute', cron: '0 */5 * * * ?' },
  { label: '每小时整点', cycle: 'hour', cron: '0 0 * * * ?' },
  { label: '每天凌晨 2:00', cycle: 'day', cron: '0 0 2 * * ?' },
  { label: '每周一 09:00', cycle: 'week', cron: '0 0 9 ? * MON' },
  { label: '每月 1 号 01:30', cycle: 'month', cron: '0 30 1 1 * ?' },
  { label: '自定义', cycle: 'custom', cron: '' }
]

const applyPreset = (p: typeof PRESETS[number]) => {
  form.value.cycle = p.cycle
  if (p.cron) form.value.cron = p.cron
}

const cycleLabel = (c: string) => ({
  minute: '分钟级',
  hour: '小时级',
  day: '天级',
  week: '周级',
  month: '月级',
  custom: '自定义'
}[c] || c)

/** cron 6 段解析提示（石英风格：秒 分 时 日 月 周） */
const cronHint = computed(() => {
  const c = form.value.cron
  if (!c) return ''
  const parts = c.trim().split(/\s+/)
  if (parts.length < 6) return '⚠ 至少 6 段（秒 分 时 日 月 周）'
  const [s, m, h, dom, mon, dow] = parts
  const token = (p: string, fixed: Record<string, string>) => fixed[p] || p
  const dayOfWeekMap: Record<string, string> = {
    MON: '周一', TUE: '周二', WED: '周三', THU: '周四', FRI: '周五', SAT: '周六', SUN: '周日',
    '1': '周日', '2': '周一', '3': '周二', '4': '周三', '5': '周四', '6': '周五', '7': '周六'
  }
  return `秒=${s} · 分=${m} · 时=${h} · 日=${dom} · 月=${mon} · 周=${token(dow, dayOfWeekMap)}`
})

const cronValid = computed(() => {
  const c = form.value.cron.trim()
  if (!c) return false
  const parts = c.split(/\s+/)
  return parts.length >= 5 && parts.length <= 7
})

const handleSave = () => {
  if (!form.value.enabled) {
    // 禁用状态只回写 enabled=false + 空 cron，后端清调度
    emit('save', { ...form.value, enabled: false, cron: '', cycle: '' })
    visible.value = false
    return
  }
  if (!cronValid.value) {
    ElMessage.warning('请填写有效的 cron 表达式（建议使用上方快捷预设）')
    return
  }
  emit('save', { ...form.value })
  visible.value = false
  ElMessage.success(`定时任务已保存：${cycleLabel(form.value.cycle)} · ${form.value.cron}`)
}
</script>

<template>
  <el-dialog
    v-model="visible"
    width="560px"
    :close-on-click-modal="false"
    title="定时任务配置"
    destroy-on-close
  >
    <div class="sch-subtitle">
      {{ targetLabel || '流程' }}：<b>{{ flowName || flowId || '—' }}</b>
      <span v-if="form.enabled" class="sch-enabled">已启用</span>
      <span v-else class="sch-disabled">已禁用</span>
    </div>

    <el-form label-width="108px" size="small" :model="form">

      <el-form-item label="启用定时">
        <el-switch v-model="form.enabled" active-text="开" inactive-text="关" />
      </el-form-item>

      <el-form-item label="任务名称">
        <el-input v-model="form.taskName" placeholder="定时任务名称（便于识别）" size="small" />
      </el-form-item>

      <el-form-item label="调度周期">
        <el-radio-group v-model="form.cycle" class="sch-cycle">
          <el-radio-button
            v-for="p in PRESETS"
            :key="p.cycle"
            :label="p.cycle"
            @change="applyPreset(p)"
          >{{ p.label }}</el-radio-button>
        </el-radio-group>
      </el-form-item>

      <el-form-item label="Cron 表达式">
        <div class="sch-cron-row">
          <el-input v-model="form.cron" placeholder="0 0 2 * * ?" class="sch-cron-input" />
          <el-button size="small" @click="form.cron = '0 0 2 * * ?'">重置</el-button>
        </div>
        <div class="sch-cron-hint" :class="{ error: !cronValid && form.enabled }">
          {{ cronHint || '石英风格 6 段：秒 分 时 日 月 周' }}
        </div>
      </el-form-item>

      <el-form-item label="执行时间">
        <el-date-picker
          v-model="form.startDate"
          type="datetime"
          placeholder="开始时间（可选）"
          value-format="YYYY-MM-DD HH:mm:ss"
          size="small"
          class="sch-date"
        />
        <span class="sch-to">至</span>
        <el-date-picker
          v-model="form.endDate"
          type="datetime"
          placeholder="结束时间（可选）"
          value-format="YYYY-MM-DD HH:mm:ss"
          size="small"
          class="sch-date"
        />
      </el-form-item>

      <el-form-item label="并发策略">
        <el-radio-group v-model="form.concurrency">
          <el-radio-button label="sequential">串行（跳过本次）</el-radio-button>
          <el-radio-button label="ignore">忽略新触发</el-radio-button>
          <el-radio-button label="run_now">立即重入</el-radio-button>
        </el-radio-group>
      </el-form-item>

      <el-form-item label="超时 / 重试">
        <div class="sch-mini-row">
          <span class="sch-lbl">超时</span>
          <el-input-number v-model="form.timeoutMin" :min="1" :max="1440" size="small" />
          <span class="sch-unit">分钟</span>
          <span class="sch-lbl">重试</span>
          <el-input-number v-model="form.retryCount" :min="0" :max="10" size="small" />
          <span class="sch-unit">次</span>
        </div>
      </el-form-item>

      <el-form-item label="告警邮箱">
        <el-input
          v-model="form.notifyEmail"
          placeholder="多个邮箱用逗号分隔，留空=不发告警"
          size="small"
        />
      </el-form-item>

      <el-form-item label="备注">
        <el-input
          v-model="form.remark"
          type="textarea"
          :rows="2"
          placeholder="定时执行说明（可选）"
          size="small"
        />
      </el-form-item>

    </el-form>

    <template #footer>
      <div class="sch-footer">
        <el-button size="small" @click="visible = false">取消</el-button>
        <el-button size="small" type="primary" @click="handleSave">保存配置</el-button>
      </div>
    </template>
  </el-dialog>
</template>

<style scoped>
.sch-subtitle {
  padding: 8px 12px;
  background: #f2fbfb;
  border-radius: 5px;
  font-size: 12.5px;
  color: #475069;
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 14px;
}
.sch-subtitle b { font-weight: 600; color: #2b9097; }
.sch-enabled { color: #67c23a; font-size: 12px; }
.sch-disabled { color: #909399; font-size: 12px; }

.sch-cycle { display: flex; flex-wrap: wrap; gap: 4px; }
.sch-cron-row { display: flex; gap: 6px; width: 100%; }
.sch-cron-input { flex: 1; }
.sch-cron-hint {
  margin-top: 4px;
  font-size: 11px;
  color: #909399;
  font-family: monospace;
}
.sch-cron-hint.error { color: #f56c6c; }

.sch-date { width: 180px; }
.sch-to { margin: 0 6px; color: #909399; font-size: 12px; }

.sch-mini-row {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: #606266;
}
.sch-lbl { color: #909399; margin-left: 8px; }
.sch-unit { color: #909399; }
</style>
