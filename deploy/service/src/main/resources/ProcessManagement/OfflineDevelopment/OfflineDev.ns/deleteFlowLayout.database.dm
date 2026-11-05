<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="deleteFlowLayout" description="" >
        <![CDATA[
            ## 数据映射文件(database)：删除流程画布布局（作业流程删除时随流程一并清理）
            DELETE FROM bdst_dev_flow_layout WHERE flow_id = :flow_id

        ]]>
    </database>
</sqlMap>
