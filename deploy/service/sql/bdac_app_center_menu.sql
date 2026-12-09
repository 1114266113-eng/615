-- 智慧分析中心改造：移除三个主题页面，改为演示版「智慧应用中心」菜单结构
UPDATE ts_resource SET text = '智慧应用中心' WHERE id = 'bdac_analysis';

-- 清理原智慧分析中心的三个主题页面及授权
DELETE FROM ts_user_resource WHERE resource_id IN ('bdac_analysis_air', 'bdac_analysis_mfg', 'bdac_analysis_supply');
DELETE FROM ts_role_resource WHERE resource_id IN ('bdac_analysis_air', 'bdac_analysis_mfg', 'bdac_analysis_supply');
DELETE FROM ts_resource WHERE id IN ('bdac_analysis_air', 'bdac_analysis_mfg', 'bdac_analysis_supply');

-- 原顶级的配置/组件库/决策菜单迁入智慧应用中心，删除重复的顶级菜单
DELETE FROM ts_user_resource WHERE resource_id IN ('bdac_configurator', 'bdac_complib', 'bdac_decision_alert');
DELETE FROM ts_role_resource WHERE resource_id IN ('bdac_configurator', 'bdac_complib', 'bdac_decision_alert');
DELETE FROM ts_resource WHERE id IN ('bdac_configurator', 'bdac_complib', 'bdac_decision_alert');

-- 新增智慧应用中心下五个页面
DELETE FROM ts_user_resource WHERE resource_id IN ('bdac_app_portal', 'bdac_app_insights', 'bdac_app_configurator', 'bdac_app_decisions', 'bdac_app_components');
DELETE FROM ts_role_resource WHERE resource_id IN ('bdac_app_portal', 'bdac_app_insights', 'bdac_app_configurator', 'bdac_app_decisions', 'bdac_app_components');
DELETE FROM ts_resource WHERE id IN ('bdac_app_portal', 'bdac_app_insights', 'bdac_app_configurator', 'bdac_app_decisions', 'bdac_app_components');

INSERT INTO ts_resource (id, component_path, resource_code, belongto, resource_name, resource_type, sequence, iconcls, is_hide, is_link, text, grade)
VALUES ('bdac_app_portal', '/BigDataAppCenter/DemoAppPortal', 'bdac_app_portal', 'bdac_analysis', 'bdac_app_portal', 0, 1, 'Menu', '0', '0', '智慧应用', 2);
INSERT INTO ts_resource (id, component_path, resource_code, belongto, resource_name, resource_type, sequence, iconcls, is_hide, is_link, text, grade)
VALUES ('bdac_app_insights', '/BigDataAppCenter/DemoSmartInsight', 'bdac_app_insights', 'bdac_analysis', 'bdac_app_insights', 0, 2, 'DataAnalysis', '0', '0', '智能洞察分析', 2);
INSERT INTO ts_resource (id, component_path, resource_code, belongto, resource_name, resource_type, sequence, iconcls, is_hide, is_link, text, grade)
VALUES ('bdac_app_configurator', '/BigDataAppCenter/DashboardConfigurator', 'bdac_app_configurator', 'bdac_analysis', 'bdac_app_configurator', 0, 3, 'Setting', '0', '0', '应用与页面配置', 2);
INSERT INTO ts_resource (id, component_path, resource_code, belongto, resource_name, resource_type, sequence, iconcls, is_hide, is_link, text, grade)
VALUES ('bdac_app_decisions', '/BigDataAppCenter/DecisionRecords', 'bdac_app_decisions', 'bdac_analysis', 'bdac_app_decisions', 0, 4, 'Checked', '0', '0', '决策建议与优化', 2);
INSERT INTO ts_resource (id, component_path, resource_code, belongto, resource_name, resource_type, sequence, iconcls, is_hide, is_link, text, grade)
VALUES ('bdac_app_components', '/BigDataAppCenter/ComponentLibrary', 'bdac_app_components', 'bdac_analysis', 'bdac_app_components', 0, 5, 'Grid', '0', '0', '分析结果组件库', 2);

-- 授权：沿用原智慧分析中心（bdac_analysis）的角色与用户范围
INSERT INTO ts_role_resource (id, role_code, resource_id)
SELECT (SELECT MAX(id) FROM ts_role_resource) + ROW_NUMBER() OVER (ORDER BY role_code, resource_id), role_code, resource_id
FROM (SELECT DISTINCT role_code FROM ts_role_resource WHERE resource_id = 'bdac_analysis') r
CROSS JOIN (
    SELECT 'bdac_app_portal' AS resource_id FROM DUAL
    UNION ALL SELECT 'bdac_app_insights' FROM DUAL
    UNION ALL SELECT 'bdac_app_configurator' FROM DUAL
    UNION ALL SELECT 'bdac_app_decisions' FROM DUAL
    UNION ALL SELECT 'bdac_app_components' FROM DUAL
) x;

INSERT INTO ts_user_resource (user_resource_id, user_id, resource_id)
SELECT (SELECT MAX(user_resource_id) FROM ts_user_resource) + ROW_NUMBER() OVER (ORDER BY user_id, resource_id), user_id, resource_id
FROM (SELECT DISTINCT user_id FROM ts_user_resource WHERE resource_id = 'bdac_analysis') u
CROSS JOIN (
    SELECT 'bdac_app_portal' AS resource_id FROM DUAL
    UNION ALL SELECT 'bdac_app_insights' FROM DUAL
    UNION ALL SELECT 'bdac_app_configurator' FROM DUAL
    UNION ALL SELECT 'bdac_app_decisions' FROM DUAL
    UNION ALL SELECT 'bdac_app_components' FROM DUAL
) x;

COMMIT;
