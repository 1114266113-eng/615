import request from '@/utils/http'

//获取存储方式类型
export function getStorageCode() {
  return request.get({
    url: `/data/QueryDataForList.json?dataId=UnstructuredDataSet.selectStorageCode&`
  })
}

export function insertUnStructureRescatalog(data: any) {
  return request.post({
    url: '/data/InsertUnStructureRescatalog.json',
    data: data
  })
}

export function updateUnStructureRescatalog(data: any) {
  return request.post({
    url: '/json/UpdateUnStructureRescatalog.json',
    data: data
  })
}
