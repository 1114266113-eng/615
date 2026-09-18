import request from '@/utils/http'

export function deleteDbConfig(code: string) {
  return request.get({
    url: `/data/DeleteDbConfig.json?code=${code}`
  })
}

export function insertDbConfig(data: any) {
  return request.post({
    url: '/data/insertDbConfig',
    data: data
  })
}

export function getStorageOptions() {
  return request.get({
    url: "/data/QueryDataForList.json?dataId=DbConfig.selectDbConfig"
  })
}

export function getStorageType() {
  return request.get({
    url: "/data/QueryDataForList.json?dataId=dict.selectDictByType&type=storage_type"
  })
}


export function saveDsLink(data: any) {
  return request.post({
    url: '/json/SaveData.json',
    data: data
  })
}

export function testLink(data: any) {
  return request.post({
    url: '/json/TestDbConfig.json',
    data: data
  })
}

/** 查询 PG / 人大金仓 连接的可用模式(schema)列表（供数据源连接选择模式名） */
export function getSchemaList(connectId: string) {
  return request.get({
    url: `/data/SelectSchema.json?connectId=${connectId}`
  })
}