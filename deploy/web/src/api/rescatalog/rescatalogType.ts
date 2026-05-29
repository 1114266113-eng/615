import request from '@/utils/http'

export function getRescatalogType(name: string) {
  return request.get({
    url: `/data/TreeData.json?dataId=RescatalogType.selectRescatalogType&text=${name}`
  })
}

export function insertRescatalogType(data: any) {
  const params = {
    dataId: 'RescatalogType.insertRescatalogType',
    data
  }
  return request.post({
    url: '/json/SaveData.json',
    data: params
  })
}
export function deleteRescatalogType(data: any) {
  const params = {
    dataId: 'RescatalogType.deleteRescatalogType',
    data
  }
  return request.post({
    url: `/data/SaveData.json`,
    data: params
  })
}

export function updateRescatalogTypeName(data: any) {
  const params = {
    dataId: 'RescatalogType.updateRescatalogType',
    data
  }
  return request.post({
    url: `/data/SaveData.json`,
    data: params
  })
}

export function selectDictByType(type: string) {
  return request.get({
    url: `/data/QueryDataForList.json?dataId=dict.selectDictByType&type=${type}`
  })
}

export function insertRescatalog(data: any) {
  const params = {
    dataId: 'Rescatalog.insertRescatalog',
    data
  }
  return request.post({
    url: '/json/SaveData.json',
    data: params
  })
}

export function updateRescatalog(data: any) {
  const params = {
    dataId: 'Rescatalog.updateRescatalog',
    data
  }
  return request.post({
    url: '/json/SaveData.json',
    data: params
  })
}
export function updateEnable(id: string, status: string) {
  const params = {
    dataId: 'Rescatalog.updateEnable',
    data: {
      Rescatalog_id: id,
      Rescatalog_state: status
    }
  }
  return request.post({
    url: '/json/SaveData.json',
    data: params
  })
}

export function deleteRescatalog(id: string) {
  const params = {
    dataId: 'Rescatalog.deleteRescatalog',
    data: {
      Rescatalog_id: id
    }
  }
  return request.post({
    url: '/json/SaveData.json',
    data: params
  })
}
