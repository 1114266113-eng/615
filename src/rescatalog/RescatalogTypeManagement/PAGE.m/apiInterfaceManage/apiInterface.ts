import request from '@/utils/http'

/**
 * 数据 API 接口管理 - 前端 API 层
 *
 * 后端约定：
 * - CRUD 走 dataId 数据驱动（SaveData.json / GridData.json / QueryDataForList.json）
 * - 取资料集 / 元数据复用 rescatalogType.ts 的 getRescatalogType / selectMetaDataByRescatalogId
 * - 测试运行 / 正式调用走业务构件 ApiComponent（POST /data/ApiComponent.json，
 *   请求体加 action 字段分发：action=test 测试 / action=invoke 正式调用）
 *
 * 后端未就绪时，置 USE_MOCK=true 走前端 mock 兜底，便于页面联调演示。
 */
const USE_MOCK = false

/* ============ 主表 BDST_API_INTERFACE ============ */
export function selectApiList(params: any) {
  if (USE_MOCK) return Promise.resolve(mockList)
  return request.get({
    url: `/data/GridData.json?dataId=ApiInterface.selectApiList`,
    params,
  })
}

export function selectApiById(api_id: string) {
  if (USE_MOCK) {
    return Promise.resolve(mockFull(api_id))
  }
  // 一个 dataId 只返回一个结果集，主表/字段/条件/IP 分别取，并行组装
  return Promise.all([
    request.get({ url: `/data/QueryDataForList.json?dataId=ApiInterface.selectApiById&api_id=${api_id}` }),
    request.get({ url: `/data/QueryDataForList.json?dataId=ApiInterface.selectFieldsByApiId&api_id=${api_id}` }),
    request.get({ url: `/data/QueryDataForList.json?dataId=ApiInterface.selectConditionsByApiId&api_id=${api_id}` }),
    request.get({ url: `/data/QueryDataForList.json?dataId=ApiInterface.selectIpsByApiId&api_id=${api_id}` }),
  ]).then(([main, fields, conditions, ips]: any[]) => {
    const mainArr = Array.isArray(main) ? main : main?.data || []
    return {
      main: mainArr[0] || null,
      fields: Array.isArray(fields) ? fields : fields?.data || [],
      conditions: Array.isArray(conditions) ? conditions : conditions?.data || [],
      ips: Array.isArray(ips) ? ips : ips?.data || [],
    }
  })
}

export function insertApi(data: any) {
  // 前端生成 api_id（项目约定：主键由前端产生，子表引用）
  const api_id = data.api_id || 'API_' + Date.now() + Math.floor(Math.random() * 1000)
  const payload = { ...data, api_id, creation_date: now(), last_updated_date: now() }
  if (USE_MOCK) {
    mockList.push({ ...mapMainToRow(payload), api_id, creation_date: now(), last_updated_date: now(), params: '' })
    return Promise.resolve({ api_id })
  }
  return request
    .post({ url: '/data/SaveData.json', data: { dataId: 'ApiInterface.insertApi', data: payload } })
    .then(() => ({ api_id }))
}

export function updateApi(data: any) {
  if (USE_MOCK) {
    const i = mockList.findIndex((r) => r.api_id === data.api_id)
    if (i > -1) mockList[i] = { ...mockList[i], ...mapMainToRow(data), last_updated_date: now() }
    return Promise.resolve({})
  }
  return request.post({
    url: '/data/SaveData.json',
    data: { dataId: 'ApiInterface.updateApi', data },
  })
}

export function deleteApi(api_id: string) {
  if (USE_MOCK) {
    const i = mockList.findIndex((r) => r.api_id === api_id)
    if (i > -1) mockList.splice(i, 1)
    return Promise.resolve({})
  }
  return request.post({
    url: '/data/SaveData.json',
    data: { dataId: 'ApiInterface.deleteApi', data: { api_id } },
  })
}

export function updateApiPublishState(api_id: string, publish_state: string) {
  if (USE_MOCK) {
    const r = mockList.find((r) => r.api_id === api_id)
    if (r) r.publish_state = publish_state
    return Promise.resolve({})
  }
  return request.post({
    url: '/data/SaveData.json',
    data: { dataId: 'ApiInterface.updateApiPublishState', data: { api_id, publish_state } },
  })
}

/* ============ 子表：字段 / 条件 / IP（先删后插） ============ */
export function deleteFieldsByApiId(api_id: string) {
  return request.post({
    url: '/data/SaveData.json',
    data: { dataId: 'ApiInterface.deleteFieldsByApiId', data: { api_id } },
  })
}
export function insertField(data: any) {
  return request.post({
    url: '/data/SaveData.json',
    data: { dataId: 'ApiInterface.insertField', data },
  })
}
export function deleteConditionsByApiId(api_id: string) {
  return request.post({
    url: '/data/SaveData.json',
    data: { dataId: 'ApiInterface.deleteConditionsByApiId', data: { api_id } },
  })
}
export function insertCondition(data: any) {
  return request.post({
    url: '/data/SaveData.json',
    data: { dataId: 'ApiInterface.insertCondition', data },
  })
}
export function deleteIpsByApiId(api_id: string) {
  return request.post({
    url: '/data/SaveData.json',
    data: { dataId: 'ApiInterface.deleteIpsByApiId', data: { api_id } },
  })
}
export function insertIp(data: any) {
  return request.post({
    url: '/data/SaveData.json',
    data: { dataId: 'ApiInterface.insertIp', data },
  })
}

/* ============ 批量保存（串行先删后插） ============ */
export async function saveApiFields(api_id: string, fields: any[]) {
  if (USE_MOCK) return Promise.resolve({})
  await deleteFieldsByApiId(api_id)
  for (let i = 0; i < fields.length; i++) {
    const field_id = 'FD_' + api_id + '_' + i
    await insertField({ ...fields[i], field_id, api_id, field_seq: i })
  }
}
export async function saveApiConditions(api_id: string, conditions: any[]) {
  if (USE_MOCK) return Promise.resolve({})
  await deleteConditionsByApiId(api_id)
  for (let i = 0; i < conditions.length; i++) {
    await insertCondition({ ...conditions[i], api_id })
  }
}
export async function saveApiIps(api_id: string, ips: string[]) {
  if (USE_MOCK) return Promise.resolve({})
  await deleteIpsByApiId(api_id)
  for (let i = 0; i < ips.length; i++) {
    const ip_id = 'IP_' + api_id + '_' + i
    await insertIp({ ip_id, api_id, ip_value: ips[i], creation_date: now() })
  }
}

/* ============ 一次性保存（主表 + 字段 + 条件 + IP，一个事务） ============ */
// 后端业务构件 ApiSaveComponent（POST /data/ApiSave.json），一个事务完成主表新增/更新 + 子表先删后批量插，
// 替代前端串行 N 次 SaveData 调用。mode: add/edit；api_id 为空时后端生成。
export function saveApiFull(payload: {
  mode: string
  api_id?: string
  main: any
  fields: any[]
  conditions: any[]
  ips: string[]
}) {
  if (USE_MOCK) return Promise.resolve({ api_id: payload.api_id || 'API_' + Date.now() })
  return request.post({ url: '/data/ApiSave.json', data: payload })
}

/* ============ 资料集（按数据源层 / 分类目录拿资料集列表） ============ */
// 后端 SQL：Rescatalog.selectRescatalog
//   - id='D'：取所有 DW 类型资料集（rescatalog_type IN ('03','04')）
//   - id=具体 type_id：按 bdst_catalog_type_rel.rescatalog_type_id 过滤
//   - belongto='A'/'B'/'C'/'D'：传资源目录根节点ID，按 bdst_rescatalog_type 的 belongto 父子链取该根节点及其全部子孙节点下的资料集
//     （A=ODS资源目录，B=DW资源目录；不要用 root_id 判断，历史数据里存在挂在 B 下但 root_id 写成 A 的目录）
//   - relational_only=1：仅取关系型数据库目标库（排除 Neo4j / ES 等）
export function selectRescatalogByType(id: string = '', relational_only = '1', belongto: string = '') {
  return request.get({
    url: `/data/QueryDataForList.json?dataId=Rescatalog.selectRescatalog`,
    params: { id, relational_only, belongto },
  })
}

/* ============ DW 库表清单 / 表字段 ============ */
// 后端构件 DwTableListComponent：直接查系统内置 DW 库（hkbdstdw 数据源），不走资料集注册表。
//   - 不传 table_name：返回表名 + 表备注
//   - 传 table_name：返回该表字段 + 字段备注
export function selectDwTables(table_name: string = '') {
  return request.post({
    url: '/data/DwTableList.json',
    data: { table_name },
  })
}

/* ============ DW 建表 ============ */
// 后端构件 DwTableCreateComponent：在系统内置 DW 库(hkbdstdw)建物理表。
// 建表前后端会先校验同名表，已存在则抛错中止（前端提示、保留填写内容）。
export function createDwTable(data: any) {
  return request.post({
    url: '/data/DwTableCreate.json',
    data,
  })
}

/* ============ DW 库表管理（列表 / 字段 / 删表 / 改表） ============ */
// 后端构件 DwTableManageComponent：请求体用 action 分发
//   - list：DW 库全部表（表名 / 表注释 / 行数 / 字段数）
//   - columns：单表字段（类型已归一化为下方下拉可选项，用于「修改」弹窗回填）
//   - drop：物理删表（表内已有数据时后端拒绝，前端只做前置提示）
//   - alter：改表（表注释 + 字段增删改；表内已有数据时后端拒绝）
export function selectDwTableList() {
  return request.post({
    url: '/data/DwTableManage.json',
    data: { action: 'list' },
  })
}

export function selectDwTableColumns(table_code: string) {
  return request.post({
    url: '/data/DwTableManage.json',
    data: { action: 'columns', table_code },
  })
}

export function dropDwTable(table_code: string) {
  return request.post({
    url: '/data/DwTableManage.json',
    data: { action: 'drop', table_code },
  })
}

export function alterDwTable(data: {
  table_code: string
  table_name: string
  fields: any[]
}) {
  return request.post({
    url: '/data/DwTableManage.json',
    data: { action: 'alter', ...data },
  })
}

/* ============ 任务 BDST_API_TASK ============ */
export function selectApiTasks(api_id: string) {
  if (USE_MOCK) return Promise.resolve([])
  return request.get({
    url: `/data/QueryDataForList.json?dataId=ApiInterface.selectApiTaskByApiId&api_id=${api_id}`,
  })
}

/* ============ 测试运行 / 正式调用（业务构件 ApiComponent，POST /data/ApiComponent.json） ============ */
// 后端为业务构件模式（与 ExcelImportParseComponent / ExcelImportSubmitComponent 同口径）：
// 单一端点 + action 字段分支 test / invoke；异常由平台框架统一封装为 HTTP 错误响应，前端 catch 处理。
export function runApiTest(spec: any) {
  if (USE_MOCK) return mockRunTest(spec)
  return request.post({ url: '/data/Api.json', data: { action: 'test', ...spec } })
}

export function invokeApi(api_id: string, params: any) {
  if (USE_MOCK) return mockInvoke(api_id, params)
  return request.post({ url: '/data/Api.json', data: { action: 'invoke', api_id, params } })
}

/* ============ 工具 ============ */
function now() {
  const d = new Date()
  const p = (n: number) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())} ${p(d.getHours())}:${p(d.getMinutes())}:${p(d.getSeconds())}`
}
function mapMainToRow(d: any) {
  return {
    api_name: d.api_name,
    data_layer: d.data_layer,
    table_code: d.table_code,
    table_remark: d.table_remark,
    api_url: d.api_url,
    http_method: d.http_method || 'POST',
    output_format: d.output_format || 'json',
    content_type: d.content_type || 'application/json',
    async_flag: d.async_flag || '00',
    page_flag: d.page_flag || '10',
    compress_flag: d.compress_flag || '00',
    publish_state: d.publish_state || '10',
  }
}

/* ============ Mock 数据（与 HTML 原型一致，开箱可演示） ============ */
export interface ApiRow {
  api_id: string
  api_name: string
  data_layer: string
  table_code: string
  table_remark: string
  api_url: string
  http_method: string
  output_format: string
  content_type: string
  async_flag: string
  page_flag: string
  compress_flag: string
  publish_state: string
  creation_date: string
  last_updated_date: string
  params: string
}

const mockList: ApiRow[] = [
  {
    api_id: 'API_demo_1',
    api_name: 'ODS 到款流水查询',
    data_layer: 'ODS',
    table_code: 'ods_payment',
    table_remark: '按日期范围查询到款流水明细',
    api_url: '/json/ApiComponent.json',
    http_method: 'POST',
    output_format: 'json',
    content_type: 'application/json',
    async_flag: '00',
    page_flag: '10',
    compress_flag: '00',
    publish_state: '20',
    creation_date: '2026-09-01 10:00:00',
    last_updated_date: '2026-09-01 10:00:00',
    params: 'start_date, end_date, channel',
  },
  {
    api_id: 'API_demo_2',
    api_name: 'DWD 支付明细宽表',
    data_layer: 'DW',
    table_code: 'dwd_payment_detail',
    table_remark: '支付明细宽表，供看板消费',
    api_url: '/json/ApiComponent.json',
    http_method: 'POST',
    output_format: 'xlsx',
    content_type: '.xlsx',
    async_flag: '10',
    page_flag: '10',
    compress_flag: '00',
    publish_state: '10',
    creation_date: '2026-09-02 11:00:00',
    last_updated_date: '2026-09-02 11:00:00',
    params: 'stat_date, channel_code',
  },
  {
    api_id: 'API_demo_3',
    api_name: 'DWS 用户订单日汇总',
    data_layer: 'DW',
    table_code: 'dws_user_order_1d',
    table_remark: '用户级日汇总，口径待确认',
    api_url: '/json/ApiComponent.json',
    http_method: 'POST',
    output_format: 'csv',
    content_type: 'text/csv',
    async_flag: '00',
    page_flag: '10',
    compress_flag: '00',
    publish_state: '30',
    creation_date: '2026-09-03 09:00:00',
    last_updated_date: '2026-09-03 09:00:00',
    params: 'stat_date',
  },
]

function mockFull(api_id: string) {
  const r = mockList.find((x) => x.api_id === api_id)
  if (!r) return null
  return {
    main: r,
    fields: mockFieldsMap[r.table_code] || [],
    conditions: [],
    ips: ['192.168.1.100', '10.0.0.0/8'],
  }
}

const mockFieldsMap: Record<string, any[]> = {
  ods_payment: [
    { field_id: 'f1', api_id: 'API_demo_1', field_name: 'pay_id', field_alias: '流水号', field_type: 'number', field_desc: '流水号', field_seq: 0 },
    { field_id: 'f2', api_id: 'API_demo_1', field_name: 'pay_time', field_alias: '到款时间', field_type: 'date', field_desc: '到款时间', field_seq: 1 },
    { field_id: 'f3', api_id: 'API_demo_1', field_name: 'amount', field_alias: '到款金额', field_type: 'number', field_desc: '到款金额', field_seq: 2 },
    { field_id: 'f4', api_id: 'API_demo_1', field_name: 'payer_name', field_alias: '付款方', field_type: 'string', field_desc: '付款方', field_seq: 3 },
  ],
  dwd_payment_detail: [
    { field_id: 'f5', api_id: 'API_demo_2', field_name: 'pay_id', field_alias: '流水号', field_type: 'number', field_desc: '流水号', field_seq: 0 },
    { field_id: 'f6', api_id: 'API_demo_2', field_name: 'stat_date', field_alias: '统计日期', field_type: 'date', field_desc: '统计日期', field_seq: 1 },
    { field_id: 'f7', api_id: 'API_demo_2', field_name: 'amount', field_alias: '金额', field_type: 'number', field_desc: '金额', field_seq: 2 },
  ],
  dws_user_order_1d: [
    { field_id: 'f8', api_id: 'API_demo_3', field_name: 'stat_date', field_alias: '统计日期', field_type: 'date', field_desc: '统计日期', field_seq: 0 },
    { field_id: 'f9', api_id: 'API_demo_3', field_name: 'user_id', field_alias: '用户ID', field_type: 'number', field_desc: '用户ID', field_seq: 1 },
  ],
}

/* Mock 测试运行：本地数据集匹配 where */
const mockDatasets: Record<string, any[]> = {
  ods_payment: [
    { pay_id: 10001, pay_time: '2026-01-15 10:23:00', amount: 128000, payer_name: '张三科技', contract_no: 'HT2026-001', channel: 'HK', status: '成功' },
    { pay_id: 10002, pay_time: '2026-02-03 15:01:00', amount: 86000, payer_name: '李四贸易', contract_no: 'HT2026-012', channel: 'HK', status: '成功' },
    { pay_id: 10003, pay_time: '2026-03-20 09:45:00', amount: 350000, payer_name: '王五实业', contract_no: 'HT2026-033', channel: 'BJ', status: '成功' },
    { pay_id: 10004, pay_time: '2026-04-11 14:30:00', amount: 52000, payer_name: 'HK Global Ltd', contract_no: 'HT2026-048', channel: 'HK', status: '成功' },
    { pay_id: 10005, pay_time: '2026-05-06 11:12:00', amount: 210000, payer_name: '赵六集团', contract_no: 'HT2026-055', channel: 'SH', status: '失败' },
    { pay_id: 10006, pay_time: '2026-05-18 16:05:00', amount: 98000, payer_name: 'HK Pacific', contract_no: 'HT2026-061', channel: 'HK', status: '成功' },
  ],
  dwd_payment_detail: [
    { pay_id: 10001, pay_time: '2026-01-15 10:23:00', stat_date: '2026-01-15', channel_code: 'HK', amount: 128000, payer_name: '张三科技' },
    { pay_id: 10002, pay_time: '2026-02-03 15:01:00', stat_date: '2026-02-03', channel_code: 'HK', amount: 86000, payer_name: '李四贸易' },
    { pay_id: 10003, pay_time: '2026-03-20 09:45:00', stat_date: '2026-03-20', channel_code: 'BJ', amount: 350000, payer_name: '王五实业' },
  ],
  dws_user_order_1d: [
    { stat_date: '2026-06-10', user_id: 101, order_cnt: 1, gmv: 1200 },
    { stat_date: '2026-06-10', user_id: 102, order_cnt: 1, gmv: 3400 },
    { stat_date: '2026-06-11', user_id: 103, order_cnt: 1, gmv: 890 },
  ],
}

function mockRunTest(spec: any) {
  return new Promise((resolve) => {
    setTimeout(() => {
      const dataset = mockDatasets[spec.table] || []
      let rows = dataset
      const where = spec.where
      if (where) {
        rows = rows.filter((r) => matchRow(r, where))
      }
      const fields = spec.fields || []
      rows = rows.map((r) => {
        const o: any = {}
        fields.forEach((k: string) => (o[k] = r[k]))
        return o
      })
      const usePage = spec.page
      const pageNo = usePage?.page_no || 1
      const pageSize = usePage?.page_size || 20
      const total = rows.length
      let paged = rows
      if (usePage) {
        paged = rows.slice((pageNo - 1) * pageSize, pageNo * pageSize)
      }
      if (spec.async) {
        resolve({
          code: 202,
          message: 'success',
          data: { task_id: 'TASK_' + Math.random().toString(36).slice(2, 10).toUpperCase(), status: 'RUNNING', progress: 0 },
          meta: { async: true },
        })
      } else {
        resolve({
          code: 200,
          message: 'success',
          data: { list: paged, total, page_no: pageNo, page_size: pageSize, has_next: usePage ? pageNo * pageSize < total : false },
          meta: { row_count: paged.length, format: spec.format },
        })
      }
    }, 420)
  })
}

function matchRow(row: any, where: any): boolean {
  if (!where) return true
  if (where.field && where.op) {
    return singleMatch(row, where.field, where.op, where.value)
  }
  const logic = (where.logic || 'AND').toUpperCase()
  const conds = where.conditions || []
  const res = conds.map((c: any) => {
    if (c.field && c.op) return singleMatch(row, c.field, c.op, c.value)
    return matchRow(row, c)
  })
  return logic === 'AND' ? res.every(Boolean) : res.some(Boolean)
}
function singleMatch(row: any, field: string, op: string, value: any): boolean {
  const rv = row[field]
  if (rv === undefined || rv === null) return false
  const r = String(rv)
  const v = String(value ?? '').trim()
  const toNum = (x: any) => {
    const n = parseFloat(String(x).replace(/,/g, ''))
    return isNaN(n) ? null : n
  }
  const rn = toNum(rv)
  const vn = toNum(v)
  switch (op) {
    case '=':
      return rn !== null && vn !== null ? rn === vn : r === v
    case '!=':
      return rn !== null && vn !== null ? rn !== vn : r !== v
    case '>':
      return rn !== null && vn !== null ? rn > vn : r > v
    case '<':
      return rn !== null && vn !== null ? rn < vn : r < v
    case '>=':
      return rn !== null && vn !== null ? rn >= vn : r >= v
    case '<=':
      return rn !== null && vn !== null ? rn <= vn : r <= v
    case 'LIKE': {
      const pat = v.replace(/%/g, '.*').replace(/_/g, '.')
      return new RegExp('^' + pat + '$', 'i').test(r)
    }
    case 'NOT LIKE': {
      const pat = v.replace(/%/g, '.*').replace(/_/g, '.')
      return !new RegExp('^' + pat + '$', 'i').test(r)
    }
    case 'IN':
      return v.split(/[,，]/).map((x) => x.trim()).includes(r)
    case 'NOT IN':
      return !v.split(/[,，]/).map((x) => x.trim()).includes(r)
    case 'BETWEEN': {
      const parts = v.split(/[~～]/).map((x) => x.trim())
      if (parts.length < 2) return true
      const lo = toNum(parts[0])
      const hi = toNum(parts[1])
      if (lo !== null && hi !== null && rn !== null) return rn >= lo && rn <= hi
      return r >= parts[0] && r <= parts[1]
    }
    default:
      return true
  }
}

function mockInvoke(_api_id: string, _params: any) {
  return Promise.resolve({ code: 200, message: 'success', data: { invoked: true, note: 'mock invoke' } })
}
