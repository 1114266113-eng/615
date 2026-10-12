<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineSubmit">
    <database id="insertSubmit" description="" >
        <![CDATA[
            ## 数据映射文件(database)：新增提交单（audit_state=10 待审核；不落姓名，Q9）
            INSERT INTO bdst_dev_submit (
                submit_id,
                project_id,
                biz_type,
                biz_id,
                biz_name,
                content_snapshot,
                submit_user_id,
                submit_date,
                audit_state
            ) VALUES (
                :submit_id,
                :project_id,
                :biz_type,
                :biz_id,
                #if ($P.biz_name && $P.biz_name != '') :biz_name #else NULL #end,
                #if ($P.content_snapshot) :content_snapshot #else NULL #end,
                '$S.account',
                now(),
                '10'
            )
            
        ]]>
    </database>
</sqlMap>