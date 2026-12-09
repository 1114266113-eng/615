/**
 * 应用的页面配置（招标 7.2.2.3.2 / 7.2.2.3.3）
 *
 * 组织方式：
 * 1. 引导步骤（1~N 步，每步挂载表单字段与业务说明），每个表单字段可指定作用域（全部区块 / 指定区块）；
 * 2. 结果页设置默认主数据集，各区块默认沿用主数据集（可按需跨表覆盖），并可多选组合分析计算方式（数据统计 / 算法模型 / 业务规则 / 文本处理）；
 * 3. 结果页支持以看板 / 接口 / 报告三种形态输出，并支持筛选与导出。
 */
import { APP_RUNTIME } from './appRuntime'

export const SOURCE_LABELS = {
  analytics: '数据统计',
  rules: '业务规则',
  model: '算法模型',
  text: '文本处理',
}

export const SOURCE_OPTIONS = [
  { value: 'analytics', label: '数据统计', hint: '基于数据集直接聚合统计与指标计算' },
  { value: 'model', label: '算法模型', hint: '调用已发布算法模型输出预测/评分结果' },
  { value: 'rules', label: '业务规则', hint: '执行业务规则集输出判定/预警明细' },
  { value: 'text', label: '文本处理', hint: '调用 NLP 能力输出抽取/分类/摘要结果' },
]

export const TEXT_CAPABILITIES = [
  { label: '文档解析与结构化', value: 'parse' },
  { label: '实体抽取与语义检索', value: 'entity' },
  { label: '文本分类与主题发现', value: 'classify' },
  { label: '翻译与安全审计', value: 'translate' },
]

const clone = (v) => (v == null ? v : JSON.parse(JSON.stringify(v)))

const toField = (f, slots = []) => {
  // 阈值类字段默认仅作用于风险/模式/预警类区块，示范“局部专用条件”；其余默认全局生效（空数组）
  let targetSlots = []
  if (f.key === 'threshold' && slots.length) {
    targetSlots = slots
      .filter((s) => ['overdue', 'pattern', 'change', 'risk'].some((k) => String(s.componentId || '').includes(k)))
      .map((s) => s.slotKey)
  }
  return {
    key: f.key,
    label: f.label,
    type: f.type,
    default: clone(f.default),
    options: clone(f.options || []),
    min: f.min,
    max: f.max,
    required: f.key === 'datasetId' || f.key === 'dateWindow',
    fromMetadata: f.type === 'metadata',
    targetSlots, // [] 表示对全部结果区块生效；非空表示仅作用于指定 slotKey
  }
}

/** 按组件语义推断区块默认启用的分析计算方式（支持多选组合，如模型+规则联用） */
export function inferSlotSource(slot, app, runtime = {}) {
  const compId = String(slot?.componentId || '')
  const modelId = runtime.modelId || ''
  if (compId.includes('overdue') || compId.includes('predict') || compId.includes('risk')) {
    return {
      sourceTypes: modelId ? ['model', 'rules'] : ['analytics', 'rules'],
      modelId: modelId || '',
      ruleIds: [],
      textCapability: '',
    }
  }
  if (compId.includes('pattern') || compId.includes('rule') || compId.includes('change')) {
    return {
      sourceTypes: ['analytics', 'rules'],
      modelId: '',
      ruleIds: [],
      textCapability: '',
    }
  }
  if (compId.includes('doc') || compId.includes('nlp') || compId.includes('text')) {
    return {
      sourceTypes: ['text'],
      modelId: '',
      ruleIds: [],
      textCapability: 'entity',
    }
  }
  return {
    sourceTypes: ['analytics'],
    modelId: '',
    ruleIds: [],
    textCapability: '',
  }
}

/** 确保每个结果页区块具备完整的多选分析方式绑定字段 */
export function normalizeSlotBinding(slot, app, runtime = {}) {
  if (!slot) return slot
  const inferred = inferSlotSource(slot, app, runtime)
  if (!Array.isArray(slot.sourceTypes) || !slot.sourceTypes.length) {
    slot.sourceTypes = slot.sourceType ? [slot.sourceType] : inferred.sourceTypes
  }
  if (slot.modelId === undefined) slot.modelId = inferred.modelId
  if (!Array.isArray(slot.ruleIds)) slot.ruleIds = inferred.ruleIds
  if (slot.textCapability === undefined) slot.textCapability = inferred.textCapability
  // 是否单独覆盖应用主数据集（false 表示默认沿用应用主数据集）
  if (slot.useCustomDataset === undefined) slot.useCustomDataset = false
  return slot
}

/** 按不同应用的真实业务复杂度，生成差异化的 1~3 个引导步骤（合计 2~4 步含结果页） */
export function buildBusinessSteps(fields = [], app = {}) {
  const appId = app?.id || ''
  const hasKey = (k) => fields.some((f) => f.key === k)
  const pick = (keys) => keys.filter(hasKey)

  if (appId === 'app_eng_review') {
    return [
      {
        title: '选择评审类型与影响域',
        desc: '限定本次要追踪的工程评审类型与变更波及专业范围。',
        fieldKeys: pick(['reviewTypes', 'impactScopes']),
        skippable: false,
      },
      {
        title: '设定超期红线与输出字段',
        desc: '调整评审超期天数下限、综合风险分阈值及台账输出字段（可跳过沿用默认基线）。',
        fieldKeys: pick(['reviewDaysLine', 'threshold', 'metadata']),
        skippable: true,
      },
      {
        title: '核对分析口径与数据范围',
        desc: '提交作业前确认本次扫描的数据范围与命中预估，避免误跑大批量历史评审单。',
        fieldKeys: [],
        skippable: true,
      },
    ]
  }

  if (appId === 'app_portal_ops') {
    return [
      {
        title: '选择门户模块与监测口径',
        desc: '一次性选择关注的研云门户模块、研发角色与周调用健康基线，直达效能分析结果页。',
        fieldKeys: fields.map((f) => f.key),
        skippable: false,
      },
    ]
  }

  if (appId === 'app_std_recommend') {
    return [
      {
        title: '选择研制阶段与专业域',
        desc: '选定当前所处研制阶段、专业域及相关度门槛，直接生成体系文件智能推荐清单。',
        fieldKeys: fields.map((f) => f.key),
        skippable: false,
      },
    ]
  }

  if (appId === 'app_rd_portrait') {
    return [
      {
        title: '圈选目标研发角色',
        desc: '选择需要开展行为画像分群的研发岗位与角色范围。',
        fieldKeys: pick(['unitRoles']),
        skippable: false,
      },
      {
        title: '设定活跃度与复用率门槛',
        desc: '配置周调用量与资源复用率下限，识别高频刚需单位与低活跃待推广单位。',
        fieldKeys: pick(['callsLine', 'reuseLine', 'metadata']),
        skippable: true,
      },
    ]
  }

  if (!fields.length) {
    return [{
      title: '设定分析条件',
      desc: `填写「${app?.name || '本应用'}」所需的业务筛选条件，系统将自动调用结果页各区块绑定的模型、规则与数据源产出结果。`,
      fieldKeys: [],
      skippable: false,
    }]
  }
  const scopeKeys = fields.filter((f) => f.type !== 'slider' && f.type !== 'metadata').map((f) => f.key)
  const paramKeys = fields.filter((f) => f.type === 'slider' || f.type === 'metadata').map((f) => f.key)

  if (scopeKeys.length && paramKeys.length) {
    return [
      {
        title: '选择分析范围',
        desc: '按业务维度筛选本次分析的数据范围与时间窗口，系统自动估算数据覆盖口径。',
        fieldKeys: scopeKeys,
        skippable: false,
      },
      {
        title: '确认阈值与输出口径',
        desc: '按需调整关注阈值与需要输出的元数据字段（可直接跳过，使用默认推荐口径）。',
        fieldKeys: paramKeys,
        skippable: true,
      },
    ]
  }
  return [{
    title: '填写分析条件',
    desc: '在表单中确认本次分析的业务条件，提交后自动计算并呈现结果页。',
    fieldKeys: fields.map((f) => f.key),
    skippable: false,
  }]
}

export function buildDefaultPageConfig(app, ctx = {}) {
  const runtime = APP_RUNTIME[app?.id] || {}
  const theme = ctx.theme || null
  const modelId = runtime.modelId || ''
  const slots = (theme?.slots || []).map((s) => normalizeSlotBinding(s, app, runtime))
  const fields = (runtime.filters || []).map((f) => toField(f, slots))
  const isTextApp = ['app_std_recommend', 'app_air_kb', 'app_doc_qa'].includes(app?.id)

  return {
    form: { fields },
    steps: buildBusinessSteps(fields, app),
    sources: {
      analytics: { datasetId: app?.datasetId || theme?.datasetId || runtime.datasetIds?.[0] || '' },
      rules: { ruleIds: [] },
      model: { modelId },
      text: { capability: isTextApp ? 'entity' : '' },
    },
    result: {
      templateId: theme?.templateId || '',
      slots,
      outputs: {
        dashboard: true,
        api: {
          enabled: true,
          path: `/api/apps/${app?.id || 'app'}/analyze`,
          auth: 'OAuth2 Client Credentials',
          sample: '',
        },
        report: {
          enabled: true,
          template: `${app?.name || '应用'} 分析报告`,
          exportable: true,
        },
      },
    },
  }
}

/** 该应用已接入的分析计算方式（汇总结果页各区块的多选配置） */
export function activeSourcesOf(config) {
  if (!config) return []
  const set = new Set()
  const slots = config.result?.slots || []
  if (slots.length) {
    slots.forEach((slot) => {
      const types = Array.isArray(slot.sourceTypes) && slot.sourceTypes.length
        ? slot.sourceTypes
        : (slot.sourceType ? [slot.sourceType] : ['analytics'])
      types.forEach((t) => {
        if (SOURCE_LABELS[t]) set.add(t)
      })
    })
  } else {
    const s = config.sources || {}
    if (s.analytics?.datasetId) set.add('analytics')
    if (s.rules?.ruleIds?.length) set.add('rules')
    if (s.model?.modelId) set.add('model')
    if (s.text?.capability) set.add('text')
  }
  return [...set]
}
