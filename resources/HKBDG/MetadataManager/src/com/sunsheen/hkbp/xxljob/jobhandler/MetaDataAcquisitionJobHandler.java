package com.sunsheen.hkbp.xxljob.jobhandler;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

import org.hibernate.transform.Transformers;
import org.springframework.stereotype.Component;

import com.sunsheen.hearken.common.commondb.CommonDBUtils;
import com.sunsheen.jfids.bigdata.db.oracle.OracleMetaJDBC;
import com.sunsheen.jfids.bigdata.db.powerdesigner.Parser;
import com.sunsheen.jfids.bigdata.govern.metadata.standard.MetadataStorage;
import com.sunsheen.jfids.bigdata.govern.metadata.standard.StandardQA;
import com.sunsheen.jfids.bigdata.hbase.client.HBaseMeta;
import com.sunsheen.jfids.bigdata.hbase.phoenix.PhoenixMeta;
import com.sunsheen.jfids.bigdata.hive.dao.mysql.HiveMetaJDBC;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;
import com.xxl.job.core.biz.model.ReturnT;
import com.xxl.job.core.handler.IJobHandler;
import com.xxl.job.core.handler.annotation.JobHander;

/**
 * 任务Handler的一个Demo（Bean模式）
 * 
 * 开发步骤： 1、新建一个继承com.xxl.job.core.handler.IJobHandler的Java类；
 * 2、该类被Spring容器扫描为Bean实例，如加“@Component”注解； 3、添加
 * “@JobHander(value="自定义jobhandler名称"
 * )”注解，注解的value值为自定义的JobHandler名称，该名称对应的是调度中心新建任务的JobHandler属性的值。 4、执行日志：需要通过
 * "XxlJobLogger.log" 打印执行日志；
 * 
 * @author xuxueli 2015-12-19 19:43:36
 */
@JobHander(value = "MetaDataAcquisitionJobHandler")
@Component
public class MetaDataAcquisitionJobHandler extends IJobHandler {

	/**
	 * arg0: connect_id,
	 * arg1: metadata_acquisition_id
	 */
	public ReturnT<String> execute(String... params) throws Exception {
		Date start_time = new Date();
		DBSession dbSession = DataBaseUtil.getStatelessHibernateSession();
		Map<String, Object> paramsMap = new HashMap<String, Object>();
		paramsMap.put("connect_id", params[0]);
		paramsMap.put("metadata_acquisition_id", params[1]);
		dbSession.beginTransaction();
		@SuppressWarnings("unchecked")
		Map<String, Object> map = (Map<String, Object>) dbSession
				.createDySQLQuery("MetaAcquisition.metadataAcquisitionSelect",
						paramsMap)
				.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP)
				.uniqueResult();
		List<Map<String, Object>> metaByName = null;
		HashMap<String, Object> formData = null;
		if (map.get("connect_id") != null && !"".equals(map.get("connect_id"))) {
			formData = (HashMap<String, Object>) dbSession
					.createDySQLQuery(
							"Acq_db_config_connect.dbConfigConnectSelect",
							paramsMap)
					.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP)
					.uniqueResult();

			if ("HBASE".equals(formData.get("database_type"))) {
				org.apache.hadoop.hbase.client.Connection conn = new CommonDBUtils()
						.getHBaseConnection(formData);
				metaByName = filterForHBase(new HBaseMeta().getMeta(conn,
						(String) map.get("table_name")));
			} else if ("HIVE".equals(formData.get("database_type"))) {
				Connection conn = new CommonDBUtils().getDBConnection(formData);
				metaByName = new HiveMetaJDBC().getMeta(conn,
						(String) map.get("table_name"));
			} else if ("ORACLE".equals(formData.get("database_type"))) {
				Connection conn = new CommonDBUtils().getDBConnection(formData);
				metaByName = new OracleMetaJDBC().getMeta(conn,
						(String) map.get("table_name"));
			} else if("PHOENIX".equals(formData.get("database_type"))) {
				Connection conn = new CommonDBUtils().getPhoenixConnection(formData);
				metaByName = new PhoenixMeta().getMeta(conn,
						(String) map.get("table_name"));
			}

		} else {
			metaByName = new Parser().pdmParser((String) map.get("file_path"));
		}
		System.err.println(metaByName);
		String batch_id = UUID.randomUUID().toString();
		for (Map<String, Object> map2 : metaByName) {
			map2.put("batch_id", batch_id);
			if ("Y".equals(map.get("metadata_is_qa"))) {
				map2.put("state", "20");
				List<Map> list = dbSession
						.createDySQLQuery(
								"MetaStandard.metadataStandardSelect", map2)
						.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP)
						.list();
				/*
				 * key:name,code,tablename,dataType,length,defaultValue,
				 * comment,metadata_audit_id,batch_id,field_source_library_type
				 */
				if (formData != null) {
					map2.put("field_source_library_type",
							formData.get("database_type"));
				} else {
					map2.put("field_source_library_type", "powerdesigner");
				}
				new StandardQA().handleList(list, 1, map2);
			} else {
				MetadataStorage.metaStorage(dbSession, map2, false);
			}
		}
		Date end_time = new Date();
		map.put("batch_id", batch_id);
		map.put("metadata_acquisition_sum", metaByName.size());
		map.put("end_time", end_time);
		map.put("start_time", start_time);
		map.put("dissipation_time",
				(end_time.getTime() - start_time.getTime()) / 1000);
		map.put("acquisition_state", "200");
		map.put("comment", "");
		int i =dbSession.createDySQLQuery(
				"MetaDataAcquisitionBatch.metadataAcquisitionBatchInsert", map)
				.executeUpdate();
		if(i>0){
			dbSession.commit();
			dbSession.close();
			return ReturnT.SUCCESS;
		}else {
			dbSession.rollback();
			dbSession.close();
			return ReturnT.FAIL;
		}
		
		
	}
	
	private List<Map<String, Object>> filterForHBase(List<Map<String, Object>> metaByName) {
		Map<String, Map<String, Object>> allMeta = new HashMap<>();
		for (Map<String, Object> m : metaByName) {
			String cfName = (String) m.get("columnFamily");
			allMeta.putIfAbsent(cfName, new HashMap<>());
			m.remove("columnFamily");
			m.remove("tableName");
			m.remove("rowKey");
			allMeta.get(cfName).putAll(m);
		}
		List<Map<String, Object>> processed = new ArrayList<>();
		for (String key: allMeta.keySet()) {
			Map<String, Object> item = new HashMap<>();
			item.put("code", key);
			item.put("standard_describe", allMeta.get(key).toString());
			processed.add(item);
		}
		return processed;
	}

	public static void main(String[] args) throws InstantiationException,
			IllegalAccessException, ClassNotFoundException, SQLException {
		HashMap<String, Object> map = new HashMap<String, Object>();
		map.put("db_server_port", "1521");
		map.put("database_driver", "oracle.jdbc.driver.OracleDriver");
		map.put("database_name", "orcl");
		map.put("application_type", "source");
		map.put("connect_method", "SERVICE_NAME");
		map.put("db_server_ip", "172.18.130.101");
		map.put("database_type", "ORACLE");
		map.put("connect_name", "OracleSource");
		map.put("db_username", "bigdata");
		map.put("db_password", "123456");
		Connection conn = new CommonDBUtils().getDBConnection(map);
		System.out.println(OracleMetaJDBC.class.getProtectionDomain());
		List<Map<String, Object>> metaByName = new OracleMetaJDBC().getMeta(
				conn, "LINUX_LOGIN_LOG2");
		System.out.println(metaByName);
	}

}
