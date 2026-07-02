import request from '@/utils/http'

// 目标资源列表
export const selectRescataLog = (id:string) => {
  return request.get({
    url: `/data/QueryDataForList.json?dataId=Rescatalog.selectRescatalog&id=${id}`,
  })
}

// 资料集分页
export const getTableMessageByRescatalogId = (params:any) => {
  return request.get({
    url: "/data/GetTableMessageByRescatalogId.json",
    params,
  })
}

// 资料集分页
export const getTableMessageUByRescatalogId = (params:any) => {
  return request.get({
    url: `/data/GridData.json`,
    params
  })
}

// 通用数据浏览
export const GeneralDataBrowsing = (params:any) => {
  return request.get({
    url: "data/GeneralDataBrowsing.json",
    params,
  })
}

// elasticsearch中的tcm_classics中医书籍
export const getEsData = (params:any) => {
  return request.get({
    url: `/data/GetEsData.json`,
    params
  })
}