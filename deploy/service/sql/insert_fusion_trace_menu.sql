-- 在融合清洗下面新增「融合清洗效果追踪」菜单（复用去重效果追踪页面，按路由展示融合清洗数据）
DELETE FROM ts_user_resource WHERE resource_id = 'bdr_clean_fusion_trace';
DELETE FROM ts_role_resource WHERE resource_id = 'bdr_clean_fusion_trace';
DELETE FROM ts_resource WHERE id = 'bdr_clean_fusion_trace';

INSERT INTO ts_resource (id, component_path, resource_code, belongto, resource_name, resource_type, sequence, iconcls, is_hide, is_link, text, grade)
VALUES ('bdr_clean_fusion_trace', '/BigDataResource/DedupTrace', 'bdr_clean_fusion_trace', 'bdr_clean', 'bdr_clean_fusion_trace', 0, 12, 'DataAnalysis', '0', '0', '融合清洗效果追踪', 3);

INSERT INTO ts_role_resource (id, role_code, resource_id)
SELECT (SELECT MAX(id) FROM ts_role_resource) + ROW_NUMBER() OVER (ORDER BY role_code), role_code, 'bdr_clean_fusion_trace'
FROM (SELECT DISTINCT role_code FROM ts_role_resource WHERE resource_id = 'bdr_clean_fusion') r;

INSERT INTO ts_user_resource (user_resource_id, user_id, resource_id)
SELECT (SELECT MAX(user_resource_id) FROM ts_user_resource) + ROW_NUMBER() OVER (ORDER BY user_id), user_id, 'bdr_clean_fusion_trace'
FROM (SELECT DISTINCT user_id FROM ts_user_resource WHERE resource_id = 'bdr_clean_fusion') u;

-- 清洗效果追踪顺延
UPDATE ts_resource SET sequence = 13 WHERE id = 'bdr_clean_trace';

COMMIT;

SELECT id, text, component_path, belongto, grade, sequence FROM ts_resource WHERE belongto = 'bdr_clean' ORDER BY sequence;
