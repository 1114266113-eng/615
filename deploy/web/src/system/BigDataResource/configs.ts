export const anomalyDetectionConfig = {
  title: '异常检测',
  description: '基于规则匹配与统计算法识别数据中的异常值、缺失值、重复值与离群点，异常结果写入异常结果集，可追溯异常原因与原始异常数据。',
  listTitle: '异常检测规则列表',
  actionLabel: '新建检测规则',
  nameKey: 'taskName',
  statusKey: 'status',
  tip: '检测结果可在「数据清洗」中联动执行去重与格式转换',
  columns: [
    { key: 'taskName', label: '规则名称', minWidth: 200 },
    { key: 'sourceTable', label: '目标资料集', width: 180 },
    { key: 'metadata', label: '元数据', width: 160 },
    { key: 'dimension', label: '检测维度', width: 120 },
    { key: 'method', label: '检测方法', width: 130 },
    { key: 'status', label: '状态', width: 100, tag: true },
    { key: 'lastRunTime', label: '最近运行', width: 170 },
    { key: 'anomalyCount', label: '异常记录数', width: 110 }
  ],
  queryFields: [
    { key: 'taskName', label: '规则名称' },
    { key: 'sourceTable', label: '目标资料集', type: 'select', options: ['dim_employee', 'ods_equip_test', 'ods_weather_hourly', 'ods_vehicle_traj', 'ods_experiment_record', 'dim_organization', 'ods_legacy_syslog', 'dwd_flight_param'] },
    { key: 'metadata', label: '元数据', type: 'select', options: ['人员组织', '装备试验', '气象观测', '车辆轨迹', '历史归档', '旧系统日志', '飞行参数'] },
    { key: 'status', label: '状态', type: 'select', options: ['运行中', '已完成', '待执行', '失败', '停用'] }
  ],
  dialogFields: [
    { key: 'taskName', label: '规则名称', required: true, placeholder: '如：人员信息缺失检测', span: 12 },
    { key: 'sourceTable', label: '目标资料集', required: true, type: 'select', options: ['dim_employee', 'ods_equip_test', 'ods_weather_hourly', 'ods_vehicle_traj', 'ods_experiment_record', 'dim_organization', 'ods_legacy_syslog', 'dwd_flight_param'], span: 12 },
    { key: 'metadata', label: '元数据', required: true, type: 'select', options: ['人员组织', '装备试验', '气象观测', '车辆轨迹', '历史归档', '旧系统日志', '飞行参数'], span: 12 },
    { key: 'dimension', label: '检测维度', type: 'select', options: ['字段值', '单记录', '跨表关联', '时间序列'], span: 12 },
    { key: 'method', label: '检测方法', type: 'select', options: ['规则匹配', '3σ原则', '箱线图', '孤立森林', '聚类分析'], span: 12 },
    { key: 'sensitivity', label: '灵敏度', type: 'select', options: ['低', '中', '高'], span: 12 },
    { key: 'description', label: '规则说明', type: 'textarea', placeholder: '描述检测规则、值域范围或异常判定条件', span: 24 }
  ],
  createDefaults: { status: '待执行', dimension: '字段值', method: '规则匹配', sensitivity: '中', anomalyCount: 0, sourceTable: 'dim_employee', metadata: '人员组织' },
  rowActions: ['执行', '查看详情', '编辑', '删除'],
  rows: [
    { taskName: '人员信息缺失检测', sourceTable: 'dim_employee', metadata: '人员组织', dimension: '字段值', method: '规则匹配', status: '已完成', lastRunTime: '2026-11-26 08:45:12', anomalyCount: 3, description: '手机号、邮箱必填字段非空校验' },
    { taskName: '试验读数值域检测', sourceTable: 'ods_equip_test', metadata: '装备试验', dimension: '字段值', method: '箱线图', status: '运行中', lastRunTime: '2026-11-26 09:10:30', anomalyCount: 0, description: '电压 200~240V、电流 0~20A 值域校验' },
    { taskName: '飞行参数离群点检测', sourceTable: 'dwd_flight_param', metadata: '飞行参数', dimension: '时间序列', method: '3σ原则', status: '已完成', lastRunTime: '2026-11-26 08:20:12', anomalyCount: 23, description: '高度、速度等参数 3σ 离群点检测' },
    { taskName: '试验记录缺失检测', sourceTable: 'ods_experiment_record', metadata: '历史归档', dimension: '单记录', method: '规则匹配', status: '已完成', lastRunTime: '2026-11-25 21:20:08', anomalyCount: 41, description: '关键字段全空的记录判定为异常' },
    { taskName: '气象要素突变检测', sourceTable: 'ods_weather_hourly', metadata: '气象观测', dimension: '时间序列', method: '3σ原则', status: '已完成', lastRunTime: '2026-11-26 07:55:41', anomalyCount: 9, description: '相邻时段温湿度突变超过阈值告警' },
    { taskName: '车辆轨迹重复检测', sourceTable: 'ods_vehicle_traj', metadata: '车辆轨迹', dimension: '跨表关联', method: '聚类分析', status: '待执行', lastRunTime: '2026-11-25 19:00:00', anomalyCount: 0, description: 'GPS 近邻点聚类，识别异常抖动轨迹' },
    { taskName: '组织编码唯一性检测', sourceTable: 'dim_organization', metadata: '人员组织', dimension: '字段值', method: '规则匹配', status: '已完成', lastRunTime: '2026-11-25 16:30:00', anomalyCount: 2, description: '组织编码在同一父级下唯一性校验' },
    { taskName: '日志级别合法性检测', sourceTable: 'ods_legacy_syslog', metadata: '旧系统日志', dimension: '字段值', method: '规则匹配', status: '失败', lastRunTime: '2026-11-26 07:55:41', anomalyCount: 15, description: '日志级别取值必须属于枚举集合' }
  ]
}

export const versionControlConfig = {
  title: '版本控制',
  description: '对数据模型的迭代版本进行全生命周期管理，支持版本发布、设为当前、版本对比与历史回滚，确保模型变更可追溯。',
  listTitle: '模型版本列表',
  actionLabel: '发布新版本',
  nameKey: 'modelName',
  statusKey: 'publishStatus',
  tip: '点击「设为当前」可切换模型的生效版本',
  columns: [
    { key: 'modelName', label: '模型名称', minWidth: 200 },
    { key: 'currentVersion', label: '当前版本', width: 100 },
    { key: 'versionNo', label: '版本号', width: 100 },
    { key: 'publishStatus', label: '发布状态', width: 100, tag: true },
    { key: 'publisher', label: '发布人', width: 100 },
    { key: 'publishTime', label: '发布时间', width: 170 },
    { key: 'changeDesc', label: '变更说明', minWidth: 200 }
  ],
  queryFields: [
    { key: 'modelName', label: '模型名称' },
    { key: 'publishStatus', label: '发布状态', type: 'select', options: ['当前版本', '已发布', '已归档'] }
  ],
  dialogFields: [
    { key: 'modelName', label: '模型名称', required: true },
    { key: 'versionNo', label: '版本号', required: true, placeholder: '如：V2.2' },
    { key: 'changeDesc', label: '变更说明', type: 'textarea', required: true, span: 24 }
  ],
  createDefaults: { publishStatus: '已发布', publisher: 'admin' },
  rowActions: ['设为当前', '对比', '回滚', '删除'],
  rows: [
    { modelName: '飞行轨迹主题模型', currentVersion: 'V2.1', versionNo: 'V2.1', publishStatus: '当前版本', publisher: 'admin', publishTime: '2026-11-26 08:20:15', changeDesc: '新增高度字段，优化轨迹分段逻辑' },
    { modelName: '飞行轨迹主题模型', currentVersion: 'V2.1', versionNo: 'V2.0', publishStatus: '已归档', publisher: 'admin', publishTime: '2026-11-20 10:12:33', changeDesc: '初始发布版本' },
    { modelName: '装备状态业务过程模型', currentVersion: 'V1.3', versionNo: 'V1.3', publishStatus: '当前版本', publisher: 'zhangwei', publishTime: '2026-11-22 15:40:02', changeDesc: '补充装备状态枚举字典' },
    { modelName: '装备状态业务过程模型', currentVersion: 'V1.3', versionNo: 'V1.2', publishStatus: '已归档', publisher: 'zhangwei', publishTime: '2026-11-18 14:25:08', changeDesc: '修复状态码映射错误' },
    { modelName: '气象组织维度模型', currentVersion: 'V3.0', versionNo: 'V3.0', publishStatus: '当前版本', publisher: 'admin', publishTime: '2026-11-24 09:15:44', changeDesc: '重构维度层级，支持多级组织' }
  ]
}

export const changeManagementConfig = {
  title: '变更管理',
  description: '统一管理数据模型的变更申请与审批流程，覆盖字段新增、修改、删除及模型上下线等变更类型，实现变更全程留痕。',
  listTitle: '变更单列表',
  actionLabel: '发起变更',
  nameKey: 'changeNo',
  statusKey: 'status',
  tip: '变更审批通过后自动同步至「版本控制」生成新版本',
  columns: [
    { key: 'changeNo', label: '变更单号', width: 160 },
    { key: 'modelName', label: '关联模型', minWidth: 180 },
    { key: 'changeType', label: '变更类型', width: 120 },
    { key: 'changeContent', label: '变更内容', minWidth: 220 },
    { key: 'applicant', label: '申请人', width: 100 },
    { key: 'applyTime', label: '申请时间', width: 170 },
    { key: 'status', label: '状态', width: 100, tag: true }
  ],
  queryFields: [
    { key: 'changeNo', label: '变更单号' },
    { key: 'changeType', label: '变更类型', type: 'select', options: ['字段新增', '字段修改', '字段删除', '模型新增', '模型下线'] },
    { key: 'status', label: '状态', type: 'select', options: ['待审批', '已通过', '已驳回', '已撤销'] }
  ],
  dialogFields: [
    { key: 'changeNo', label: '变更单号', required: true, placeholder: '如：CHG-20261126-001' },
    { key: 'modelName', label: '关联模型', required: true },
    { key: 'changeType', label: '变更类型', type: 'select', options: ['字段新增', '字段修改', '字段删除', '模型新增', '模型下线'] },
    { key: 'applicant', label: '申请人' },
    { key: 'changeContent', label: '变更内容', type: 'textarea', required: true, span: 24 }
  ],
  createDefaults: { status: '待审批', applicant: 'admin', changeType: '字段修改' },
  rowActions: ['审批', '查看', '撤销'],
  rows: [
    { changeNo: 'CHG-20261126-001', modelName: '飞行轨迹主题模型', changeType: '字段新增', changeContent: '新增 flight_altitude 高度字段（decimal）', applicant: 'admin', applyTime: '2026-11-26 08:05:12', status: '已通过' },
    { changeNo: 'CHG-20261125-003', modelName: '装备状态业务过程模型', changeType: '字段修改', changeContent: 'status 字段长度由 2 扩展为 4', applicant: 'zhangwei', applyTime: '2026-11-25 14:22:30', status: '待审批' },
    { changeNo: 'CHG-20261125-002', modelName: '车辆地理区域模型', changeType: '模型下线', changeContent: '车辆地理区域模型下线，数据迁移至 DWD 层', applicant: 'admin', applyTime: '2026-11-25 10:18:45', status: '已驳回' },
    { changeNo: 'CHG-20261124-005', modelName: '气象组织维度模型', changeType: '字段删除', changeContent: '删除冗余字段 org_temp_code', applicant: 'liuyang', applyTime: '2026-11-24 16:30:00', status: '已通过' },
    { changeNo: 'CHG-20261124-001', modelName: '试验数据时间周期模型', changeType: '模型新增', changeContent: '新增试验数据按时间周期的汇总模型', applicant: 'admin', applyTime: '2026-11-24 09:10:22', status: '已撤销' }
  ]
}

export const accessDataListConfig = {
  title: '数据列表',
  description: '集中展示平台已接入的所有数据源清单，覆盖业务系统库表、文件、接口等接入方式的元数据信息与同步状态，支持接入任务的查看、触发同步与生命周期管理。',
  listTitle: '数据列表',
  actionLabel: '新增接入',
  nameKey: 'accessName',
  statusKey: 'status',
  tip: '点击「同步」可立即触发该数据源的增量采集任务',
  columns: [
    { key: 'accessName', label: '接入名称', minWidth: 200 },
    { key: 'sourceType', label: '数据源类型', width: 130 },
    { key: 'accessMode', label: '接入方式', width: 110 },
    { key: 'sourceName', label: '源端标识', minWidth: 180 },
    { key: 'targetTable', label: '目标表', minWidth: 180 },
    { key: 'frequency', label: '接入频率', width: 110 },
    { key: 'lastSyncTime', label: '最近同步', width: 170 },
    { key: 'recordCount', label: '记录数', width: 120 },
    { key: 'status', label: '状态', width: 100, tag: true }
  ],
  queryFields: [
    { key: 'accessName', label: '接入名称' },
    { key: 'sourceType', label: '数据源类型', type: 'select', options: ['关系型数据库', '文件', '接口API', '消息队列', '实时流'] },
    { key: 'status', label: '状态', type: 'select', options: ['正常', '同步中', '异常', '已停用'] }
  ],
  dialogFields: [
    { key: 'accessName', label: '接入名称', required: true, placeholder: '如：公司OA系统接入' },
    { key: 'sourceType', label: '数据源类型', type: 'select', options: ['关系型数据库', '文件', '接口API', '消息队列', '实时流'] },
    { key: 'accessMode', label: '接入方式', type: 'select', options: ['全量', '增量', 'CDC', '实时'] },
    { key: 'sourceName', label: '源端标识', required: true, placeholder: '如：oa_db / ftp://10.0.0.8' },
    { key: 'targetTable', label: '目标表', placeholder: '如：ods_oa_employee' },
    { key: 'frequency', label: '接入频率', type: 'select', options: ['实时', '每5分钟', '每小时', '每天', '手动'] }
  ],
  createDefaults: { status: '正常', sourceType: '关系型数据库', accessMode: '增量', frequency: '每天', recordCount: 0 },
  rowActions: ['查看详情', '同步', '编辑', '删除'],
  rows: [
    { accessName: '公司OA系统接入', sourceType: '关系型数据库', accessMode: '增量', sourceName: 'oa_db', targetTable: 'ods_oa_employee', frequency: '每小时', lastSyncTime: '2026-11-27 08:30:15', recordCount: '4,230,989', status: '正常' },
    { accessName: '装备试验数据文件', sourceType: '文件', accessMode: '全量', sourceName: 'ftp://10.0.0.8/equip', targetTable: 'ods_equipment_reading', frequency: '每天', lastSyncTime: '2026-11-27 02:00:00', recordCount: '2,927,944', status: '正常' },
    { accessName: '飞行参数实时流', sourceType: '实时流', accessMode: '实时', sourceName: 'kafka://broker:9092/flight', targetTable: 'dwd_flight_parameter', frequency: '实时', lastSyncTime: '2026-11-27 09:12:40', recordCount: '18,560,321', status: '同步中' },
    { accessName: '气象接口数据', sourceType: '接口API', accessMode: '增量', sourceName: 'http://api.weather/v2', targetTable: 'ods_weather_hour', frequency: '每5分钟', lastSyncTime: '2026-11-27 09:10:00', recordCount: '86,400', status: '正常' },
    { accessName: '车辆轨迹消息队列', sourceType: '消息队列', accessMode: 'CDC', sourceName: 'rabbitmq://mq/vehicle', targetTable: 'ods_vehicle_trajectory', frequency: '实时', lastSyncTime: '2026-11-27 09:11:55', recordCount: '5,120,006', status: '正常' },
    { accessName: '历史试验记录归档', sourceType: '文件', accessMode: '全量', sourceName: 'nas://archive/exp', targetTable: 'ods_experiment_record', frequency: '手动', lastSyncTime: '2026-11-25 21:20:08', recordCount: '1,245,560', status: '异常' },
    { accessName: '人员组织主数据', sourceType: '关系型数据库', accessMode: '增量', sourceName: 'hr_db', targetTable: 'dim_organization', frequency: '每天', lastSyncTime: '2026-11-27 01:00:00', recordCount: '12,805', status: '正常' },
    { accessName: '旧系统日志接入', sourceType: '关系型数据库', accessMode: '增量', sourceName: 'legacy_log', targetTable: 'ods_legacy_syslog', frequency: '每小时', lastSyncTime: '2026-11-26 18:00:00', recordCount: '920,441', status: '已停用' }
  ]
}

export const dedupRuleListConfig = {
  title: '数据去重',
  description: '以清洗流程的方式配置去重规则：选择目标资料集与元数据，按完全相同记录或指定字段去重，执行后结果写入清洗表。',
  listTitle: '去重规则列表',
  actionLabel: '新增去重规则',
  customCreate: true,
  customExecute: true,
  customEdit: true,
  nameKey: 'ruleName',
  statusKey: 'status',
  tip: '保存流程后可在列表点击「执行」，去重结果写入对应的清洗表',
  columns: [
    { key: 'ruleName', label: '规则名称', minWidth: 180 },
    { key: 'sourceTable', label: '目标资料集', width: 170 },
    { key: 'dedupStrategy', label: '去重策略', width: 140 },
    { key: 'dedupKeys', label: '去重字段', minWidth: 160 },
    { key: 'keepPolicy', label: '保留策略', width: 110 },
    { key: 'rowCount', label: '清洗后行数', width: 110 },
    { key: 'cleanTable', label: '清洗表', width: 190 },
    { key: 'status', label: '状态', width: 90, tag: true },
    { key: 'updateTime', label: '更新时间', width: 170 }
  ],
  queryFields: [
    { key: 'ruleName', label: '规则名称' },
    { key: 'status', label: '状态', type: 'select', options: ['草稿', '已完成'] }
  ],
  dialogFields: [],
  createDefaults: {},
  rowActions: ['编辑', '执行', '执行记录', '删除'],
  rows: []
}

/** 数据加工：选择数据源与多张表，配置关联、分组与分组过滤，生成查询 SQL 并写入目标宽表 */
export const dataProcessListConfig = {
  title: '数据加工',
  description: '选择数据源与多张表，按字段关联设置连接类型，配置分组与分组过滤，生成查询 SQL 并将结果写入目标宽表。',
  listTitle: '数据加工规则列表',
  actionLabel: '新增加工流程',
  customCreate: true,
  customExecute: true,
  customEdit: true,
  nameKey: 'ruleName',
  statusKey: 'status',
  tip: '保存流程后可在列表点击「执行」，查询结果写入目标宽表',
  columns: [
    { key: 'ruleName', label: '规则名称', minWidth: 180 },
    { key: 'sourceTable', label: '数据源', width: 130 },
    { key: 'processType', label: '加工方式', width: 130 },
    { key: 'processFields', label: '来源表', minWidth: 220 },
    { key: 'rowCount', label: '写入行数', width: 110 },
    { key: 'cleanTable', label: '目标宽表', width: 200 },
    { key: 'status', label: '状态', width: 90, tag: true },
    { key: 'updateTime', label: '更新时间', width: 170 }
  ],
  queryFields: [
    { key: 'ruleName', label: '规则名称' },
    { key: 'status', label: '状态', type: 'select', options: ['草稿', '已完成'] }
  ],
  dialogFields: [],
  createDefaults: {},
  rowActions: ['编辑', '执行', '执行记录', '删除'],
  rows: []
}

export const transformRuleListConfig = {
  title: '格式转换',
  description: '对资料集中的字段做类型转换、格式标准化、单位换算与编码映射，转换结果可替换原字段或冗余写入扩建资料集的新字段。',
  listTitle: '转换规则列表',
  actionLabel: '新增转换规则',
  nameKey: 'ruleName',
  statusKey: 'status',
  tip: '转换规则可被多个清洗流程复用，启用状态才会在执行时生效',
  columns: [
    { key: 'ruleName', label: '规则名称', minWidth: 200 },
    { key: 'sourceTable', label: '目标资料集', width: 180 },
    { key: 'metadata', label: '元数据', width: 160 },
    { key: 'transformType', label: '转换类型', width: 130 },
    { key: 'sourceField', label: '源字段', minWidth: 150 },
    { key: 'targetField', label: '目标字段', minWidth: 150 },
    { key: 'writeMode', label: '写入方式', width: 130 },
    { key: 'transformedCount', label: '累计转换', width: 110 },
    { key: 'status', label: '状态', width: 90, tag: true },
    { key: 'updateTime', label: '更新时间', width: 170 }
  ],
  queryFields: [
    { key: 'ruleName', label: '规则名称' },
    { key: 'sourceTable', label: '目标资料集', type: 'select', options: ['dim_employee', 'ods_equip_test', 'ods_weather_hourly', 'ods_vehicle_traj', 'ods_experiment_record', 'dim_organization', 'ods_legacy_syslog', 'dwd_flight_param'] },
    { key: 'metadata', label: '元数据', type: 'select', options: ['人员组织', '装备试验', '气象观测', '车辆轨迹', '历史归档', '旧系统日志', '飞行参数'] },
    { key: 'transformType', label: '转换类型', type: 'select', options: ['类型转换', '格式标准化', '单位换算', '编码映射', '日期格式化', '数值精度'] },
    { key: 'status', label: '状态', type: 'select', options: ['启用', '停用'] }
  ],
  dialogFields: [
    { key: 'ruleName', label: '规则名称', required: true, placeholder: '如：手机号格式标准化', span: 12 },
    { key: 'sourceTable', label: '目标资料集', required: true, type: 'select', options: ['dim_employee', 'ods_equip_test', 'ods_weather_hourly', 'ods_vehicle_traj', 'ods_experiment_record', 'dim_organization', 'ods_legacy_syslog', 'dwd_flight_param'], span: 12 },
    { key: 'metadata', label: '元数据', required: true, type: 'select', options: ['人员组织', '装备试验', '气象观测', '车辆轨迹', '历史归档', '旧系统日志', '飞行参数'], span: 12 },
    { key: 'transformType', label: '转换类型', type: 'select', options: ['类型转换', '格式标准化', '单位换算', '编码映射', '日期格式化', '数值精度'], span: 12 },
    { key: 'sourceField', label: '源字段', required: true, placeholder: '如：phone', span: 12 },
    { key: 'targetField', label: '目标字段', required: true, placeholder: '如：phone（替换）或 temperature_k（冗余）', span: 12 },
    { key: 'writeMode', label: '写入方式', type: 'select', options: ['替换原字段', '冗余新增字段'], span: 12 },
    { key: 'description', label: '规则说明', type: 'textarea', placeholder: '描述转换规则的处理逻辑、适用范围等', span: 24 }
  ],
  createDefaults: { status: '停用', transformType: '格式标准化', writeMode: '替换原字段', transformedCount: 0, sourceTable: 'dim_employee', metadata: '人员组织' },
  rowActions: ['查看详情', '执行', '编辑', '删除'],
  rows: [
    { ruleName: '手机号格式标准化', sourceTable: 'dim_employee', metadata: '人员组织', transformType: '格式标准化', sourceField: 'phone', targetField: 'phone', writeMode: '替换原字段', transformedCount: '1,286', status: '启用', updateTime: '2026-11-25 02:10:20', description: '去除手机号中的空格与横线，统一为 11 位纯数字' },
    { ruleName: '邮箱小写规范化', sourceTable: 'dim_employee', metadata: '人员组织', transformType: '格式标准化', sourceField: 'email', targetField: 'email', writeMode: '替换原字段', transformedCount: '1,190', status: '启用', updateTime: '2026-11-25 02:11:05', description: '邮箱统一转为小写，去除首尾空格' },
    { ruleName: '试验温度单位换算', sourceTable: 'ods_equip_test', metadata: '装备试验', transformType: '单位换算', sourceField: 'temperature_c', targetField: 'temperature_k', writeMode: '冗余新增字段', transformedCount: '8,642', status: '启用', updateTime: '2026-11-25 03:20:11', description: '摄氏度转开尔文，结果冗余写入扩建资料集新字段' },
    { ruleName: '电压精度统一', sourceTable: 'ods_equip_test', metadata: '装备试验', transformType: '数值精度', sourceField: 'voltage', targetField: 'voltage', writeMode: '替换原字段', transformedCount: '8,640', status: '启用', updateTime: '2026-11-25 03:21:40', description: '电压保留两位小数，四舍五入' },
    { ruleName: '观测时间格式化', sourceTable: 'ods_weather_hourly', metadata: '气象观测', transformType: '日期格式化', sourceField: 'observe_time', targetField: 'observe_time', writeMode: '替换原字段', transformedCount: '24,318', status: '启用', updateTime: '2026-11-25 09:20:35', description: '统一时间格式为 yyyy-MM-dd HH:mm:ss' },
    { ruleName: '城市编码映射', sourceTable: 'ods_weather_hourly', metadata: '气象观测', transformType: '编码映射', sourceField: 'city', targetField: 'city_code', writeMode: '冗余新增字段', transformedCount: '24,318', status: '启用', updateTime: '2026-11-25 09:21:02', description: '城市名称映射为国标行政区划编码' },
    { ruleName: '车辆坐标类型转换', sourceTable: 'ods_vehicle_traj', metadata: '车辆轨迹', transformType: '类型转换', sourceField: 'lng', targetField: 'lng', writeMode: '替换原字段', transformedCount: '96,540', status: '停用', updateTime: '2026-11-24 22:30:00', description: '字符串坐标转为数值型，停用期间改由接入侧保证类型' },
    { ruleName: '日志级别编码映射', sourceTable: 'ods_legacy_syslog', metadata: '旧系统日志', transformType: '编码映射', sourceField: 'level', targetField: 'level_name', writeMode: '冗余新增字段', transformedCount: '52,884', status: '启用', updateTime: '2026-11-26 18:10:00', description: '数字日志级别映射为 DEBUG/INFO/WARN/ERROR' }
  ]
}

/** 数据清洗：多源融合 / 跨资料集 / 多版本数据清洗 */
export const fusionRuleListConfig = {
  title: '数据清洗',
  description: '跨资料集、多版本的数据清洗：支持多源融合（如 OA + HR + ERP 三系统人员主数据合并）、多版本合并、版本冲突消解策略（主数据优先 / 时间优先 / 人工确认）。',
  listTitle: '数据清洗规则列表',
  actionLabel: '新增数据清洗',
  customCreate: true,
  customExecute: true,
  customEdit: true,
  nameKey: 'ruleName',
  statusKey: 'status',
  tip: '数据清洗结果写入独立的数据清洗表，支持回滚与版本对比',
  columns: [
    { key: 'ruleName', label: '规则名称', minWidth: 180 },
    { key: 'sourceTables', label: '参与资料集', minWidth: 220 },
    { key: 'fusionStrategy', label: '融合策略', width: 130 },
    { key: 'dedupStrategy', label: '去重策略', width: 130 },
    { key: 'conflictPolicy', label: '冲突消解', width: 130 },
    { key: 'keepPolicy', label: '保留策略', width: 110 },
    { key: 'rowCount', label: '融合后行数', width: 110 },
    { key: 'fusionTable', label: '融合表', width: 190 },
    { key: 'status', label: '状态', width: 90, tag: true },
    { key: 'updateTime', label: '更新时间', width: 170 }
  ],
  queryFields: [
    { key: 'ruleName', label: '规则名称' },
    { key: 'status', label: '状态', type: 'select', options: ['草稿', '已完成'] }
  ],
  dialogFields: [],
  createDefaults: {},
  rowActions: ['编辑', '执行', '执行记录', '删除'],
  rows: []
}

// 构件管理：统一展示数据去重、格式转换、异常检测三类清洗构件
export const componentManageConfig = {
  title: '构件管理',
  description: '统一管理数据清洗加工构件，包括去重构件、转换构件、异常检测构件三类，构件可被清洗流程编排节点直接引用。',
  listTitle: '清洗构件列表',
  actionLabel: '新增构件',
  nameKey: 'componentName',
  statusKey: 'status',
  tip: '构件按类型分类管理，三类构件合计 24 个',
  columns: [
    { key: 'componentName', label: '构件名称', minWidth: 220 },
    { key: 'componentType', label: '构件类型', width: 140, tag: true, tagMap: { '去重构件': 'success', '转换构件': 'primary', '异常检测构件': 'warning' } },
    { key: 'sourceTable', label: '目标资料集', width: 180 },
    { key: 'metadata', label: '元数据', width: 140 },
    { key: 'ruleSummary', label: '规则摘要', minWidth: 240 },
    { key: 'status', label: '状态', width: 90, tag: true },
    { key: 'updateTime', label: '更新时间', width: 170 }
  ],
  queryFields: [
    { key: 'componentName', label: '构件名称' },
    { key: 'componentType', label: '构件类型', type: 'select', options: ['去重构件', '转换构件', '异常检测构件'] },
    { key: 'sourceTable', label: '目标资料集', type: 'select', options: ['dim_employee', 'ods_equip_test', 'ods_weather_hourly', 'ods_vehicle_traj', 'ods_experiment_record', 'dim_organization', 'ods_legacy_syslog', 'dwd_flight_param'] },
    { key: 'metadata', label: '元数据', type: 'select', options: ['人员组织', '装备试验', '气象观测', '车辆轨迹', '历史归档', '旧系统日志', '飞行参数'] },
    { key: 'status', label: '状态', type: 'select', options: ['启用', '停用'] }
  ],
  dialogFields: [
    { key: 'componentName', label: '构件名称', required: true, placeholder: '如：OA人员主数据去重构件', span: 12 },
    { key: 'componentType', label: '构件类型', required: true, type: 'select', options: ['去重构件', '转换构件', '异常检测构件'], span: 12 },
    { key: 'sourceTable', label: '目标资料集', required: true, type: 'select', options: ['dim_employee', 'ods_equip_test', 'ods_weather_hourly', 'ods_vehicle_traj', 'ods_experiment_record', 'dim_organization', 'ods_legacy_syslog', 'dwd_flight_param'], span: 12 },
    { key: 'metadata', label: '元数据', required: true, type: 'select', options: ['人员组织', '装备试验', '气象观测', '车辆轨迹', '历史归档', '旧系统日志', '飞行参数'], span: 12 },
    { key: 'ruleSummary', label: '规则摘要', placeholder: '如：主键 emp_no · 保留最新', span: 24 },
    { key: 'description', label: '构件说明', type: 'textarea', placeholder: '描述构件的算法逻辑与适用范围', span: 24 }
  ],
  createDefaults: { status: '停用', componentType: '去重构件', sourceTable: 'dim_employee', metadata: '人员组织' },
  rowActions: ['查看详情', '编辑', '删除'],
  rows: [
    // ===== 去重构件（8） =====
    { componentName: 'OA人员主数据去重构件', componentType: '去重构件', sourceTable: 'dim_employee', metadata: '人员组织', ruleSummary: '主键 emp_no · 保留最新', status: '启用', updateTime: '2026-11-25 01:20:12', description: '按工号去重，保留更新时间最新的记录' },
    { componentName: '装备试验记录去重构件', componentType: '去重构件', sourceTable: 'ods_equip_test', metadata: '装备试验', ruleSummary: '主键 test_id + device · 保留首条', status: '启用', updateTime: '2026-11-25 02:15:40', description: '按试验编号与设备编号组合键去重' },
    { componentName: '气象小时数据去重构件', componentType: '去重构件', sourceTable: 'ods_weather_hourly', metadata: '气象观测', ruleSummary: '主键 timestamp + city · 保留最新', status: '启用', updateTime: '2026-11-25 09:10:05', description: '同一时刻同城市的重复观测数据只保留一条' },
    { componentName: '车辆轨迹去重构件', componentType: '去重构件', sourceTable: 'ods_vehicle_traj', metadata: '车辆轨迹', ruleSummary: '主键 vehicle_id + timestamp · 保留首条', status: '启用', updateTime: '2026-11-24 22:20:31', description: '同一车辆同一时刻重复上报的轨迹点去重' },
    { componentName: '历史归档重复清理构件', componentType: '去重构件', sourceTable: 'ods_experiment_record', metadata: '历史归档', ruleSummary: '业务主键 + 全字段 · 保留首条', status: '启用', updateTime: '2026-11-23 18:40:09', description: '历史归档数据全字段重复清理' },
    { componentName: '人员组织主数据去重构件', componentType: '去重构件', sourceTable: 'dim_organization', metadata: '人员组织', ruleSummary: '主键 org_code · 保留最新', status: '启用', updateTime: '2026-11-22 11:05:44', description: '组织编码重复时保留最新版本' },
    { componentName: '旧系统日志去重构件', componentType: '去重构件', sourceTable: 'ods_legacy_syslog', metadata: '旧系统日志', ruleSummary: '日志指纹 · 保留首条', status: '启用', updateTime: '2026-11-26 18:00:12', description: '按日志内容指纹去除完全重复日志' },
    { componentName: '飞行参数实时流去重构件', componentType: '去重构件', sourceTable: 'dwd_flight_param', metadata: '飞行参数', ruleSummary: '主键 flight_id + param_code + timestamp · 保留最新', status: '停用', updateTime: '2026-11-27 08:00:00', description: '实时流暂不启用批量去重，改用 CDC 侧去重' },

    // ===== 转换构件（8） =====
    { componentName: '手机号格式标准化构件', componentType: '转换构件', sourceTable: 'dim_employee', metadata: '人员组织', ruleSummary: '格式标准化 · phone · 替换原字段', status: '启用', updateTime: '2026-11-25 02:10:20', description: '去空格横线，统一 11 位纯数字' },
    { componentName: '邮箱小写规范化构件', componentType: '转换构件', sourceTable: 'dim_employee', metadata: '人员组织', ruleSummary: '格式标准化 · email · 替换原字段', status: '启用', updateTime: '2026-11-25 02:11:05', description: '邮箱统一小写并去首尾空格' },
    { componentName: '试验温度单位换算构件', componentType: '转换构件', sourceTable: 'ods_equip_test', metadata: '装备试验', ruleSummary: '单位换算 · temperature_c → temperature_k · 冗余新增', status: '启用', updateTime: '2026-11-25 03:20:11', description: '摄氏度转开尔文，冗余写入扩建资料集' },
    { componentName: '电压精度统一构件', componentType: '转换构件', sourceTable: 'ods_equip_test', metadata: '装备试验', ruleSummary: '数值精度 · voltage · 替换原字段', status: '启用', updateTime: '2026-11-25 03:21:40', description: '电压保留两位小数' },
    { componentName: '观测时间格式化构件', componentType: '转换构件', sourceTable: 'ods_weather_hourly', metadata: '气象观测', ruleSummary: '日期格式化 · observe_time · 替换原字段', status: '启用', updateTime: '2026-11-25 09:20:35', description: '统一 yyyy-MM-dd HH:mm:ss 格式' },
    { componentName: '城市编码映射构件', componentType: '转换构件', sourceTable: 'ods_weather_hourly', metadata: '气象观测', ruleSummary: '编码映射 · city → city_code · 冗余新增', status: '启用', updateTime: '2026-11-25 09:21:02', description: '城市名称映射为国标行政区划编码' },
    { componentName: '车辆坐标类型转换构件', componentType: '转换构件', sourceTable: 'ods_vehicle_traj', metadata: '车辆轨迹', ruleSummary: '类型转换 · lng · 替换原字段', status: '停用', updateTime: '2026-11-24 22:30:00', description: '字符串坐标转数值型' },
    { componentName: '日志级别编码映射构件', componentType: '转换构件', sourceTable: 'ods_legacy_syslog', metadata: '旧系统日志', ruleSummary: '编码映射 · level → level_name · 冗余新增', status: '启用', updateTime: '2026-11-26 18:10:00', description: '数字级别映射为 DEBUG/INFO/WARN/ERROR' },

    // ===== 异常检测构件（8） =====
    { componentName: '人员信息缺失检测构件', componentType: '异常检测构件', sourceTable: 'dim_employee', metadata: '人员组织', ruleSummary: '规则匹配 · 必填字段非空', status: '启用', updateTime: '2026-11-26 08:45:12', description: '手机号、邮箱、部门必填校验' },
    { componentName: '试验读数值域检测构件', componentType: '异常检测构件', sourceTable: 'ods_equip_test', metadata: '装备试验', ruleSummary: '箱线图 · 电压 200~240 / 电流 0~20', status: '启用', updateTime: '2026-11-26 09:10:30', description: '读数超出设备额定值域判定异常' },
    { componentName: '飞行参数离群点检测构件', componentType: '异常检测构件', sourceTable: 'dwd_flight_param', metadata: '飞行参数', ruleSummary: '3σ原则 · 时间序列', status: '启用', updateTime: '2026-11-26 08:20:12', description: '高度、速度等参数 3σ 离群点检测' },
    { componentName: '试验记录缺失检测构件', componentType: '异常检测构件', sourceTable: 'ods_experiment_record', metadata: '历史归档', ruleSummary: '规则匹配 · 关键字段全空', status: '启用', updateTime: '2026-11-25 21:20:08', description: '关键字段全空的记录判定为异常' },
    { componentName: '气象要素突变检测构件', componentType: '异常检测构件', sourceTable: 'ods_weather_hourly', metadata: '气象观测', ruleSummary: '3σ原则 · 相邻时段突变', status: '启用', updateTime: '2026-11-26 07:55:41', description: '温湿度突变超过阈值告警' },
    { componentName: '车辆轨迹重复检测构件', componentType: '异常检测构件', sourceTable: 'ods_vehicle_traj', metadata: '车辆轨迹', ruleSummary: '聚类分析 · GPS 近邻点', status: '停用', updateTime: '2026-11-25 19:00:00', description: '识别异常抖动轨迹' },
    { componentName: '组织编码唯一性检测构件', componentType: '异常检测构件', sourceTable: 'dim_organization', metadata: '人员组织', ruleSummary: '规则匹配 · 同父级唯一', status: '启用', updateTime: '2026-11-25 16:30:00', description: '组织编码同父级下唯一性校验' },
    { componentName: '日志级别合法性检测构件', componentType: '异常检测构件', sourceTable: 'ods_legacy_syslog', metadata: '旧系统日志', ruleSummary: '规则匹配 · 枚举集合', status: '停用', updateTime: '2026-11-26 07:55:41', description: '日志级别必须属于枚举集合' }
  ]
}
