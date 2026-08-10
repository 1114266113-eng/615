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

//待选元数据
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

//非结构化资料集管理
export function publishUnstructuredRescatalogByRecordId(rescatalog_record_id: string) {
  return request.post({
    url: `/data/UnstructuredPublish.json?rescatalog_record_id=${rescatalog_record_id}`
  })
}

//结构化资料集 获取数据推送
export function structuredDataPush(params: any) {
  return request.post({
    url: `/json/StructuredDataPush.json`,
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