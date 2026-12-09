// 大数据智慧应用中心 - 模拟数据
// 业务场景：飞行参数 / 装备状态 / 试验记录 / 车辆轨迹 / 气象要素 等海量数据已采集入库，
// 在此基础上做「模式发现 → 趋势分析 → 决策建议」的数据驱动闭环。

export type PatternType =
  | 'association'
  | 'cooccurrence'
  | 'clustering'
  | 'sequence'
  | 'anomaly'
  | 'network'
  | 'classification'

export interface PatternTypeMeta {
  key: PatternType
  name: string
  desc: string
  color: string
}

/** 截图定义的 7 类模式 */
export const PATTERN_TYPES: PatternTypeMeta[] = [
  { key: 'association', name: '关联模式', desc: '某些变量经常一起出现', color: '#5B8FF9' },
  { key: 'cooccurrence', name: '共现/频繁模式', desc: '特定组合高频同时出现', color: '#61DDAA' },
  { key: 'clustering', name: '聚类模式', desc: '对象按特征自然分群', color: '#65789B' },
  { key: 'sequence', name: '序列/周期模式', desc: '事件按顺序发生或周期性波动', color: '#F6BD16' },
  { key: 'anomaly', name: '异常模式', desc: '偏离常态的离群结构', color: '#E8684A' },
  { key: 'network', name: '网络/关系模式', desc: '关系网络中的聚集、枢纽或薄弱环节', color: '#9270CA' },
  { key: 'classification', name: '分类判别模式', desc: '特征组合区分高/低风险或价值对象', color: '#FF9D4D' }
]

/** 多维参数关联雷达图的 6 个维度 */
export const RADAR_AXES = ['电机温度', '电流波动', '振动幅度', '姿态偏差', 'GPS信号', '高度变化']

export const DOMAINS = ['飞行参数', '装备状态', '试验记录', '车辆轨迹', '气象要素']

export interface PatternRecord {
  id: string
  name: string
  type: PatternType
  domain: string
  rule: string // 规则（条件组合）
  support: number // 支持度 0~1
  confidence: number // 置信度 0~1
  lift: number // 提升度
  affectedRecords: number
  discoveredAt: string
  status: '已确认' | '待复核' | '已生成决策'
  businessMeaning: string // 业务含义
  description: string
  radar: number[] // 6 维参数关联强度 0~100，对应 RADAR_AXES
  graph: { nodes: { name: string; category: number }[]; links: { source: string; target: string }[] }
}

/** 构造一个默认关系图（中心节点 + 关联因子） */
const g = (center: string, factors: string[]): PatternRecord['graph'] => ({
  nodes: [{ name: center, category: 0 }, ...factors.map((f) => ({ name: f, category: 1 }))],
  links: factors.map((f) => ({ source: f, target: center }))
})

export const patternRecords: PatternRecord[] = [
  // ============ 关联模式（飞行参数关联规则挖掘）============
  {
    id: 'P-20261126-001', name: '电机电流与温度升高引发姿态失控', type: 'association', domain: '飞行参数',
    rule: '电机电流↑ + 温度↑ → 姿态失控', support: 0.068, confidence: 0.72, lift: 3.4, affectedRecords: 12840,
    discoveredAt: '2026-11-26 08:42:11', status: '已确认', businessMeaning: '动力过载保护',
    description: '电机电流与温度同步升高时，飞控姿态失控概率显著上升，建议触发动机过载保护。',
    radar: [88, 72, 45, 30, 20, 25],
    graph: g('姿态失控', ['电机电流↑', '温度↑', '转速波动', '滑油压力↓'])
  },
  {
    id: 'P-20261126-002', name: 'GPS 信号弱触发视觉定位接管', type: 'association', domain: '飞行参数',
    rule: 'GPS 信号弱 → 视觉定位接管', support: 0.052, confidence: 0.68, lift: 2.9, affectedRecords: 9650,
    discoveredAt: '2026-11-26 08:40:02', status: '已确认', businessMeaning: '融合定位异常',
    description: 'GPS 信号低于阈值时，视觉定位接管频繁触发，提示城区/遮蔽环境下的定位降级。',
    radar: [30, 20, 15, 40, 92, 35],
    graph: g('视觉定位接管', ['GPS信号弱', '惯导漂移', '视觉特征点↓'])
  },
  {
    id: 'P-20261125-016', name: '夜间飞行叠加避障雷达致悬停耗电增加', type: 'association', domain: '飞行参数',
    rule: '夜间飞行 + 避障雷达 → 悬停耗电增加', support: 0.031, confidence: 0.61, lift: 2.2, affectedRecords: 5420,
    discoveredAt: '2026-11-25 22:14:30', status: '已确认', businessMeaning: '载荷功耗管理',
    description: '夜间飞行开启避障雷达后，悬停阶段平均功耗上升约 18%，影响续航。',
    radar: [45, 60, 30, 25, 50, 40],
    graph: g('悬停耗电↑', ['夜间飞行', '避障雷达开启', '补光灯开启'])
  },
  {
    id: 'P-20261125-012', name: '强风切变伴随航向修正频繁致偏航偏差', type: 'association', domain: '飞行参数',
    rule: '强风切变 + 航向修正频繁 → 偏航角偏差', support: 0.044, confidence: 0.76, lift: 3.1, affectedRecords: 7310,
    discoveredAt: '2026-11-25 16:08:51', status: '已确认', businessMeaning: '抗风策略优化',
    description: '强风切变下航向修正频次激增，偏航角偏差扩大，需优化抗风控制策略。',
    radar: [55, 48, 62, 90, 40, 30],
    graph: g('偏航角偏差', ['强风切变', '航向修正频繁', '空速波动'])
  },
  {
    id: 'P-20261124-018', name: '桨叶转速异常导致航程缩短', type: 'association', domain: '飞行参数',
    rule: '桨叶转速异常 → 航程缩短 15%', support: 0.036, confidence: 0.58, lift: 1.8, affectedRecords: 4180,
    discoveredAt: '2026-11-24 10:22:17', status: '待复核', businessMeaning: '气动效率衰减',
    description: '桨叶转速偏离标称区间时，实测航程较理论值缩短约 15%，疑为气动效率衰减。',
    radar: [40, 55, 38, 20, 25, 45],
    graph: g('航程缩短', ['桨叶转速异常', '桨距角偏差', '电池内阻↑'])
  },
  {
    id: 'P-20261124-011', name: '振动频谱异常叠加电流波动预警轴承磨损', type: 'association', domain: '飞行参数',
    rule: '振动频谱异常 + 电流波动 → 轴承磨损', support: 0.041, confidence: 0.64, lift: 2.5, affectedRecords: 6200,
    discoveredAt: '2026-11-24 09:55:40', status: '已生成决策', businessMeaning: '动力系统预警',
    description: '高频振动频谱异常与电流波动共同出现时，轴承磨损检出率提升明显。',
    radar: [65, 80, 92, 35, 20, 28],
    graph: g('轴承磨损', ['振动频谱异常', '电流波动', '温度↑'])
  },
  {
    id: 'P-20261123-015', name: '气压计跳变叠加高度突变致定高不稳', type: 'association', domain: '飞行参数',
    rule: '气压计跳变 + 高度突变 → 定高不稳', support: 0.028, confidence: 0.55, lift: 1.6, affectedRecords: 3050,
    discoveredAt: '2026-11-23 13:40:09', status: '已确认', businessMeaning: '气压传感器滤波',
    description: '气压计数值跳变伴随高度突变，导致定高模式下高度震荡，需加强传感器滤波。',
    radar: [25, 30, 20, 45, 35, 88],
    graph: g('定高不稳', ['气压计跳变', '高度突变', '超声波测距异常'])
  },
  {
    id: 'P-20261122-019', name: '陀螺仪温漂叠加长时间悬停致航向漂移', type: 'association', domain: '飞行参数',
    rule: '陀螺仪温漂 + 长时间悬停 → 航向角漂移', support: 0.055, confidence: 0.71, lift: 2.8, affectedRecords: 8100,
    discoveredAt: '2026-11-22 11:18:33', status: '已确认', businessMeaning: '温控补偿算法',
    description: '长时间悬停时机体温升引发陀螺仪温漂，航向角缓慢漂移，需引入温控补偿。',
    radar: [70, 40, 28, 85, 45, 22],
    graph: g('航向角漂移', ['陀螺仪温漂', '长时间悬停', '机体温升'])
  },

  // ============ 共现/频繁模式 ============
  {
    id: 'P-20261125-014', name: '高温高湿环境下电源与通信板故障共现', type: 'cooccurrence', domain: '装备状态',
    rule: '温度>35℃ 且 湿度>80% → 电源模块+通信板故障', support: 0.24, confidence: 0.72, lift: 2.1, affectedRecords: 8620,
    discoveredAt: '2026-11-25 15:10:48', status: '已生成决策', businessMeaning: '环境适应性加固',
    description: '环境温度 > 35℃ 且湿度 > 80% 时，电源模块与通信板故障高频同时出现。',
    radar: [72, 50, 40, 20, 15, 18],
    graph: g('故障共现', ['高温高湿', '电源模块故障', '通信板故障', '传感器漂移'])
  },
  {
    id: 'P-20261125-008', name: '试验场次中传感器采集与视频录制同时丢包', type: 'cooccurrence', domain: '试验记录',
    rule: '试验场次A → 传感器采集丢包 + 视频录制丢包', support: 0.16, confidence: 0.66, lift: 2.4, affectedRecords: 2140,
    discoveredAt: '2026-11-25 14:02:11', status: '待复核', businessMeaning: '总线带宽瓶颈',
    description: '试验场次 A 中传感器采集丢包与视频录制丢包频繁同时发生，指向总线带宽瓶颈。',
    radar: [30, 65, 25, 30, 22, 15],
    graph: g('同时丢包', ['传感器采集丢包', '视频录制丢包', '总线负载↑'])
  },
  {
    id: 'P-20261124-004', name: '某批次装备启动自检与通信握手同时超时', type: 'cooccurrence', domain: '装备状态',
    rule: '批次B-07 → 启动自检失败 + 通信握手超时', support: 0.12, confidence: 0.59, lift: 2.0, affectedRecords: 1320,
    discoveredAt: '2026-11-24 08:30:55', status: '已确认', businessMeaning: '批次质量追溯',
    description: '批次 B-07 装备启动自检失败与通信握手超时高频共现，需追溯批次质量。',
    radar: [55, 70, 20, 18, 12, 10],
    graph: g('启动异常共现', ['启动自检失败', '通信握手超时', '批次B-07'])
  },

  // ============ 聚类模式 ============
  {
    id: 'P-20261124-007', name: '参试装备按使用强度自然分群', type: 'clustering', domain: '装备状态',
    rule: 'K-Means(k=3) → 高频/低频/正常使用群', support: 1, confidence: 1, lift: 1, affectedRecords: 540,
    discoveredAt: '2026-11-24 09:30:00', status: '已确认', businessMeaning: '差异化保障策略',
    description: 'K-Means 将装备聚为 3 类：高频使用-健康度下降型、低频闲置型、正常使用型。',
    radar: [60, 45, 50, 20, 15, 25],
    graph: { nodes: [{ name: '高频-健康下降', category: 0 }, { name: '低频闲置', category: 1 }, { name: '正常使用', category: 2 }], links: [] }
  },
  {
    id: 'P-20261123-006', name: '飞行任务按航迹特征聚类为三类', type: 'clustering', domain: '飞行参数',
    rule: 'DBSCAN → 巡航/盘旋/突防 3 类航迹', support: 1, confidence: 1, lift: 1, affectedRecords: 3680,
    discoveredAt: '2026-11-23 10:12:44', status: '已确认', businessMeaning: '任务剖面标准化',
    description: '按航迹几何特征将飞行任务聚为巡航、盘旋、突防 3 类，便于剖面标准化管理。',
    radar: [35, 40, 30, 75, 55, 68],
    graph: { nodes: [{ name: '巡航', category: 0 }, { name: '盘旋', category: 1 }, { name: '突防', category: 2 }], links: [] }
  },
  {
    id: 'P-20261122-003', name: '车辆轨迹按出动时段聚类', type: 'clustering', domain: '车辆轨迹',
    rule: 'GMM → 昼间/夜间/跨昼夜 3 类出动', support: 1, confidence: 1, lift: 1, affectedRecords: 920,
    discoveredAt: '2026-11-22 17:45:20', status: '待复核', businessMeaning: '调度计划优化',
    description: '车辆出动轨迹按时段聚为昼间、夜间、跨昼夜 3 类，可优化调度计划与保障资源。',
    radar: [20, 25, 18, 30, 40, 22],
    graph: { nodes: [{ name: '昼间出动', category: 0 }, { name: '夜间出动', category: 1 }, { name: '跨昼夜', category: 2 }], links: [] }
  },

  // ============ 序列/周期模式 ============
  {
    id: 'P-20261123-022', name: '试验失败的先后链条', type: 'sequence', domain: '试验记录',
    rule: '校准偏差→工况切换→采集中断→试验失败', support: 0.31, confidence: 0.79, lift: 2.6, affectedRecords: 3210,
    discoveredAt: '2026-11-23 14:05:22', status: '待复核', businessMeaning: '试验SOP前置校验',
    description: '「参数校准偏差 → 工况切换 → 数据采集中断 → 试验失败」的先后序列频繁出现。',
    radar: [28, 35, 22, 40, 18, 25],
    graph: { nodes: [{ name: '校准偏差', category: 0 }, { name: '工况切换', category: 1 }, { name: '采集中断', category: 2 }, { name: '试验失败', category: 3 }], links: [{ source: '校准偏差', target: '工况切换' }, { source: '工况切换', target: '采集中断' }, { source: '采集中断', target: '试验失败' }] }
  },
  {
    id: 'P-20261122-010', name: '装备健康度月度周期性下降', type: 'sequence', domain: '装备状态',
    rule: '每 30 天 → 健康度下降 4.2%', support: 0.68, confidence: 0.82, lift: 1.9, affectedRecords: 5400,
    discoveredAt: '2026-11-22 09:00:00', status: '已确认', businessMeaning: '预防性维护节奏',
    description: '装备健康度呈约 30 天周期下降趋势，平均每周期下降 4.2%，可用于制定预防性维护节奏。',
    radar: [58, 42, 60, 25, 15, 20],
    graph: g('健康度周期下降', ['累计使用时长↑', '月度周期', '故障率↑'])
  },
  {
    id: 'P-20261121-013', name: '飞行参数标准飞行剖面序列识别', type: 'sequence', domain: '飞行参数',
    rule: '起飞爬升→巡航→降落 标准序列', support: 0.74, confidence: 0.88, lift: 1.5, affectedRecords: 15200,
    discoveredAt: '2026-11-21 13:22:08', status: '已确认', businessMeaning: '异常飞行段检测',
    description: '识别出「起飞爬升 → 巡航 → 降落」标准序列，偏离该序列的飞行段可标记为异常。',
    radar: [42, 38, 35, 60, 48, 82],
    graph: { nodes: [{ name: '起飞爬升', category: 0 }, { name: '巡航', category: 1 }, { name: '降落', category: 2 }], links: [{ source: '起飞爬升', target: '巡航' }, { source: '巡航', target: '降落' }] }
  },

  // ============ 异常模式 ============
  {
    id: 'P-20261126-003', name: 'A 区域指标背离行业基线', type: 'anomaly', domain: '车辆轨迹',
    rule: 'A 区域出动频次 < 基线 60% 连续 3 天', support: 0.04, confidence: 0.93, lift: 5.8, affectedRecords: 126,
    discoveredAt: '2026-11-26 07:18:55', status: '已确认', businessMeaning: '调度异常核查',
    description: 'A 试验区域车辆出动频次连续 3 天低于基线 60%，疑似调度异常。',
    radar: [15, 22, 12, 18, 25, 20],
    graph: g('背离基线', ['出动频次↓', '基线', '连续3天'])
  },
  {
    id: 'P-20261125-021', name: '某架次振动幅值突增 3σ 离群', type: 'anomaly', domain: '飞行参数',
    rule: '振动幅值 > μ+3σ 离群点', support: 0.022, confidence: 0.95, lift: 6.2, affectedRecords: 48,
    discoveredAt: '2026-11-25 19:36:42', status: '已确认', businessMeaning: '实时异常告警',
    description: '某架次飞行中振动幅值超出 μ+3σ 的离群点，触发实时异常告警。',
    radar: [40, 50, 96, 30, 18, 25],
    graph: g('振动幅值离群', ['3σ阈值', '突增', '实时告警'])
  },
  {
    id: 'P-20261124-020', name: '气象温湿度组合偏离季节基线', type: 'anomaly', domain: '气象要素',
    rule: '温度+湿度组合 偏离季节基线', support: 0.05, confidence: 0.81, lift: 3.3, affectedRecords: 320,
    discoveredAt: '2026-11-24 06:50:10', status: '待复核', businessMeaning: '极端天气预警',
    description: '温度与湿度组合显著偏离该季节历史基线，判定为极端天气前兆。',
    radar: [78, 30, 25, 20, 30, 45],
    graph: g('气象组合异常', ['温度偏离', '湿度偏离', '季节基线'])
  },

  // ============ 网络/关系模式 ============
  {
    id: 'P-20261122-009', name: '保障资源网络的枢纽与薄弱环节', type: 'network', domain: '试验记录',
    rule: '中介中心性 → 2号库房枢纽 / 3号检测工位薄弱', support: 1, confidence: 1, lift: 1, affectedRecords: 2100,
    discoveredAt: '2026-11-22 11:40:17', status: '待复核', businessMeaning: '资源调配优化',
    description: '保障资源调用网络中，2 号库房为枢纽节点，3 号检测工位为薄弱环节（中介中心性高）。',
    radar: [30, 25, 20, 15, 18, 12],
    graph: { nodes: [{ name: '2号库房', category: 0 }, { name: '3号检测工位', category: 1 }, { name: '1号试验台', category: 2 }, { name: '2号试验台', category: 2 }, { name: '4号试验台', category: 2 }], links: [{ source: '2号库房', target: '3号检测工位' }, { source: '3号检测工位', target: '1号试验台' }, { source: '3号检测工位', target: '2号试验台' }, { source: '3号检测工位', target: '4号试验台' }, { source: '2号库房', target: '1号试验台' }] }
  },
  {
    id: 'P-20261121-017', name: '试验数据血缘网络关键汇聚节点', type: 'network', domain: '试验记录',
    rule: 'PageRank → dwd_test_main 汇聚度最高', support: 1, confidence: 1, lift: 1, affectedRecords: 6800,
    discoveredAt: '2026-11-21 15:08:29', status: '已确认', businessMeaning: '核心表治理优先级',
    description: '试验数据血缘网络中 dwd_test_main 为汇聚度最高节点，应列为核心表治理重点。',
    radar: [25, 35, 18, 12, 15, 10],
    graph: { nodes: [{ name: 'dwd_test_main', category: 0 }, { name: 'ods_test_a', category: 1 }, { name: 'ods_test_b', category: 1 }, { name: 'ads_report', category: 2 }, { name: 'ads_quality', category: 2 }], links: [{ source: 'ods_test_a', target: 'dwd_test_main' }, { source: 'ods_test_b', target: 'dwd_test_main' }, { source: 'dwd_test_main', target: 'ads_report' }, { source: 'dwd_test_main', target: 'ads_quality' }] }
  },

  // ============ 分类判别模式 ============
  {
    id: 'P-20261121-005', name: '高风险装备的特征组合判别', type: 'classification', domain: '装备状态',
    rule: '累计时长↑ + 近30天故障≥2 + 健康分<75 → 高风险', support: 0.42, confidence: 0.88, lift: 2.9, affectedRecords: 6800,
    discoveredAt: '2026-11-21 16:22:04', status: '已生成决策', businessMeaning: '风险预警清单',
    description: '「累计使用时长 > 阈值 + 近 30 天故障 ≥ 2 次 + 健康分 < 75」可较好判别高风险装备。',
    radar: [70, 55, 48, 20, 15, 18],
    graph: g('高风险装备', ['累计使用时长↑', '近30天故障≥2', '健康分<75'])
  },
  {
    id: 'P-20261120-002', name: '高价值试验场次的判别特征', type: 'classification', domain: '试验记录',
    rule: '数据完整率>95% + 关键参数覆盖 + 复用次数≥3 → 高价值', support: 0.36, confidence: 0.84, lift: 2.7, affectedRecords: 4200,
    discoveredAt: '2026-11-20 10:48:12', status: '已确认', businessMeaning: '数据资产分级',
    description: '数据完整率 > 95%、关键参数全覆盖且被复用 ≥ 3 次的场次，可判为高价值数据资产。',
    radar: [22, 30, 15, 25, 35, 28],
    graph: g('高价值场次', ['数据完整率>95%', '关键参数覆盖', '复用次数≥3'])
  }
]

/** 近 30 天日期 */
export const DAYS_30: string[] = Array.from({ length: 30 }, (_, i) => {
  const d = new Date(2026, 10, 27 - (29 - i)) // 2026-10-29 ~ 2026-11-27
  return `${d.getMonth() + 1}-${String(d.getDate()).padStart(2, '0')}`
})

export interface TrendMetric {
  key: string
  name: string
  unit: string
  color: string
  values: number[]
}

const seed = (base: number, amp: number, phase: number, spikes: number[] = []): number[] =>
  DAYS_30.map((_, i) => {
    const v = base + amp * Math.sin((i / 30) * Math.PI * 2 + phase) + (i % 7 === 0 ? amp * 0.3 : 0) + (Math.random() - 0.5) * amp * 0.4
    return Math.round((spikes.includes(i) ? v + amp * 1.5 : v) * 10) / 10
  })

export const trendMetrics: TrendMetric[] = [
  { key: 'faultRate', name: '装备故障率', unit: '%', color: '#E8684A', values: seed(4.2, 1.4, 0.5, [12, 13]) },
  { key: 'anomalyRate', name: '飞行参数异常率', unit: '%', color: '#5B8FF9', values: seed(6.8, 2.1, 1.2, [20]) },
  { key: 'testSuccess', name: '试验完成率', unit: '%', color: '#61DDAA', values: seed(88, 4, 2, []) },
  { key: 'vehicleSortie', name: '车辆出动强度', unit: '次/日', color: '#F6BD16', values: seed(42, 9, 0.8, [5, 6]) },
  { key: 'weatherAbnormal', name: '气象异常频次', unit: '次', color: '#9270CA', values: seed(8, 3.2, 1.6, [15, 16, 17]) }
]

export interface TurningPoint {
  time: string
  metric: string
  type: '上升拐点' | '下降拐点' | '突变点'
  magnitude: string
  note: string
}

export const turningPoints: TurningPoint[] = [
  { time: '2026-11-08', metric: '装备故障率', type: '上升拐点', magnitude: '+1.8%', note: '连续 3 天爬升，疑似批次性故障' },
  { time: '2026-11-10', metric: '装备故障率', type: '突变点', magnitude: '+2.3%', note: '振动超限事件集中爆发' },
  { time: '2026-11-11', metric: '车辆出动强度', type: '下降拐点', magnitude: '-12 次/日', note: 'A 区域调度异常' },
  { time: '2026-11-15', metric: '气象异常频次', type: '突变点', magnitude: '+9 次', note: '寒潮过境，连续异常' },
  { time: '2026-11-21', metric: '飞行参数异常率', type: '上升拐点', magnitude: '+2.6%', note: '新批次参数偏差' }
]

export interface Decision {
  id: string
  sourceId: string
  sourceType: '模式' | '趋势'
  type: string
  priority: '高' | '中' | '低'
  owner: string
  benefit: string
  status: '待采纳' | '已采纳' | '执行中' | '已完成' | '已驳回'
  createdAt: string
  content: string
}

export const decisions: Decision[] = [
  {
    id: 'D-20261126-01',
    sourceId: 'P-20261125-014',
    sourceType: '模式',
    type: '预防性维护',
    priority: '高',
    owner: '装备保障部',
    benefit: '预计降低故障率 18%',
    status: '执行中',
    createdAt: '2026-11-26 09:00:00',
    content: '对处于高温高湿环境的某型装备，提前更换电源模块与通信板，并加强环境监控。'
  },
  {
    id: 'D-20261126-02',
    sourceId: 'P-20261121-005',
    sourceType: '模式',
    type: '风险预警',
    priority: '高',
    owner: '装备保障部',
    benefit: '提前拦截 12 台高风险装备',
    status: '已采纳',
    createdAt: '2026-11-26 09:15:00',
    content: '按高风险判别规则自动生成预警清单，推送至保障人员并安排优先检修。'
  },
  {
    id: 'D-20261125-07',
    sourceId: 'T-20261110',
    sourceType: '趋势',
    type: '批次排查',
    priority: '高',
    owner: '质量管控部',
    benefit: '避免 3 起试验中断',
    status: '已完成',
    createdAt: '2026-11-10 11:20:00',
    content: '针对 11 月上旬装备故障率突变，启动批次性排查与制造工艺复核。'
  },
  {
    id: 'D-20261125-05',
    sourceId: 'P-20261123-022',
    sourceType: '模式',
    type: '流程优化',
    priority: '中',
    owner: '试验管理部',
    benefit: '试验成功率提升 6%',
    status: '待采纳',
    createdAt: '2026-11-24 10:00:00',
    content: '在试验 SOP 中增加「参数校准偏差 → 工况切换」前置校验环节，阻断失败链条。'
  },
  {
    id: 'D-20261124-03',
    sourceId: 'P-20261122-009',
    sourceType: '模式',
    type: '资源调配',
    priority: '中',
    owner: '综合保障部',
    benefit: '检测工位利用率均衡化',
    status: '执行中',
    createdAt: '2026-11-23 14:30:00',
    content: '为薄弱环节 3 号检测工位增加备用通道，分散 2 号库房枢纽的调度压力。'
  },
  {
    id: 'D-20261123-02',
    sourceId: 'T-20261111',
    sourceType: '趋势',
    type: '调度纠偏',
    priority: '低',
    owner: '综合保障部',
    benefit: '恢复 A 区域正常出动',
    status: '已完成',
    createdAt: '2026-11-11 17:00:00',
    content: 'A 区域车辆出动频次连续低于基线，核查调度计划并补充出车任务。'
  }
]

/** 智能分析步骤文案 */
export const analysisSteps = [
  '读取模式发现结果（24 条）与趋势预警（5 个）',
  '评估模式置信度与提升度，筛选强信号',
  '关联趋势拐点，定位异常时间段与影响范围',
  '匹配责任部门与预期收益，生成决策建议'
]

/** 智能分析推理日志（过程展示用） */
export const analysisReasoning = [
  '扫描到 8 条提升度 ≥ 2.0 的强关联模式，其中 3 条尚未生成决策',
  '趋势侧检出 5 个拐点，11-21 飞行参数异常率上升拐点与新批次参数偏差高度相关',
  '将「电机电流↑+温度↑→姿态失控」「强风切变→偏航偏差」等模式映射到装备保障/飞控策略',
  '结合责任部门与历史处置收益，推导出 6 条可落地决策建议候选'
]

/**
 * 智能分析生成的候选决策：基于高置信模式与趋势拐点推导，尚未进入决策清单。
 * 与 decisions 的差异：这些是「分析新得出」的，需要用户勾选确认后才加入清单。
 */
export const analysisCandidates: Decision[] = [
  {
    id: 'C-20261126-01',
    sourceId: 'P-20261126-001',
    sourceType: '模式',
    type: '参数保护',
    priority: '高',
    owner: '装备保障部',
    benefit: '预计降低姿态失控事件 22%',
    status: '待采纳',
    createdAt: '2026-11-26 10:20:00',
    content: '将「电机电流↑+温度↑」联动判据写入飞控保护逻辑，电流温度同步越限时提前限幅，避免姿态失控。'
  },
  {
    id: 'C-20261126-02',
    sourceId: 'P-20261125-012',
    sourceType: '模式',
    type: '控制策略优化',
    priority: '中',
    owner: '飞控算法组',
    benefit: '强风下偏航偏差减小 35%',
    status: '待采纳',
    createdAt: '2026-11-26 10:20:00',
    content: '针对强风切变场景优化航向修正频率与增益参数，降低偏航角偏差。'
  },
  {
    id: 'C-20261126-03',
    sourceId: 'P-20261124-011',
    sourceType: '模式',
    type: '预测性维护',
    priority: '高',
    owner: '装备保障部',
    benefit: '轴承磨损提前 50 小时预警',
    status: '待采纳',
    createdAt: '2026-11-26 10:20:00',
    content: '上线「振动频谱异常+电流波动」轴承磨损预测模型，自动生成检修工单。'
  },
  {
    id: 'C-20261126-04',
    sourceId: 'P-20261122-019',
    sourceType: '模式',
    type: '算法迭代',
    priority: '中',
    owner: '飞控算法组',
    benefit: '航向漂移抑制 40%',
    status: '待采纳',
    createdAt: '2026-11-26 10:20:00',
    content: '迭代陀螺仪温控补偿算法，引入机体温升闭环校正，抑制长时间悬停航向漂移。'
  },
  {
    id: 'C-20261126-05',
    sourceId: 'P-20261125-008',
    sourceType: '模式',
    type: '资源扩容',
    priority: '中',
    owner: '数据平台组',
    benefit: '试验丢包率下降至 1% 以下',
    status: '待采纳',
    createdAt: '2026-11-26 10:20:00',
    content: '评估试验场次 A 采集总线带宽，对传感器采集与视频录制链路进行分流扩容。'
  },
  {
    id: 'C-20261126-06',
    sourceId: 'T-20261121',
    sourceType: '趋势',
    type: '批次排查',
    priority: '高',
    owner: '质量管控部',
    benefit: '避免新批次参数偏差扩散',
    status: '待采纳',
    createdAt: '2026-11-26 10:20:00',
    content: '针对 11-21 飞行参数异常率上升拐点，启动新批次装备参数偏差专项排查与校准复核。'
  }
]

export const overviewKpis = [
  { label: '累计采集数据量', value: '12.8', unit: '亿条', trend: '+6.2%', color: '#5B8FF9' },
  { label: '数据资产表', value: '346', unit: '张', trend: '+8', color: '#61DDAA' },
  { label: '已发现模式', value: String(patternRecords.length), unit: '条', trend: '+17', color: '#F6BD16' },
  { label: '趋势预警', value: String(turningPoints.length), unit: '个', trend: '+2', color: '#E8684A' },
  { label: '决策建议', value: String(decisions.length), unit: '条', trend: '+2', color: '#9270CA' }
]
