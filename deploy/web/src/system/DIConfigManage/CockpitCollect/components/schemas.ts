import type { DialogOption, DialogSection } from './types'

const DATA_CATEGORIES: DialogOption[] = [
  { label: '航电-飞控', value: '航电-飞控' },
  { label: '航电-传感器', value: '航电-传感器' },
  { label: '航电-武器', value: '航电-武器' },
  { label: '航电-电子对抗', value: '航电-电子对抗' },
  { label: '仿真场景', value: '仿真场景' },
  { label: '飞行员行为', value: '飞行员行为' },
  { label: '飞行员生理', value: '飞行员生理' },
  { label: '领域知识文本', value: '领域知识文本' }
]

const SCENE_OPTIONS: DialogOption[] = [
  { label: 'SC-2026-1118-03 空战对抗（第 3 轮）', value: 'SC-2026-1118-03' },
  { label: 'SC-2026-1118-02 目标识别（第 2 轮）', value: 'SC-2026-1118-02' },
  { label: 'SC-2026-1117-01 长航时巡航（第 1 轮）', value: 'SC-2026-1117-01' },
  { label: 'SC-2026-1117-02 应急处置（第 2 轮）', value: 'SC-2026-1117-02' },
  { label: 'SC-2026-1116-01 武器发射（第 1 轮）', value: 'SC-2026-1116-01' }
]

const CHANNEL_OPTIONS: DialogOption[] = [
  { label: '飞控数据流（UDP 51001）', value: '飞控数据流' },
  { label: '传感器数据流（UDP 51002）', value: '传感器数据流' },
  { label: '武器总线数据（UDP 51003）', value: '武器总线数据' },
  { label: '电子对抗数据（UDP 51004）', value: '电子对抗数据' },
  { label: '仿真场景数据（UDP 51005）', value: '仿真场景数据' },
  { label: '飞行员行为数据（UDP 51006）', value: '飞行员行为数据' },
  { label: '生理数据（UDP 51007）', value: '生理数据' },
  { label: '领域知识文本（UDP 51008）', value: '领域知识文本' }
]

const PROTOCOLS: DialogOption[] = [
  { label: 'UDP', value: 'UDP' },
  { label: 'TCP', value: 'TCP' },
  { label: 'DDS', value: 'DDS' },
  { label: 'HTTP', value: 'HTTP' },
  { label: '消息队列', value: '消息队列' }
]

const DOMAINS: DialogOption[] = [
  { label: '座舱人机工效', value: '座舱人机工效' },
  { label: '生理负荷评估', value: '生理负荷评估' },
  { label: '武器操控', value: '武器操控' },
  { label: '电子对抗', value: '电子对抗' },
  { label: '飞行训练', value: '飞行训练' }
]

/** 新增 / 编辑 UDP 通道 */
export const CHANNEL_DIALOG: DialogSection[] = [
  {
    title: '基本信息',
    fields: [
      { prop: 'name', label: '通道名称', required: true, placeholder: '如：飞控数据流' },
      { prop: 'category', label: '数据类别', type: 'select', options: DATA_CATEGORIES, required: true },
      { prop: 'vendor', label: '设备 / 来源', placeholder: '如：飞控计算机' },
      { prop: 'protocol', label: '接入协议', type: 'select', options: PROTOCOLS, required: true, default: 'UDP' }
    ]
  },
  {
    title: '网络参数',
    fields: [
      { prop: 'ip', label: 'IP 地址', required: true, placeholder: '192.168.10.21' },
      { prop: 'port', label: '端口', type: 'number', min: 1, max: 65535, required: true, default: 51001 },
      { prop: 'frequency', label: '采样频率', type: 'number', min: 1, max: 10000, default: 50, unit: 'Hz' },
      { prop: 'realtime', label: '实时接收', type: 'switch', default: true }
    ]
  },
  {
    title: '帧结构（按设备 ICD 配置）',
    fields: [
      {
        prop: 'frameFormat',
        label: '帧格式',
        type: 'select',
        required: true,
        default: '自定义二进制（0xEB90）',
        options: [
          { label: '自定义二进制（0xEB90）', value: '自定义二进制（0xEB90）' },
          { label: 'JSON 报文', value: 'JSON 报文' },
          { label: 'ACMI', value: 'ACMI' },
          { label: 'txt 文本', value: 'txt 文本' }
        ]
      },
      { prop: 'syncWord', label: '同步字', default: 'EB 90', placeholder: '十六进制，如 EB 90' },
      { prop: 'frameLength', label: '帧长', type: 'number', min: 2, max: 65535, default: 52, unit: 'B' },
      { prop: 'seqOffset', label: '帧计数偏移', type: 'number', min: 0, max: 1024, default: 4, unit: 'B' },
      {
        prop: 'timeSource',
        label: '时标类型',
        type: 'select',
        default: 'GPS',
        options: [
          { label: 'GPS', value: 'GPS' },
          { label: 'PTP', value: 'PTP' },
          { label: '设备本地', value: '设备本地' },
          { label: '系统时间', value: '系统时间' }
        ]
      },
      {
        prop: 'checksum',
        label: '校验方式',
        type: 'select',
        default: 'CRC16-CCITT',
        options: [
          { label: 'CRC16-CCITT', value: 'CRC16-CCITT' },
          { label: 'CRC32', value: 'CRC32' },
          { label: '无', value: '无' }
        ]
      }
    ]
  },
  {
    title: '说明',
    fields: [
      {
        prop: 'remark',
        label: '备注',
        type: 'textarea',
        span: 2,
        rows: 2,
        placeholder: '记录设备厂商、ICD 版本、参数换算说明等'
      }
    ]
  }
]

/** 新增分类规则 */
export const CLASSIFY_RULE_DIALOG: DialogSection[] = [
  {
    title: '规则信息',
    fields: [
      { prop: 'name', label: '规则名称', required: true, placeholder: '如：按端口分类' },
      {
        prop: 'matchType',
        label: '匹配方式',
        type: 'select',
        required: true,
        default: '端口',
        options: [
          { label: '设备标识（帧头设备号）', value: '设备标识' },
          { label: '端口', value: '端口' },
          { label: '帧长 + 同步字', value: '帧长+同步字' },
          { label: 'JSON type 字段', value: 'JSON字段' },
          { label: '来源 IP', value: '来源IP' }
        ]
      },
      { prop: 'matchValue', label: '匹配值', required: true, placeholder: '如：51001~51009' },
      { prop: 'target', label: '目标分类', type: 'select', options: DATA_CATEGORIES, required: true },
      { prop: 'priority', label: '优先级', type: 'number', min: 1, max: 100, default: 50 },
      { prop: 'enabled', label: '启用', type: 'switch', default: true }
    ]
  },
  {
    title: '说明',
    fields: [
      { prop: 'remark', label: '规则说明', type: 'textarea', span: 2, rows: 2 }
    ]
  }
]

/** 上传音视频 */
export const MEDIA_DIALOG: DialogSection[] = [
  {
    title: '文件信息',
    fields: [
      {
        prop: 'fileName',
        label: '音视频文件',
        type: 'upload',
        span: 2,
        required: true,
        accept: '.wav,.mp3,.mp4,.avi'
      },
      { prop: 'scene', label: '关联场次', type: 'select', options: SCENE_OPTIONS },
      { prop: 'category', label: '数据类型', type: 'select', options: [
        { label: '座舱语音', value: '座舱语音' },
        { label: '前视视频', value: '前视视频' },
        { label: '座舱视频', value: '座舱视频' },
        { label: '简报录音', value: '简报录音' }
      ], default: '座舱语音' }
    ]
  },
  {
    title: '解析选项',
    fields: [
      { prop: 'asr', label: '语音转写', type: 'switch', default: true },
      { prop: 'vision', label: '画面识别', type: 'switch', default: true },
      { prop: 'keyFrame', label: '关键帧提取', type: 'switch', default: true },
      {
        prop: 'sampleRate',
        label: '音频采样率',
        type: 'select',
        default: '16 kHz',
        options: [
          { label: '16 kHz', value: '16 kHz' },
          { label: '44.1 kHz', value: '44.1 kHz' },
          { label: '48 kHz', value: '48 kHz' }
        ]
      },
      {
        prop: 'language',
        label: '识别语言',
        type: 'select',
        default: '中文',
        options: [
          { label: '中文', value: '中文' },
          { label: '英文', value: '英文' },
          { label: '中英混合', value: '中英混合' }
        ]
      }
    ]
  },
  {
    title: '说明',
    fields: [{ prop: 'remark', label: '备注', type: 'textarea', span: 2, rows: 2 }]
  }
]

/** 上传文档 */
export const DOC_DIALOG: DialogSection[] = [
  {
    title: '文档信息',
    fields: [
      {
        prop: 'fileName',
        label: '文档文件',
        type: 'upload',
        span: 2,
        required: true,
        accept: '.pdf,.docx,.doc'
      },
      {
        prop: 'docType',
        label: '文档类型',
        type: 'select',
        default: '飞行手册',
        options: [
          { label: '飞行手册', value: '飞行手册' },
          { label: '操作手册', value: '操作手册' },
          { label: '检查单', value: '检查单' },
          { label: '训练大纲', value: '训练大纲' },
          { label: '其他', value: '其他' }
        ]
      },
      { prop: 'domain', label: '业务领域', type: 'select', options: DOMAINS }
    ]
  },
  {
    title: '解析设置',
    fields: [
      {
        prop: 'parseMode',
        label: '解析方式',
        type: 'select',
        default: '自动识别',
        options: [
          { label: '自动识别（电子版 / 扫描件）', value: '自动识别' },
          { label: '文本抽取', value: '文本抽取' },
          { label: 'OCR 文字识别', value: 'OCR' }
        ]
      },
      {
        prop: 'language',
        label: '识别语言',
        type: 'select',
        default: '中文',
        options: [
          { label: '中文', value: '中文' },
          { label: '英文', value: '英文' },
          { label: '中英混合', value: '中英混合' }
        ]
      },
      { prop: 'toKnowledge', label: '入知识库', type: 'switch', default: true },
      { prop: 'pageRange', label: '页码范围', placeholder: '如：1-36，留空表示全部' }
    ]
  },
  {
    title: '说明',
    fields: [{ prop: 'remark', label: '备注', type: 'textarea', span: 2, rows: 2 }]
  }
]

/** 新建场次（对应采集要求 g 的全部信息项） */
export const SCENE_DIALOG: DialogSection[] = [
  {
    title: '场次信息',
    fields: [
      { prop: 'code', label: '场次编号', default: '保存时自动生成', disabled: true },
      { prop: 'domain', label: '业务领域', type: 'select', options: DOMAINS, required: true },
      { prop: 'date', label: '实验日期', type: 'date', required: true },
      { prop: 'period', label: '实验时段', type: 'time-range', required: true, default: ['09:00', '10:30'] }
    ]
  },
  {
    title: '任务信息',
    fields: [
      { prop: 'task', label: '实验任务', required: true, placeholder: '如：双机对抗目标识别' },
      { prop: 'taskPeriod', label: '任务时段', type: 'time-range' },
      { prop: 'subject', label: '实验科目', required: true, placeholder: '如：空战对抗' },
      { prop: 'round', label: '实验轮次', type: 'number', min: 1, max: 99, default: 1 },
      { prop: 'condition', label: '实验条件', span: 2, placeholder: '如：能见度 10 km，电子对抗开启' }
    ]
  },
  {
    title: '人员与设备',
    fields: [
      { prop: 'persons', label: '人员信息', required: true, placeholder: '主试 / 被试，如：张伟、李娜' },
      { prop: 'devices', label: '设备信息', required: true, placeholder: '如：飞行模拟座舱 2 号、生理采集仪' }
    ]
  },
  {
    title: '备注',
    fields: [{ prop: 'remark', label: '备注信息', type: 'textarea', span: 2, rows: 2 }]
  }
]

/** 复制历史场次 */
export const COPY_SCENE_DIALOG: DialogSection[] = [
  {
    title: '复制来源',
    fields: [
      { prop: 'source', label: '历史场次', type: 'select', options: SCENE_OPTIONS, required: true, span: 2 }
    ]
  },
  {
    title: '新场次信息',
    fields: [
      { prop: 'date', label: '实验日期', type: 'date', required: true },
      { prop: 'round', label: '实验轮次', type: 'number', min: 1, max: 99, default: 1 },
      { prop: 'persons', label: '人员信息', required: true, span: 2, placeholder: '修改主试 / 被试' },
      {
        prop: 'copyItems',
        label: '复制内容',
        type: 'checkbox-group',
        span: 2,
        default: ['设备信息', '实验任务', '实验科目', '实验条件'],
        options: [
          { label: '设备信息', value: '设备信息' },
          { label: '实验任务', value: '实验任务' },
          { label: '实验科目', value: '实验科目' },
          { label: '实验条件', value: '实验条件' },
          { label: '任务时段', value: '任务时段' }
        ]
      }
    ]
  },
  {
    title: '备注',
    fields: [{ prop: 'remark', label: '备注', type: 'textarea', span: 2, rows: 2 }]
  }
]

/** 接口定义（编辑 / 新增） */
export const INTERFACE_DIALOG: DialogSection[] = [
  {
    title: '接口元数据',
    fields: [
      { prop: 'name', label: '接口名称', required: true },
      { prop: 'channel', label: '关联通道', type: 'select', options: CHANNEL_OPTIONS, required: true },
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

/** 新建 / 编辑采集方案 */
export const PLAN_DIALOG: DialogSection[] = [
  {
    title: '方案信息',
    fields: [
      { prop: 'name', label: '方案名称', required: true, placeholder: '如：空战对抗-座舱全量采集方案' },
      { prop: 'scene', label: '关联场次', type: 'select', options: SCENE_OPTIONS },
      {
        prop: 'accessMode',
        label: '接入模式',
        type: 'radio-group',
        span: 2,
        required: true,
        default: '在线 + 离线',
        options: [
          { label: '离线', value: '离线' },
          { label: '在线', value: '在线' },
          { label: '在线 + 离线', value: '在线 + 离线' }
        ]
      },
      {
        prop: 'gatherModes',
        label: '采集方式',
        type: 'checkbox-group',
        span: 2,
        required: true,
        default: ['实时'],
        options: [
          { label: '全量采集', value: '全量' },
          { label: '增量采集', value: '增量' },
          { label: '实时采集', value: '实时' }
        ]
      }
    ]
  },
  {
    title: '数据源编排',
    fields: [
      {
        prop: 'sources',
        label: '数据源',
        type: 'checkbox-group',
        span: 2,
        required: true,
        default: ['飞控数据流', '传感器数据流', '仿真场景数据'],
        options: CHANNEL_OPTIONS
      },
      {
        prop: 'priority',
        label: '优先级策略',
        type: 'select',
        default: '按通道',
        options: [
          { label: '按通道', value: '按通道' },
          { label: '按数据量', value: '按数据量' },
          { label: '按场次', value: '按场次' }
        ]
      },
      { prop: 'checkConflict', label: '下发前冲突检查', type: 'switch', default: true }
    ]
  },
  {
    title: '调度与下发',
    fields: [
      {
        prop: 'schedule',
        label: '调度方式',
        type: 'radio-group',
        default: '手动',
        options: [
          { label: '手动', value: '手动' },
          { label: '定时', value: '定时' }
        ]
      },
      { prop: 'cron', label: '定时表达式', placeholder: '如：0 0/10 * * * ?' },
      { prop: 'publishNow', label: '保存后立即下发', type: 'switch', default: false },
      { prop: 'autoStart', label: '下发后启动采集', type: 'switch', default: false }
    ]
  },
  {
    title: '说明',
    fields: [{ prop: 'remark', label: '方案说明', type: 'textarea', span: 2, rows: 2 }]
  }
]

/** 开始采集 */
export const START_COLLECT_DIALOG: DialogSection[] = [
  {
    title: '采集任务',
    fields: [
      {
        prop: 'plan',
        label: '采集方案',
        type: 'select',
        span: 2,
        required: true,
        options: [
          { label: '空战对抗-座舱全量采集方案', value: '空战对抗-座舱全量采集方案' },
          { label: '生理负荷专项采集方案', value: '生理负荷专项采集方案' },
          { label: '武器操控复盘采集方案', value: '武器操控复盘采集方案' }
        ]
      },
      { prop: 'scene', label: '关联场次', type: 'select', options: SCENE_OPTIONS, required: true },
      {
        prop: 'channels',
        label: '参与通道',
        type: 'checkbox-group',
        span: 2,
        required: true,
        default: ['飞控数据流', '传感器数据流', '仿真场景数据', '飞行员行为数据'],
        options: CHANNEL_OPTIONS
      }
    ]
  },
  {
    title: '启动设置',
    fields: [
      {
        prop: 'startMode',
        label: '开始方式',
        type: 'radio-group',
        default: '立即开始',
        options: [
          { label: '立即开始', value: '立即开始' },
          { label: '定时开始', value: '定时开始' }
        ]
      },
      { prop: 'startTime', label: '开始时间', type: 'datetime' },
      { prop: 'resume', label: '断点续采', type: 'switch', default: true },
      { prop: 'hotkey', label: '事件标记快捷键', default: 'F9' }
    ]
  }
]

/** 新增监控指标 */
export const METRIC_DIALOG: DialogSection[] = [
  {
    title: '指标定义',
    fields: [
      { prop: 'name', label: '指标名称', required: true, placeholder: '如：俯仰角' },
      { prop: 'channel', label: '关联通道', type: 'select', options: CHANNEL_OPTIONS, required: true },
      {
        prop: 'identifier',
        label: '数据标识',
        type: 'select',
        options: [
          { label: 'FLT-PITCH 飞控俯仰角', value: 'FLT-PITCH' },
          { label: 'FLT-ROLL 飞控滚转角', value: 'FLT-ROLL' },
          { label: 'FLT-ALT 气压高度', value: 'FLT-ALT' },
          { label: 'PHYS-EEG 脑电信号', value: 'PHYS-EEG' },
          { label: 'PHYS-HR 心率', value: 'PHYS-HR' },
          { label: 'BEH-STICK 杆量', value: 'BEH-STICK' }
        ]
      },
      { prop: 'unit', label: '物理单位', required: true, placeholder: '如：°、m、μV' }
    ]
  },
  {
    title: '阈值与告警',
    fields: [
      { prop: 'min', label: '阈值下限', type: 'number', required: true },
      { prop: 'max', label: '阈值上限', type: 'number', required: true },
      {
        prop: 'level',
        label: '告警级别',
        type: 'select',
        default: '警告',
        options: [
          { label: '提示', value: '提示' },
          { label: '警告', value: '警告' },
          { label: '严重', value: '严重' }
        ]
      },
      {
        prop: 'window',
        label: '统计窗口',
        type: 'select',
        default: '5 秒',
        options: [
          { label: '1 秒', value: '1 秒' },
          { label: '5 秒', value: '5 秒' },
          { label: '10 秒', value: '10 秒' },
          { label: '60 秒', value: '60 秒' }
        ]
      },
      { prop: 'enabled', label: '启用', type: 'switch', default: true }
    ]
  },
  {
    title: '说明',
    fields: [{ prop: 'remark', label: '备注', type: 'textarea', span: 2, rows: 2 }]
  }
]

/** 处理告警 */
export const ALARM_DIALOG: DialogSection[] = [
  {
    title: '告警信息',
    fields: [
      { prop: 'time', label: '告警时间', type: 'static' },
      { prop: 'channel', label: '通道', type: 'static' },
      { prop: 'type', label: '异常类型', type: 'static' },
      { prop: 'level', label: '告警级别', type: 'static' }
    ]
  },
  {
    title: '处理',
    fields: [
      {
        prop: 'handleType',
        label: '处理方式',
        type: 'radio-group',
        span: 2,
        required: true,
        default: '确认恢复',
        options: [
          { label: '确认恢复', value: '确认恢复' },
          { label: '忽略本次告警', value: '忽略' },
          { label: '断点续采', value: '断点续采' },
          { label: '转人工处理', value: '转人工' }
        ]
      },
      { prop: 'description', label: '处理说明', type: 'textarea', span: 2, rows: 3, required: true },
      { prop: 'notify', label: '通知责任人', type: 'switch', default: true }
    ]
  }
]

/** 断点续采 */
export const RESUME_DIALOG: DialogSection[] = [
  {
    title: '断点信息',
    fields: [
      { prop: 'channel', label: '通道', type: 'static' },
      { prop: 'position', label: '断点位置', type: 'static' },
      { prop: 'breakTime', label: '断点时间', type: 'static', span: 2 }
    ]
  },
  {
    title: '续采设置',
    fields: [
      { prop: 'startFrame', label: '续采起始帧', required: true, placeholder: '如：0008422' },
      {
        prop: 'range',
        label: '补采范围',
        type: 'radio-group',
        default: '至最新',
        options: [
          { label: '至最新', value: '至最新' },
          { label: '指定时间', value: '指定时间' }
        ]
      },
      { prop: 'endTime', label: '结束时间', type: 'datetime' },
      {
        prop: 'dedup',
        label: '去重方式',
        type: 'select',
        default: '按帧计数',
        options: [
          { label: '按帧计数', value: '按帧计数' },
          { label: '按时标', value: '按时标' }
        ]
      },
      { prop: 'recordGap', label: '记录缺口区间', type: 'switch', default: true },
      { prop: 'notify', label: '完成后通知', type: 'switch', default: true }
    ]
  },
  {
    title: '说明',
    fields: [{ prop: 'remark', label: '备注', type: 'textarea', span: 2, rows: 2 }]
  }
]

/** 文档详情 */
export const DOC_DETAIL_DIALOG: DialogSection[] = [
  {
    title: '文档信息',
    fields: [
      { prop: 'name', label: '文档名称', type: 'static', span: 2 },
      { prop: 'format', label: '格式', type: 'static' },
      { prop: 'pages', label: '页数', type: 'static' },
      { prop: 'size', label: '大小', type: 'static' },
      { prop: 'mode', label: '解析方式', type: 'static' },
      { prop: 'accuracy', label: '识别率', type: 'static' },
      { prop: 'status', label: '状态', type: 'static' },
      {
        prop: 'ocrText',
        label: '识别文本',
        type: 'textarea',
        span: 2,
        rows: 5,
        disabled: true,
        placeholder: '无'
      }
    ]
  }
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
