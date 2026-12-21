import request from '@/utils/http'

/**
 * 座舱数据采集 12 项功能接口封装。
 *
 * 所有接口统一 POST 到 /data/Cc*，返回体为 { code, status, msg, data }，
 * request 拦截器已剥离外层并只返回 data，业务错误会以异常形式抛出。
 */
async function post<T = any>(url: string, data: Record<string, any> = {}): Promise<T> {
  return (await request.post({ url, data, showErrorMessage: false })) as T
}

export const cc = {
  // ===== F-8 场次与数据标识 =====
  sceneList: (data: Record<string, any> = {}) => post('/data/CcSceneList', data),
  sceneSave: (data: Record<string, any>) => post('/data/CcSceneSave', data),
  sceneDelete: (scene_id: string) => post('/data/CcSceneDelete', { scene_id }),
  sceneCopy: (data: Record<string, any>) => post('/data/CcSceneCopy', data),
  sceneOptions: () => post('/data/CcSceneOptions'),
  tagList: (data: Record<string, any> = {}) => post('/data/CcTagList', data),
  tagSave: (data: Record<string, any>) => post('/data/CcTagSave', data),
  tagDelete: (tag_id: string) => post('/data/CcTagDelete', { tag_id }),

  // ===== F-9 接口元数据 =====
  ifaceList: (data: Record<string, any> = {}) => post('/data/CcIfaceList', data),
  ifaceSave: (data: Record<string, any>) => post('/data/CcIfaceSave', data),
  ifaceDelete: (iface_id: string) => post('/data/CcIfaceDelete', { iface_id }),
  ifaceImport: (rows: any[], mode: string) => post('/data/CcIfaceImport', { rows, mode }),

  // ===== F-10 采集方案 =====
  planList: (data: Record<string, any> = {}) => post('/data/CcPlanList', data),
  planSave: (data: Record<string, any>) => post('/data/CcPlanSave', data),
  planDelete: (plan_id: string) => post('/data/CcPlanDelete', { plan_id }),
  planCheck: (plan_id: string) => post('/data/CcPlanCheck', { plan_id }),
  planPublish: (plan_id: string, authorizer = '') =>
    post('/data/CcPlanPublish', { plan_id, authorizer }),
  planWithdraw: (plan_id: string) => post('/data/CcPlanWithdraw', { plan_id }),

  // ===== F-2 数据源接入 =====
  sourceList: (data: Record<string, any> = {}) => post('/data/CcSourceList', data),
  sourceSave: (data: Record<string, any>) => post('/data/CcSourceSave', data),
  sourceDelete: (channel_id: string) => post('/data/CcSourceDelete', { channel_id }),
  sourceProbe: (channel_id: string) => post('/data/CcSourceProbe', { channel_id }),
  sourceEnable: (channel_id: string, authorizer = '') =>
    post('/data/CcSourceEnable', { channel_id, authorizer }),
  sourceDisable: (channel_id: string) => post('/data/CcSourceDisable', { channel_id }),
  sourceIsolate: (channel_id: string) => post('/data/CcSourceIsolate', { channel_id }),
  sourceUnisolate: (channel_id: string) => post('/data/CcSourceUnisolate', { channel_id }),
  sourceStart: (channel_id: string) => post('/data/CcSourceStart', { channel_id }),
  sourceStop: (channel_id: string) => post('/data/CcSourceStop', { channel_id }),
  channelOptions: () => post('/data/CcChannelOptions'),
  checkpointList: (data: Record<string, any> = {}) => post('/data/CcCheckpointList', data),

  // ===== F-3 分类 =====
  ruleList: () => post('/data/CcRuleList'),
  ruleSave: (data: Record<string, any>) => post('/data/CcRuleSave', data),
  ruleDelete: (rule_id: string) => post('/data/CcRuleDelete', { rule_id }),
  classifySnapshot: () => post('/data/CcClassifySnapshot'),
  queueStats: () => post('/data/CcQueueStats'),

  // ===== F-7 采集任务 =====
  taskList: (data: Record<string, any> = {}) => post('/data/CcTaskList', data),
  taskCreate: (data: Record<string, any>) => post('/data/CcTaskCreate', data),
  taskStop: (task_id: string) => post('/data/CcTaskStop', { task_id }),
  taskPause: (task_id: string) => post('/data/CcTaskPause', { task_id }),
  taskResume: (task_id: string) => post('/data/CcTaskResume', { task_id }),

  // ===== F-4 报文解析 =====
  templateList: (data: Record<string, any> = {}) => post('/data/CcTemplateList', data),
  templateSave: (data: Record<string, any>) => post('/data/CcTemplateSave', data),
  templateDelete: (template_id: string) => post('/data/CcTemplateDelete', { template_id }),
  parseRun: (data: Record<string, any>) => post('/data/CcParseRun', data),
  parseResults: (data: Record<string, any> = {}) => post('/data/CcParseResults', data),
  parseStats: () => post('/data/CcParseStats'),

  // ===== F-5 / F-6 文件解析 =====
  mediaScan: (dir_path: string) => post('/data/CcMediaScan', { dir_path }),
  mediaProbe: (file_id: string) => post('/data/CcMediaProbe', { file_id }),
  docScan: (dir_path: string) => post('/data/CcDocScan', { dir_path }),
  docParse: (file_id: string, parse_mode: string) =>
    post('/data/CcDocParse', { file_id, parse_mode }),
  fileList: (data: Record<string, any> = {}) => post('/data/CcFileList', data),
  fileDetail: (file_id: string) => post('/data/CcFileDetail', { file_id }),

  // ===== F-11 会话与事件 =====
  sessionList: (data: Record<string, any> = {}) => post('/data/CcSessionList', data),
  sessionCreate: (data: Record<string, any>) => post('/data/CcSessionCreate', data),
  sessionStart: (session_id: string) => post('/data/CcSessionStart', { session_id }),
  sessionPause: (session_id: string) => post('/data/CcSessionPause', { session_id }),
  sessionResume: (session_id: string) => post('/data/CcSessionResume', { session_id }),
  sessionStop: (session_id: string) => post('/data/CcSessionStop', { session_id }),
  sessionComplete: (session_id: string) => post('/data/CcSessionComplete', { session_id }),
  eventList: (data: Record<string, any> = {}) => post('/data/CcEventList', data),
  eventAdd: (data: Record<string, any>) => post('/data/CcEventAdd', data),
  eventDelete: (event_id: string) => post('/data/CcEventDelete', { event_id }),

  // ===== F-12 监控指标 =====
  metricList: () => post('/data/CcMetricList'),
  metricSave: (data: Record<string, any>) => post('/data/CcMetricSave', data),
  metricDelete: (metric_id: string) => post('/data/CcMetricDelete', { metric_id }),
  metricPreview: (metric_id = '') => post('/data/CcMetricPreview', { metric_id }),

  // ===== F-13 告警与续采 =====
  alarmList: (data: Record<string, any> = {}) => post('/data/CcAlarmList', data),
  alarmHandle: (data: Record<string, any>) => post('/data/CcAlarmHandle', data),
  resumeList: (data: Record<string, any> = {}) => post('/data/CcResumeList', data),
  resumeCreate: (data: Record<string, any>) => post('/data/CcResumeCreate', data),
  resumeExecute: (resume_id: string) => post('/data/CcResumeExecute', { resume_id })
}

/** 通道下拉选项（转成 FormDialog 需要的 options 结构） */
export async function channelSelectOptions() {
  const data: any = await cc.channelOptions()
  return (data?.options || []).map((item: any) => ({ label: item.label, value: item.value }))
}

/** 场次下拉选项 */
export async function sceneSelectOptions() {
  const data: any = await cc.sceneOptions()
  return (data?.options || []).map((item: any) => ({ label: item.label, value: item.value }))
}
