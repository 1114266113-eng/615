import request from '@/utils/http'

const post = (url, data = {}) =>
  request.post({ url, data, showErrorMessage: false })

/** 智慧应用中心真实后端接口 */
export const appCenterApi = {
  // 组件库
  components: (data) => post('/data/WidgetComponentQuery', data),
  componentGet: (data) => post('/data/WidgetComponentGet', data),
  componentDict: () => post('/data/WidgetComponentDict'),
  componentUsages: (data) => post('/data/WidgetComponentUsages', data),

  // 数据编排
  flows: (data) => post('/data/DataFlowQuery', data),
  flowGet: (data) => post('/data/DataFlowGet', data),
  flowSave: (data) => post('/data/DataFlowSave', data),
  flowPublish: (data) => post('/data/DataFlowPublish', data),
  flowExecute: (data) => post('/data/DataFlowExecute', data),
  flowRuns: (data) => post('/data/DataFlowRunQuery', data),
  flowRunResult: (data) => post('/data/DataFlowRunResult', data),
  flowDelete: (data) => post('/data/DataFlowDelete', data),
  flowReorder: (data) => post('/data/DataFlowReorder', data),
  flowSchedule: (data) => post('/data/DataFlowScheduleSave', data),

  // 应用与页面配置
  apps: (data) => post('/data/AppQuery', data),
  appGet: (data) => post('/data/AppGet', data),
  appDelete: (data) => post('/data/AppDelete', data),
  appScheduleGet: (data) => post('/data/AppScheduleGet', data),
  appScheduleSave: (data) => post('/data/AppScheduleSave', data),
  pageGet: (data) => post('/data/AppPageGet', data),
  pageSave: (data) => post('/data/AppPageSave', data),
  pageTest: (data) => post('/data/AppPageTest', data),
  pageSubmit: (data) => post('/data/AppPageSubmit', data),
  pagePublish: (data) => post('/data/AppPagePublish', data),
  pageRollback: (data) => post('/data/AppPageRollback', data),
  appStatus: (data) => post('/data/AppStatus', data),
  changelog: (data) => post('/data/AppChangelogQuery', data),
  analyze: (data) => post('/data/AppAnalyze', data),

  // 研发过程运行趋势分析报告：4 条数据编排执行与结果查询
  reportRun: (data) => post('/data/RdReportFlowExecute', data),
  reportData: () => post('/data/RdReportData'),
  flowRunQuery: (data) => post('/data/DedupFlowRunQuery.json', data),

  // 飞控研制质量分析：页面编排流程执行与 ADS 结果查询
  pageFlowRun: (data) => post('/data/PageFlowExecute', data),
  flightQualityAds: () => post('/data/FlightQualityAdsQuery'),
  flightQualityData: () => post('/data/FlightQualityDataQuery'),

  // 智能洞察
  insights: (data) => post('/data/InsightTaskQuery', data),
  insightGet: (data) => post('/data/InsightTaskGet', data),
  insightSave: (data) => post('/data/InsightTaskSave', data),
  insightRun: (data) => post('/data/InsightTaskRun', data),
  insightDelete: (data) => post('/data/InsightTaskDelete', data),
  insightAction: (data) => post('/data/InsightAction', data),

  // 决策建议
  decisions: (data) => post('/data/DecisionQuery', data),
  decisionCreate: (data) => post('/data/DecisionCreate', data),
  decisionDispatch: (data) => post('/data/DecisionDispatch', data),
  decisionReview: (data) => post('/data/DecisionReview', data),
  alerts: () => post('/data/AlertQuery'),
  alertAck: (data) => post('/data/AlertAck', data),
  alertToDecision: (data) => post('/data/AlertToDecision', data),
}
