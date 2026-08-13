/** 首页（资源目录总览）数据类型定义 */

/* ========== API 响应类型 ========== */

/** 接口返回的 statistics 字段 */
export interface HomePageStatistics {
  /** 总文件大小（GB，原始数字） */
  totalFileSizeGB: number
  /** 总文件大小（已格式化的字符串，如 "79.99 GB"） */
  totalFileSizeFormatted: string
  /** 业务系统总数 */
  totalBusinessSystemCount: number
  /** 总文件数量 */
  totalFileCount: number
  /** 总数据条数 */
  totalDataCount: number
}

/** 接口返回的 chartData 单条 */
export interface HomePageChartItem {
  businessSystemName: string
  fileSizeGB: number
  fileCount: number
  businessSystemCode: string
  dataCount: number
}

/** 接口返回的 tableData 单条 */
export interface HomePageTableItem {
  businessSystemName: string
  fileSizeGB: number
  operateTime: string
  fileCount: number
  operator: string
  businessSystemCode: string
  dataCount: number
}

/** 接口完整响应 */
export interface HomePageDataResponse {
  statistics: HomePageStatistics
  chartData: HomePageChartItem[]
  tableData: HomePageTableItem[]
}

/* ========== 页面内部展示类型 ========== */

/** 顶部 4 个统计卡 */
export interface HomeStat {
  label: string
  value: number | string
  unit?: string
}

/** 业务系统数据来源对比（柱状图） */
export interface BusinessSystemCompare {
  name: string
  subName?: string
  /** 数据条数（来自 dataCount） */
  dataCount: number
  /** 文件数量（来自 fileCount） */
  fileCount: number
  /** 文件大小 GB（来自 fileSizeGB） */
  fileSize: number
}

/** 业务系统最近采集情况（表格） */
export interface HomeTableRow {
  businessSystemName: string
  businessSystemCode?: string
  dataCount: number
  fileCount: number
  fileSize: number
  /** 最近采集时间（来自 operateTime） */
  lastCollectTime: string
  /** 操作人 */
  operator: string
}
