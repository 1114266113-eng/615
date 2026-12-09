import type { DialogOption, DialogSection } from './types'

const DATASETS: DialogOption[] = [
  { label: '座舱原始数据包（SC-2026-1118-03）', value: '座舱原始数据包（SC-2026-1118-03）' },
  { label: '飞行参数原始集（SC-2026-1118-02）', value: '飞行参数原始集（SC-2026-1118-02）' },
  { label: '生理信号原始集（SC-2026-1117-01）', value: '生理信号原始集（SC-2026-1117-01）' },
  { label: '音视频原始集（SC-2026-1118-03）', value: '音视频原始集（SC-2026-1118-03）' },
  { label: '领域知识文本集', value: '领域知识文本集' }
]

const SCENES: DialogOption[] = [
  { label: 'SC-2026-1118-03 空战对抗（第 3 轮）', value: 'SC-2026-1118-03' },
  { label: 'SC-2026-1118-02 目标识别（第 2 轮）', value: 'SC-2026-1118-02' },
  { label: 'SC-2026-1117-01 长航时巡航（第 1 轮）', value: 'SC-2026-1117-01' },
  { label: 'SC-2026-1117-02 应急处置（第 2 轮）', value: 'SC-2026-1117-02' },
  { label: 'SC-2026-1116-01 武器发射（第 1 轮）', value: 'SC-2026-1116-01' }
]

const CHANNELS: DialogOption[] = [
  { label: '飞控数据流', value: '飞控数据流' },
  { label: '传感器数据流', value: '传感器数据流' },
  { label: '武器总线数据', value: '武器总线数据' },
  { label: '电子对抗数据', value: '电子对抗数据' },
  { label: '仿真场景数据', value: '仿真场景数据' },
  { label: '飞行员行为数据', value: '飞行员行为数据' },
  { label: '生理数据', value: '生理数据' },
  { label: '座舱语音', value: '座舱语音' }
]

const PIPELINES: DialogOption[] = [
  { label: '标准清洗流水线 V3', value: '标准清洗流水线 V3' },
  { label: '生理信号专用流水线 V2', value: '生理信号专用流水线 V2' },
  { label: '音视频特征流水线 V1', value: '音视频特征流水线 V1' },
  { label: '空战对抗宽表流水线 V2', value: '空战对抗宽表流水线 V2' }
]

const EXPORT_FORMATS: DialogOption[] = [
  { label: 'JSONL', value: 'JSONL' },
  { label: 'CSV', value: 'CSV' },
  { label: 'Parquet', value: 'Parquet' },
  { label: 'HuggingFace Dataset', value: 'HuggingFace Dataset' },
  { label: 'COCO', value: 'COCO' }
]

/** 发起治理 */
export const GOV_START_DIALOG: DialogSection[] = [
  {
    title: '治理对象',
    fields: [
      { prop: 'dataset', label: '数据集', type: 'select', options: DATASETS, required: true, span: 2 },
      { prop: 'scene', label: '关联场次', type: 'select', options: SCENES },
      { prop: 'pipeline', label: '治理流水线', type: 'select', options: PIPELINES, required: true },
      {
        prop: 'trigger',
        label: '触发方式',
        type: 'radio-group',
        span: 2,
        default: '手动',
        options: [
          { label: '手动触发', value: '手动' },
          { label: '采集完成后自动', value: '采集完成后自动' }
        ]
      }
    ]
  },
  {
    title: '执行设置',
    fields: [
      { prop: 'healthCheck', label: '执行前质量体检', type: 'switch', default: true },
      {
        prop: 'priority',
        label: '优先级',
        type: 'select',
        default: '中',
        options: [
          { label: '高', value: '高' },
          { label: '中', value: '中' },
          { label: '低', value: '低' }
        ]
      },
      { prop: 'remark', label: '备注', type: 'textarea', span: 2, rows: 2 }
    ]
  }
]

/** 去重规则 */
export const DEDUP_RULE_DIALOG: DialogSection[] = [
  {
    title: '判重规则',
    fields: [
      { prop: 'name', label: '规则名称', required: true, default: '标准去重规则 R2', span: 2 },
      {
        prop: 'keys',
        label: '判重主键',
        type: 'checkbox-group',
        span: 2,
        required: true,
        default: ['场次标识', '通道标识', '采样时标'],
        options: [
          { label: '场次标识', value: '场次标识' },
          { label: '通道标识', value: '通道标识' },
          { label: '采样时标', value: '采样时标' }
        ]
      },
      { prop: 'window', label: '滑动时间窗', type: 'number', min: 1, default: 200, unit: 'ms' },
      {
        prop: 'sourcePriority',
        label: '来源优先级',
        type: 'select',
        default: '机载直录 > 遥测下传 > 仿真回放',
        options: [
          { label: '机载直录 > 遥测下传 > 仿真回放', value: '机载直录 > 遥测下传 > 仿真回放' },
          { label: '遥测下传 > 机载直录 > 仿真回放', value: '遥测下传 > 机载直录 > 仿真回放' },
          { label: '仿真回放 > 机载直录 > 遥测下传', value: '仿真回放 > 机载直录 > 遥测下传' }
        ]
      }
    ]
  },
  {
    title: '执行设置',
    fields: [
      { prop: 'streaming', label: '在线流式去重', type: 'switch', default: true },
      { prop: 'mergeLog', label: '记录合并日志', type: 'switch', default: true },
      { prop: 'remark', label: '说明', type: 'textarea', span: 2, rows: 2 }
    ]
  }
]

/** 校正与缺失补全 */
export const FIX_RULE_DIALOG: DialogSection[] = [
  {
    title: '错误校正',
    fields: [
      { prop: 'name', label: '规则名称', required: true, default: '校正与补全规则 V2', span: 2 },
      { prop: 'rangeCheck', label: '值域校验', type: 'switch', default: true },
      { prop: 'rateCheck', label: '变化率校验', type: 'switch', default: true },
      { prop: 'relationCheck', label: '关联校验', type: 'switch', default: true },
      {
        prop: 'statJudge',
        label: '统计判据',
        type: 'select',
        default: 'IQR + Z 值',
        options: [
          { label: 'IQR 四分位距', value: 'IQR' },
          { label: '滑动窗口 Z 值', value: 'Z值' },
          { label: 'IQR + Z 值', value: 'IQR + Z 值' },
          { label: '不使用', value: '不使用' }
        ]
      },
      { prop: 'textNorm', label: '文本规范化', type: 'switch', default: true }
    ]
  },
  {
    title: '缺失补全',
    fields: [
      {
        prop: 'shortMethod',
        label: '短时插值',
        type: 'select',
        default: '线性 / PCHIP',
        options: [
          { label: '线性插值', value: '线性' },
          { label: 'PCHIP 分段三次', value: 'PCHIP' },
          { label: '前值保持', value: '前值保持' }
        ]
      },
      {
        prop: 'longMethod',
        label: '长时处理',
        type: 'select',
        default: '默认值填充',
        options: [
          { label: '默认值填充', value: '默认值填充' },
          { label: '标记无效区间', value: '标记无效区间' }
        ]
      },
      { prop: 'missingRate', label: '缺失率阈值', type: 'number', min: 0, max: 100, default: 5, unit: '%' },
      { prop: 'defaultValue', label: '默认值', placeholder: '如：0 或 前值' },
      { prop: 'remark', label: '说明', type: 'textarea', span: 2, rows: 2 }
    ]
  }
]

/** 时间对齐参数 */
export const TIME_SYNC_DIALOG: DialogSection[] = [
  {
    title: '时间基准',
    fields: [
      {
        prop: 'master',
        label: '母钟来源',
        type: 'select',
        required: true,
        default: 'PTP',
        options: [
          { label: 'PTP（IEEE 1588）', value: 'PTP' },
          { label: 'GPS', value: 'GPS' },
          { label: '北斗', value: '北斗' }
        ]
      },
      { prop: 'resync', label: '复测周期', type: 'number', min: 1, default: 30, unit: 's' },
      {
        prop: 'grid',
        label: '时标网格',
        type: 'select',
        default: '10 ms',
        options: [
          { label: '1 ms', value: '1 ms' },
          { label: '10 ms', value: '10 ms' },
          { label: '20 ms', value: '20 ms' },
          { label: '40 ms', value: '40 ms' }
        ]
      },
      { prop: 'threshold', label: '对齐告警阈值', type: 'number', min: 0, default: 1, unit: 'ms' }
    ]
  },
  {
    title: '误差处理',
    fields: [
      { prop: 'rtt', label: '扣减网络往返时延', type: 'switch', default: true },
      { prop: 'saveError', label: '保存误差项', type: 'switch', default: true },
      { prop: 'remark', label: '说明', type: 'textarea', span: 2, rows: 2 }
    ]
  }
]

/** 重采样规则 */
export const RESAMPLE_RULE_DIALOG: DialogSection[] = [
  {
    title: '频率与方式',
    fields: [
      { prop: 'name', label: '规则名称', required: true, default: '统一 50 Hz 重采样', span: 2 },
      { prop: 'sourceRate', label: '源频率', type: 'number', min: 1, default: 10, unit: 'Hz' },
      { prop: 'targetRate', label: '目标频率', type: 'number', min: 1, required: true, default: 50, unit: 'Hz' },
      {
        prop: 'upMethod',
        label: '升采样插值',
        type: 'select',
        default: 'PCHIP',
        options: [
          { label: '线性插值', value: '线性' },
          { label: 'PCHIP 分段三次', value: 'PCHIP' },
          { label: '多项式拟合', value: '多项式拟合' }
        ]
      },
      {
        prop: 'downMethod',
        label: '降采样方式',
        type: 'select',
        default: '窗口均值',
        options: [
          { label: '窗口均值', value: '窗口均值' },
          { label: '峰值保持', value: '峰值保持' }
        ]
      },
      {
        prop: 'filter',
        label: '低通滤波',
        type: 'select',
        default: 'Butterworth',
        options: [
          { label: '不使用', value: '无' },
          { label: 'Butterworth', value: 'Butterworth' },
          { label: '滑动平均', value: '滑动平均' }
        ]
      }
    ]
  },
  {
    title: '适用通道',
    fields: [
      {
        prop: 'channels',
        label: '适用通道',
        type: 'checkbox-group',
        span: 2,
        default: ['飞控数据流', '传感器数据流', '生理数据'],
        options: CHANNELS
      },
      { prop: 'remark', label: '说明', type: 'textarea', span: 2, rows: 2 }
    ]
  }
]

/** 新建 / 编辑流水线 */
export const PIPELINE_DIALOG: DialogSection[] = [
  {
    title: '流水线信息',
    fields: [
      { prop: 'name', label: '流水线名称', required: true, placeholder: '如：标准清洗流水线 V3' },
      { prop: 'dataset', label: '适用数据集', type: 'select', options: DATASETS },
      {
        prop: 'stages',
        label: '治理阶段',
        type: 'checkbox-group',
        span: 2,
        required: true,
        default: ['去重', '校正', '补缺', '对齐', '重采样', '转换'],
        options: [
          { label: '去重', value: '去重' },
          { label: '校正', value: '校正' },
          { label: '补缺', value: '补缺' },
          { label: '对齐', value: '对齐' },
          { label: '重采样', value: '重采样' },
          { label: '转换', value: '转换' },
          { label: '关联', value: '关联' }
        ]
      },
      {
        prop: 'operators',
        label: '算子顺序',
        type: 'textarea',
        span: 2,
        rows: 3,
        default: '去重 R2 → 值域校正 → 缺失插补 → 时间戳对齐 → 50Hz 重采样 → 单位/坐标转换',
        tip: '按执行顺序填写，前一步输出作为后一步输入；可在保存后于编排视图中调整。'
      }
    ]
  },
  {
    title: '试运行与发布',
    fields: [
      { prop: 'sampleSize', label: '试运行样本', type: 'number', min: 1, default: 1000, unit: '条' },
      { prop: 'version', label: '版本说明', placeholder: '如：新增 PCHIP 插值' },
      { prop: 'autoRun', label: '发布后自动执行', type: 'switch', default: false },
      { prop: 'remark', label: '说明', type: 'textarea', span: 2, rows: 2 }
    ]
  }
]

/** 转换规则 / 字段映射 */
export const MAPPING_DIALOG: DialogSection[] = [
  {
    title: '映射模板',
    fields: [
      { prop: 'name', label: '模板名称', required: true, default: '飞控参数标准化映射' },
      { prop: 'source', label: '源结构', required: true, placeholder: '如：flight_raw' },
      { prop: 'target', label: '目标结构', required: true, placeholder: '如：flight_std' },
      {
        prop: 'modes',
        label: '映射方式',
        type: 'checkbox-group',
        span: 2,
        default: ['重命名', '类型转换', '量纲缩放'],
        options: [
          { label: '字段重命名', value: '重命名' },
          { label: '类型转换', value: '类型转换' },
          { label: '多字段拼接', value: '多字段拼接' },
          { label: '时标格式化', value: '时标格式化' },
          { label: '量纲缩放', value: '量纲缩放' },
          { label: '常量填充', value: '常量填充' }
        ]
      },
      {
        prop: 'expression',
        label: '映射表达式',
        type: 'textarea',
        span: 2,
        rows: 4,
        default: 'pitch_deg = pitch_raw * 0.01\naltitude_m = altitude_raw * 0.25\nsample_time = to_utc(ts_us)'
      }
    ]
  },
  {
    title: '校验',
    fields: [
      { prop: 'check', label: '保存前一致性检查', type: 'switch', default: true },
      { prop: 'trial', label: '样本试运行', type: 'switch', default: true },
      { prop: 'remark', label: '说明', type: 'textarea', span: 2, rows: 2 }
    ]
  }
]

/** 原点标定 */
export const COORD_CALIBRATION_DIALOG: DialogSection[] = [
  {
    title: '场地原点',
    fields: [
      { prop: 'site', label: '试验场地', required: true, placeholder: '如：某试飞基地 2 号场' },
      { prop: 'longitude', label: '经度', required: true, placeholder: '如：116.4123' },
      { prop: 'latitude', label: '纬度', required: true, placeholder: '如：39.8123' },
      { prop: 'height', label: '高程', type: 'number', default: 45, unit: 'm' },
      { prop: 'rotation', label: '旋转角', type: 'number', default: 0, unit: '°' },
      { prop: 'date', label: '标定日期', type: 'date', required: true },
      { prop: 'operator', label: '标定人', required: true },
      { prop: 'remark', label: '备注', type: 'textarea', span: 2, rows: 2 }
    ]
  }
]

/** 坐标转换 */
export const COORD_CONVERT_DIALOG: DialogSection[] = [
  {
    title: '转换设置',
    fields: [
      {
        prop: 'source',
        label: '源坐标系',
        type: 'select',
        required: true,
        default: 'WGS-84',
        options: [
          { label: 'WGS-84 经纬高', value: 'WGS-84' },
          { label: 'ECEF 地心地固', value: 'ECEF' },
          { label: 'ENU / NED 东北天', value: 'ENU/NED' },
          { label: '机体坐标系', value: '机体' },
          { label: '气流坐标系', value: '气流' },
          { label: '航迹坐标系', value: '航迹' }
        ]
      },
      {
        prop: 'target',
        label: '目标坐标系',
        type: 'select',
        required: true,
        default: '机体',
        options: [
          { label: 'WGS-84 经纬高', value: 'WGS-84' },
          { label: 'ECEF 地心地固', value: 'ECEF' },
          { label: 'ENU / NED 东北天', value: 'ENU/NED' },
          { label: '机体坐标系', value: '机体' },
          { label: '气流坐标系', value: '气流' },
          { label: '航迹坐标系', value: '航迹' }
        ]
      },
      {
        prop: 'attitude',
        label: '姿态表示',
        type: 'select',
        default: '欧拉角',
        options: [
          { label: '欧拉角', value: '欧拉角' },
          { label: '方向余弦矩阵 DCM', value: 'DCM' },
          { label: '四元数', value: '四元数' }
        ]
      },
      { prop: 'input', label: '输入值', span: 2, placeholder: '如：经度 116.4123，纬度 39.8123，高程 8120' },
      { prop: 'result', label: '换算结果', type: 'static', span: 2 },
      { prop: 'verify', label: '加入样例集验证', type: 'switch', default: true }
    ]
  }
]

/** 保存检索结果为数据集 */
export const SEARCH_EXPORT_DIALOG: DialogSection[] = [
  {
    title: '检索结果',
    fields: [
      { prop: 'name', label: '数据集名称', required: true, placeholder: '如：过载超限-空战对抗-20261118' },
      { prop: 'format', label: '导出格式', type: 'select', options: EXPORT_FORMATS, required: true },
      { prop: 'scenes', label: '命中场次', type: 'static' },
      { prop: 'rows', label: '命中条数', type: 'static' },
      { prop: 'background', label: '后台执行', type: 'switch', default: true },
      { prop: 'recordCondition', label: '留存检索条件', type: 'switch', default: true },
      { prop: 'remark', label: '备注', type: 'textarea', span: 2, rows: 2 }
    ]
  }
]

/** 数值条件 */
export const SEARCH_NUMERIC_DIALOG: DialogSection[] = [
  {
    title: '数值筛选条件',
    fields: [
      { prop: 'channel', label: '通道', type: 'select', options: CHANNELS, required: true },
      { prop: 'parameter', label: '参数', required: true, placeholder: '如：法向过载' },
      {
        prop: 'operator',
        label: '运算符',
        type: 'select',
        default: '大于',
        options: [
          { label: '大于', value: '大于' },
          { label: '小于', value: '小于' },
          { label: '大于等于', value: '大于等于' },
          { label: '小于等于', value: '小于等于' },
          { label: '介于', value: '介于' }
        ]
      },
      { prop: 'threshold', label: '阈值', type: 'number', required: true, default: 6 },
      { prop: 'duration', label: '持续时间', type: 'number', min: 0, default: 1, unit: 's' },
      {
        prop: 'logic',
        label: '与已有条件关系',
        type: 'radio-group',
        default: '且',
        options: [
          { label: '且', value: '且' },
          { label: '或', value: '或' }
        ]
      }
    ]
  }
]

/** 新建标注任务 */
export const LABEL_TASK_DIALOG: DialogSection[] = [
  {
    title: '标注对象',
    fields: [
      { prop: 'dataset', label: '数据集', type: 'select', options: DATASETS, required: true, span: 2 },
      {
        prop: 'channels',
        label: '标注通道',
        type: 'checkbox-group',
        span: 2,
        required: true,
        default: ['飞控数据流', '飞行员行为数据', '生理数据'],
        options: CHANNELS
      },
      {
        prop: 'tagTree',
        label: '标签树',
        type: 'select',
        required: true,
        default: '机动动作 + 座舱事件',
        options: [
          { label: '机动动作 + 座舱事件', value: '机动动作 + 座舱事件' },
          { label: '生理负荷等级', value: '生理负荷等级' },
          { label: '气象环境', value: '气象环境' }
        ]
      },
      { prop: 'annotator', label: '标注人', required: true, placeholder: '如：张伟' }
    ]
  },
  {
    title: '智能辅助',
    fields: [
      { prop: 'aiAssist', label: 'AI 辅助标注', type: 'switch', default: true },
      { prop: 'gtRule', label: 'GT 规则学习', type: 'switch', default: true },
      { prop: 'copyChannels', label: '主通道标注复制', type: 'switch', default: true },
      { prop: 'blind', label: '双人盲审', type: 'switch', default: true },
      { prop: 'remark', label: '备注', type: 'textarea', span: 2, rows: 2 }
    ]
  }
]

/** 标注质量审核 */
export const LABEL_REVIEW_DIALOG: DialogSection[] = [
  {
    title: '审核信息',
    fields: [
      { prop: 'batch', label: '标注批次', type: 'static' },
      { prop: 'kappa', label: 'Kappa 系数', type: 'static' },
      { prop: 'conflicts', label: '冲突条数', type: 'static' },
      { prop: 'annotator', label: '标注人', type: 'static' },
      {
        prop: 'conclusion',
        label: '审核结论',
        type: 'radio-group',
        span: 2,
        required: true,
        default: '通过',
        options: [
          { label: '通过', value: '通过' },
          { label: '存疑', value: '存疑' },
          { label: '退回', value: '退回' }
        ]
      },
      { prop: 'arbitrator', label: '仲裁人', placeholder: '存疑/退回时填写' },
      { prop: 'opinion', label: '审核意见', type: 'textarea', span: 2, rows: 3 }
    ]
  }
]

/** 导出标准数据集 */
export const LABEL_EXPORT_DIALOG: DialogSection[] = [
  {
    title: '导出设置',
    fields: [
      { prop: 'name', label: '数据集名称', required: true, placeholder: '如：空战对抗标注集 v1' },
      { prop: 'format', label: '导出格式', type: 'select', options: EXPORT_FORMATS, required: true },
      { prop: 'version', label: '版本号', default: '自动生成', disabled: true },
      { prop: 'manifest', label: '附带元数据清单', type: 'switch', default: true },
      { prop: 'remark', label: '备注', type: 'textarea', span: 2, rows: 2 }
    ]
  }
]

/** 问答对抽取任务 */
export const QA_TASK_DIALOG: DialogSection[] = [
  {
    title: '抽取对象',
    fields: [
      {
        prop: 'source',
        label: '文档 / 知识集',
        type: 'select',
        span: 2,
        required: true,
        options: [
          { label: '飞行手册_第3册.pdf', value: '飞行手册_第3册.pdf' },
          { label: '航电系统操作手册.docx', value: '航电系统操作手册.docx' },
          { label: '座舱告警说明.pdf', value: '座舱告警说明.pdf' },
          { label: '领域知识文本集（全部）', value: '领域知识文本集（全部）' }
        ]
      },
      {
        prop: 'splitMode',
        label: '分段方式',
        type: 'radio-group',
        span: 2,
        default: '语义段落',
        options: [
          { label: '语义段落', value: '语义段落' },
          { label: '按字数', value: '字数' },
          { label: '按 token', value: 'token' }
        ]
      },
      { prop: 'splitLength', label: '分段长度', type: 'number', min: 100, default: 800 },
      { prop: 'fileLimit', label: '单文件上限', type: 'number', min: 1, default: 200, unit: '条' },
      { prop: 'perSegment', label: '每段条数', type: 'number', min: 1, default: 3, unit: '条' }
    ]
  },
  {
    title: '生成与索引',
    fields: [
      {
        prop: 'model',
        label: '抽取模型',
        type: 'select',
        default: '本地大模型（默认）',
        options: [
          { label: '本地大模型（默认）', value: '本地大模型（默认）' },
          { label: '本地大模型（高精度）', value: '本地大模型（高精度）' }
        ]
      },
      { prop: 'autoIndex', label: '自动建立原文索引', type: 'switch', default: true },
      { prop: 'remark', label: '备注', type: 'textarea', span: 2, rows: 2 }
    ]
  }
]

/** 编辑问答对 */
export const QA_EDIT_DIALOG: DialogSection[] = [
  {
    title: '问答内容',
    fields: [
      { prop: 'question', label: '问题', required: true, span: 2 },
      { prop: 'answer', label: '答案', type: 'textarea', span: 2, rows: 4, required: true },
      { prop: 'tags', label: '标签', placeholder: '如：告警处置 / 液压系统' },
      {
        prop: 'status',
        label: '状态',
        type: 'select',
        default: '待审',
        options: [
          { label: '待审', value: '待审' },
          { label: '通过', value: '通过' },
          { label: '合并', value: '合并' },
          { label: '删除', value: '删除' }
        ]
      },
      { prop: 'source', label: '原文出处', type: 'static', span: 2 },
      { prop: 'duplicate', label: '重复度', type: 'static' }
    ]
  }
]

/** 多维关联合并 */
export const MERGE_TASK_DIALOG: DialogSection[] = [
  {
    title: '关联设置',
    fields: [
      { prop: 'scene', label: '场次', type: 'select', options: SCENES, required: true },
      {
        prop: 'keys',
        label: '关联键',
        type: 'checkbox-group',
        span: 2,
        default: ['场次编号', '通道标识', '统一时标'],
        options: [
          { label: '场次编号', value: '场次编号' },
          { label: '通道标识', value: '通道标识' },
          { label: '统一时标', value: '统一时标' }
        ]
      },
      { prop: 'baseRate', label: '基准频率', type: 'number', min: 1, required: true, default: 50, unit: 'Hz' },
      { prop: 'output', label: '输出宽表名', placeholder: '如：wide_sc_20261118_03' },
      {
        prop: 'channels',
        label: '参与通道',
        type: 'checkbox-group',
        span: 2,
        default: ['飞控数据流', '传感器数据流', '飞行员行为数据', '生理数据'],
        options: CHANNELS
      }
    ]
  },
  {
    title: '对齐与空值',
    fields: [
      {
        prop: 'interp',
        label: '连续量插值',
        type: 'select',
        default: 'PCHIP',
        options: [
          { label: '线性插值', value: '线性' },
          { label: 'PCHIP 分段三次', value: 'PCHIP' }
        ]
      },
      {
        prop: 'event',
        label: '离散事件处理',
        type: 'select',
        default: '就近归入网格',
        options: [
          { label: '就近归入网格', value: '就近归入网格' },
          { label: '单独事件表', value: '单独事件表' }
        ]
      },
      { prop: 'nullSource', label: '空值标注来源', type: 'switch', default: true },
      { prop: 'remark', label: '说明', type: 'textarea', span: 2, rows: 2 }
    ]
  }
]

/** 数据分层迁移 */
export const STORAGE_TIER_DIALOG: DialogSection[] = [
  {
    title: '迁移设置',
    fields: [
      { prop: 'dataset', label: '数据集', type: 'select', options: DATASETS, required: true, span: 2 },
      {
        prop: 'tier',
        label: '目标层级',
        type: 'radio-group',
        span: 2,
        required: true,
        default: '温',
        options: [
          { label: '热数据（本地高速盘）', value: '热' },
          { label: '温数据（保留索引）', value: '温' },
          { label: '冷数据（压缩归档）', value: '冷' }
        ]
      },
      {
        prop: 'strategy',
        label: '迁移策略',
        type: 'select',
        default: '按访问热度自动',
        options: [
          { label: '按访问热度自动', value: '自动' },
          { label: '手动执行', value: '手动' }
        ]
      },
      { prop: 'compress', label: '压缩归档', type: 'switch', default: true },
      { prop: 'remark', label: '备注', type: 'textarea', span: 2, rows: 2 }
    ]
  }
]

/** 版本对比 */
export const LINEAGE_COMPARE_DIALOG: DialogSection[] = [
  {
    title: '对比版本',
    fields: [
      {
        prop: 'versionA',
        label: '版本 A',
        type: 'select',
        required: true,
        options: [
          { label: 'V20261118.03（当前）', value: 'V20261118.03' },
          { label: 'V20261118.02', value: 'V20261118.02' },
          { label: 'V20261117.01', value: 'V20261117.01' }
        ]
      },
      {
        prop: 'versionB',
        label: '版本 B',
        type: 'select',
        required: true,
        options: [
          { label: 'V20261118.02', value: 'V20261118.02' },
          { label: 'V20261117.01', value: 'V20261117.01' },
          { label: 'V20261116.01', value: 'V20261116.01' }
        ]
      },
      {
        prop: 'items',
        label: '对比项',
        type: 'checkbox-group',
        span: 2,
        default: ['字段增删', '记录条数', '中间节点', '参数版本'],
        options: [
          { label: '字段增删', value: '字段增删' },
          { label: '记录条数', value: '记录条数' },
          { label: '中间节点', value: '中间节点' },
          { label: '参数版本', value: '参数版本' }
        ]
      },
      { prop: 'report', label: '生成对比报告', type: 'switch', default: true }
    ]
  }
]

/** 字段血缘 */
export const LINEAGE_FIELD_DIALOG: DialogSection[] = [
  {
    title: '字段信息',
    fields: [
      { prop: 'field', label: '字段名称', required: true, placeholder: '如：pitch_deg' },
      { prop: 'dataset', label: '所属数据集', type: 'static' },
      { prop: 'upstream', label: '上游数据集', type: 'static' },
      { prop: 'downstream', label: '下游数据集', type: 'static' },
      { prop: 'operator', label: '处理算子', type: 'static' },
      { prop: 'paramVersion', label: '参数版本', type: 'static' },
      {
        prop: 'path',
        label: '血缘路径',
        type: 'textarea',
        span: 2,
        rows: 4,
        disabled: true
      }
    ]
  }
]
