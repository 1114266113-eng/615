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

/** MinIO 桶内文件浏览（endpoint/access_key/secret_key/bucket/prefix） */
export const minioObjectList = (data: any) => {
  return request.post({
    url: '/data/MinioObjectList',
    data,
  })
}

/** MinIO 文件临时访问地址（预签名 URL） */
export const minioPresignedUrl = (data: any) => {
  return request.post({
    url: '/data/MinioPresignedUrl',
    data,
    showErrorMessage: false,
  })
}

/** 查询资料集下已导入的非结构化文件 */
export const selectRescatalogFiles = (params: any) => {
  return request.get({
    url: '/data/GridData.json?dataId=RescatalogFile.selectList',
    params,
  })
}

/** 删除已导入的非结构化文件记录 */
export const deleteRescatalogFile = (fileId: string) => {
  return request.post({
    url: '/data/SaveData.json',
    params: {
      dataId: 'RescatalogFile.deleteFile',
      data: { file_id: fileId },
    },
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
