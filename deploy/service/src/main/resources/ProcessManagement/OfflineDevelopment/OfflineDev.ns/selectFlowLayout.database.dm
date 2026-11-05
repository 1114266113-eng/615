<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OfflineDev">
    <database id="selectFlowLayout" description="" >
        <![CDATA[
            ## 数据映射文件(database)：流程画布布局（开始 / 结束节点坐标）
            SELECT
                flow_id,
                start_pos_x,
                start_pos_y,
                end_pos_x,
                end_pos_y,
                update_date
            FROM bdst_dev_flow_layout
            WHERE flow_id = :flow_id

        ]]>
    </database>
</sqlMap>
