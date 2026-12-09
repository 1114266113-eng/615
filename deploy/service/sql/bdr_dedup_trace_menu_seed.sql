DELETE FROM ts_user_resource WHERE resource_id = 'bdr_clean_trace_dup';
DELETE FROM ts_role_resource WHERE resource_id = 'bdr_clean_trace_dup';
DELETE FROM ts_resource WHERE id = 'bdr_clean_trace_dup';

INSERT INTO ts_resource (id, component_path, resource_code, belongto, resource_name, resource_type, sequence, iconcls, is_hide, is_link, text, grade)
VALUES ('bdr_clean_trace_dup', '/BigDataResource/DedupTrace', 'bdr_clean_trace_dup', 'bdr_clean', 'bdr_clean_trace_dup', 0, 8, 'View', '0', '0', '去重效果追踪', 3);

INSERT INTO ts_role_resource (id, role_code, resource_id)
SELECT (SELECT MAX(id) FROM ts_role_resource) + ROW_NUMBER() OVER (ORDER BY role_code), role_code, 'bdr_clean_trace_dup'
FROM (SELECT DISTINCT role_code FROM ts_role_resource WHERE resource_id = '4') r;

INSERT INTO ts_user_resource (user_resource_id, user_id, resource_id)
SELECT (SELECT MAX(user_resource_id) FROM ts_user_resource) + ROW_NUMBER() OVER (ORDER BY user_id), user_id, 'bdr_clean_trace_dup'
FROM (SELECT DISTINCT user_id FROM ts_user_resource WHERE resource_id = '4') u;

COMMIT;
