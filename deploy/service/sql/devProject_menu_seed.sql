-- 离线开发-项目空间 菜单注册种子脚本（一次性执行）
-- 将「项目管理」挂到「数据治理」菜单下。
-- 幂等：先按 resource_code 删除已存在项，再插入。

DELETE FROM ts_resource WHERE resource_code = 'devProjectManage';

INSERT INTO ts_resource (
  id,
  component_path,
  resource_code,
  belongto,
  resource_name,
  resource_type,
  sequence,
  iconcls,
  is_hide,
  is_link,
  text,
  grade
) VALUES (
  SYS_GUID(),
  '/rescatalog/RescatalogTypeManagement/devProjectManage',
  'devProjectManage',
  (SELECT id FROM (SELECT id FROM ts_resource WHERE text = '数据治理' FETCH FIRST 1 ROWS ONLY) p),
  '项目管理',
  'menu',
  95,
  '',
  '0',
  '0',
  '项目管理',
  (SELECT grade + 1 FROM (SELECT grade FROM ts_resource WHERE text = '数据治理' FETCH FIRST 1 ROWS ONLY) g)
);

COMMIT;

-- 备注：
-- 1. 达梦数据库主键用 SYS_GUID()，MySQL 改用 UUID()；FETCH FIRST 1 ROWS ONLY MySQL 改为 LIMIT 1。
-- 2. 执行前请确认 ts_resource 中存在 text='数据治理' 的父菜单，若名称不同请调整 WHERE 条件。
-- 3. 组件路径 /rescatalog/RescatalogTypeManagement/devProjectManage 对应 deploy/web/src/system/rescatalog/.../devProjectManage/index.vue，
--    平台 ComponentLoader 会自动解析。
