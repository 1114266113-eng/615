-- 大数据资源管理系统 / 数据接入 -「接入数据」列表页面 菜单注册（增量，幂等）
-- 在「大数据资源管理系统」(bd_resource) 下新增 grade2 分组「数据接入」(sequence=2，填补原空位)，
-- 其下挂 grade3 页面「接入数据」，前端组件 component_path = /BigDataResource/AccessDataList。
-- 权限：复制「系统管理」(id=4) 的角色与用户授权范围，使 admin 等可见。
-- 幂等：先按 bdr_access / bdr_access_list 删除已存在项，再插入。可重复执行。

DELETE FROM ts_user_resource WHERE resource_id IN ('bdr_access','bdr_access_list');
DELETE FROM ts_role_resource WHERE resource_id IN ('bdr_access','bdr_access_list');
DELETE FROM ts_resource WHERE id IN ('bdr_access','bdr_access_list');

-- 数据接入 分组（grade2，sequence=2 填补空位，排在「元数据管理」与「数据清洗」之间）
INSERT INTO ts_resource (id, component_path, resource_code, belongto, resource_name, resource_type, sequence, iconcls, is_hide, is_link, text, grade)
VALUES ('bdr_access', NULL, 'bdr_access', 'bd_resource', 'bdr_access', 0, 2, 'Connection', '0', '0', '数据接入', 2);

-- 接入数据 页面（grade3）
INSERT INTO ts_resource (id, component_path, resource_code, belongto, resource_name, resource_type, sequence, iconcls, is_hide, is_link, text, grade)
VALUES ('bdr_access_list', '/BigDataResource/AccessDataList', 'bdr_access_list', 'bdr_access', 'bdr_access_list', 0, 1, 'Files', '0', '0', '数据列表', 3);

-- 权限复制：角色（来源 = 系统管理 id=4）
INSERT INTO ts_role_resource (id, role_code, resource_id)
SELECT (SELECT MAX(id) FROM ts_role_resource) + ROW_NUMBER() OVER (ORDER BY role_code), role_code, 'bdr_access'
FROM (SELECT DISTINCT role_code FROM ts_role_resource WHERE resource_id = '4') r;

INSERT INTO ts_role_resource (id, role_code, resource_id)
SELECT (SELECT MAX(id) FROM ts_role_resource) + ROW_NUMBER() OVER (ORDER BY role_code), role_code, 'bdr_access_list'
FROM (SELECT DISTINCT role_code FROM ts_role_resource WHERE resource_id = '4') r;

-- 权限复制：用户（来源 = 系统管理 id=4）
INSERT INTO ts_user_resource (user_resource_id, user_id, resource_id)
SELECT (SELECT MAX(user_resource_id) FROM ts_user_resource) + ROW_NUMBER() OVER (ORDER BY user_id), user_id, 'bdr_access'
FROM (SELECT DISTINCT user_id FROM ts_user_resource WHERE resource_id = '4') u;

INSERT INTO ts_user_resource (user_resource_id, user_id, resource_id)
SELECT (SELECT MAX(user_resource_id) FROM ts_user_resource) + ROW_NUMBER() OVER (ORDER BY user_id), user_id, 'bdr_access_list'
FROM (SELECT DISTINCT user_id FROM ts_user_resource WHERE resource_id = '4') u;

COMMIT;
