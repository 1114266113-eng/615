-- 功能重分类：新增「公共配置」「公共功能」，调整采集/治理菜单归属
-- 幂等：先删除新增菜单与授权，再插入/更新；已有页面 ID 保持不变。

DELETE FROM ts_user_resource WHERE resource_id IN ('common_config','common_function','cfg_identifier','cfg_clean','cfg_transform');
DELETE FROM ts_role_resource WHERE resource_id IN ('common_config','common_function','cfg_identifier','cfg_clean','cfg_transform');
DELETE FROM ts_resource WHERE id IN ('common_config','common_function','cfg_identifier','cfg_clean','cfg_transform');

INSERT INTO ts_resource (id, component_path, resource_code, belongto, resource_name, resource_type, sequence, iconcls, is_hide, is_link, text, grade) VALUES ('common_function', '/index/index', 'common_function', NULL, 'common_function', 0, 9, 'Grid', '0', '0', '公共功能与配置', 1);

UPDATE ts_resource SET belongto = 'common_function', grade = 2, sequence = 1, component_path = '/CockpitCommonConfig/pages/MessageParse' WHERE id = 'cockpit_message';
UPDATE ts_resource SET belongto = 'common_function', grade = 2, sequence = 2, component_path = '/CockpitCommonConfig/pages/InterfaceDefine' WHERE id = 'cockpit_interface';
UPDATE ts_resource SET belongto = 'common_function', grade = 2, sequence = 5, component_path = '/CockpitCommonFunction/pages/Labeling' WHERE id = 'gov_label';
UPDATE ts_resource SET belongto = 'common_function', grade = 2, sequence = 6, component_path = '/CockpitCommonFunction/pages/QAExtract' WHERE id = 'gov_qa';
UPDATE ts_resource SET belongto = 'common_function', grade = 2, sequence = 7, text = '版本控制与追踪' WHERE id = 'gov_lineage';
UPDATE ts_resource SET belongto = 'common_function', grade = 2, sequence = 8 WHERE id = 'gov_time';

INSERT INTO ts_resource (id, component_path, resource_code, belongto, resource_name, resource_type, sequence, iconcls, is_hide, is_link, text, grade) VALUES ('cfg_clean', '/CockpitCommonConfig/pages/CleanRule', 'cfg_clean', 'common_function', 'cfg_clean', 0, 3, 'MagicStick', '0', '0', '清洗规则', 2);
INSERT INTO ts_resource (id, component_path, resource_code, belongto, resource_name, resource_type, sequence, iconcls, is_hide, is_link, text, grade) VALUES ('cfg_transform', '/CockpitCommonConfig/pages/TransformRule', 'cfg_transform', 'common_function', 'cfg_transform', 0, 4, 'Switch', '0', '0', '转换规则', 2);

UPDATE ts_resource SET sequence = 3 WHERE id = 'cockpit_udp';
UPDATE ts_resource SET sequence = 4 WHERE id = 'cockpit_classify';
UPDATE ts_resource SET sequence = 5 WHERE id = 'cockpit_media';
UPDATE ts_resource SET sequence = 6 WHERE id = 'cockpit_doc';
UPDATE ts_resource SET sequence = 7 WHERE id = 'cockpit_scene';
UPDATE ts_resource SET sequence = 8 WHERE id = 'cockpit_plan';
UPDATE ts_resource SET sequence = 9 WHERE id = 'cockpit_control';
UPDATE ts_resource SET sequence = 10 WHERE id = 'cockpit_metric';
UPDATE ts_resource SET sequence = 11 WHERE id = 'cockpit_alarm';

UPDATE ts_resource SET sequence = 1 WHERE id = 'gov_overview';
UPDATE ts_resource SET sequence = 2 WHERE id = 'gov_dedup';
UPDATE ts_resource SET sequence = 3 WHERE id = 'gov_pipeline';
UPDATE ts_resource SET sequence = 4 WHERE id = 'gov_coord';
UPDATE ts_resource SET sequence = 5 WHERE id = 'gov_search';
UPDATE ts_resource SET sequence = 6, text = '多维数据关联与合并' WHERE id = 'gov_merge';
INSERT INTO ts_role_resource (id, role_code, resource_id) SELECT (SELECT MAX(id) FROM ts_role_resource) + ROW_NUMBER() OVER (ORDER BY role_code), role_code, 'cfg_clean' FROM (SELECT DISTINCT role_code FROM ts_role_resource WHERE resource_id = 'data_integration') r;
INSERT INTO ts_role_resource (id, role_code, resource_id) SELECT (SELECT MAX(id) FROM ts_role_resource) + ROW_NUMBER() OVER (ORDER BY role_code), role_code, 'cfg_transform' FROM (SELECT DISTINCT role_code FROM ts_role_resource WHERE resource_id = 'data_integration') r;
INSERT INTO ts_role_resource (id, role_code, resource_id) SELECT (SELECT MAX(id) FROM ts_role_resource) + ROW_NUMBER() OVER (ORDER BY role_code), role_code, 'common_function' FROM (SELECT DISTINCT role_code FROM ts_role_resource WHERE resource_id IN ('data_integration','data_governance')) r;

INSERT INTO ts_user_resource (user_resource_id, user_id, resource_id) SELECT (SELECT MAX(user_resource_id) FROM ts_user_resource) + ROW_NUMBER() OVER (ORDER BY user_id), user_id, 'cfg_clean' FROM (SELECT DISTINCT user_id FROM ts_user_resource WHERE resource_id = 'data_integration') u;
INSERT INTO ts_user_resource (user_resource_id, user_id, resource_id) SELECT (SELECT MAX(user_resource_id) FROM ts_user_resource) + ROW_NUMBER() OVER (ORDER BY user_id), user_id, 'cfg_transform' FROM (SELECT DISTINCT user_id FROM ts_user_resource WHERE resource_id = 'data_integration') u;
INSERT INTO ts_user_resource (user_resource_id, user_id, resource_id) SELECT (SELECT MAX(user_resource_id) FROM ts_user_resource) + ROW_NUMBER() OVER (ORDER BY user_id), user_id, 'common_function' FROM (SELECT DISTINCT user_id FROM ts_user_resource WHERE resource_id IN ('data_integration','data_governance')) u;

COMMIT;
