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

/** 权限绑定人员列表：按姓名 / 所属单位查询，支持分页（仅返回必要字段，不含密码） */
export function getBindUsers(params: {
  user_name?: string
  department_name?: string
  start?: number
  limit?: number
}) {
  return request.get({
    url: '/data/GridData.json',
    params: {
      dataId: 'DbConnect.selectBindUser',
      ...params
    }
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
