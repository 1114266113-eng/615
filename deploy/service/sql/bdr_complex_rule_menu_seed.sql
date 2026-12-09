DELETE FROM ts_user_resource WHERE resource_id = 'bdr_clean_complex';
DELETE FROM ts_role_resource WHERE resource_id = 'bdr_clean_complex';
DELETE FROM ts_resource WHERE id = 'bdr_clean_complex';

-- 数据清洗 · 复杂规则管理（grade3，挂 bdr_clean，sequence=9）
INSERT INTO ts_resource (id, component_path, resource_code, belongto, resource_name, resource_type, sequence, iconcls, is_hide, is_link, text, grade)
VALUES ('bdr_clean_complex', '/BigDataResource/ComplexRule', 'bdr_clean_complex', 'bdr_clean', 'bdr_clean_complex', 0, 9, 'Reading', '0', '0', '复杂规则管理', 3);

INSERT INTO ts_role_resource (id, role_code, resource_id)
SELECT (SELECT MAX(id) FROM ts_role_resource) + ROW_NUMBER() OVER (ORDER BY role_code), role_code, 'bdr_clean_complex'
FROM (SELECT DISTINCT role_code FROM ts_role_resource WHERE resource_id = '4') r;

INSERT INTO ts_user_resource (user_resource_id, user_id, resource_id)
SELECT (SELECT MAX(user_resource_id) FROM ts_user_resource) + ROW_NUMBER() OVER (ORDER BY user_id), user_id, 'bdr_clean_complex'
FROM (SELECT DISTINCT user_id FROM ts_user_resource WHERE resource_id = '4') u;

SELECT id, belongto, text, grade, sequence, component_path FROM ts_resource WHERE belongto = 'bdr_clean' ORDER BY sequence;
COMMIT;
