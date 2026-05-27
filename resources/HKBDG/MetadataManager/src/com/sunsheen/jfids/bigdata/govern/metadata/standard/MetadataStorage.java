package com.sunsheen.jfids.bigdata.govern.metadata.standard;

import java.util.Map;
import java.util.UUID;

import com.sunsheen.jfids.bigdata.common.message.ReturnT;
import com.sunsheen.jfids.system.database.DBSession;

/**
 * 元数据存储接口
 * 
 * @author Administrator
 *
 */
public class MetadataStorage {

	public static void QAErrorStorage(DBSession dbSession, ReturnT<String> msg,
			Map map) {
		map.put("metadata_qa_error_id", UUID.randomUUID().toString());
		map.put("standard_describe", msg.getMsg());
		dbSession.beginTransaction();
		try {
			
			dbSession.createDySQLQuery(
					"MetadataQAError.metadataQaErrorInsert", map)
					.executeUpdate();
			dbSession.commit();
		} catch (Exception e) {
			e.printStackTrace();
		}
	}

	public static void metaStorage(DBSession dbSession, Map map, boolean flag) {
		if(map.get("metadata_audit_id")==null){
			map.put("metadata_audit_id", UUID.randomUUID().toString());
			map.put("standard_state",flag);
			map.put("field_name", map.get("name"));
			map.put("field_code", map.get("code"));
			map.put("field_length", map.get("length"));
			map.put("field_type", "`" + map.get("dataType") + "`");
			map.put("field_default_value", map.get("defaultValue"));
			map.put("field_annotation", map.get("comment"));
			map.put("audit_state", "未入库");
			
			try {
				int i = dbSession.createDySQLQuery(
						"MetaDataAudit.metadataAuditInsert", map)
						.executeUpdate();
			} catch(IllegalArgumentException e) { 
				// Ignore
			} catch (Exception e) {
//				e.printStackTrace();
			}
		}else {
			try {
				map.put("standard_state", flag);
				map.put("standard_describe", flag+"");
				int i = dbSession.createDySQLQuery(
						"MetaDataAudit.metadataAuditUpdateState", map)
						.executeUpdate();
			} catch (Exception e) {
				e.printStackTrace();
			}
		}

	}
}
