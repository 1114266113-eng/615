export const metricsConfig = {
  title: '评估指标管理',
  description: '配置数据质量、数据管理、数据安全与数据价值等维度的评估指标、权重与阈值，生成可复用的评估指标模型。',
  actionLabel: '新增指标',
  listTitle: '评估指标列表',
  tip: '指标权重合计应为 100%，启用后参与评估计算',
  nameKey: 'name',
  statusKey: 'status',
  queryFields: [
    { key: 'name', label: '指标名称', type: 'input' },
    { key: 'dimension', label: '所属维度', type: 'select', options: ['数据质量', '数据管理', '数据安全', '数据价值'] },
    { key: 'status', label: '状态', type: 'select', options: ['启用', '停用', '草稿'] }
  ],
  columns: [
    { key: 'name', label: '指标名称', minWidth: 180 },
    { key: 'dimension', label: '所属维度', width: 110 },
    { key: 'formula', label: '指标公式', minWidth: 220 },
    { key: 'weight', label: '权重', width: 80 },
    { key: 'threshold', label: '阈值', width: 100 },
    { key: 'status', label: '状态', width: 90, tag: true },
    { key: 'updated', label: '更新时间', width: 160 }
  ],
  rows: [
    { name: '数据完整率', dimension: '数据质量', formula: '完整字段数 / 总字段数 × 100%', weight: '20%', threshold: '≥98%', status: '启用', updated: '2026-11-24 09:20' },
    { name: '时标对齐率', dimension: '数据质量', formula: '已对齐通道数 / 总通道数 × 100%', weight: '15%', threshold: '≥99%', status: '启用', updated: '2026-11-24 09:18' },
    { name: '元数据覆盖率', dimension: '数据管理', formula: '已登记字段数 / 总字段数 × 100%', weight: '15%', threshold: '≥95%', status: '启用', updated: '2026-11-23 17:40' },
    { name: '敏感数据脱敏率', dimension: '数据安全', formula: '已脱敏字段数 / 敏感字段数 × 100%', weight: '20%', threshold: '100%', status: '启用', updated: '2026-11-23 15:12' },
    { name: '数据使用率', dimension: '数据价值', formula: '被引用资料集数 / 资料集总数 × 100%', weight: '15%', threshold: '≥80%', status: '启用', updated: '2026-11-22 11:05' },
    { name: '评估报告完整率', dimension: '数据管理', formula: '完整报告数 / 报告总数 × 100%', weight: '15%', threshold: '≥98%', status: '草稿', updated: '2026-11-22 10:30' }
  ],
  createDefaults: { status: '草稿', updated: '2026-11-25 10:30' },
  dialogFields: [
    { key: 'name', label: '指标名称', required: true },
    { key: 'dimension', label: '所属维度', type: 'select', options: ['数据质量', '数据管理', '数据安全', '数据价值'], required: true },
    { key: 'formula', label: '指标公式', type: 'textarea', span: 24, required: true },
    { key: 'weight', label: '权重', required: true },
    { key: 'threshold', label: '阈值' },
    { key: 'status', label: '状态', type: 'select', options: ['启用', '停用', '草稿'] }
  ],
  rowActions: ['编辑', '删除']
}

export const backfillConfig = {
  title: '数据回灌管理',
  description: '配置回灌数据源、目标系统、回灌任务、调度周期与执行监控，支持任务启停、重试与结果追溯。',
  actionLabel: '新增回灌任务',
  listTitle: '回灌任务列表',
  tip: '回灌任务按调度周期执行，异常任务支持重试',
  nameKey: 'name',
  statusKey: 'status',
  queryFields: [
    { key: 'name', label: '任务名称', type: 'input' },
    { key: 'target', label: '目标系统', type: 'select', options: ['座舱仿真系统', '飞控测试系统', '数据评估环境', '训练数据平台'] },
    { key: 'status', label: '状态', type: 'select', options: ['启用', '停用', '运行中', '异常'] }
  ],
  columns: [
    { key: 'name', label: '任务名称', minWidth: 190 },
    { key: 'source', label: '数据源', minWidth: 190 },
    { key: 'target', label: '目标系统', width: 140 },
    { key: 'mode', label: '回灌方式', width: 110 },
    { key: 'schedule', label: '调度周期', width: 120 },
    { key: 'status', label: '状态', width: 90, tag: true },
    { key: 'lastRun', label: '最近执行', width: 160 }
  ],
  rows: [
    { name: '航电数据回灌任务', source: 'ODS_COCKPIT_AVIONICS', target: '座舱仿真系统', mode: '时序回放', schedule: '每日 02:00', status: '启用', lastRun: '2026-11-24 02:10' },
    { name: '飞控参数回灌任务', source: 'ODS_COCKPIT_FLIGHT', target: '飞控测试系统', mode: '增量推送', schedule: '每 30 分钟', status: '运行中', lastRun: '2026-11-25 10:20' },
    { name: '音视频样本回灌任务', source: 'ODS_COCKPIT_MEDIA', target: '训练数据平台', mode: '文件同步', schedule: '每周一 03:00', status: '停用', lastRun: '2026-11-18 03:05' },
    { name: '评估结果回灌任务', source: 'DM_EVAL_RESULT', target: '数据评估环境', mode: 'API 推送', schedule: '手动触发', status: '异常', lastRun: '2026-11-23 16:40' },
    { name: '治理数据回灌任务', source: 'DW_COCKPIT_GOV', target: '座舱仿真系统', mode: '时序回放', schedule: '每日 04:00', status: '启用', lastRun: '2026-11-24 04:12' }
  ],
  createDefaults: { status: '停用', lastRun: '—' },
  dialogFields: [
    { key: 'name', label: '任务名称', required: true },
    { key: 'source', label: '数据源', required: true },
    { key: 'target', label: '目标系统', type: 'select', options: ['座舱仿真系统', '飞控测试系统', '数据评估环境', '训练数据平台'], required: true },
    { key: 'mode', label: '回灌方式', type: 'select', options: ['时序回放', '增量推送', '文件同步', 'API 推送'] },
    { key: 'schedule', label: '调度周期' },
    { key: 'status', label: '状态', type: 'select', options: ['启用', '停用', '运行中', '异常'] }
  ],
  rowActions: ['编辑', '启动', '停止', '删除']
}

export const reportConfig = {
  title: '评估报告管理',
  description: '查看评估结果、雷达图、指标明细与报告，支持报告生成、导出与历史批次对比。',
  actionLabel: '生成报告',
  listTitle: '评估报告列表',
  tip: '报告生成后可按批次查看指标明细与证据链',
  nameKey: 'name',
  statusKey: 'status',
  queryFields: [
    { key: 'name', label: '报告名称', type: 'input' },
    { key: 'batch', label: '评估批次', type: 'select', options: ['2026-11', '2026-10', '2026-09'] },
    { key: 'status', label: '状态', type: 'select', options: ['已生成', '生成中', '草稿'] }
  ],
  columns: [
    { key: 'name', label: '报告名称', minWidth: 240 },
    { key: 'batch', label: '评估批次', width: 110 },
    { key: 'score', label: '综合得分', width: 100 },
    { key: 'metricCount', label: '指标数量', width: 90 },
    { key: 'generatedAt', label: '生成时间', width: 160 },
    { key: 'status', label: '状态', width: 90, tag: true }
  ],
  rows: [
    { name: '2026年11月座舱数据评估报告', batch: '2026-11', score: '92.6', metricCount: 18, generatedAt: '2026-11-24 18:00', status: '已生成' },
    { name: '2026年10月座舱数据评估报告', batch: '2026-10', score: '90.3', metricCount: 18, generatedAt: '2026-10-31 18:00', status: '已生成' },
    { name: '航电专项数据评估报告', batch: '2026-11', score: '94.1', metricCount: 12, generatedAt: '2026-11-20 15:30', status: '已生成' },
    { name: '数据安全专项评估报告', batch: '2026-11', score: '—', metricCount: 8, generatedAt: '2026-11-25 09:10', status: '生成中' },
    { name: '2026年09月座舱数据评估报告', batch: '2026-09', score: '88.7', metricCount: 18, generatedAt: '2026-09-30 18:00', status: '已生成' }
  ],
  createDefaults: { status: '生成中', score: '—', generatedAt: '2026-11-25 10:30' },
  dialogFields: [
    { key: 'name', label: '报告名称', required: true },
    { key: 'batch', label: '评估批次', type: 'select', options: ['2026-11', '2026-10', '2026-09'], required: true },
    { key: 'template', label: '报告模板', type: 'select', options: ['综合评估报告', '数据质量专项', '数据安全专项', '数据价值专项'] },
    { key: 'remark', label: '备注', type: 'textarea', span: 24 }
  ],
  rowActions: ['查看', '导出', '删除']
}

export const manualConfig = {
  title: '人工评估管理',
  description: '创建人工评估任务、分配专家、在线打分与汇总审查，形成评估结论与整改清单。',
  actionLabel: '创建评估任务',
  listTitle: '人工评估任务',
  tip: '专家打分完成后由负责人汇总形成评估结论',
  nameKey: 'name',
  statusKey: 'status',
  queryFields: [
    { key: 'name', label: '任务名称', type: 'input' },
    { key: 'type', label: '评估类型', type: 'select', options: ['数据质量', '数据安全', '数据价值', '综合评估'] },
    { key: 'status', label: '状态', type: 'select', options: ['待分配', '进行中', '待汇总', '已完成'] }
  ],
  columns: [
    { key: 'name', label: '任务名称', minWidth: 210 },
    { key: 'object', label: '评估对象', minWidth: 180 },
    { key: 'type', label: '评估类型', width: 110 },
    { key: 'expertCount', label: '专家人数', width: 90 },
    { key: 'deadline', label: '截止时间', width: 120 },
    { key: 'progress', label: '进度', width: 80 },
    { key: 'status', label: '状态', width: 90, tag: true }
  ],
  rows: [
    { name: '11月座舱数据质量人工评审', object: '2026-11 采集批次', type: '数据质量', expertCount: 5, deadline: '2026-11-30', progress: '80%', status: '进行中' },
    { name: '数据安全专项人工评审', object: '安全审计样本', type: '数据安全', expertCount: 3, deadline: '2026-11-28', progress: '100%', status: '待汇总' },
    { name: '航电数据可用性评审', object: '航电 ODS 资料集', type: '数据质量', expertCount: 4, deadline: '2026-12-05', progress: '0%', status: '待分配' },
    { name: '10月座舱数据综合评审', object: '2026-10 评估批次', type: '综合评估', expertCount: 6, deadline: '2026-10-31', progress: '100%', status: '已完成' },
    { name: '音视频标注质量评审', object: '多模态标注集', type: '数据质量', expertCount: 3, deadline: '2026-11-26', progress: '60%', status: '进行中' }
  ],
  createDefaults: { status: '待分配', progress: '0%' },
  dialogFields: [
    { key: 'name', label: '任务名称', required: true },
    { key: 'object', label: '评估对象', required: true },
    { key: 'type', label: '评估类型', type: 'select', options: ['数据质量', '数据安全', '数据价值', '综合评估'], required: true },
    { key: 'expertCount', label: '专家人数' },
    { key: 'deadline', label: '截止时间', type: 'date' }
  ],
  rowActions: ['分配专家', '打分', '汇总', '删除']
}
