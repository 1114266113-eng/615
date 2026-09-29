import request from '@/utils/http'

/**
 * 数据导入模块接口（对应后端 src/DataIntegration/DataImport）
 *
 * - ExcelImportParse  解析接口：上传并解析 Excel 表头，按目标表自动匹配字段
 * - ExcelImportSubmit 提交接口：校验字段映射并落导入记录，随后异步执行入库
 * - ExcelImportExecute 重跑接口：把已提交但未跑完/需要重跑的记录再次异步执行
 * - DataImport.selectRecord / selectErrorByRecordId：导入记录与失败明细（DATA.m 映射）
 *   selectRecord、Rescatalog.selectRescatalog 均走平台分页接口 GridData（后端分页 + 总数）；
 *   selectErrorByRecordId 仍按记录ID全量查询
 *
 * 字段名与系统主库表 bdst_data_import_record / bdst_data_import_record_error 一一对应：
 * 记录主键 data_import_record_id，状态 import_state（10 进行中 / 20 全部成功 / 30 部分失败 / 40 失败）。
 */

/** 数据映射 dataId，便于页面与后端对齐 */
export const DATA_IMPORT_DATA_ID = {
  record: 'DataImport.selectRecord',
  error: 'DataImport.selectErrorByRecordId',
  rescatalog: 'Rescatalog.selectRescatalog',
  rescatalogType: 'RescatalogType.selectRescatalogType',
}

/**
 * 解析 Excel / CSV 文件表头。
 *
 * 平台的上传路由是 /file/{构件名}.{响应类型}（FileRestComponent），它只绑定两部分：
 * - files：文件分片，名称固定为 files（@RequestParam("files")，必传）；
 * - data：其余普通参数，必须是 JSON 字符串（后端解析成 Map 放进 param["data"]）。
 * 标量参数若直接放在 multipart 顶层，文件路由不会收集，构件里取不到，
 * 会被误判成「没上传文件」。
 *
 * 复用已落盘的 Excel（切换目标表 / 工作表后重新匹配字段）时没有文件，
 * 改走 /data 路由，参数作为 JSON 请求体交给构件。
 *
 * @param params 解析参数：file_path / sheet_index / header_row / table_code / target_connect_id
 * @param file   首次上传的 Excel / CSV 文件；为空表示复用已落盘文件
 */
export const parseExcelImportFile = (params: Record<string, any>, file?: File) => {
  if (!file) {
    return request.post({
      url: '/data/ExcelImportParse.json',
      data: params,
    })
  }
  const formData = new FormData()
  formData.append('files', file)
  formData.append('data', JSON.stringify(params))
  return request.post({
    url: '/file/ExcelImportParse.json',
    data: formData,
  })
}

/**
 * 仅按目标表查询可映射字段（不上传文件）。
 * 走 GET query 参数，不依赖 multipart 表单绑定。
 *
 * 这是输入「数据库表名称」后的探测调用：表不存在 / 无权限时后端返回空字段清单
 * （table_missing=true + table_msg），不是业务错误，所以关闭 http 层的错误提示，
 * 由导入弹框内部提示用户。
 */
export const queryTableFields = (params: any) => {
  return request.get({
    url: '/data/ExcelImportParse.json',
    params,
    showErrorMessage: false,
  })
}

/** 提交导入任务：落导入记录并异步执行，返回导入记录ID */
export const submitExcelImport = (data: any) => {
  return request.post({
    url: '/data/ExcelImportSubmit.json',
    data,
  })
}

/** 重新执行导入任务（异步） */
export const executeExcelImport = (dataImportRecordId: string) => {
  return request.post({
    url: '/data/ExcelImportExecute.json',
    data: {
      data_import_record_id: dataImportRecordId,
    },
  })
}

/**
 * 导入记录分页查询。
 *
 * 走平台分页接口 /data/GridData.json：后端直接对 selectRecord 的 SQL 做分页（不是全量拉回
 * 浏览器切片），并同时返回总条数，参数为：
 * - start：页码，从 1 开始（与平台 HGridPaging 组件一致）
 * - limit：每页条数
 * - rescatalog_id：可选，只看某个资料集的导入记录
 *
 * http 层已解包一层，返回形如 { data: 当前页记录数组, count: 总条数 }。
 */
export const queryImportRecords = (params: {
  start: number
  limit: number
  rescatalog_id?: string
}) => {
  return request.get({
    url: '/data/GridData.json',
    params: {
      dataId: DATA_IMPORT_DATA_ID.record,
      ...params,
    },
  })
}

/** 导入失败明细（按导入记录ID查询） */
export const queryImportErrors = (dataImportRecordId: string) => {
  return request.get({
    url: '/data/QueryDataForList.json',
    params: {
      dataId: DATA_IMPORT_DATA_ID.error,
      data_import_record_id: dataImportRecordId,
    },
  })
}

/** 资源目录树（资料集类型树） */
export const queryRescatalogTypeTree = (text = '', belongto = 'A') => {
  return request.get({
    url: '/data/TreeData.json',
    params: {
      dataId: DATA_IMPORT_DATA_ID.rescatalogType,
      belongto,
      text,
    },
  })
}

/**
 * 资料集列表分页查询。
 *
 * 与导入记录同样走平台分页接口 /data/GridData.json（后端分页 + 返回总数）：
 * - start：页码，从 1 开始
 * - limit：每页条数
 * - id：资源目录树节点（资料集分类）ID；不传表示全部资料集
 *   （selectRescatalog 的 SQL 里没有 root_id 分支，所以“全部”就是不传 id）
 * - relational_only：可选，传 "1" 时只返回目标库为关系型数据库的资料集
 *   （后端按 target_connect_id 关联 db_config_connect，排除 Neo4j / Elasticsearch 等非关系型目标库）
 *
 * http 层已解包一层，返回形如 { data: 当前页记录数组, count: 总条数 }。
 */
export const queryRescatalogList = (params: {
  start: number
  limit: number
  id?: string
  /** 只取关系型数据库：传 "1" 时后端按 target_connect_id 关联 db_config_connect，仅保留关系型连接 */
  relational_only?: string
}) => {
  return request.get({
    url: '/data/GridData.json',
    params: {
      dataId: DATA_IMPORT_DATA_ID.rescatalog,
      ...params,
    },
  })
}
