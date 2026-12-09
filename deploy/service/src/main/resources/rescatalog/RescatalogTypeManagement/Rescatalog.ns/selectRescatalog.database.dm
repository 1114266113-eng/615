<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="Rescatalog">
    <database id="selectRescatalog" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/5/28 14:10:42
            SELECT
              r.rescatalog_record_id,
              r.comrescatalogrel,
              r.db_connect_id,
              r.dataclass_url,
              r.table_type,
              r.rescatalog_code,
              r.rescatalog_en,
              r.rescatalog_name,
              r.dep_id,
              r.dep_name,
              r.table_code,
              r.table_name,
              r.sharescope_id,
              r.shareway_id,
              r.rescatalog_type,
              r.rescatalog_seq,
              r.rescatalog_state,
              r.version,
              r.data_type,
              r.dep_number,
              r.keywords,
              r.CYCLE,
              r.cycle_unit,
              r.safe_level,
              r.online_url,
              r.service_info,
              r.service_url,
              r.LANGUAGE,
              r.record_num,
              r.save_type,
              r.f_id,
              r."COMMENT",
              r.apply,
              r.page_views,
              r.collects,
              r.source_table_name,
              r.memo,
              r.created_user_id,
              r.created_user_name,
              r.creation_date,
              r.last_updated_user_id,
              r.last_updated_user_name,
              r.last_updated_date,
              r.last_updated_ip,
              r.source_connect_id,
              r.target_connect_id,
              r.storage_id,
              r.createtable,
              ## 资料集分类节点ID：Excel 导入弹框按行自动带出「资料集分类」用的就是它
              t.rescatalog_type_id,
              mt.id 
            FROM
              bdst_rescatalog_record r
            	  INNER JOIN bdst_catalog_type_rel t ON r.rescatalog_record_id = t.rescatalog_id
              inner join bdst_rescatalog_type mt on t.rescatalog_type_id = mt.id
              #if ($P.relational_only && $P.relational_only != '')
                ## 只取关系型数据库：关联资料集绑定的目标库连接，排除 Neo4j / Elasticsearch 等非关系型目标库
                inner join db_config_connect c on r.target_connect_id = c.connect_id
              #end
            WHERE
              1=1
              #if ($P.relational_only && $P.relational_only != '')
                AND (
                  LOWER(c.database_type) LIKE '%mysql%'
                  OR LOWER(c.database_type) LIKE '%oracle%'
                  OR LOWER(c.database_type) LIKE '%postgres%'
                  OR LOWER(c.database_type) LIKE '%pgsql%'
                  OR LOWER(c.database_type) LIKE '%kingbase%'
                  OR LOWER(c.database_type) LIKE '%金仓%'
                  OR LOWER(c.database_type) LIKE '%sqlserver%'
                  OR LOWER(c.database_type) LIKE '%sql server%'
                  OR LOWER(c.database_type) LIKE '%db2%'
                  OR LOWER(c.database_type) LIKE '%sqlite%'
                  OR LOWER(c.database_type) LIKE '%dm8%'
                  OR LOWER(c.database_type) LIKE '%dameng%'
                  OR LOWER(c.database_type) LIKE '%达梦%'
                  OR LOWER(c.database_driver) LIKE '%mysql%'
                  OR LOWER(c.database_driver) LIKE '%oracle%'
                  OR LOWER(c.database_driver) LIKE '%postgresql%'
                  OR LOWER(c.database_driver) LIKE '%sqlserver%'
                  OR LOWER(c.database_driver) LIKE '%kingbase%'
                  OR LOWER(c.database_driver) LIKE '%dm.jdbc%'
                )
              #end
             #if ($P.id && $P.id != '')
              #if ($P.id == 'D')
                AND r.rescatalog_type IN ('03', '04')
              #else
                AND t.rescatalog_type_id = :id
              #end
            #end
              ## belongto 传资源目录根节点ID（A=ODS资源目录）：按 belongto 父子链取该根节点及其全部子孙节点下的资料集
              ## belongto2 可选，用于同时展示另一个资源目录（如 C=DM资源目录）下的资料集
              ## 不能按 mt.root_id 过滤：历史数据里存在 belongto 挂在 DW 根(B) 下但 root_id 被写成 A 的目录
              ## ODS 资源目录节点(A)已删除，其下分类已上提为根节点，因此补充 mt.root_id 兜底
              #if ($P.belongto && $P.belongto != '')
                AND (
                  mt.id IN (
                    SELECT id FROM bdst_rescatalog_type START WITH id = :belongto CONNECT BY PRIOR id = belongto
                  )
                  OR mt.root_id = :belongto
                  #if ($P.belongto2 && $P.belongto2 != '')
                  OR mt.id IN (
                    SELECT id FROM bdst_rescatalog_type START WITH id = :belongto2 CONNECT BY PRIOR id = belongto
                  )
                  OR mt.root_id = :belongto2
                  #end
                )
              #end
              #if ($P.rescatalog_id && $P.rescatalog_id != '')
                AND r.rescatalog_record_id = :rescatalog_id
              #end
              #if ($P.rescatalog_name && $P.rescatalog_name != '')
                AND (r.rescatalog_name LIKE CONCAT('%', :rescatalog_name, '%')
                     OR r.rescatalog_code LIKE CONCAT('%', :rescatalog_name, '%'))
              #end
              #if ($P.rescatalog_code && $P.rescatalog_code != '')
                AND r.rescatalog_code LIKE CONCAT('%', :rescatalog_code, '%')
              #end
              #if ($P.rescatalog_state && $P.rescatalog_state != '')
                AND r.rescatalog_state = :rescatalog_state
              #end
            ORDER BY r.last_updated_date DESC
        ]]>
    </database>
</sqlMap>