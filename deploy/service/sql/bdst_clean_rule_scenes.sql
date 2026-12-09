-- 复杂规则适用场景：dedup=数据去重, transform=格式转换, anomaly=异常检测（多选逗号分隔，空=全部场景）
ALTER TABLE BDST_CLEAN_RULE ADD COLUMN SCENES VARCHAR(100);
