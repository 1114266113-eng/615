<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="updateFlowLayout" description="" >
        <![CDATA[
            ## 数据映射文件(database)：更新流程画布布局（开始 / 结束节点坐标）
            UPDATE bdst_dev_flow_layout
            SET
                start_pos_x = #if ($P.start_pos_x) :start_pos_x #else NULL #end,
                start_pos_y = #if ($P.start_pos_y) :start_pos_y #else NULL #end,
                end_pos_x   = #if ($P.end_pos_x) :end_pos_x #else NULL #end,
                end_pos_y   = #if ($P.end_pos_y) :end_pos_y #else NULL #end,
                update_date = now()
            WHERE flow_id = :flow_id

        ]]>
    </database>
</sqlMap>
