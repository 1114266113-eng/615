import request from '@/utils/http'

export function getMetaDataType(name: string) {
  return request.get({
    url: `/data/TreeData.json?dataId=MetaDataType.selectMetaDataType&name=${name}`,
  })
}

export function insertMetaDataType(data: any) {
  const params = {
    dataId: "MetaDataType.insertMetaDataType",
    data,
  }
  return request.post({
    url: '/json/SaveData.json',
    data: params,
  })
}
export function deleteMetaDataType(data:any) {
   const params = {
    dataId: "MetaDataType.deleteMetaDataType",
    data,
  }
  return request.post({
    url: `/data/SaveData.json`,
    data: params,
  })
}

export function updateMetaDataTypeName(data:any) {
   const params = {
    dataId: "MetaDataType.updateMetaDataTypeName",
    data,
  }
  return request.post({
    url: `/data/SaveData.json`,
    data: params,
  })
}
