-- 修正菜单：处理分析构件管理恢复为页面（无子目录），其下方新增同级页面「融合清洗」
UPDATE ts_resource SET component_path = '/BigDataResource/ComplexRule' WHERE id = 'bdr_clean_complex';

-- 删除上一版误建的子页面「构件管理」
DELETE FROM ts_user_resource WHERE resource_id = 'bdr_clean_complex_rule';
DELETE FROM ts_role_resource WHERE resource_id = 'bdr_clean_complex_rule';
DELETE FROM ts_resource WHERE id = 'bdr_clean_complex_rule';

-- 顺序：离线开发审核(9) → 处理分析构件管理(10) → 融合清洗(11) → 清洗效果追踪(12)
UPDATE ts_resource SET belongto = 'bdr_clean', grade = 3, sequence = 10 WHERE id = 'bdr_clean_complex';
UPDATE ts_resource SET belongto = 'bdr_clean', grade = 3, sequence = 11, text = '融合清洗' WHERE id = 'bdr_clean_fusion';
UPDATE ts_resource SET sequence = 12 WHERE id = 'bdr_clean_trace';

COMMIT;

SELECT id, text, component_path, belongto, grade, sequence FROM ts_resource WHERE belongto = 'bdr_clean' ORDER BY sequence;
