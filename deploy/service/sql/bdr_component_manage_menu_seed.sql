-- 构件管理：改为清洗构件统一管理页面（去重构件 / 转换构件 / 异常检测构件）
UPDATE ts_resource SET component_path = '/BigDataResource/ComponentManage' WHERE id = 'bdr_cl_component';

SELECT id, text, sequence, component_path FROM ts_resource WHERE belongto = 'bdr_clean' ORDER BY sequence;
COMMIT;
