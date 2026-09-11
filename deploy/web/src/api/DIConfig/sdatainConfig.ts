import request from '@/utils/http'

// 目标资源
export const getTargetList = (connectId: string) => {
  return request.get({
    url: `/data/SelectTarget.json?connectId=${connectId}`,
  })
}


// 目标资源列
export const getTableColumns = (connectId: string, tableName: string,rescatalog_id:string) => {
  return request.get({
    url: `/data/SelectTableColumns.json?rescatalog_id=${rescatalog_id}&connectId=${connectId}&tableName=${tableName}`,
  })
}


// 插入数据库配置和字段映射
export const insertDbConfigAndFieldMapping = (data: any) => {
  return request.post({
    url: `/data/InsertDbConfigAndFieldMapping.json`,
    data,
  })
}

// 插入数据库配置和字段映射
export const UpdateDbConfigAndFiledMapping = (data: any) => {
  return request.post({
    url: `/json/UpdateDbConfigAndFiledMapping.json`,
    data,
  })
}
// 目标资源列
export const selectRescataLogNew = () => {
  return request.get({
    url: `/data/QueryDataForList.json?dataId=Rescatalog.selectRescataLogNew`,
  })
}

export const dbconfigDelete = (data: any) => {
  return request.post({
    url: `/json/SaveData.json`,
    data: {
        "dataId": "StructuredGather.deleteDbConfig",
        "data": data
    }
  })
}

// 查询数据库配置和字段映射
export const selectDbConfigAndFillMapping = (params:any) => {
  return request.get({
    url: `/data/QueryDataForList.json?dataId=StructuredGather.selectDbConfigAndFillMapping`,
    params
  })
}


export const runApi = (id:string) => {
  return request.get({
    url: `/data/StructuredGatherData.json?in_db_config_id=${id}`,
  })
} 

// 采集前配置检查：code 为 0 代表正常，code 为 1 代表不正常（msg 为提示内容）
export const structuredGatherCheck = (data: { in_db_config_id: string }) => {
  return request.post({
    url: `/json/StructuredGatherCheck.json`,
    data,
  })
}

// 查询数据库配置和字段映射
export const selectDbConfigAll = (params:any) => {
  return request.get({
    url: `/data/QueryDataForList.json?dataId=StructuredGather.selectDbConfigAll`,
    params
  })
}

// 业务系统查询
export const selectBusinessSystem = (params:any) => {
  return request.get({
    url: `/data/GridData.json?dataId=businessSystem.selectBusinessSystem`,
    params
  })
}

// 快速创建采集任务保存（无目标资源）
export const quickGatherSave = (data: any) => {
  return request.post({
    url: `/json/QuickGatherSave.json`,
    data,
  })
}

// 快速创建采集任务发布/下线
export const quickGatherPublish = (data: { in_db_config_id: string; publish_state: string }) => {
  return request.post({
    url: `/json/QuickGatherPublish.json`,
    data,
  })
}