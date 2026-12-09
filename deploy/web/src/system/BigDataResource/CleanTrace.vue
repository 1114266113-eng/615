<script setup lang="ts">
import { computed, ref } from 'vue'
import { ElSteps, ElStep, ElTable, ElTableColumn, ElDescriptions, ElDescriptionsItem, ElTag, ElTabs, ElTabPane, ElSelect, ElOption, ElCard, ElEmpty, ElBadge } from 'element-plus'

// ========== 类型定义 ==========
type NodeType = 'source' | 'dedup' | 'transform' | 'anomalyDetect' | 'sink'

const NODE_META: Record<NodeType, { label: string; color: string; typeLabel: string; desc: string }> = {
  source:        { label: '数据源加载',   color: '#409EFF', typeLabel: '数据源加载',  desc: '从源端拉取原始数据集' },
  dedup:         { label: '去重',          color: '#67C23A', typeLabel: '去重清洗',    desc: '按主键字段去除重复记录' },
  transform:     { label: '格式转换',      color: '#9B59B6', typeLabel: '格式转换',    desc: '字段值规范化、替换或冗余存储' },
  anomalyDetect: { label: '异常检测',      color: '#E6A23C', typeLabel: '异常检测',    desc: '识别缺失值、异常值、格式不合规数据' },
  sink:          { label: '写入资料集',    color: '#909399', typeLabel: '结果落库',    desc: '清洗后数据写入新资料集' }
}

interface FieldMapping {
  field: string
  algorithm: string
  note: string
  mode: 'replace' | 'append'
}

interface AnomalyRecord {
  rowIndex: number          // 原始数据中的序号
  primaryKey: string        // 主键标识
  field: string             // 异常字段
  anomalyType: string       // 异常类型
  reason: string            // 异常原因描述
  sample: string            // 原始值
  expected: string          // 期望值
}

interface CleanNode {
  id: string
  name: string
  type: NodeType
  params: Record<string, any>
  inputRows: any[]
  outputRows: any[]
  // 清洗/转换/异常 特有字段
  fieldMappings?: FieldMapping[]
  dedupKey?: string
  dedupRemoved?: number
  anomalyRows?: AnomalyRecord[]
  anomalySummary?: { missing: number; outOfRange: number; formatError: number }
  // sink 特有
  sinkTable?: string
  sinkMode?: string
}

interface CleanBatch {
  id: string
  name: string
  status: '已完成' | '运行中' | '异常'
  startTime: string
  finishTime: string
  sourceName: string
  sinkName: string
  totalInput: number
  totalOutput: number
  nodeSequence: CleanNode[]
}

// ========== Mock 批次数据 ==========

const BATCH_A: CleanBatch = {
  id: 'B20261125-001',
  name: '公司OA人员主数据清洗',
  status: '已完成',
  startTime: '2026-11-25 02:00:15',
  finishTime: '2026-11-25 02:03:48',
  sourceName: 'oa_db.employee',
  sinkName: 'dim_employee_clean',
  totalInput: 10,
  totalOutput: 7,
  nodeSequence: [] as CleanNode[]
}

const BATCH_B: CleanBatch = {
  id: 'B20261125-002',
  name: '装备试验数据清洗',
  status: '已完成',
  startTime: '2026-11-25 03:10:00',
  finishTime: '2026-11-25 03:11:52',
  sourceName: 'equip_db.test_record',
  sinkName: 'ods_equip_test_clean',
  totalInput: 8,
  totalOutput: 6,
  nodeSequence: [] as CleanNode[]
}

const BATCH_C: CleanBatch = {
  id: 'B20261125-003',
  name: '气象接口数据格式转换',
  status: '运行中',
  startTime: '2026-11-25 09:12:00',
  finishTime: '-',
  sourceName: 'http://api.weather/v2/hourly',
  sinkName: 'ods_weather_hourly_clean',
  totalInput: 12,
  totalOutput: 0,
  nodeSequence: [] as CleanNode[]
}

// ---- 批次 A：OA人员（完整5节点链路） ----
const A_RAW_ROWS = [
  { emp_no: 'E001', name: '张三',  phone: '1381234567',   email: 'zhang@OA.com',       age: 32,   dept: '研发' },
  { emp_no: 'E002', name: '李四',  phone: '139-9876-5432', email: '李SI@oa.cn',        age: 28,   dept: '市场' },
  { emp_no: 'E001', name: '张三',  phone: '1381234567',   email: 'zhang@OA.com',       age: 32,   dept: '研发' },   // 重复
  { emp_no: 'E003', name: '王五',  phone: '1370000111',   email: '',                    age: 45,   dept: '运营' },
  { emp_no: 'E004', name: '赵六',  phone: '1368888777',   email: 'zhao@oa.cn',          age: 9999, dept: '人力' },   // age 异常
  { emp_no: 'E005', name: '孙七',  phone: '1351111222',   email: 'sun.qi@OA.COM',       age: 25,   dept: '研发' },
  { emp_no: 'E006', name: '周八',  phone: '1343333444',   email: 'zhou@OA.cn',          age: 29,   dept: '市场' },
  { emp_no: 'E007', name: '吴九',  phone: '1335555666',   email: '',                    age: 31,   dept: '运营' },   // email 缺失
  { emp_no: 'E008', name: '郑十',  phone: '1327777888',   email: 'zheng@oa.cn',         age: 27,   dept: '研发' },
  { emp_no: 'E009', name: '陈百',  phone: '1319999000',   email: 'chen@OA.COM',         age: 33,   dept: '人力' }
]
const A_DEDUP_ROWS = A_RAW_ROWS.filter((r, i, arr) => arr.findIndex(x => x.emp_no === r.emp_no) === i).map(r => ({ ...r }))
const A_TRANSFORM_ROWS = A_DEDUP_ROWS.map(r => ({
  ...r,
  phone: r.phone.replace(/-/g, '').replace(/^(\d{3})(\d{4})(\d{4})$/, '$1-$2-$3'),
  cleaned_phone: r.phone.replace(/-/g, '').replace(/^(\d{3})(\d{4})(\d{4})$/, '$1-$2-$3'),
  email: r.email.trim().toLowerCase(),
  cleaned_email: r.email.trim().toLowerCase()
}))
// 异常检测：email 为空 或 age>100
const A_ANOMALY_ROWS: AnomalyRecord[] = []
A_TRANSFORM_ROWS.forEach((r, i) => {
  if (!r.email) {
    A_ANOMALY_ROWS.push({
      rowIndex: i, primaryKey: r.emp_no, field: 'email',
      anomalyType: '缺失值', reason: '关键联系字段为空，无法用于通知/汇总',
      sample: '(空)', expected: '非空邮箱地址'
    })
  }
  if (r.age > 100) {
    A_ANOMALY_ROWS.push({
      rowIndex: i, primaryKey: r.emp_no, field: 'age',
      anomalyType: '值域异常', reason: '员工年龄超出合理范围（18-70），疑似脏数据',
      sample: String(r.age), expected: '18-70'
    })
  }
})
const A_ANOMALY_IDX = new Set(A_ANOMALY_ROWS.map(a => a.rowIndex))
const A_SINK_ROWS = A_TRANSFORM_ROWS.filter((_, i) => !A_ANOMALY_IDX.has(i))

BATCH_A.nodeSequence = [
  {
    id: 'a_src', name: 'OA人员数据源', type: 'source',
    params: { 连接: 'oa_db', 表: 'employee', 读取方式: '全量快照', 过滤条件: 'status=active AND updated_at>=2026-11-25', 记录数: 10 },
    inputRows: [],
    outputRows: A_RAW_ROWS
  },
  {
    id: 'a_dedup', name: '按员工编号去重', type: 'dedup',
    params: { 去重策略: '主键字段', 主键字段: 'emp_no', 保留策略: '保留首条', 重复数: 1 },
    inputRows: A_RAW_ROWS,
    outputRows: A_DEDUP_ROWS,
    dedupKey: 'emp_no', dedupRemoved: 1,
    fieldMappings: [{ field: 'emp_no', algorithm: '去重校验', note: '相同 emp_no 视为同一条记录', mode: 'replace' }]
  },
  {
    id: 'a_transform', name: '联系方式格式规范化', type: 'transform',
    params: { 转换字段: 2, 冗余存储: '开启', 覆盖写入: '未开启' },
    inputRows: A_DEDUP_ROWS,
    outputRows: A_TRANSFORM_ROWS,
    fieldMappings: [
      { field: 'phone', algorithm: '手机号标准化 + 横杠分隔', note: '11 位手机号统一格式为 xxx-xxxx-xxxx', mode: 'replace' },
      { field: 'cleaned_phone', algorithm: '新增冗余字段', note: '与 phone 同值，便于下游消费', mode: 'append' },
      { field: 'email', algorithm: '小写化 + 去空格', note: '统一转为小写并清除前后空格', mode: 'replace' },
      { field: 'cleaned_email', algorithm: '新增冗余字段', note: '与 email 同值，便于下游消费', mode: 'append' }
    ]
  },
  {
    id: 'a_anomaly', name: '关键字段异常检测', type: 'anomalyDetect',
    params: { 规则数: 2, 检测字段: 'email,age', 异常记录: 3, 异常结果集: 'ods_anomaly_employee' },
    inputRows: A_TRANSFORM_ROWS,
    outputRows: A_TRANSFORM_ROWS,
    anomalyRows: A_ANOMALY_ROWS,
    anomalySummary: { missing: 2, outOfRange: 1, formatError: 0 },
    fieldMappings: [
      { field: 'email', algorithm: '非空校验', note: '关键联系字段不能为空', mode: 'replace' },
      { field: 'age', algorithm: '值域约束', note: '员工年龄应在 18-70 范围内', mode: 'replace' }
    ]
  },
  {
    id: 'a_sink', name: '写入清洗结果资料集', type: 'sink',
    params: { 目标资料集: 'dim_employee_clean', 写入模式: 'INSERT OVERWRITE', 异常数据去向: 'ods_anomaly_employee' },
    inputRows: A_TRANSFORM_ROWS,
    outputRows: A_SINK_ROWS,
    sinkTable: 'dim_employee_clean', sinkMode: 'INSERT OVERWRITE'
  }
]

// ---- 批次 B：装备试验（简化 4 节点，无 transform） ----
const B_RAW_ROWS = [
  { test_id: 'T20261125-01', device: '装备-001', voltage: 220.5, current: 10.2,  pressure: 101.3, temperature: 28.4, status: '正常' },
  { test_id: 'T20261125-02', device: '装备-001', voltage: 220.5, current: 10.2,  pressure: 101.3, temperature: 28.4, status: '正常' },   // 重复
  { test_id: 'T20261125-03', device: '装备-002', voltage: 219.8, current: 10.5,  pressure: 100.8, temperature: 27.9, status: '正常' },
  { test_id: 'T20261125-04', device: '装备-003', voltage: 999.9, current: 11.1, pressure: 102.0, temperature: 30.1, status: '正常' },   // voltage 异常
  { test_id: 'T20261125-05', device: '装备-002', voltage: 220.2, current: 10.3,  pressure: 101.5, temperature: 28.1, status: '正常' },
  { test_id: 'T20261125-06', device: '装备-004', voltage: 218.5, current: 9.8,   pressure: 100.2, temperature: 29.5, status: '正常' },
  { test_id: 'T20261125-07', device: '装备-001', voltage: 221.0, current: 10.4,  pressure: 101.1, temperature: 28.0, status: '正常' },
  { test_id: 'T20261125-08', device: '装备-005', voltage: 220.0, current: 10.0,  pressure: 101.0, temperature: -500.0, status: '正常' }  // temp 异常
]
const B_DEDUP_ROWS = B_RAW_ROWS.filter((r, i, arr) => arr.findIndex(x => x.test_id === r.test_id) === i).map(r => ({ ...r }))
const B_ANOMALY_ROWS: AnomalyRecord[] = []
B_DEDUP_ROWS.forEach((r, i) => {
  if (r.voltage > 380) {
    B_ANOMALY_ROWS.push({ rowIndex: i, primaryKey: r.test_id, field: 'voltage', anomalyType: '值域异常', reason: '电压超出安全阈值（>380V），疑似传感器故障', sample: String(r.voltage), expected: '<= 380' })
  }
  if (r.temperature < -50 || r.temperature > 200) {
    B_ANOMALY_ROWS.push({ rowIndex: i, primaryKey: r.test_id, field: 'temperature', anomalyType: '值域异常', reason: '温度超出合理测量范围，疑似传感器故障', sample: String(r.temperature), expected: '-50 ~ 200' })
  }
})
const B_ANOMALY_IDX = new Set(B_ANOMALY_ROWS.map(a => a.rowIndex))
const B_SINK_ROWS = B_DEDUP_ROWS.filter((_, i) => !B_ANOMALY_IDX.has(i))

BATCH_B.nodeSequence = [
  { id: 'b_src', name: '装备试验数据源', type: 'source',
    params: { 连接: 'equip_db', 表: 'test_record', 读取方式: '增量', 记录数: 8 },
    inputRows: [], outputRows: B_RAW_ROWS },
  { id: 'b_dedup', name: '按试验编号去重', type: 'dedup',
    params: { 主键字段: 'test_id', 保留策略: '保留首条', 重复数: 1 },
    inputRows: B_RAW_ROWS, outputRows: B_DEDUP_ROWS, dedupKey: 'test_id', dedupRemoved: 1,
    fieldMappings: [{ field: 'test_id', algorithm: '去重校验', note: '相同 test_id 视为同一条记录', mode: 'replace' }] },
  { id: 'b_anomaly', name: '传感器数值异常检测', type: 'anomalyDetect',
    params: { 规则数: 2, 检测字段: 'voltage,temperature', 异常记录: 2, 异常结果集: 'ods_anomaly_equip' },
    inputRows: B_DEDUP_ROWS, outputRows: B_DEDUP_ROWS, anomalyRows: B_ANOMALY_ROWS,
    anomalySummary: { missing: 0, outOfRange: 2, formatError: 0 },
    fieldMappings: [
      { field: 'voltage', algorithm: '安全阈值校验', note: '正常范围 <= 380V', mode: 'replace' },
      { field: 'temperature', algorithm: '测量范围校验', note: '正常范围 -50 ~ 200', mode: 'replace' }
    ] },
  { id: 'b_sink', name: '写入清洗结果资料集', type: 'sink',
    params: { 目标资料集: 'ods_equip_test_clean', 写入模式: 'APPEND', 异常数据去向: 'ods_anomaly_equip' },
    inputRows: B_DEDUP_ROWS, outputRows: B_SINK_ROWS, sinkTable: 'ods_equip_test_clean', sinkMode: 'APPEND' }
]

// ---- 批次 C：气象接口（简化 3 节点，无 dedup/anomalyDetect） ----
const C_RAW_ROWS = [
  { time: '2026-11-25T09:00', city: '北京',   temp: '2.5',   humidity: '45',  wind: 'NE',   wind_speed: '3.2', pressure: '1025', visibility: 'Good',  raw_update: '2026-11-25T09:05:01+08:00' },
  { time: '2026-11-25T09:00', city: '上海',   temp: '12.3',  humidity: '78',  wind: 'SE',   wind_speed: '4.5', pressure: '1018', visibility: 'Good',  raw_update: '2026-11-25T09:05:02+08:00' },
  { time: '2026-11-25T09:00', city: '广州',   temp: '25.8',  humidity: '82',  wind: 'S',    wind_speed: '2.1', pressure: '1015', visibility: 'Fair',  raw_update: '2026-11-25T09:05:03+08:00' },
  { time: '2026-11-25T09:00', city: '成都',   temp: '8.1',   humidity: '70',  wind: 'N',    wind_speed: '1.5', pressure: '1022', visibility: 'Good',  raw_update: '2026-11-25T09:05:04+08:00' },
  { time: '2026-11-25T09:00', city: '西安',   temp: '5.2',   humidity: '55',  wind: 'NW',   wind_speed: '3.8', pressure: '1030', visibility: 'Clear', raw_update: '2026-11-25T09:05:05+08:00' },
  { time: '2026-11-25T09:00', city: '深圳',   temp: '26.5',  humidity: '85',  wind: 'S',    wind_speed: '5.2', pressure: '1014', visibility: 'Fair',  raw_update: '2026-11-25T09:05:06+08:00' },
  { time: '2026-11-25T10:00', city: '北京',   temp: '3.1',   humidity: '42',  wind: 'NE',   wind_speed: '3.5', pressure: '1025', visibility: 'Good',  raw_update: '2026-11-25T10:05:01+08:00' },
  { time: '2026-11-25T10:00', city: '上海',   temp: '12.8',  humidity: '76',  wind: 'SE',   wind_speed: '4.0', pressure: '1018', visibility: 'Good',  raw_update: '2026-11-25T10:05:02+08:00' },
  { time: '2026-11-25T10:00', city: '广州',   temp: '26.2',  humidity: '80',  wind: 'S',    wind_speed: '2.5', pressure: '1015', visibility: 'Fair',  raw_update: '2026-11-25T10:05:03+08:00' },
  { time: '2026-11-25T10:00', city: '成都',   temp: '8.5',   humidity: '68',  wind: 'N',    wind_speed: '1.8', pressure: '1022', visibility: 'Good',  raw_update: '2026-11-25T10:05:04+08:00' },
  { time: '2026-11-25T10:00', city: '西安',   temp: '5.8',   humidity: '52',  wind: 'NW',   wind_speed: '4.1', pressure: '1030', visibility: 'Clear', raw_update: '2026-11-25T10:05:05+08:00' },
  { time: '2026-11-25T10:00', city: '深圳',   temp: '26.8',  humidity: '84',  wind: 'S',    wind_speed: '4.9', pressure: '1014', visibility: 'Fair',  raw_update: '2026-11-25T10:05:06+08:00' }
]
const C_TRANSFORM_ROWS = C_RAW_ROWS.map(r => ({
  city: r.city,
  observe_time: r.time.replace('T', ' '),
  temperature: parseFloat(r.temp),
  humidity_pct: parseInt(r.humidity, 10),
  wind_direction: r.wind,
  wind_speed_ms: parseFloat(r.wind_speed),
  pressure_hpa: parseInt(r.pressure, 10),
  visibility_level: r.visibility,
  is_daytime: new Date(r.time + 'T12:00:00').getHours() >= 6 && new Date(r.time + 'T12:00:00').getHours() < 18,
  source_updated_at: r.raw_update.replace('+08:00', '')
}))

BATCH_C.nodeSequence = [
  { id: 'c_src', name: '气象接口数据源', type: 'source',
    params: { 接口: 'http://api.weather/v2/hourly', 拉取频率: '每小时', 城市数: 6, 记录数: 12 },
    inputRows: [], outputRows: C_RAW_ROWS },
  { id: 'c_transform', name: '字段规范化与冗余', type: 'transform',
    params: { 转换字段: 10, 冗余存储: '开启', 覆盖写入: '开启' },
    inputRows: C_RAW_ROWS, outputRows: C_TRANSFORM_ROWS,
    fieldMappings: [
      { field: 'observe_time', algorithm: 'ISO8601 → datetime', note: 'T 替换为空格，统一时间格式', mode: 'replace' },
      { field: 'temperature', algorithm: '字符串 → 数值', note: 'temp 字段由字符串解析为 float', mode: 'replace' },
      { field: 'humidity_pct', algorithm: '字符串 → 整数', note: 'humidity 转为整数百分比', mode: 'replace' },
      { field: 'is_daytime', algorithm: '派生字段', note: '根据时间判断是否为白天', mode: 'append' },
      { field: 'source_updated_at', algorithm: '时区标识去除', note: '去除 +08:00 时区后缀便于查询', mode: 'replace' }
    ] },
  { id: 'c_sink', name: '写入规范化资料集', type: 'sink',
    params: { 目标资料集: 'ods_weather_hourly_clean', 写入模式: 'APPEND PARTITION', 分区键: 'observe_time' },
    inputRows: C_TRANSFORM_ROWS, outputRows: C_TRANSFORM_ROWS, sinkTable: 'ods_weather_hourly_clean', sinkMode: 'APPEND PARTITION' }
]

const batches: CleanBatch[] = [BATCH_A, BATCH_B, BATCH_C]

// ========== 页面状态 ==========
const currentBatchId = ref<string>(BATCH_A.id)
const currentNodeIdx = ref<number>(1) // 默认选中去重节点（batch A 的第 2 个节点）
const rightTab = ref<string>('result') // 异常检测节点右栏 tab：异常结果集 / 原始异常数据

const currentBatch = computed(() => batches.find(b => b.id === currentBatchId.value) || batches[0])
const nodeSequence = computed(() => currentBatch.value.nodeSequence)
const currentNode = computed(() => nodeSequence.value[currentNodeIdx.value] || nodeSequence.value[0])
const selectedNodeMeta = computed(() => NODE_META[currentNode.value.type])

// 切换批次时，重置节点到第一个
function onBatchChange(id: string) {
  currentBatchId.value = id
  currentNodeIdx.value = 0
}
function onStepChange(idx: number) { currentNodeIdx.value = idx }

// 状态 tag 颜色
function statusTagType(s: CleanBatch['status']) {
  if (s === '已完成') return 'success'
  if (s === '运行中') return 'warning'
  return 'danger'
}

// 动态左栏标题：展示当前节点的输入数据（= 上一步 output）
const LEFT_TITLE = computed(() => {
  if (currentNode.value.type === 'source') return '数据源原始数据'
  // 去重/转换/异常节点 → 显示进入当前节点前的数据
  const prev = currentNodeIdx.value > 0 ? nodeSequence.value[currentNodeIdx.value - 1] : null
  if (currentNode.value.type === 'dedup') return `去重前原始数据（来自「${prev?.name || '数据源'}」）`
  if (currentNode.value.type === 'transform') return `格式转换前数据（来自「${prev?.name || '去重'}」）`
  if (currentNode.value.type === 'anomalyDetect') return `异常检测前数据（来自「${prev?.name || '格式转换'}」）`
  if (currentNode.value.type === 'sink') return `写入前数据（来自「${prev?.name || '异常检测'}」）`
  return '上一节点产出数据'
})

const RIGHT_TITLE = computed(() => {
  const t = currentNode.value.type
  if (t === 'source') return '数据源原始数据（数据源节点产出）'
  if (t === 'dedup') return `去重后数据（${currentNode.value.dedupRemoved} 条重复已移除）`
  if (t === 'transform') return '格式转换后数据（含替换与冗余字段）'
  if (t === 'anomalyDetect') return '异常检测结果（分 tab 查看异常结果集 vs 原始异常数据）'
  if (t === 'sink') return `清洗结果（写入 ${currentNode.value.sinkTable || '目标资料集'}）`
  return '当前节点产出'
})

// 根据节点产出数据的字段动态推断列（排除系统字段如 rowIndex）
function inferColumns(rows: any[]): string[] {
  if (!rows || rows.length === 0) return []
  const first = rows[0]
  return Object.keys(first).filter(k => k !== 'rowIndex')
}
</script>

<template>
  <div class="clean-trace-page p-5">
    <!-- 批次选择 -->
    <ElCard class="mb-4" shadow="never">
      <template #header>
        <div class="flex items-center justify-between">
          <div class="text-base font-semibold text-slate-800">清洗批次</div>
          <ElSelect v-model="currentBatchId" style="width: 380px" @change="onBatchChange">
            <ElOption v-for="b in batches" :key="b.id" :label="`${b.name}（${b.id}）`" :value="b.id" />
          </ElSelect>
        </div>
      </template>
      <div class="batch-info grid grid-cols-5 gap-6 text-sm text-slate-700">
        <div>
          <div class="text-xs text-slate-400 mb-1">批次编号</div>
          <div class="font-mono text-slate-800">{{ currentBatch.id }}</div>
        </div>
        <div>
          <div class="text-xs text-slate-400 mb-1">运行状态</div>
          <div><ElTag :type="statusTagType(currentBatch.status)" effect="light">{{ currentBatch.status }}</ElTag></div>
        </div>
        <div>
          <div class="text-xs text-slate-400 mb-1">开始时间 / 结束时间</div>
          <div class="text-slate-800">{{ currentBatch.startTime }} → {{ currentBatch.finishTime }}</div>
        </div>
        <div>
          <div class="text-xs text-slate-400 mb-1">数据源 → 目标资料集</div>
          <div class="text-slate-800 truncate" :title="`${currentBatch.sourceName} → ${currentBatch.sinkName}`">{{ currentBatch.sourceName }} → {{ currentBatch.sinkName }}</div>
        </div>
        <div>
          <div class="text-xs text-slate-400 mb-1">输入 / 输出记录数</div>
          <div class="text-slate-800">{{ currentBatch.totalInput }} → <span class="text-emerald-600 font-medium">{{ currentBatch.totalOutput }}</span></div>
        </div>
      </div>
    </ElCard>

    <!-- 流程编排节点链 -->
    <ElCard class="mb-4" shadow="never">
      <template #header>
        <div class="text-base font-semibold text-slate-800">流程编排 · 处理实例</div>
      </template>
      <ElSteps :active="currentNodeIdx" :process-status="'process'" align-center @change="onStepChange">
        <ElStep v-for="(node, idx) in nodeSequence" :key="node.id" :title="node.name" :status="idx === currentNodeIdx ? 'process' : (idx < currentNodeIdx ? 'finish' : 'wait')">
          <template #icon>
            <div
              class="step-node flex items-center justify-center rounded-full text-white text-sm font-bold cursor-pointer transition-transform hover:scale-110"
              :style="{ width: '36px', height: '36px', background: NODE_META[node.type].color, boxShadow: idx === currentNodeIdx ? `0 0 0 4px ${NODE_META[node.type].color}33` : 'none' }"
            >
              {{ ['①','②','③','④','⑤','⑥','⑦','⑧'][idx] }}
            </div>
          </template>
          <template #title>
            <div class="step-label text-center">
              <div class="text-sm font-semibold text-slate-800">{{ node.name }}</div>
              <ElTag size="small" effect="light" :color="NODE_META[node.type].color" :style="{ color: 'white', marginTop: '4px', fontSize: '11px' }">
                {{ NODE_META[node.type].typeLabel }}
              </ElTag>
            </div>
          </template>
        </ElStep>
      </ElSteps>
    </ElCard>

    <!-- 节点配置信息 -->
    <ElCard class="mb-4" shadow="never">
      <template #header>
        <div class="flex items-center gap-2">
          <span class="inline-block w-3 h-3 rounded-full" :style="{ background: selectedNodeMeta.color }" />
          <span class="text-base font-semibold text-slate-800">节点配置 · {{ currentNode.name }}</span>
          <ElTag size="small" effect="light" :color="selectedNodeMeta.color" :style="{ color: 'white' }">{{ selectedNodeMeta.typeLabel }}</ElTag>
        </div>
      </template>
      <ElDescriptions :column="3" border size="default">
        <ElDescriptionsItem v-for="(v, k) in currentNode.params" :key="k" :label="String(k)">
          <span v-if="Array.isArray(v)">{{ v.join(', ') }}</span>
          <span v-else class="font-mono text-slate-700">{{ v }}</span>
        </ElDescriptionsItem>
      </ElDescriptions>

      <!-- 字段映射表（去重/转换/异常检测节点特有） -->
      <div v-if="currentNode.fieldMappings && currentNode.fieldMappings.length" class="mt-4">
        <div class="text-sm font-semibold text-slate-700 mb-2">字段与算法</div>
        <ElTable :data="currentNode.fieldMappings" border size="small" :header-cell-style="{ background: '#F5F7FA' }">
          <ElTableColumn prop="field" label="字段" width="160">
            <template #default="{ row }">
              <span class="font-mono text-slate-800">{{ row.field }}</span>
              <ElTag v-if="row.mode === 'append'" size="small" type="info" style="margin-left: 6px">冗余</ElTag>
              <ElTag v-else size="small" type="primary" style="margin-left: 6px">替换</ElTag>
            </template>
          </ElTableColumn>
          <ElTableColumn prop="algorithm" label="算法/规则" min-width="220" />
          <ElTableColumn prop="note" label="说明" min-width="300" />
        </ElTable>
      </div>

      <!-- 异常检测汇总（异常节点特有） -->
      <div v-if="currentNode.anomalySummary" class="mt-4 flex gap-4">
        <ElBadge :value="currentNode.anomalySummary.missing" :hidden="currentNode.anomalySummary.missing === 0">
          <ElTag type="warning" effect="light">缺失值</ElTag>
        </ElBadge>
        <ElBadge :value="currentNode.anomalySummary.outOfRange" :hidden="currentNode.anomalySummary.outOfRange === 0">
          <ElTag type="danger" effect="light">值域异常</ElTag>
        </ElBadge>
        <ElBadge :value="currentNode.anomalySummary.formatError" :hidden="currentNode.anomalySummary.formatError === 0">
          <ElTag type="info" effect="light">格式不合规</ElTag>
        </ElBadge>
      </div>
    </ElCard>

    <!-- 三栏数据对比 -->
    <ElCard shadow="never">
      <template #header>
        <div class="text-base font-semibold text-slate-800">处理批次数据</div>
      </template>

      <!-- 异常检测节点：右栏 tab 切换 -->
      <template v-if="currentNode.type === 'anomalyDetect'">
        <div class="grid grid-cols-3 gap-3">
          <!-- 左：检测前数据 -->
          <div class="col-span-1 border border-slate-200 rounded-md overflow-hidden">
            <div class="px-3 py-2 bg-slate-50 text-xs font-semibold text-slate-600 border-b border-slate-200">{{ LEFT_TITLE }}</div>
            <div class="max-h-[520px] overflow-auto">
              <ElTable :data="currentNode.inputRows" border size="small" :header-cell-style="{ background: '#FAFAFA' }" style="border: none">
                <ElTableColumn v-for="col in inferColumns(currentNode.inputRows)" :key="col" :prop="col" :label="col" :min-width="120" show-overflow-tooltip />
              </ElTable>
            </div>
          </div>
          <!-- 中：字段与算法（重复展示，方便对齐） -->
          <div class="col-span-1 border border-slate-200 rounded-md overflow-hidden">
            <div class="px-3 py-2 bg-slate-50 text-xs font-semibold text-slate-600 border-b border-slate-200">字段与算法（当前节点）</div>
            <div class="max-h-[520px] overflow-auto">
              <ElTable :data="currentNode.fieldMappings || []" border size="small" :header-cell-style="{ background: '#FAFAFA' }" style="border: none">
                <ElTableColumn prop="field" label="字段" width="110"><template #default="{ row }"><span class="font-mono text-slate-700">{{ row.field }}</span></template></ElTableColumn>
                <ElTableColumn prop="algorithm" label="算法/规则" min-width="180" />
                <ElTableColumn prop="note" label="说明" min-width="200" />
              </ElTable>
              <div v-if="!(currentNode.fieldMappings && currentNode.fieldMappings.length)" class="p-6 text-center text-slate-400 text-sm"><ElEmpty description="当前节点无字段映射配置" :image-size="60" /></div>
            </div>
          </div>
          <!-- 右：异常 tab -->
          <div class="col-span-1 border border-slate-200 rounded-md overflow-hidden">
            <div class="px-3 py-2 bg-slate-50 border-b border-slate-200">
              <div class="text-xs font-semibold text-slate-600 mb-1">异常检测结果</div>
            </div>
            <ElTabs v-model="rightTab" tab-position="top" class="anomaly-tabs">
              <ElTabPane label="异常结果集" name="result">
                <ElTable :data="currentNode.anomalyRows || []" border size="small" :header-cell-style="{ background: '#FAFAFA' }" style="border: none">
                  <ElTableColumn prop="primaryKey" label="主键" width="90"><template #default="{ row }"><span class="font-mono text-red-600">{{ row.primaryKey }}</span></template></ElTableColumn>
                  <ElTableColumn prop="field" label="字段" width="100"><template #default="{ row }"><span class="font-mono text-slate-700">{{ row.field }}</span></template></ElTableColumn>
                  <ElTableColumn prop="anomalyType" label="异常类型" width="110">
                    <template #default="{ row }">
                      <ElTag size="small" :type="row.anomalyType === '缺失值' ? 'warning' : 'danger'" effect="light">{{ row.anomalyType }}</ElTag>
                    </template>
                  </ElTableColumn>
                  <ElTableColumn prop="sample" label="原始值" width="100"><template #default="{ row }"><span class="text-red-600 font-mono">{{ row.sample || '(空)' }}</span></template></ElTableColumn>
                  <ElTableColumn prop="expected" label="期望值" width="110" />
                  <ElTableColumn prop="reason" label="异常原因" min-width="220" show-overflow-tooltip />
                </ElTable>
                <div v-if="!(currentNode.anomalyRows && currentNode.anomalyRows.length)" class="p-6 text-center text-slate-400 text-sm"><ElEmpty description="未检出异常" :image-size="60" /></div>
              </ElTabPane>
              <ElTabPane label="原始异常数据" name="original">
                <ElTable :data="(currentNode.anomalyRows || []).map(a => currentNode.inputRows[a.rowIndex])" border size="small" :header-cell-style="{ background: '#FAFAFA' }" style="border: none">
                  <ElTableColumn v-for="col in inferColumns(currentNode.inputRows)" :key="col" :prop="col" :label="col" :min-width="120" show-overflow-tooltip>
                    <template #default="{ row }">
                      <span class="text-red-700">{{ row[col] }}</span>
                    </template>
                  </ElTableColumn>
                </ElTable>
                <div v-if="!(currentNode.anomalyRows && currentNode.anomalyRows.length)" class="p-6 text-center text-slate-400 text-sm"><ElEmpty description="未检出异常" :image-size="60" /></div>
              </ElTabPane>
            </ElTabs>
          </div>
        </div>
      </template>

      <!-- 常规节点：固定三栏表格 -->
      <template v-else>
        <div class="grid grid-cols-3 gap-3">
          <!-- 左：原始/上一节点产出 -->
          <div class="col-span-1 border border-slate-200 rounded-md overflow-hidden">
            <div class="px-3 py-2 bg-slate-50 text-xs font-semibold text-slate-600 border-b border-slate-200">{{ LEFT_TITLE }}</div>
            <div class="max-h-[520px] overflow-auto">
              <ElTable :data="currentNode.inputRows" border size="small" :header-cell-style="{ background: '#FAFAFA' }" style="border: none">
                <ElTableColumn v-for="col in inferColumns(currentNode.inputRows)" :key="col" :prop="col" :label="col" :min-width="120" show-overflow-tooltip />
              </ElTable>
              <div v-if="!currentNode.inputRows.length" class="p-6 text-center text-slate-400 text-sm"><ElEmpty description="数据源节点：无上游输入" :image-size="60" /></div>
            </div>
          </div>
          <!-- 中：字段与算法 -->
          <div class="col-span-1 border border-slate-200 rounded-md overflow-hidden">
            <div class="px-3 py-2 bg-slate-50 text-xs font-semibold text-slate-600 border-b border-slate-200">字段与算法（当前节点）</div>
            <div class="max-h-[520px] overflow-auto">
              <ElTable :data="currentNode.fieldMappings || []" border size="small" :header-cell-style="{ background: '#FAFAFA' }" style="border: none">
                <ElTableColumn prop="field" label="字段" width="110"><template #default="{ row }"><span class="font-mono text-slate-700">{{ row.field }}</span></template></ElTableColumn>
                <ElTableColumn prop="algorithm" label="算法/规则" min-width="180" />
                <ElTableColumn prop="mode" label="策略" width="80">
                  <template #default="{ row }">
                    <ElTag size="small" :type="row.mode === 'append' ? 'info' : 'primary'" effect="light">{{ row.mode === 'append' ? '冗余' : '替换' }}</ElTag>
                  </template>
                </ElTableColumn>
                <ElTableColumn prop="note" label="说明" min-width="180" show-overflow-tooltip />
              </ElTable>
              <div v-if="!(currentNode.fieldMappings && currentNode.fieldMappings.length)" class="p-6 text-center text-slate-400 text-sm"><ElEmpty description="当前节点无字段映射配置" :image-size="60" /></div>
            </div>
          </div>
          <!-- 右：当前节点产出 -->
          <div class="col-span-1 border border-slate-200 rounded-md overflow-hidden">
            <div class="px-3 py-2 bg-slate-50 text-xs font-semibold text-slate-600 border-b border-slate-200">{{ RIGHT_TITLE }}</div>
            <div class="max-h-[520px] overflow-auto">
              <ElTable :data="currentNode.outputRows" border size="small" :header-cell-style="{ background: '#FAFAFA' }" style="border: none">
                <ElTableColumn v-for="col in inferColumns(currentNode.outputRows)" :key="col" :prop="col" :label="col" :min-width="120" show-overflow-tooltip />
              </ElTable>
              <div v-if="!currentNode.outputRows.length" class="p-6 text-center text-slate-400 text-sm"><ElEmpty description="当前节点无产出" :image-size="60" /></div>
            </div>
          </div>
        </div>
      </template>
    </ElCard>
  </div>
</template>

<style scoped>
.clean-trace-page .step-node {
  pointer-events: auto;
  user-select: none;
}
.clean-trace-page .el-steps {
  padding: 12px 0 4px;
}
.clean-trace-page :deep(.el-step__head) {
  padding-inline: 0;
}
.clean-trace-page :deep(.el-step__title) {
  font-size: 13px;
}
.clean-trace-page .batch-info > div {
  padding: 4px 0;
}
.clean-trace-page .anomaly-tabs :deep(.el-tabs__item) {
  font-size: 12px;
}
</style>
