-- 异常检测：新增「异常检测效果追踪」页面，并固定重排 bdr_clean 下菜单顺序
-- 幂等：先清理后插入

DELETE FROM ts_user_resource WHERE resource_id = 'bdr_clean_trace_anomaly';
DELETE FROM ts_role_resource WHERE resource_id = 'bdr_clean_trace_anomaly';
DELETE FROM ts_resource WHERE id = 'bdr_clean_trace_anomaly';

INSERT INTO ts_resource (id, component_path, resource_code, belongto, resource_name, resource_type, sequence, iconcls, is_hide, is_link, text, grade)
VALUES ('bdr_clean_trace_anomaly', '/BigDataResource/AnomalyTrace', 'bdr_clean_trace_anomaly', 'bdr_clean', 'bdr_clean_trace_anomaly', 0, 6, 'View', '0', '0', '异常检测效果追踪', 3);

-- 固定顺序重排（幂等）
UPDATE ts_resource SET sequence = 1  WHERE id = 'bdr_clean_dedup';
UPDATE ts_resource SET sequence = 2  WHERE id = 'bdr_clean_trace_dup';
UPDATE ts_resource SET sequence = 3  WHERE id = 'bdr_clean_transform';
UPDATE ts_resource SET sequence = 4  WHERE id = 'bdr_clean_trace_transform';
UPDATE ts_resource SET sequence = 5  WHERE id = 'bdr_clean_anomaly';
UPDATE ts_resource SET sequence = 6  WHERE id = 'bdr_clean_trace_anomaly';
UPDATE ts_resource SET sequence = 7  WHERE id = 'bdr_cl_component';
UPDATE ts_resource SET sequence = 8  WHERE id = 'bdr_cl_offline';
UPDATE ts_resource SET sequence = 9  WHERE id = 'bdr_cl_offline_review';
UPDATE ts_resource SET sequence = 10 WHERE id = 'bdr_clean_trace';

-- 授权：复制「系统管理」的可见范围
INSERT INTO ts_role_resource (id, role_code, resource_id)
SELECT (SELECT MAX(id) FROM ts_role_resource) + ROW_NUMBER() OVER (ORDER BY role_code), role_code, 'bdr_clean_trace_anomaly'
FROM (SELECT DISTINCT role_code FROM ts_role_resource WHERE resource_id = '4') r;

INSERT INTO ts_user_resource (user_resource_id, user_id, resource_id)
SELECT (SELECT MAX(user_resource_id) FROM ts_user_resource) + ROW_NUMBER() OVER (ORDER BY user_id), user_id, 'bdr_clean_trace_anomaly'
FROM (SELECT DISTINCT user_id FROM ts_user_resource WHERE resource_id = '4') u;

SELECT id, text, sequence, component_path FROM ts_resource WHERE belongto = 'bdr_clean' ORDER BY sequence;
COMMIT;
