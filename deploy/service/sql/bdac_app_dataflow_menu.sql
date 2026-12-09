-- 智慧应用中心新增「数据编排」页面（画布编排）
-- 菜单顺序：智慧应用(1) → 智能洞察分析(2) → 数据编排(3) → 应用与页面配置(4) → 决策建议与优化(5) → 分析结果组件库(6)
UPDATE ts_resource SET sequence = 4 WHERE id = 'bdac_app_configurator';
UPDATE ts_resource SET sequence = 5 WHERE id = 'bdac_app_decisions';
UPDATE ts_resource SET sequence = 6 WHERE id = 'bdac_app_components';

DELETE FROM ts_user_resource WHERE resource_id = 'bdac_app_dataflow';
DELETE FROM ts_role_resource WHERE resource_id = 'bdac_app_dataflow';
DELETE FROM ts_resource WHERE id = 'bdac_app_dataflow';

INSERT INTO ts_resource (id, component_path, resource_code, belongto, resource_name, resource_type, sequence, iconcls, is_hide, is_link, text, grade)
VALUES ('bdac_app_dataflow', '/BigDataAppCenter/DemoDataFlow', 'bdac_app_dataflow', 'bdac_analysis', 'bdac_app_dataflow', 0, 3, 'Share', '0', '0', '数据编排', 2);

-- 角色授权：沿用已拥有智慧应用中心任一页面的角色
INSERT INTO ts_role_resource (id, role_code, resource_id)
SELECT (SELECT MAX(id) FROM ts_role_resource) + ROW_NUMBER() OVER (ORDER BY role_code), role_code, 'bdac_app_dataflow'
FROM (
    SELECT DISTINCT role_code FROM ts_role_resource
    WHERE resource_id IN ('bdac_analysis', 'bdac_app_portal', 'bdac_app_insights', 'bdac_app_configurator', 'bdac_app_decisions', 'bdac_app_components')
) r;

-- 用户授权：沿用已拥有智慧应用中心任一页面的用户
INSERT INTO ts_user_resource (user_resource_id, user_id, resource_id)
SELECT (SELECT MAX(user_resource_id) FROM ts_user_resource) + ROW_NUMBER() OVER (ORDER BY user_id), user_id, 'bdac_app_dataflow'
FROM (
    SELECT DISTINCT user_id FROM ts_user_resource
    WHERE resource_id IN ('bdac_analysis', 'bdac_app_portal', 'bdac_app_insights', 'bdac_app_configurator', 'bdac_app_decisions', 'bdac_app_components')
) u;

COMMIT;
