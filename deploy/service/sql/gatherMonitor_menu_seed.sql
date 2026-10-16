-- 采集任务监控 - 菜单注册种子脚本（一次性执行）
-- 将「采集任务监控」挂到「数据治理」菜单下。
-- 执行前请确认 ts_resource 中存在 text='数据治理' 的父菜单；若父菜单文字不同，请调整 WHERE 条件。
-- 幂等：先按 resource_code 删除已存在项，再插入。

DELETE FROM ts_resource WHERE resource_code = 'gatherMonitor';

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
  '/rescatalog/RescatalogTypeManagement/gatherMonitor',  -- ComponentLoader 自动解析 system/.../index.vue
  'gatherMonitor',
  (SELECT id FROM (SELECT id FROM ts_resource WHERE text = '数据治理' FETCH FIRST 1 ROWS ONLY) p),  -- 父菜单 id
  '采集任务监控',
  'menu',
  96,                                                -- 排序号，按需调整
  '',
  '0',                                               -- 不隐藏
  '0',                                               -- 非外链
  '采集任务监控',
  (SELECT grade + 1 FROM (SELECT grade FROM ts_resource WHERE text = '数据治理' FETCH FIRST 1 ROWS ONLY) g)  -- 子级 grade
);

COMMIT;

-- 备注：
-- 1. 若数据库为 MySQL，将 SYS_GUID() 改为 UUID()，FETCH FIRST 1 ROWS ONLY 改为 LIMIT 1。
-- 2. 若父菜单名不是「数据治理」，请改为实际存在的菜单名。
-- 3. 页面依赖 dm 变更（StructuredGather.selectConfigRecord 增加 in_db_config_id 过滤），需重启后端服务生效。
