<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="FileInGather">
    <database id="selectUnstructureConfig" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/6/15 16:39:35
            SELECT  DISTINCT
                ic.in_file_config_id,
                ic.in_file_config_name,
                ic.inway,
                ic.source_file_path,
                ic.username,
                ic.server_ip,
                ic.filename_rule,
                ic.incremental,
                ic.is_contain_sub_directory,
                ic.sub_directory_filename_rule,
                ic.is_analysis,
                ic.memo,
                ctr.rescatalog_id,
                cf.file_id,
                cf.origin_file_name as rescatalog_name,
                cf.file_name,
                cf.file_path,
                cf.file_download_url,
                cf.file_size,
                cf.file_type
            FROM 
                bdst_catalog_type_rel ctr
                INNER JOIN bdst_in_file_config ic ON ctr.rescatalog_id = ic.rescatalog_id
                LEFT JOIN bdst_rescatalog_file cf ON ctr.rescatalog_id = cf.rescatalog_id
            WHERE  1=1
                #if ($P.rescatalog_type_id && $P.rescatalog_type_id != '')
               AND ctr.rescatalog_type_id = :rescatalog_type_id
                #end
                 #if ($P.incremental && $P.incremental != '')
                AND ic.incremental = :incremental
                 #end
                  #if ($P.configuration_status && $P.configuration_status != '')
                AND ic.configuration_status = :configuration_status
                 #end
                 #if ($P.in_file_config_name && $P.in_file_config_name != '')
                AND ic.in_file_config_name LIKE :in_file_config_name
                 #end
                 #if ($P.created_user_id && $P.created_user_id != '')
                AND ic.created_user_id = :created_user_id
                 #end
              #if ($P.creation_date_start && $P.creation_date_start != '')
                AND ic.creation_date >= :creation_date_start
                 #end
                 #if ($P.creation_date_end && $P.creation_date_end != '')
                AND ic.creation_date <= :creation_date_end
                 #end
            
            
        ]]>
    </database>
</sqlMap>