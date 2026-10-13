-- 人员项目权限 / 角色项目权限 菜单注册（挂在"权限管理"下）
-- 幂等：先按 resource_code 删除，再插入

DELETE FROM ts_resource WHERE resource_code IN ('PersonnelProjectPermissions', 'RoleProjectPermissions');

-- 人员项目权限
INSERT INTO ts_resource (
  id, component_path, resource_code, belongto,
  resource_name, resource_type, sequence, iconcls,
  is_hide, is_link, text, grade
) VALUES (
  SYS_GUID(),
  '/sysman/PermissionManagement/PersonnelProjectPermissions',
  'PersonnelProjectPermissions',
  (SELECT id FROM (SELECT id FROM ts_resource WHERE text = '权限管理' FETCH FIRST 1 ROWS ONLY) p),
  '人员项目权限',
  'menu',
  96,
  '',
  '0', '0',
  '人员项目权限',
  (SELECT grade + 1 FROM (SELECT grade FROM ts_resource WHERE text = '权限管理' FETCH FIRST 1 ROWS ONLY) g)
);

-- 角色项目权限
INSERT INTO ts_resource (
  id, component_path, resource_code, belongto,
  resource_name, resource_type, sequence, iconcls,
  is_hide, is_link, text, grade
) VALUES (
  SYS_GUID(),
  '/sysman/PermissionManagement/RoleProjectPermissions',
  'RoleProjectPermissions',
  (SELECT id FROM (SELECT id FROM ts_resource WHERE text = '权限管理' FETCH FIRST 1 ROWS ONLY) p),
  '角色项目权限',
  'menu',
  97,
  '',
  '0', '0',
  '角色项目权限',
  (SELECT grade + 1 FROM (SELECT grade FROM ts_resource WHERE text = '权限管理' FETCH FIRST 1 ROWS ONLY) g)
);

COMMIT;

-- 备注：
-- 1. 达梦用 SYS_GUID() + FETCH FIRST；MySQL 改 UUID() + LIMIT 1
-- 2. component_path 对应 deploy/web/src/system/sysman/PermissionManagement/.../index.vue
--    平台 ComponentLoader 自动解析
