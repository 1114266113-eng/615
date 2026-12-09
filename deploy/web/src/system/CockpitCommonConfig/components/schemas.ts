import type { DialogOption, DialogSection } from './types'

const CHANNELS: DialogOption[] = [
  { label: '飞控数据流（UDP 51001）', value: '飞控数据流' },
  { label: '传感器数据流（UDP 51002）', value: '传感器数据流' },
  { label: '武器总线数据（UDP 51003）', value: '武器总线数据' },
  { label: '电子对抗数据（UDP 51004）', value: '电子对抗数据' },
  { label: '仿真场景数据（UDP 51005）', value: '仿真场景数据' },
  { label: '飞行员行为数据（UDP 51006）', value: '飞行员行为数据' },
  { label: '生理数据（UDP 51007）', value: '生理数据' }
]

const DATASETS: DialogOption[] = [
  { label: '座舱原始数据包', value: '座舱原始数据包' },
  { label: '飞行参数原始集', value: '飞行参数原始集' },
  { label: '生理信号原始集', value: '生理信号原始集' },
  { label: '音视频原始集', value: '音视频原始集' },
  { label: '领域知识文本集', value: '领域知识文本集' }
]

/** 导入解析模板 */
export const TEMPLATE_IMPORT_DIALOG: DialogSection[] = [
  {
    title: '模板文件',
    fields: [
      {
        prop: 'fileName',
        label: '模板文件',
        type: 'upload',
        span: 2,
        required: true,
        accept: '.json,.xlsx,.csv'
      },
      { prop: 'overwrite', label: '覆盖同名模板', type: 'switch', default: false }
    ]
  },
  {
    title: '说明',
    fields: [
      {
        prop: 'remark',
        label: '模板格式',
        type: 'textarea',
        span: 2,
        rows: 3,
        placeholder: '支持 JSON 模板或 Excel 字段映射表；字段：名称、偏移、长度、类型、系数、单位'
      }
    ]
  }
]

/** 数据接口定义 */
export const INTERFACE_DIALOG: DialogSection[] = [
  {
    title: '接口元数据',
    fields: [
      { prop: 'name', label: '接口名称', required: true },
      { prop: 'channel', label: '关联通道', type: 'select', options: CHANNELS, required: true },
      {
        prop: 'dataType',
        label: '数据类型',
        type: 'select',
        required: true,
        default: '浮点',
        options: [
          { label: '浮点', value: '浮点' },
          { label: '整型', value: '整型' },
          { label: '布尔', value: '布尔' },
          { label: '字符串', value: '字符串' }
        ]
      },
      { prop: 'unit', label: '物理单位', required: true, placeholder: '如：°、m、μV' },
      { prop: 'min', label: '数据范围-下限', type: 'number' },
      { prop: 'max', label: '数据范围-上限', type: 'number' },
      { prop: 'frequency', label: '采样频率', type: 'number', min: 1, default: 50, unit: 'Hz' },
      {
        prop: 'status',
        label: '状态',
        type: 'select',
        default: '启用',
        options: [
          { label: '启用', value: '启用' },
          { label: '停用', value: '停用' },
          { label: '草稿', value: '草稿' }
        ]
      }
    ]
  },
  {
    title: '说明',
    fields: [{ prop: 'remark', label: '备注', type: 'textarea', span: 2, rows: 2 }]
  }
]

/** 批量导入接口 */
export const INTERFACE_IMPORT_DIALOG: DialogSection[] = [
  {
    title: '导入文件',
    fields: [
      {
        prop: 'fileName',
        label: '接口清单',
        type: 'upload',
        span: 2,
        required: true,
        accept: '.xlsx,.csv,.json'
      },
      {
        prop: 'mode',
        label: '导入模式',
        type: 'radio-group',
        span: 2,
        default: '追加',
        options: [
          { label: '追加（同名跳过）', value: '追加' },
          { label: '覆盖（同名更新）', value: '覆盖' }
        ]
      }
    ]
  },
  {
    title: '说明',
    fields: [
      {
        prop: 'remark',
        label: '模板说明',
        type: 'textarea',
        span: 2,
        rows: 3,
        placeholder: '表头：接口名称、关联通道、数据类型、下限、上限、采样频率、物理单位'
      }
    ]
  }
]

/** 数据标识管理 */
export const IDENTIFIER_DIALOG: DialogSection[] = [
  {
    title: '标识定义',
    fields: [
      { prop: 'name', label: '标识名称', required: true, placeholder: '如：飞控俯仰角' },
      { prop: 'code', label: '标识编码', required: true, placeholder: '如：FLT-PITCH' },
      {
        prop: 'dataType',
        label: '数据类型',
        type: 'select',
        default: '浮点',
        options: [
          { label: '浮点', value: '浮点' },
          { label: '整型', value: '整型' },
          { label: '布尔', value: '布尔' },
          { label: '字符串', value: '字符串' }
        ]
      },
      { prop: 'unit', label: '物理单位', required: true, placeholder: '如：°、m、μV' },
      { prop: 'range', label: '数据范围', placeholder: '如：-90 ~ 90' },
      { prop: 'channel', label: '关联接口 / 通道', type: 'select', options: CHANNELS },
      {
        prop: 'domain',
        label: '业务领域',
        type: 'select',
        options: [
          { label: '航电飞控', value: '航电飞控' },
          { label: '航电传感器', value: '航电传感器' },
          { label: '航电武器', value: '航电武器' },
          { label: '电子对抗', value: '电子对抗' },
          { label: '飞行员行为', value: '飞行员行为' },
          { label: '飞行员生理', value: '飞行员生理' },
          { label: '领域知识', value: '领域知识' }
        ]
      },
      { prop: 'version', label: '版本号', default: 'V1.0', placeholder: '如：V1.0' },
      {
        prop: 'status',
        label: '状态',
        type: 'select',
        default: '启用',
        options: [
          { label: '启用', value: '启用' },
          { label: '停用', value: '停用' },
          { label: '草稿', value: '草稿' }
        ]
      },
      { prop: 'remark', label: '说明', type: 'textarea', span: 2, rows: 2 }
    ]
  }
]

/** 清洗规则 */
export const CLEAN_RULE_DIALOG: DialogSection[] = [
  {
    title: '规则信息',
    fields: [
      { prop: 'name', label: '规则名称', required: true, placeholder: '如：缺失值线性插补' },
      {
        prop: 'type',
        label: '清洗类型',
        type: 'select',
        required: true,
        default: '缺失值插补',
        options: [
          { label: '缺失值插补', value: '缺失值插补' },
          { label: '滤波', value: '滤波' },
          { label: '时间戳同步', value: '时间戳同步' },
          { label: '冗余数据去重', value: '冗余数据去重' },
          { label: '文本规范化', value: '文本规范化' },
          { label: '异常值校正', value: '异常值校正' },
          { label: '单位换算', value: '单位换算' }
        ]
      },
      { prop: 'channels', label: '适用通道', type: 'checkbox-group', span: 2, default: ['飞控数据流'], options: CHANNELS },
      {
        prop: 'params',
        label: '规则参数',
        type: 'textarea',
        span: 2,
        rows: 3,
        default: '窗口长度：5\n插值方式：线性\n缺失率阈值：5%'
      }
    ]
  },
  {
    title: '试运行与版本',
    fields: [
      { prop: 'sampleSize', label: '试运行样本', type: 'number', min: 1, default: 1000, unit: '条' },
      { prop: 'version', label: '版本号', default: 'V1.0' },
      { prop: 'autoPublish', label: '试运行通过后发布', type: 'switch', default: false },
      { prop: 'remark', label: '说明', type: 'textarea', span: 2, rows: 2 }
    ]
  }
]

/** 转换规则 */
export const TRANSFORM_RULE_DIALOG: DialogSection[] = [
  {
    title: '规则信息',
    fields: [
      { prop: 'name', label: '规则名称', required: true, placeholder: '如：飞控参数标准化转换' },
      {
        prop: 'type',
        label: '转换类型',
        type: 'select',
        required: true,
        default: '数据类型转换',
        options: [
          { label: '数据格式转换', value: '数据格式转换' },
          { label: '字符编码转换', value: '字符编码转换' },
          { label: '数据类型转换', value: '数据类型转换' },
          { label: '物理单位转换', value: '物理单位转换' },
          { label: '坐标格式转换', value: '坐标格式转换' }
        ]
      },
      { prop: 'source', label: '源格式 / 结构', required: true, placeholder: '如：JSON / flight_raw' },
      { prop: 'target', label: '目标格式 / 结构', required: true, placeholder: '如：Parquet / flight_std' },
      { prop: 'dataset', label: '适用数据集', type: 'select', options: DATASETS, span: 2 },
      {
        prop: 'expression',
        label: '转换表达式 / 字段映射',
        type: 'textarea',
        span: 2,
        rows: 4,
        default: 'pitch_deg = pitch_raw * 0.01\naltitude_m = altitude_raw * 0.25'
      }
    ]
  },
  {
    title: '版本',
    fields: [
      { prop: 'version', label: '版本号', default: 'V1.0' },
      { prop: 'trial', label: '样本试运行', type: 'switch', default: true },
      { prop: 'remark', label: '说明', type: 'textarea', span: 2, rows: 2 }
    ]
  }
]
