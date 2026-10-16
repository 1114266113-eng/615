import request from '@/utils/http'

// 目标资源列表
export const selectRescataLog = (id:string) => {
  return request.get({
    url: `/data/QueryDataForList.json?dataId=Rescatalog.selectRescatalog&id=${id}`,
  })
}

// 资料集分页
export const getTableMessageByRescatalogId = (params:any) => {
  return request.post({
    url: "/data/GetTableMessageByRescatalogId.json",
    data: params,
  })
}

// 资料集分页
export const getTableMessageUByRescatalogId = (params:any) => {
  return request.get({
    url: `/data/GridData.json`,
    params
  })
}

// 按需执行 SQL 查询
export const dataOnDemand = (params: { rescatalog_id: string; dmString: string }) => {
  return request.post({
    url: "/json/DataOnDemand.json",
    data: params,
  })
}

// 获取数据调用示例
export const dataOnDemandMeta = (params: { rescatalog_id: string; dmString: string }) => {
  return request.post({
    url: "/json/DataOnDemandMeta.json",
    data: params,
  })
}

// 通用数据浏览
export const GeneralDataBrowsing = (params:any) => {
  return request.get({
    url: "data/GeneralDataBrowsing.json",
    params,
  })
}

// DW 库物理表分页数据：DW 的数据在系统内置 DW 库(hkbdstdw)里，直接对应物理表，不走资料集注册表。
// 返回结构与通用数据浏览一致（columns/data/totalCount），供同一个表格渲染
export const selectDwTableData = (params: { table_code: string; pageNum: number; pageSize: number }) => {
  return request.post({
    url: "/data/DwTableManage.json",
    data: { action: "data", ...params },
  })
}

// elasticsearch中的tcm_classics中医书籍
export const getEsData = (params:any) => {
  return request.get({
    url: `/data/GetEsData.json`,
    params
  })
}