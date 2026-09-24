<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="PatientData">
    <database id="getPatientList" description="获取所有病人信息" beforeReturn="com.sunsheen.hearken.dev.service.utilcom.UpperToLowerCaseComponent" persistenceUnit="hkbdstods">
        <![CDATA[
            select * from data_patient_information 
            order by patient_create_time desc
        ]]>
    </database>

    <database id="getPatientDetail" description="获取病人详情" beforeReturn="com.sunsheen.hearken.dev.service.utilcom.UpperToLowerCaseComponent" persistenceUnit="hkbdstods">
        <![CDATA[
            select a.patient_name,c.* from 
            data_patient_information a,cwaiads_register b,cwaiads_doctor_information c 
            where a.patient_id=:patient_id and a.patient_id=b.patient_id and b.doctor_id=c.doctor_id
        ]]>
    </database>

    <database id="insertmd" description="存储病人md文件" persistenceUnit="hkbdstdm">
        <![CDATA[
            insert into cwaiads_patient_result (id,patient_id, patient_name, file_name, patient_md, createtime) 
            values ('#idString()', :patient_id, :patient_name, :file_name, :patient_md, now())
        ]]> 
    </database>

    <database id="updatemd" description="修改病人md文件" persistenceUnit="hkbdstdm">
        <![CDATA[
            update cwaiads_patient_result 
            set patient_md=:patient_md,file_name=:file_name,patient_name=:patient_name
            where id=:id
        ]]>
    </database>

    <database id="selectmd" description="获取病人md文件" persistenceUnit="hkbdstdm" beforeReturn="com.sunsheen.hearken.dev.service.utilcom.UpperToLowerCaseComponent">
        <![CDATA[
            select * from cwaiads_patient_result 
            where 1=1
            #if($P.patient_id and $P.patient_id != '')
              and patient_id=:patient_id
            #end
            order by createtime desc
        ]]>
    </database>
</sqlMap>