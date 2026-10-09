-- 数据 API 接口 - 菜单注册种子脚本（一次性执行）
-- 将「数据 API 接口」挂到「数据共享」菜单下。
-- 执行前请确认 ts_resource 中存在 text='数据共享' 的父菜单；若父菜单文字不同，请调整 WHERE 条件。
-- 幂等：先按 resource_code 删除已存在项，再插入。

DELETE FROM ts_resource WHERE resource_code = 'apiInterfaceManage';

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
  SYS_GUID(),                                       -- 主键（DM/Oracle 用 SYS_GUID；若 MySQL 用 UUID()）
  '/rescatalog/RescatalogTypeManagement/apiInterfaceManage',  -- ComponentLoader 自动解析 system/.../index.vue
  'apiInterfaceManage',
  (SELECT id FROM (SELECT id FROM ts_resource WHERE text = '数据共享' FETCH FIRST 1 ROWS ONLY) p),  -- 父菜单 id
  '数据API接口',
  'menu',
  90,                                                -- 排序号，按需调整
  '',
  '0',                                               -- 不隐藏
  '0',                                               -- 非外链
  '数据 API 接口',
  (SELECT grade + 1 FROM (SELECT grade FROM ts_resource WHERE text = '数据共享' FETCH FIRST 1 ROWS ONLY) g)  -- 子级 grade
);

COMMIT;

-- 备注：
-- 1. 若数据库为 MySQL，将 SYS_GUID() 改为 UUID()，FETCH FIRST 1 ROWS ONLY 改为 LIMIT 1。
-- 2. resource_type / is_hide / is_link 取值请参照「数据共享」下既有子菜单（如 fileServiceView）的取值，保持一致。
--    可用此查询核对同级菜单取值：
--    SELECT id, component_path, resource_code, resource_name, resource_type, sequence, is_hide, is_link, text, grade
--    FROM ts_resource WHERE belongto = (SELECT id FROM ts_resource WHERE text='数据共享' FETCH FIRST 1 ROWS ONLY)
--    ORDER BY sequence;
