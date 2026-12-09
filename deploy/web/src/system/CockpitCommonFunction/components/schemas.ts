import type { DialogOption, DialogSection } from './types'

const DATASETS: DialogOption[] = [
  { label: '座舱原始数据包（SC-2026-1118-03）', value: '座舱原始数据包（SC-2026-1118-03）' },
  { label: '飞行参数原始集（SC-2026-1118-02）', value: '飞行参数原始集（SC-2026-1118-02）' },
  { label: '生理信号原始集（SC-2026-1117-01）', value: '生理信号原始集（SC-2026-1117-01）' },
  { label: '音视频原始集（SC-2026-1118-03）', value: '音视频原始集（SC-2026-1118-03）' },
  { label: '领域知识文本集', value: '领域知识文本集' }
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

const EXPORT_FORMATS: DialogOption[] = [
  { label: 'JSONL', value: 'JSONL' },
  { label: 'CSV', value: 'CSV' },
  { label: 'Parquet', value: 'Parquet' },
  { label: 'HuggingFace Dataset', value: 'HuggingFace Dataset' },
  { label: 'COCO', value: 'COCO' }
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
