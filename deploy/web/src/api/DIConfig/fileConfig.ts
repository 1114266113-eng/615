import request from '@/utils/http'

// 目标资源列表
export const selectDictStorageCode = () => {
  return request.get({
    // url: `/data/QueryDataForList.json?dataId=Rescatalog.selectRescataLog&id=${id}`,
    url: `/data/QueryDataForList.json?dataId=dict.selectDictByType&type=storage_code`
  })
}

export function insertFileConnect(data: any) {
  const params = {
    dataId: 'fileConnect.insertFileConnect',
    data: data
  }
  return request.post({
    url: '/json/SaveData.json',
    data: params
  })
}

export function updateFileConnect(data: any) {
  const params = {
    dataId: 'fileConnect.updateFileConnect',
    data: data
  }
  return request.post({
    url: '/json/SaveData.json',
    data: params
  })
}

export function deleteFileConnect(id: string) {
  const params = {
    dataId: 'fileConnect.deleteFileConnect',
    data: {
      storage_id: id
    }
  }
  return request.post({
    url: '/json/SaveData.json',
    data: params
  })
}
