-- 智慧应用门户「进入应用」所需的主题页路由：隐藏菜单，不在侧边栏显示
DELETE FROM ts_user_resource WHERE resource_id IN ('bdac_theme_air','bdac_theme_mfg','bdac_theme_supply');
DELETE FROM ts_role_resource WHERE resource_id IN ('bdac_theme_air','bdac_theme_mfg','bdac_theme_supply');
DELETE FROM ts_resource WHERE id IN ('bdac_theme_air','bdac_theme_mfg','bdac_theme_supply');

INSERT INTO ts_resource (id, component_path, resource_code, belongto, resource_name, resource_type, sequence, iconcls, is_hide, is_link, text, grade)
VALUES ('bdac_theme_air', '/BigDataAppCenter/ThemeAirworthiness', 'bdac_theme_air', 'bdac_analysis', 'bdac_theme_air', 0, 91, 'View', '1', '0', '适航预审查分析', 2);
INSERT INTO ts_resource (id, component_path, resource_code, belongto, resource_name, resource_type, sequence, iconcls, is_hide, is_link, text, grade)
VALUES ('bdac_theme_mfg', '/BigDataAppCenter/ThemeManufacturing', 'bdac_theme_mfg', 'bdac_analysis', 'bdac_theme_mfg', 0, 92, 'View', '1', '0', '制造过程质量分析', 2);
INSERT INTO ts_resource (id, component_path, resource_code, belongto, resource_name, resource_type, sequence, iconcls, is_hide, is_link, text, grade)
VALUES ('bdac_theme_supply', '/BigDataAppCenter/ThemeSupplyCloud', 'bdac_theme_supply', 'bdac_analysis', 'bdac_theme_supply', 0, 93, 'View', '1', '0', '供应链与协同效能', 2);

INSERT INTO ts_role_resource (id, role_code, resource_id)
SELECT (SELECT MAX(id) FROM ts_role_resource) + ROW_NUMBER() OVER (ORDER BY role_code, resource_id), role_code, resource_id
FROM (SELECT DISTINCT role_code FROM ts_role_resource WHERE resource_id = 'bdac_analysis') r
CROSS JOIN (
    SELECT 'bdac_theme_air' AS resource_id FROM DUAL
    UNION ALL SELECT 'bdac_theme_mfg' FROM DUAL
    UNION ALL SELECT 'bdac_theme_supply' FROM DUAL
) x;

INSERT INTO ts_user_resource (user_resource_id, user_id, resource_id)
SELECT (SELECT MAX(user_resource_id) FROM ts_user_resource) + ROW_NUMBER() OVER (ORDER BY user_id, resource_id), user_id, resource_id
FROM (SELECT DISTINCT user_id FROM ts_user_resource WHERE resource_id = 'bdac_analysis') u
CROSS JOIN (
    SELECT 'bdac_theme_air' AS resource_id FROM DUAL
    UNION ALL SELECT 'bdac_theme_mfg' FROM DUAL
    UNION ALL SELECT 'bdac_theme_supply' FROM DUAL
) x;

COMMIT;
