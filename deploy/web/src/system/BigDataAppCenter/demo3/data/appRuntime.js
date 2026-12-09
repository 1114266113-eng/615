/**
 * 应用运行态配置
 *
 * 招标 7.2.2.3.2：应用应支持以「表单页 / 步骤页 / 结果页」组织业务应用，用户按引导完成分析。
 * 因此引导式分析、结果页都是「某个应用内部」的结构，而不是与平台能力平行的独立菜单。
 * 数据域严格对齐一期机载研云信息化系统数据湖（研发过程、工程管理、知识文档、门户行为）。
 */

const TIME_WINDOW = {
  key: 'dateWindow',
  type: 'radio',
  label: '统计时间窗口',
  options: [
    { label: '近 3 个月', value: '近3个月' },
    { label: '近 6 个月', value: '近6个月' },
    { label: '近 12 个月', value: '近12个月' },
  ],
  default: '近12个月',
}

const metadataFilter = {
  key: 'metadata',
  type: 'metadata',
  label: '输出元数据字段',
}

export const APP_RUNTIME = {
  app_flight_rnd_quality: {
    domain: '飞控研制质量域',
    themeId: 'theme_flight_quality',
    datasetIds: ['ds_flight_rnd_quality'],
    modelId: 'mdl_rd_overdue_v2',
    ruleDomain: '研发过程管理域',
    resultLabel: '飞控研制试飞架次',
    filters: [
      {
        key: 'projects',
        type: 'checkbox',
        label: '航电型号',
        options: [
          { label: 'HUD-60', value: 'HUD-60' },
          { label: 'DAU-50', value: 'DAU-50' },
          { label: 'IMA-800', value: 'IMA-800' },
          { label: 'TMS-70', value: 'TMS-70' },
        ],
        default: ['HUD-60', 'DAU-50', 'IMA-800', 'TMS-70'],
      },
      {
        key: 'planNodes',
        type: 'checkbox',
        label: '计划节点',
        options: [
          { label: '验证', value: '验证' },
          { label: '鉴定', value: '鉴定' },
        ],
        default: ['验证', '鉴定'],
      },
      {
        key: 'cleanScenes',
        type: 'checkbox',
        label: '清洗场景',
        options: [
          { label: 'BASE（常规数据）', value: 'BASE' },
          { label: 'DEDUP（去重）', value: 'DEDUP' },
          { label: 'TRANSFORM（转换）', value: 'TRANSFORM' },
          { label: 'ANOMALY_DETECT（异常）', value: 'ANOMALY_DETECT' },
        ],
        default: ['BASE', 'DEDUP', 'TRANSFORM', 'ANOMALY_DETECT'],
      },
      TIME_WINDOW,
      metadataFilter,
    ],
  },
  app_rd_process: {
    domain: '研发过程管理域',
    themeId: 'theme_rd_process',
    datasetIds: ['ds_rd_proc_v1', 'ds_rd_proc_raw_v1', 'ds_rd_proc_anom_v1'],
    modelId: 'mdl_rd_overdue_v2',
    ruleDomain: '研发过程管理域',
    resultLabel: '高风险任务对象',
    filters: [
      {
        key: 'planNodes',
        type: 'checkbox',
        label: '计划节点',
        options: [
          { label: '方案', value: '方案' },
          { label: '初样', value: '初样' },
          { label: '详细设计', value: '详细设计' },
          { label: '试制', value: '试制' },
          { label: '验证', value: '验证' },
          { label: '鉴定', value: '鉴定' },
        ],
        default: ['方案', '初样', '详细设计', '试制', '验证', '鉴定'],
      },
      {
        key: 'taskTypes',
        type: 'checkbox',
        label: '任务类型',
        options: [
          { label: '设计', value: '设计' },
          { label: '仿真', value: '仿真' },
          { label: '试验', value: '试验' },
          { label: '评审', value: '评审' },
          { label: '文档', value: '文档' },
        ],
        default: ['设计', '仿真', '试验', '评审', '文档'],
      },
      TIME_WINDOW,
      { key: 'threshold', type: 'slider', label: '综合风险分阈值', min: 60, max: 90, default: 75 },
      metadataFilter,
    ],
  },

  app_eng_review: {
    domain: '工程管理域',
    themeId: 'theme_eng_review',
    datasetIds: ['ds_eng_review_v1'],
    modelId: 'mdl_eng_review_v1',
    ruleDomain: '工程管理域',
    resultLabel: '超期/未通过评审单',
    filters: [
      {
        key: 'reviewTypes',
        type: 'checkbox',
        label: '评审类型',
        options: [
          { label: '设计评审', value: '设计评审' },
          { label: '工艺评审', value: '工艺评审' },
          { label: '更改评审', value: '更改评审' },
          { label: '转阶段评审', value: '转阶段评审' },
        ],
        default: ['设计评审', '工艺评审', '更改评审', '转阶段评审'],
      },
      {
        key: 'impactScopes',
        type: 'checkbox',
        label: '变更影响域',
        options: [
          { label: '结构', value: '结构' },
          { label: '机载软件', value: '机载软件' },
          { label: '电子硬件', value: '电子硬件' },
          { label: '工艺文件', value: '工艺文件' },
        ],
        default: ['结构', '机载软件', '电子硬件', '工艺文件'],
      },
      { key: 'reviewDaysLine', type: 'slider', label: '评审时长下限（天）', min: 0, max: 30, default: 12 },
      { key: 'threshold', type: 'slider', label: '综合风险分阈值', min: 60, max: 95, default: 75 },
      metadataFilter,
    ],
  },

  app_portal_ops: {
    domain: '门户行为域',
    themeId: 'theme_portal_ops',
    datasetIds: ['ds_portal_log_v1'],
    modelId: 'mdl_portal_usage_v1',
    ruleDomain: '',
    resultLabel: '低活跃/待推广模块',
    filters: [
      {
        key: 'modules',
        type: 'checkbox',
        label: '门户模块',
        options: [
          { label: '需求与构型协同', value: '需求与构型协同' },
          { label: '研发过程管理', value: '研发过程管理' },
          { label: '知识文档库', value: '知识文档库' },
          { label: '仿真计算资源池', value: '仿真计算资源池' },
          { label: '工程评审与变更', value: '工程评审与变更' },
          { label: '试验数据管理', value: '试验数据管理' },
          { label: '培训与资质', value: '培训与资质' },
        ],
        default: ['需求与构型协同', '研发过程管理', '知识文档库', '仿真计算资源池', '工程评审与变更', '试验数据管理', '培训与资质'],
      },
      {
        key: 'roles',
        type: 'checkbox',
        label: '研发角色',
        options: [
          { label: '适航与系统研制', value: '适航与系统研制' },
          { label: '综合航电架构', value: '综合航电架构' },
          { label: '人机工效', value: '人机工效' },
          { label: '适航审查管理', value: '适航审查管理' },
          { label: '电源与作动研制', value: '电源与作动研制' },
        ],
        default: ['适航与系统研制', '综合航电架构', '人机工效', '适航审查管理', '电源与作动研制'],
      },
      { key: 'callsLine', type: 'slider', label: '周调用健康基线', min: 100, max: 3000, step: 50, default: 1000 },
      metadataFilter,
    ],
  },

  app_std_recommend: {
    domain: '知识文档域',
    themeId: '',
    datasetIds: ['ds_doc_kb_v1'],
    modelId: '',
    ruleDomain: '',
    resultLabel: '推荐体系文件',
    filters: [
      {
        key: 'stage',
        type: 'radio',
        label: '研制阶段',
        options: [
          { label: '开发阶段', value: '开发阶段' },
          { label: '验证阶段', value: '验证阶段' },
          { label: '批产阶段', value: '批产阶段' },
        ],
        default: '验证阶段',
      },
      {
        key: 'domains',
        type: 'checkbox',
        label: '专业域',
        options: [
          { label: '构型与基线', value: '构型与基线' },
          { label: '软件适航', value: '软件适航' },
          { label: '系统工程', value: '系统工程' },
          { label: '硬件适航', value: '硬件适航' },
          { label: '试验数据', value: '试验数据' },
        ],
        default: ['构型与基线', '软件适航', '系统工程', '硬件适航', '试验数据'],
      },
      { key: 'relevanceLine', type: 'slider', label: '相关度下限', min: 70, max: 99, default: 90 },
      metadataFilter,
    ],
  },

  app_air_kb: {
    domain: '知识文档域',
    themeId: '',
    datasetIds: ['ds_doc_kb_v1'],
    modelId: '',
    ruleDomain: '',
    resultLabel: '相似闭环案例',
    filters: [
      {
        key: 'clauses',
        type: 'checkbox',
        label: '适航条款',
        options: [
          { label: 'CCAR-25.1309', value: 'CCAR-25.1309' },
          { label: 'CCAR-25.1301', value: 'CCAR-25.1301' },
          { label: 'DO-178C', value: 'DO-178C' },
          { label: 'DO-254', value: 'DO-254' },
        ],
        default: ['CCAR-25.1309', 'CCAR-25.1301', 'DO-178C', 'DO-254'],
      },
      {
        key: 'severity',
        type: 'radio',
        label: '问题等级',
        options: [
          { label: '全部等级', value: '全部' },
          { label: '严重不符合', value: '严重不符合' },
          { label: '一般不符合', value: '一般不符合' },
        ],
        default: '全部',
      },
      { key: 'matchLine', type: 'slider', label: '案例匹配度下限', min: 70, max: 99, default: 88 },
      metadataFilter,
    ],
  },

  app_rd_portrait: {
    domain: '门户行为域',
    themeId: '',
    datasetIds: ['ds_portal_log_v1'],
    modelId: '',
    ruleDomain: '',
    resultLabel: '画像单位',
    filters: [
      {
        key: 'unitRoles',
        type: 'checkbox',
        label: '研发角色',
        options: [
          { label: '适航与系统研制', value: '适航与系统研制' },
          { label: '综合航电架构', value: '综合航电架构' },
          { label: '人机工效', value: '人机工效' },
          { label: '适航审查管理', value: '适航审查管理' },
          { label: '电源与作动研制', value: '电源与作动研制' },
        ],
        default: ['适航与系统研制', '综合航电架构', '人机工效', '适航审查管理', '电源与作动研制'],
      },
      { key: 'callsLine', type: 'slider', label: '周调用量下限', min: 100, max: 5000, step: 100, default: 400 },
      { key: 'reuseLine', type: 'slider', label: '资源复用率下限', min: 10, max: 90, default: 20 },
      metadataFilter,
    ],
  },

  app_doc_qa: {
    domain: '知识文档域',
    themeId: '',
    datasetIds: ['ds_doc_kb_v1'],
    modelId: '',
    ruleDomain: '',
    resultLabel: '解构文档',
    filters: [
      {
        key: 'fileTypes',
        type: 'checkbox',
        label: '文档类型',
        options: [
          { label: 'PDF', value: 'PDF' },
          { label: 'Word', value: 'Word' },
        ],
        default: ['PDF', 'Word'],
      },
      {
        key: 'answerMode',
        type: 'radio',
        label: '问答模式',
        options: [
          { label: '带出处溯源', value: 'trace' },
          { label: '仅摘要', value: 'summary' },
        ],
        default: 'trace',
      },
      { key: 'pagesLine', type: 'slider', label: '最小解析页数', min: 5, max: 80, default: 10 },
      metadataFilter,
    ],
  },
}

export function getRuntimeConfig(appId) {
  return APP_RUNTIME[appId] || null
}

/** 表单默认值：由配置声明推导，避免每个应用各写一份状态 */
export function buildDefaultForm(config) {
  const form = {
    datasetId: config?.datasetIds?.[0] || '',
    metadata: [],
    modelId: config?.modelId || '',
    ruleIds: [],
  }
  ;(config?.filters || []).forEach((f) => {
    if (f.type === 'metadata') return
    if (Array.isArray(f.default)) form[f.key] = [...f.default]
    else form[f.key] = f.default
  })
  return form
}
