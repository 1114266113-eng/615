-- 格式转换：菜单改为新的规则管理页面；并新增「转换效果追踪」页面
-- 幂等：先清理后插入，sequence 用固定值重排

DELETE FROM ts_user_resource WHERE resource_id = 'bdr_clean_trace_transform';
DELETE FROM ts_role_resource WHERE resource_id = 'bdr_clean_trace_transform';
DELETE FROM ts_resource WHERE id = 'bdr_clean_trace_transform';

-- 格式转换 指向新页面
UPDATE ts_resource SET component_path = '/BigDataResource/TransformRule' WHERE id = 'bdr_clean_transform';

-- 新增转换效果追踪（grade 3，挂在 bdr_clean 下）
INSERT INTO ts_resource (id, component_path, resource_code, belongto, resource_name, resource_type, sequence, iconcls, is_hide, is_link, text, grade)
VALUES ('bdr_clean_trace_transform', '/BigDataResource/TransformTrace', 'bdr_clean_trace_transform', 'bdr_clean', 'bdr_clean_trace_transform', 0, 4, 'View', '0', '0', '转换效果追踪', 3);

-- 固定顺序重排（幂等）
UPDATE ts_resource SET sequence = 1 WHERE id = 'bdr_clean_dedup';
UPDATE ts_resource SET sequence = 2 WHERE id = 'bdr_clean_trace_dup';
UPDATE ts_resource SET sequence = 3 WHERE id = 'bdr_clean_transform';
UPDATE ts_resource SET sequence = 4 WHERE id = 'bdr_clean_trace_transform';
UPDATE ts_resource SET sequence = 5 WHERE id = 'bdr_clean_anomaly';
UPDATE ts_resource SET sequence = 6 WHERE id = 'bdr_cl_component';
UPDATE ts_resource SET sequence = 7 WHERE id = 'bdr_cl_offline';
UPDATE ts_resource SET sequence = 8 WHERE id = 'bdr_cl_offline_review';
UPDATE ts_resource SET sequence = 9 WHERE id = 'bdr_clean_trace';

-- 授权：复制「系统管理」的可见范围
INSERT INTO ts_role_resource (id, role_code, resource_id)
SELECT (SELECT MAX(id) FROM ts_role_resource) + ROW_NUMBER() OVER (ORDER BY role_code), role_code, 'bdr_clean_trace_transform'
FROM (SELECT DISTINCT role_code FROM ts_role_resource WHERE resource_id = '4') r;

INSERT INTO ts_user_resource (user_resource_id, user_id, resource_id)
SELECT (SELECT MAX(user_resource_id) FROM ts_user_resource) + ROW_NUMBER() OVER (ORDER BY user_id), user_id, 'bdr_clean_trace_transform'
FROM (SELECT DISTINCT user_id FROM ts_user_resource WHERE resource_id = '4') u;

SELECT id, text, sequence, component_path FROM ts_resource WHERE belongto = 'bdr_clean' ORDER BY sequence;
COMMIT;
