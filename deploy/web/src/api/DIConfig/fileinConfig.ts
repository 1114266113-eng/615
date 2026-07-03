import request from '@/utils/http'

// 目标资源列表
export const selectRescataLog = (id:string) => {
  return request.get({
    // url: `/data/QueryDataForList.json?dataId=Rescatalog.selectRescataLog&id=${id}`,
    url: `/data/QueryDataForList.json?dataId=FileInGather.selectRescatalogFile`,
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

export const runApi = (id:string) => {
  return request.get({
    url: `/data/UnstructuredGatherData.json?in_file_config_id=${id}`,
  })
} 

/**
 * 获取采集任务进度
 *
 * 返回所有正在进行的采集任务的文件级进度数据
 */
export const getProcess = (params?:any) => {
  return request.get({
    url: `/data/GetProcess.json`,
    params,
  })
}
