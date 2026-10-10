<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="QuickGather">
    <database id="insertCatalogTypeRel" description="" >
        <![CDATA[
            ## 数据映射文件(database) - 快速采集自动创建资料集时写入资料集-分类关联；数据模型定义页 INNER JOIN bdst_catalog_type_rel，缺少关联记录资料集将不可见
            INSERT INTO
              bdst_catalog_type_rel (
                rel_id,
                rescatalog_type_id,
                rescatalog_id,
                created_user_id,
                created_user_name,
                creation_date
              )
            VALUES
              (
                :rel_id,
                :rescatalog_type_id,
                :rescatalog_id,
                :created_user_id,
                :created_user_name,
                now()
              )
            
        ]]>
    </database>
</sqlMap>