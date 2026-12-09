<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="RescatalogFile">
    <database id="deleteFile" description="" >
        <![CDATA[
            ## 删除非结构化资料集下已导入的文件记录（仅删除登记记录，不删除源文件）
            DELETE FROM bdst_rescatalog_file WHERE file_id = :file_id
        ]]>
    </database>
</sqlMap>
