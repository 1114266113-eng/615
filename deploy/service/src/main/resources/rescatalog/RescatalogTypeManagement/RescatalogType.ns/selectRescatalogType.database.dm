<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="RescatalogType">
    <database id="selectRescatalogType" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/5/28 13:39:56
            SELECT
              id,
              code,
              text,
              belongto,
              grade,
              sequence,
              pic1,
              pic2,
              pic1name,
              pic2name,
              memo,
              created_user_id,
              created_user_name,
              created_time,
              last_updated_user_id,
              last_updated_user_name,
              last_updated_date,
              last_updated_ip,
              root_id
            FROM
              bdst_rescatalog_type
            WHERE
              1=1
            #if ($P.text && $P.text != '')
                AND text LIKE CONCAT('%', :text, '%')
            #end
            ## belongto 传资源目录根节点ID（A=ODS资源目录）：按 belongto 父子链取该根节点及其全部子孙节点
            ## 不能按 root_id 过滤：历史数据里存在 belongto 挂在 DW 根(B) 下但 root_id 被写成 A 的目录（cleanData）
            ## ODS 资源目录节点(A)已删除，其下分类已上提为根节点，因此补充 root_id 兜底
            #if ($P.belongto && $P.belongto != '')
                AND (
                    id IN (
                        SELECT id FROM bdst_rescatalog_type START WITH id = :belongto CONNECT BY PRIOR id = belongto
                    )
                    OR root_id = :belongto
                )
            #end
            ORDER BY grade, sequence
            
        ]]>
    </database>
</sqlMap>