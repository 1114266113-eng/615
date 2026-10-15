import request from '@/utils/http'

export function getRescatalogType(name: string,belongTo:string) {
  return request.get({
    url: `/data/TreeData.json?dataId=RescatalogType.selectRescatalogType&belongto=${belongTo}&text=${name}`
  })
}

export function getRescatalogTypeNo(name: string,belongTo:string) {
  return request.get({
    url: `/data/TreeData.json?dataId=RescatalogType.selectNo&belongto=${belongTo}&text=${name}`
  })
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