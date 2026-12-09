import request from '@/utils/http'

/** 清洗结果表列表（数据去重 / 格式转换 / 异常检测等生成的结果表） */
export function queryCleanTables() {
  return request.post({
    url: '/data/CleanTableQuery',
    data: {}
  })
}

/** 清洗结果表数据分页 */
export function queryCleanTableData(data: {
  table_name: string
  pageNum?: number
  pageSize?: number
}) {
  return request.post({
    url: '/data/CleanTableData',
    data
  })
}

/** 发布清洗结果表 */
export function publishCleanTable(data: {
  table_name: string
  flow_id?: string
  flow_name?: string
}) {
  return request.post({
    url: '/data/CleanTablePublish',
    data
  })
}

/** 撤回清洗结果表 */
export function unpublishCleanTable(data: { table_name: string }) {
  return request.post({
    url: '/data/CleanTableUnpublish',
    data
  })
}
