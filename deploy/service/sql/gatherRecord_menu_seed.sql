-- 采集记录查看 - 菜单注册种子脚本（一次性执行）
-- 将「采集记录查看」挂到「数据治理」菜单下。
-- 执行前请确认 ts_resource 中存在 text='数据治理' 的父菜单；若父菜单文字不同，请调整 WHERE 条件。
-- 幂等：先按 resource_code 删除已存在项，再插入。

DELETE FROM ts_resource WHERE resource_code = 'gatherRecord';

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
  '/rescatalog/RescatalogTypeManagement/gatherRecord',  -- ComponentLoader 自动解析 system/.../index.vue
  'gatherRecord',
  (SELECT id FROM (SELECT id FROM ts_resource WHERE text = '数据治理' FETCH FIRST 1 ROWS ONLY) p),  -- 父菜单 id
  '采集记录查看',
  'menu',
  95,                                                -- 排序号，按需调整
  '',
  '0',                                               -- 不隐藏
  '0',                                               -- 非外链
  '采集记录查看',
  (SELECT grade + 1 FROM (SELECT grade FROM ts_resource WHERE text = '数据治理' FETCH FIRST 1 ROWS ONLY) g)  -- 子级 grade
);

COMMIT;

-- 备注：
-- 1. 若数据库为 MySQL，将 SYS_GUID() 改为 UUID()，FETCH FIRST 1 ROWS ONLY 改为 LIMIT 1。
-- 2. 若父菜单名不是「数据治理」，请改为实际存在的菜单名（如「数据建模」「数据共享」等）。
--    可用此查询核对现有菜单：
--    SELECT id, component_path, resource_code, text, grade FROM ts_resource ORDER BY grade, sequence;
