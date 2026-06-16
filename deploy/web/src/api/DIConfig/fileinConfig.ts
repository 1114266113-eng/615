import request from '@/utils/http'

// 目标资源列表
export const selectRescataLog = (id:string) => {
  return request.get({
    // url: `/data/QueryDataForList.json?dataId=Rescatalog.selectRescataLog&id=${id}`,
    url: `/data/QueryDataForList.json?dataId=Rescatalog.selectRescatalog&id=${id}`,
  })
}

export const insertUnStructureConfig = (data:any) => {
  const params = {
    "dataId": "FileInGather.insertUnStructureConfig",
    data
}
  return request.post({
    url: '/data/SaveData.json',
    params,
  })
}


export const updateUnStructureConfig = (data:any) => {
  const params = {
    "dataId": "FileInGather.updateUnStructureConfig",
    data
}
  return request.post({
    url: '/data/SaveData.json',
    params,
  })
}


export const selectDictCollection = () => {
  return request.get({
    url: `/data/QueryDataForList.json?dataId=dict.selectDictByType&type=collection_state`,
  })
}

export const deleteUnStructureConfig = (data:any) => {
  const params = {
    "dataId": "FileInGather.deleteUnStructureConfig",
    data
}
  return request.post({
    url: '/data/SaveData.json',
    params,
  })
}