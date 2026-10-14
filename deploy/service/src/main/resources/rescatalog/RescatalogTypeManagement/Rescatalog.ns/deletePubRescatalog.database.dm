<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="Rescatalog">
    <database id="deletePubRescatalog" description="" >
        <![CDATA[
            ## 数据映射文件(database) - 删除发布视图表 bdst_rescatalog 中的资料集记录（撤回/删除资料集时使用）
            DELETE FROM bdst_rescatalog
            WHERE
              rescatalog_id = :rescatalog_record_id
            
        ]]>
    </database>
</sqlMap>