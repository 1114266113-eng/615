import request from "@/utils/http";

/**
 * 离线开发-项目空间 前端 API 层
 * 后端走平台统一 dataId 驱动（SaveData.json / GridData.json），无需自定义 Java Component
 */

export interface ProjectRow {
  project_id: string;
  project_code: string;
  project_name: string;
  owner_id: string;
  owner_name: string;
  memo: string;
  project_state: string; // '10' 正常 / '00' 停用
  created_user_id: string;
  creation_date: string;
  last_updated_user_id: string;
  last_updated_date: string;
}

/* ============ 查询列表 ============ */
export function selectProjectList(params: any = {}) {
  return request.get({
    url: `/data/GridData.json?dataId=DevProject.selectProjectList`,
    params,
  });
}

/* ============ 新增 ============ */
export function insertProject(data: Partial<ProjectRow>) {
  const project_id =
    data.project_id || "PRJ_" + Date.now() + Math.floor(Math.random() * 1000);
  const payload = { ...data, project_id };
  return request
    .post({ url: "/data/SaveData.json", data: { dataId: "DevProject.insertProject", data: payload } })
    .then(() => ({ project_id }));
}

/* ============ 修改 ============ */
export function updateProject(data: Partial<ProjectRow>) {
  return request.post({
    url: "/data/SaveData.json",
    data: { dataId: "DevProject.updateProject", data },
  });
}

/* ============ 启用/停用（仅更新状态字段，避免全量更新覆盖其他列） ============ */
export function updateProjectState(project_id: string, project_state: string) {
  return request.post({
    url: "/data/SaveData.json",
    data: { dataId: "DevProject.updateProjectState", data: { project_id, project_state } },
  });
}

/* ============ 删除 ============ */
export function deleteProject(project_id: string) {
  return request.post({
    url: "/data/SaveData.json",
    data: { dataId: "DevProject.deleteProject", data: { project_id } },
  });
}

/* ============ 当前登录人可访问的项目 ============
 * 人员项目权限（直接授权） ∪ 角色项目权限（经角色授权），仅含正常状态（'10'）项目
 * 人员项目权限页面 / 角色项目权限页面配置的结果取并集
 */
export function selectProjectsByCurrentUser() {
  return request.get({
    url: `/data/QueryDataForList.json?dataId=DevProject.selectProjectsByCurrentUser`,
  });
}
