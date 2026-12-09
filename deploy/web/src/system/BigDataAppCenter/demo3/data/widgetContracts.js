// 分析区块 ↔ 数据源的业务契约
// 每个区块声明其所需元数据字段，渲染器据此做业务降级（而非渲染空图）

export const DATASET_TYPE_LABEL = {
  raw: '原始采集集',
  extended: '治理扩建集',
  anomaly: '异常结果集',
  standard: '标准资料集',
};

export const DATASET_TYPE_DESC = {
  raw: '一期原始采集数据，仅含基础业务字段，不含综合风险分等衍生字段',
  extended: '经二期数据治理与字段扩建后产出，含衍生风险字段，可直接开展分析',
  anomaly: '治理流水线拦截的异常明细，仅支撑异常溯源与治理回溯',
  standard: '本域标准资料集，字段已满足分析口径',
};

// 每个区块的元数据依赖
export const WIDGET_CONTRACTS = {
  cmp_rd_kpi: {
    blocks: {
      kpi: { label: '核心指标', required: ['任务类型'] },
      typeShare: { label: '任务类型占比', required: ['任务类型'] },
    },
  },
  cmp_rd_overdue: {
    blocks: {
      list: { label: '高风险任务对象清单', required: ['综合风险分'] },
    },
  },
  cmp_rd_trend: {
    blocks: {
      trend: { label: '按期完成率趋势', required: ['计划完成日期'] },
      structure: { label: '任务结构演变', required: ['任务类型'] },
      decision: { label: '结构性诊断与业务优化推演', required: ['任务类型'] },
    },
  },
  cmp_eng_kpi: {
    blocks: { kpi: { label: '评审运行指标', required: ['评审类型'] } },
  },
  cmp_eng_review: {
    blocks: { trend: { label: '评审时长与通过率趋势', required: ['评审时长', '评审结论'] } },
  },
  cmp_eng_change: {
    blocks: {
      impact: { label: '变更影响域分布', required: ['变更影响域'] },
      list: { label: '超期评审明细', required: ['风险等级'] },
    },
  },
  cmp_portal_kpi: {
    blocks: {
      kpi: { label: '门户访问指标', required: ['模块名称'] },
      moduleBar: { label: '模块访问量分布', required: ['驻留时长'] },
    },
  },
  cmp_portal_module: {
    blocks: { list: { label: '模块效能榜与低活跃预警', required: ['模块名称'] } },
  },
  cmp_portal_unit: {
    blocks: { table: { label: '单位与角色画像', required: ['用户单位', '研发角色'] } },
  },
  cmp_topic_diagnosis: {
    blocks: { diagnosis: { label: '主题诊断与决策建议', required: [] } },
  },
};

// 区块可配置项：排序依据 / 时间粒度 / 告警阈值线
export const WIDGET_CONFIG_SCHEMA = {
  cmp_rd_overdue: {
    sortBy: [
      { value: 'riskScore', label: '按综合风险分倒序' },
      { value: 'ruleCount', label: '按命中规则数倒序' },
      { value: 'lastDate', label: '按最近异常日期倒序' },
    ],
    threshold: { label: '风险告警阈值线', min: 60, max: 95, step: 1, default: 75 },
  },
  cmp_rd_trend: {
    granularity: [
      { value: 'month', label: '按月' },
      { value: 'quarter', label: '按季度' },
    ],
    threshold: { label: '按期完成率警戒线（%）', min: 60, max: 90, step: 1, default: 80 },
  },
  cmp_eng_change: {
    threshold: { label: '评审风险阈值线', min: 60, max: 95, step: 1, default: 75 },
  },
  cmp_portal_module: {
    threshold: { label: '周调用健康基线', min: 50, max: 1000, step: 10, default: 200 },
  },
};

export function getDatasetFields(dataset) {
  if (!dataset) return [];
  if (Array.isArray(dataset.availableFields) && dataset.availableFields.length) {
    return dataset.availableFields;
  }
  return dataset.defaultMetadata || [];
}

export function diffFields(required = [], selected = []) {
  return (required || []).filter((f) => !(selected || []).includes(f));
}

export function defaultSlotConfig(componentId) {
  const schema = WIDGET_CONFIG_SCHEMA[componentId];
  const config = {};
  if (!schema) return config;
  if (schema.sortBy) config.sortBy = schema.sortBy[0].value;
  if (schema.granularity) config.granularity = schema.granularity[0].value;
  if (schema.threshold) config.threshold = schema.threshold.default;
  return config;
}
