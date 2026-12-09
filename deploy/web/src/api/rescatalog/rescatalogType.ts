import request from '@/utils/http'

/**
 * 达梦数据库返回的结果列名是大写（如 TEXT/GRADE），树组件按小写字段取值会显示空白，
 * 这里递归把对象字段名统一转小写。
 */
function lowerCaseKeysDeep(value: any): any {
  if (Array.isArray(value)) return value.map(lowerCaseKeysDeep)
  if (value && typeof value === 'object') {
    const normalized: Record<string, any> = {}
    Object.keys(value).forEach((key) => {
      normalized[key.toLowerCase()] = lowerCaseKeysDeep(value[key])
    })
    return normalized
  }
  return value
}

export function getRescatalogType(name: string,belongTo:string) {
  return request.get({
    url: `/data/TreeData.json?dataId=RescatalogType.selectRescatalogType&belongto=${belongTo}&text=${name}`
  }).then(lowerCaseKeysDeep)
}

export function getRescatalogTypeNo(name: string,belongTo:string) {
  return request.get({
    url: `/data/TreeData.json?dataId=RescatalogType.selectNo&belongto=${belongTo}&text=${name}`
  }).then(lowerCaseKeysDeep)
}

export function insertRescatalogType(data: any) {
  const params = {
    dataId: 'RescatalogType.insertRescatalogType',
    data
  }
  return request.post({
    url: '/json/SaveData.json',
    data: params
  })
}
export function deleteRescatalogType(data: any) {
  const params = {
    dataId: 'RescatalogType.deleteRescatalogType',
    data
  }
  return request.post({
    url: `/data/SaveData.json`,
    data: params
  })
}

export function updateRescatalogTypeName(data: any) {
  const params = {
    dataId: 'RescatalogType.updateRescatalogType',
    data
  }
  return request.post({
    url: `/data/SaveData.json`,
    data: params
  })
}

export function selectDictByType(type: string) {
  return request.get({
    url: `/data/QueryDataForList.json?dataId=dict.selectDictByType&type=${type}`
  })
}

export function updateRescatalog(data: any) {
  return request.post({
    url: '/json/UpdateRescatalog.json',
    data: data
  })
}
export function updateEnable(id: string, status: string) {
  const params = {
    dataId: 'Rescatalog.updateEnable',
    data: {
      Rescatalog_id: id,
      Rescatalog_state: status
    }
  }
  return request.post({
    url: '/json/SaveData.json',
    data: params
  })
}

export function insertRescatalog(data: any) {
  return request.post({
    url: '/json/InsertRescatalog.json',
    data: data
  })
}

// DW 资料集列表：belongto='B' 按 DW 资源目录父子链过滤，供 DW 数据仓库页面展示新增的资料集
export function selectDwRescatalogList(params: any) {
  return selectRescatalogList(params)
}

// 资料集列表（可按 belongto 指定资源目录根：A=ODS、B=DW、C=DM）
export function selectRescatalogList(params: any) {
  return request
    .post({
      url: '/data/GridData.json?dataId=Rescatalog.selectRescatalog',
      data: params
    })
    .then(lowerCaseKeysDeep)
}

// 画布批量建表并登记资料集
export function batchCreateTables(data: any) {
  return request.post({
    url: '/data/BatchTableCreate.json',
    data: data
  })
}

// 画布暂存：按资料集分类保存/覆盖画布与 E-R 图
export function saveDesignDraft(data: any) {
  return request.post({ url: '/data/BatchTableDraft.json', data: { action: 'save', ...data } })
}

// 画布暂存：按资料集分类读取
export function getDesignDraft(category_id: string) {
  return request.post({ url: '/data/BatchTableDraft.json', data: { action: 'get', category_id } })
}

// 读取分类下已登记的资料集及字段（批量新增画布还原已有表）
export function getExistingCategoryTables(category_id: string) {
  return request.post({ url: '/data/BatchTableExisting.json', data: { category_id } })
}

// 画布设计版本：保存快照
export function saveDesignVersion(data: any) {
  return request.post({ url: '/data/BatchTableVersion.json', data: { action: 'save', ...data } })
}

// 画布设计版本：列表
export function queryDesignVersions() {
  return request.post({ url: '/data/BatchTableVersion.json', data: { action: 'list' } })
}

// 画布设计版本：详情（含快照JSON）
export function getDesignVersion(version_id: string) {
  return request.post({ url: '/data/BatchTableVersion.json', data: { action: 'detail', version_id } })
}

// 画布设计版本：修改说明
export function updateDesignVersionDescription(data: any) {
  return request.post({ url: '/data/BatchTableVersion.json', data: { action: 'update', ...data } })
}

//待选元数据
export function selectNoMetaDataByRescatalogId(params: any) {
  return request.get({
    url: `/data/GridData.json?dataId=Rescatalog.selectNoMetaDataByRescatalogId`,
    params
  })
}

//已选元数据
export function selectMetaDataByRescatalogId(params: any) {
  return request.get({
    url: `/data/GridData.json?dataId=Rescatalog.selectMetaDataByRescatalogId`,
    params
  })
}
export function deleteRescatalog(data: any) {
  return request.post({
    url: '/json/DeleteRescatalog.json',
    data: data
  })
}

export function publishRescatalogByRecordId(rescatalog_record_id: string) {
  return request.post({
    url: `/data/RescatalogPublish.json?rescatalog_record_id=${rescatalog_record_id}`
  })
}

//撤回已发布的资料集（状态改回未发布）
export function unpublishRescatalogByRecordId(rescatalog_record_id: string) {
  return request.post({
    url: `/data/RescatalogUnpublish.json?rescatalog_record_id=${rescatalog_record_id}`
  })
}

/** Excel 数据批量导入物理表（保存资料集 + 发布后调用） */
export function importExcelData(params: {
  rescatalog_record_id: string;
  headers: string[];
  rows: any[][];
}) {
  return request.post({
    url: "/data/ExcelDataImport.json",
    data: params,
  })
}

//非结构化资料集管理
export function publishUnstructuredRescatalogByRecordId(rescatalog_record_id: string) {
  return request.post({
    url: `/data/UnstructuredPublish.json?rescatalog_record_id=${rescatalog_record_id}`
  })
}

// 数据入库质量规则保存
export function saveQcRule(params: any) {
  return request.post({
    url: '/json/QcRuleSave.json',
    data: params
  })
}

//结构化资料集 获取数据推送
export function structuredDataPush(params: any) {
  return request.post({
    url: `/data/DataPushDocument.json`,
    data: params
  })
}


//非结构化资料集 获取数据推送
export function unstructuredDataPush(params: any) {
  return request.post({
    url: `/file/UnStructuredDataPush.json`,
    data: params
  })
}

export function cleanRuleSave(params: any) {
  return request.post({ url: '/data/CleanRuleSave.json', data: params })
}

export function cleanRuleQuery(params: any) {
  return request.post({ url: '/data/CleanRuleQuery.json', data: params })
}

export function cleanRuleSwitch(params: any) {
  return request.post({ url: '/data/CleanRuleSwitch.json', data: params })
}

// 资料集字段查询（可选元数据列表）
export function rescatalogFieldQuery(params: any) {
  return request.post({ url: '/data/RescatalogFieldQuery.json', data: params })
}

// 质控规则查询（已选元数据列表）
export function qcRuleQuery(params: any) {
  return request.post({ url: '/json/QcFieldRuleQuery.json', data: params })
}

// 获取数据调用示例
export function dataOnDemandMeta(params: any) {
  return request.post({ url: '/json/DataOnDemandMeta.json', data: params })
}

// 获取已保存的SQL
export function onDemandSqlQuery(params: any) {
  return request.post({ url: '/data/OnDemandSqlQuery.json', data: params })
}

// 保存SQL
export function onDemandSqlSave(params: any) {
  return request.post({ url: '/data/OnDemandSqlSave.json', data: params })
}

// 非结构化资料集获取SQL
export function unstructuredSqlGen(params: any) {
  return request.post({ url: '/data/UnstructuredSqlGen.json', data: params })
}

// 非结构化资料集获取字段schema
export function unstructuredFileSchema() {
  return request.post({ url: '/data/UnstructuredFileSchema.json' })
}