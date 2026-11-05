<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="insertFlowLayout" description="" >
        <![CDATA[
            ## 数据映射文件(database)：新增流程画布布局（开始 / 结束节点坐标）
            INSERT INTO bdst_dev_flow_layout (
                flow_id,
                start_pos_x,
                start_pos_y,
                end_pos_x,
                end_pos_y,
                update_date
            ) VALUES (
                :flow_id,
                #if ($P.start_pos_x) :start_pos_x #else NULL #end,
                #if ($P.start_pos_y) :start_pos_y #else NULL #end,
                #if ($P.end_pos_x) :end_pos_x #else NULL #end,
                #if ($P.end_pos_y) :end_pos_y #else NULL #end,
                now()
            )

        ]]>
    </database>
</sqlMap>
