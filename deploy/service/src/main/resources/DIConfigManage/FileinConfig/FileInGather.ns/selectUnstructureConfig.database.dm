<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="FileInGather">
    <database id="selectUnstructureConfig" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/6/15 16:39:35
            SELECT  
                ic.in_file_config_id,
                ic.in_file_config_name,
                ic.inway,
                ic.source_file_path,
                ic.username,
                ic.bucket_name,
                ic.server_ip,
                ic.filename_rule,
                ic.incremental,
                ic.is_contain_sub_directory,
                ic.sub_directory_filename_rule,
                ic.is_analysis,
                ic.memo,
                ic.created_user_id,
                ic.creation_date,
                ic.rescatalog_id,
                ic.business_system_code,
                rf.rescatalog_name,
                lf.file_id,
                lf.file_type,
                lf.origin_file_name,
                lf.file_path,
                lf.file_download_url,
                lf.file_size
            FROM 
                bdst_in_file_config ic
            LEFT JOIN 
                bdst_rescatalog_record rf ON ic.rescatalog_id = rf.rescatalog_record_id
            LEFT JOIN (
                SELECT f.*, ROW_NUMBER() OVER (PARTITION BY f.in_file_config_id ORDER BY f.creation_date DESC) AS rn
                FROM bdst_rescatalog_file f
            ) lf ON lf.in_file_config_id = ic.in_file_config_id AND lf.rn = 1
            WHERE 
                1 = 1
                 #if ($P.rescatalog_type_id && $P.rescatalog_type_id != '')
                AND ic.rescatalog_id IN (
                    SELECT rescatalog_id 
                    FROM bdst_catalog_type_rel 
                    WHERE FIND_IN_SET (rescatalog_type_id,:rescatalog_type_id)
                ) 
                #end
                 #if ($P.incremental && $P.incremental != '')
                AND ic.incremental = :incremental
                 #end
                  #if ($P.rescatalog_name && $P.rescatalog_name != '')
                AND rf.rescatalog_name LIKE CONCAT('%', :rescatalog_name, '%')
                 #end
                  #if ($P.configuration_status && $P.configuration_status != '')
                AND ic.configuration_status = :configuration_status
                 #end
                 #if ($P.in_file_config_name && $P.in_file_config_name != '')
                AND ic.in_file_config_name LIKE CONCAT('%', :in_file_config_name, '%')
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
                 order by  ic.creation_date desc
            
        ]]>
    </database>
</sqlMap>