import api from '@/utils/http'
import { buildTree } from './utils'
import { type UserItem, type QueryParams, type DepartmentItem  } from './type'


/**
 * 查询用户入网列表
 */
export const queryUserList = async (
  params?: QueryParams
): Promise<UserItem[]> => {
  try {
    const res: UserItem[] = await api.get({
      url: 'http://localhost:19308/sunsheen_system/service/data/QueryDataForList.json',
      params: {
        dataId: 'userManagement.selectUser',
        userName: params?.user_name || '',
        account: params?.account || '',
        ...(params?.departmentIds?.length
          ? { departmentIds: params.departmentIds.join(',') }
          : {})
      }
    })

    return res || []
  } catch (error) {
    console.error('查询用户入网列表失败:', error)
    return []
  }
}




/**
 * 重置用户密码
 */
export const resetUserPassword = async (userId: number, updateBy: number) => {
  try {
    const res = await api.post({
      url: 'http://localhost:19308/sunsheen_system/service/data/SaveData.json',
      data: {
        dataId: "userManagement.updateUserPassWord",
        data: {
          userId: userId,
          updateBy: updateBy
        },
      },
    })

    return res
  } catch (error) {
    console.error("重置密码失败:", error)
    return null
  }
}

/**
 * 查询部门树
 */
export const queryDepartmentTree = async (): Promise<DepartmentItem[]> => {
  const res: DepartmentItem[] = await api.get({
    url: 'http://localhost:19308/sunsheen_system/service/data/QueryDataForList.json',
    params: {
      dataId: 'userManagement.selectDepartment'
    }
  })

  return buildTree(res || [])
}