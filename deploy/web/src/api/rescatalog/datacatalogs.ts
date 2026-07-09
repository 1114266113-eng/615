import request from '@/utils/http'

export function getMetaDataType(name: string) {
  return request.get({
    url: `/data/TreeData.json?dataId=MetaDataType.selectMetaDataType&name=${name}`
  })
}

export function insertMetaDataType(data: any) {
  const params = {
    dataId: 'MetaDataType.insertMetaDataType',
    data
  }
  return request.post({
    url: '/json/SaveData.json',
    data: params
  })
}
export function deleteMetaDataType(data: any) {
  const params = {
    dataId: 'MetaDataType.deleteMetaDataType',
    data
  }
  return request.post({
    url: `/data/SaveData.json`,
    data: params
  })
}

export function updateMetaDataTypeName(data: any) {
  const params = {
    dataId: 'MetaDataType.updateMetaDataTypeName',
    data
  }
  return request.post({
    url: `/data/SaveData.json`,
    data: params
  })
}
export function selectMetaDataByMetaDataTpyeId(params: any) {
  return request.get({
    url: `data/GridData.json?dataId=MetaData.selectMetaDataByMetaDataTpyeId`,
    params:params
  })
}
 

export function selectDictByType(type: string) {
  return request.get({
    url: `/data/QueryDataForList.json?dataId=dict.selectDictByType&type=${type}`
  })
}

export function insertMetaData(data: any) {
  const params = {
    dataId: 'MetaData.insertMetaData',
    data
  }
  return request.post({
    url: '/json/InsertMetaData.json',
    data: params
  })
}

export function updateMetaData(data: any) {
  const params = {
    dataId: 'MetaData.updateMetaData',
    data
  }
  return request.post({
    url: '/json/SaveData.json',
    data: params
  })
}
export function updateEnable(id: string, status: string) {
  const params = {
    dataId: 'MetaData.updateEnable',
    data: {
      metadata_id: id,
      metadata_state: status
    }
  }
  return request.post({
    url: '/json/SaveData.json',
    data: params
  })
}

export function deleteMetaData(id: string) {
  const params = {
    dataId: 'MetaData.deleteMetaData',
    data: {
      metadata_id: id
    }
  }
  return request.post({
    url: '/json/DeleteMetadata.json',
    data: params
  })
}


export function selectConfigConnect() {
  return request.get({
    url: `/data/QueryDataForList.json?dataId=DbConfig.selectConfigConnect`
  })
}
