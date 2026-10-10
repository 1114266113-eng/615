import axios from 'axios'
import request from '@/utils/http'
import { useUserStore } from '@/store/modules/user'

/**
 * 数据导入模块接口（对应后端 src/DataIntegration/DataImport）
 *
 * - ExcelImportParse  解析接口：上传并解析 Excel 表头，按目标表自动匹配字段
 * - ExcelImportSubmit 提交接口：校验字段映射并落导入记录，随后异步执行入库
 * - ExcelImportExecute 重跑接口：把已提交但未跑完/需要重跑的记录再次异步执行
 * - downloadDataImportFile 下载接口：按导入记录ID取回原始 Excel 文件（后端查库定位落盘路径后回写文件流）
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
 * @param params 解析参数：file_id / sheet_index / header_row / table_code / target_connect_id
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
 * 下载导入记录对应的原始 Excel / CSV 文件。
 *
 * 前端只把导入记录ID交给后端（GET /data/downloadDataImportFile，见 DataImportFileDownloadController），
 * 落盘磁盘路径由后端查库解析后把文件流写回响应 —— 页面上不出现、也不需要任何服务器路径。
 *
 * 这里用原生 axios 而不是 @/utils/http：下载需要 responseType='blob'，
 * 公共实例的响应拦截器按 { code, msg, data } 解包 JSON，blob 会被判成请求失败；
 * 同时公共拦截器不便于按响应头还原原始文件名。鉴权头与公共实例保持一致（Bearer Token）。
 */
export const downloadImportFile = async (dataImportRecordId: string) => {
  const { accessToken } = useUserStore()
  let res
  try {
    res = await axios.get<Blob>(
      `${import.meta.env.VITE_API_URL}/data/downloadDataImportFile`,
      {
        params: { data_import_record_id: dataImportRecordId },
        responseType: 'blob',
        headers: accessToken ? { Authorization: `Bearer ${accessToken}` } : {},
      },
    )
  } catch (error: any) {
    // 失败响应是 JSON（{code,msg}）而不是文件流：先读出后端提示语，读不到再用状态码兜底
    throw new Error(await readBlobMessage(error?.response?.data, fallbackDownloadError(error)))
  }
  const blob = res.data
  // 后端异常时也会以 200 返回 JSON/HTML（如登录态失效、CAS 跳转、网关拦截）：
  // 读出提示，不把错误信息当成文件存下来（正常的文件流是 application/octet-stream）
  const contentType = blob?.type || ''
  if (!blob || !blob.size || contentType.includes('application/json') || contentType.startsWith('text/')) {
    throw new Error(await readBlobMessage(blob, '下载失败：未取到文件内容'))
  }
  return {
    blob,
    fileName: readDownloadFileName(res.headers['content-disposition']),
  }
}

/** 从 Content-Disposition 还原下载文件名（后端同时给出 filename 与 filename*=UTF-8''） */
const readDownloadFileName = (disposition?: string) => {
  if (!disposition) return ''
  const encoded = /filename\*=UTF-8''([^;]+)/i.exec(disposition)?.[1] ?? /filename="?([^";]+)"?/i.exec(disposition)?.[1]
  if (!encoded) return ''
  try {
    return decodeURIComponent(encoded.trim())
  } catch {
    return encoded.trim()
  }
}

/** blob 读成文本取后端提示语（JSON 的 msg），不是 JSON 时用兜底文案 */
const readBlobMessage = async (data: unknown, fallback: string) => {
  if (data instanceof Blob) {
    try {
      const text = await data.text()
      const parsed = JSON.parse(text)
      if (parsed?.msg) return String(parsed.msg)
    } catch {
      // 非 JSON（如网关错误页）：忽略，走兜底文案
    }
  }
  return fallback
}

const fallbackDownloadError = (error: any) => {
  const status = error?.response?.status
  if (status === 401 || status === 403) return '登录状态已失效，请重新登录后再下载'
  if (status === 404) return '文件不存在或已被清理，无法下载'
  return '下载失败，请稍后重试'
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
 * 返回的每一行除资料集自身字段外，还带 rescatalog_type_id（资料集分类节点ID，来自
 * bdst_catalog_type_rel）——导入弹框按行打开时用它自动带出「资料集分类」。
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
