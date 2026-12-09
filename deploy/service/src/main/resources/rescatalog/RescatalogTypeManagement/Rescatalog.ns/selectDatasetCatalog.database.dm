<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="Rescatalog">
    <database id="selectDatasetCatalog" description="流程编排目标资料集：ODS/DW/DM 全部可写入的关系型资料集" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/12/8
            ## 目标资料集下拉框使用：不关联资料集分类表（bdst_catalog_type_rel 存在大量指向已删除分类的孤儿记录，
            ## INNER JOIN 分类表会把 ODS/DW/DM 绝大部分资料集过滤掉），直接取全部绑定了有效目标库连接且有物理表的资料集
            SELECT
              r.rescatalog_record_id,
              r.rescatalog_code,
              r.rescatalog_en,
              r.rescatalog_name,
              r.table_code,
              r.table_name,
              r.rescatalog_state,
              r.source_connect_id,
              r.target_connect_id,
              r.createtable,
              c.connect_name,
              c.db_schema,
              c.database_type
            FROM
              bdst_rescatalog_record r
              INNER JOIN db_config_connect c ON r.target_connect_id = c.connect_id
            WHERE
              r.table_code IS NOT NULL
              AND r.table_code <> ''
            ORDER BY r.last_updated_date DESC
        ]]>
    </database>
</sqlMap>
