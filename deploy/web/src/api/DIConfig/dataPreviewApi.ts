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

// 删除查看数据弹窗中勾选的行（按资料集或物理表名）
export const deleteRowData = (data: any) => {
  return request.post({
    url: "data/RowDataDelete",
    data,
    // 大表逐行删除耗时较长，放宽超时避免数据已删除但页面提示请求失败
    timeout: 120000,
  })
}

// 清空数据集（物理表）全部数据
export const clearRowData = (data: any) => {
  return request.post({
    url: "data/RowDataClear",
    data,
    timeout: 120000,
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