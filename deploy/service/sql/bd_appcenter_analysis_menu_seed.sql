-- 大数据智慧应用中心（平级）：将智慧分析中心、配置工作台、组件库、数据集、决策建议与预警
-- 从「大数据智慧应用中心」下移出，作为其平级（一级）菜单，排在其后
-- 幂等：先清理后插入

DELETE FROM ts_user_resource WHERE resource_id IN ('bdac_analysis','bdac_analysis_air','bdac_analysis_mfg','bdac_analysis_supply','bdac_configurator','bdac_complib','bdac_dataset','bdac_decision_alert');
DELETE FROM ts_role_resource WHERE resource_id IN ('bdac_analysis','bdac_analysis_air','bdac_analysis_mfg','bdac_analysis_supply','bdac_configurator','bdac_complib','bdac_dataset','bdac_decision_alert');
DELETE FROM ts_resource WHERE id IN ('bdac_analysis_air','bdac_analysis_mfg','bdac_analysis_supply');
DELETE FROM ts_resource WHERE id IN ('bdac_analysis','bdac_configurator','bdac_complib','bdac_dataset','bdac_decision_alert');

-- 一级分组：智慧分析中心（与大数据智慧应用中心平级）
INSERT INTO ts_resource (id, component_path, resource_code, belongto, resource_name, resource_type, sequence, iconcls, is_hide, is_link, text, grade)
VALUES ('bdac_analysis', '/index/index', 'bdac_analysis', NULL, 'bdac_analysis', 0, 102, 'DataAnalysis', '0', '0', '智慧分析中心', 1);

-- 二级页面：智慧分析中心下三个业务分析页面
INSERT INTO ts_resource (id, component_path, resource_code, belongto, resource_name, resource_type, sequence, iconcls, is_hide, is_link, text, grade)
VALUES ('bdac_analysis_air', '/BigDataAppCenter/ThemeAirworthiness', 'bdac_analysis_air', 'bdac_analysis', 'bdac_analysis_air', 0, 1, 'View', '0', '0', '适航预审查分析', 2);
INSERT INTO ts_resource (id, component_path, resource_code, belongto, resource_name, resource_type, sequence, iconcls, is_hide, is_link, text, grade)
VALUES ('bdac_analysis_mfg', '/BigDataAppCenter/ThemeManufacturing', 'bdac_analysis_mfg', 'bdac_analysis', 'bdac_analysis_mfg', 0, 2, 'View', '0', '0', '制造过程质量分析', 2);
INSERT INTO ts_resource (id, component_path, resource_code, belongto, resource_name, resource_type, sequence, iconcls, is_hide, is_link, text, grade)
VALUES ('bdac_analysis_supply', '/BigDataAppCenter/ThemeSupplyCloud', 'bdac_analysis_supply', 'bdac_analysis', 'bdac_analysis_supply', 0, 3, 'View', '0', '0', '供应链与协同效能', 2);

-- 一级页面：页面配置工作台 / 分析组件库 / 数据集与元数据 / 决策建议与预警
INSERT INTO ts_resource (id, component_path, resource_code, belongto, resource_name, resource_type, sequence, iconcls, is_hide, is_link, text, grade)
VALUES ('bdac_configurator', '/BigDataAppCenter/DashboardConfigurator', 'bdac_configurator', NULL, 'bdac_configurator', 0, 103, 'Setting', '0', '0', '页面配置工作台', 1);
INSERT INTO ts_resource (id, component_path, resource_code, belongto, resource_name, resource_type, sequence, iconcls, is_hide, is_link, text, grade)
VALUES ('bdac_complib', '/BigDataAppCenter/ComponentLibrary', 'bdac_complib', NULL, 'bdac_complib', 0, 104, 'Grid', '0', '0', '分析组件库', 1);
INSERT INTO ts_resource (id, component_path, resource_code, belongto, resource_name, resource_type, sequence, iconcls, is_hide, is_link, text, grade)
VALUES ('bdac_dataset', '/BigDataAppCenter/DatasetMetadata', 'bdac_dataset', NULL, 'bdac_dataset', 0, 105, 'Coin', '0', '0', '数据集与元数据', 1);
INSERT INTO ts_resource (id, component_path, resource_code, belongto, resource_name, resource_type, sequence, iconcls, is_hide, is_link, text, grade)
VALUES ('bdac_decision_alert', '/BigDataAppCenter/DecisionRecords', 'bdac_decision_alert', NULL, 'bdac_decision_alert', 0, 106, 'Checked', '0', '0', '决策建议与预警', 1);

-- 授权：复制「系统管理」的可见范围
INSERT INTO ts_role_resource (id, role_code, resource_id)
SELECT (SELECT MAX(id) FROM ts_role_resource) + ROW_NUMBER() OVER (ORDER BY role_code, t.rid), role_code, t.rid
FROM (SELECT DISTINCT role_code FROM ts_role_resource WHERE resource_id = '4') r,
     (SELECT 'bdac_analysis' rid FROM DUAL UNION ALL SELECT 'bdac_analysis_air' FROM DUAL UNION ALL SELECT 'bdac_analysis_mfg' FROM DUAL UNION ALL SELECT 'bdac_analysis_supply' FROM DUAL UNION ALL SELECT 'bdac_configurator' FROM DUAL UNION ALL SELECT 'bdac_complib' FROM DUAL UNION ALL SELECT 'bdac_dataset' FROM DUAL UNION ALL SELECT 'bdac_decision_alert' FROM DUAL) t;

INSERT INTO ts_user_resource (user_resource_id, user_id, resource_id)
SELECT (SELECT MAX(user_resource_id) FROM ts_user_resource) + ROW_NUMBER() OVER (ORDER BY user_id, t.rid), user_id, t.rid
FROM (SELECT DISTINCT user_id FROM ts_user_resource WHERE resource_id = '4') u,
     (SELECT 'bdac_analysis' rid FROM DUAL UNION ALL SELECT 'bdac_analysis_air' FROM DUAL UNION ALL SELECT 'bdac_analysis_mfg' FROM DUAL UNION ALL SELECT 'bdac_analysis_supply' FROM DUAL UNION ALL SELECT 'bdac_configurator' FROM DUAL UNION ALL SELECT 'bdac_complib' FROM DUAL UNION ALL SELECT 'bdac_dataset' FROM DUAL UNION ALL SELECT 'bdac_decision_alert' FROM DUAL) t;

SELECT id, text, belongto, grade, sequence, component_path FROM ts_resource WHERE belongto IS NULL AND grade = 1 ORDER BY sequence;
COMMIT;
