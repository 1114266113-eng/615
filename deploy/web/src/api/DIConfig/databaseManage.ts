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

/** 可绑定人员下拉：全部有效用户（ts_user，仅返回 user_id/account/user_name） */
export function getUserOptions() {
  return request.get({
    url: '/data/QueryDataForList.json?dataId=DbConnect.selectBindUser'
  })
}

/** 查询某数据源连接已绑定的人员 */
export function getConnectUsers(connectId: string) {
  return request.get({
    url: '/data/QueryDataForList.json?dataId=DbConnect.selectConnectUser',
    params: { connect_id: connectId }
  })
}

/** 保存数据源连接（连接主表 + 可查看人员权限，一个事务） */
export function saveDbConnect(data: any) {
  return request.post({
    url: '/data/DbConnectSave.json',
    data
  })
}

/** 按当前登录人查询可查看的数据表（数据源连接） */
export function selectVisibleConnect(connectName: string = '') {
  return request.get({
    url: '/data/SelectVisibleConnect.json',
    params: { connect_name: connectName }
  })
}
