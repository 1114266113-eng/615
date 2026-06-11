<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="PatientData">
    <database id="select" description="" >
        <![CDATA[
            ## 数据映射文件(database)，创建于2026/6/11 16:36:40
            select * from data_patient_information_test
            where 1=1
            #if(patient_id != null && patient_id != '')
                and patient_id = :patient_id
            #end
            order by patient_create_time desc
        ]]>
    </database>
</sqlMap>