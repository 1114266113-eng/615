import api from '@/utils/http'
import { type DepartmentItem } from './type'

/**
 * 查询部门树
 */
export const queryDepartmentTree = async (params?: any): Promise<DepartmentItem[]> => {
  const res: DepartmentItem[] = await api.get({
    url: '/data/TreeDerpartment.json',
    params: {
      dataId: 'organizationManagement.selectDepartment',
      ...params
    }
  })

  return res || []
}


/**
 * 启用/禁用部门
 * 
 *  **/
export const toggleDepartmentStatus = async (id: number, enable: number) => {
  try {
    const res = await api.post({
      url: '/json/SaveData.json',
      params: {
        dataId: 'organizationManagement.updateEnable',
        data: {
          id: id,
          enable: enable
        }
      }

    })

    return res
  } catch (error) {
    console.error("操作失败:", error)
    return null
  }
}

/**
 * 删除部门
 */
export const deleteDepartment = async (data: any) => {
  try {
    const res = await api.post({
      url: '/json/DeleteDerpartment.json',
      data: {
        ...data
      }
    })
    return res
  } catch (error) {
    console.error('删除部门失败:', error)
    return null
  }
}


/**
 * 新增部门
 */
export const insertDepartment = async (data: DepartmentItem) => {
  try {
    const res = await api.post({
      url: '/data/SaveData.json',
      data: {
        dataId: 'organizationManagement.insertDepartment',
        data: {
          ...data
        }
      },
    })
    return res
  } catch (error) {
    console.error('新增部门失败:', error)
    return null
  }
}

/**
 * 新增部门（供批量导入使用，失败时抛出后端提示信息，便于逐条统计失败原因）
 */
export const insertDepartmentForImport = async (data: DepartmentItem) => {
  return await api.post({
    url: '/data/SaveData.json',
    data: {
      dataId: 'organizationManagement.insertDepartment',
      data: {
        ...data
      }
    },
  })
}

/**
 * 部门信息更新
 */
export const updateDepartment = async (data: DepartmentItem) => {
  try {
    const res = await api.post({
      url: '/json/SaveData.json',
      data: {
        dataId: 'organizationManagement.updateDepartment',
        data: {
          ...data
        }
      }
    })
    return res
  } catch (error) {
    console.error('更新部门失败:', error)
    return null
  }
}


/**
 * 层级调整
 */
export const adjustDepartmentLevel = async (data: any) => {
  try {
    const res = await api.post({
      url: '/json/SaveData.json',
      params: {
        dataId: 'organizationManagement.updataDepartmentBelongtoAndSequence',
        data: {
          ...data
        }
      }
    })
    return res
  } catch (error) {
    console.error('层级调整失败:', error)
    return null
  }
}
