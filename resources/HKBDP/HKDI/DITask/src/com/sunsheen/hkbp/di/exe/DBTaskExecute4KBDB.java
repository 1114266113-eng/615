package com.sunsheen.hkbp.di.exe;

import java.io.File;
import java.security.MessageDigest;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.StringJoiner;
import java.util.UUID;

import org.hibernate.transform.Transformers;

import com.sunsheen.hearken.common.commondb.CommonDBUtils;
import com.sunsheen.hkbp.dataaccess.DataAccessUtils;
import com.sunsheen.hkbp.dataaccess.common.bean.DBConfigConnect;
import com.sunsheen.hkbp.dataaccess.common.bean.FieldMappingConfig;
import com.sunsheen.hkbp.dataaccess.common.bean.InDBConfigConnect;
import com.sunsheen.hkbp.dataaccess.common.bean.OutDBConfigConnect;
import com.sunsheen.hkbp.dataaccess.db.bean.DBConfig;
import com.sunsheen.jfids.system.config.Configs;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;

public class DBTaskExecute4KBDB {
	public void execute(HashMap<String, Object> configInfo) throws Exception {
		boolean isException = false;
		try {
			DataAccessUtils utils = new DataAccessUtils();
			DBSession session = DataBaseUtil.getHibernateSession();
			// 获取配置信息
			DBConfig dbcfg = (DBConfig) session
					.createDySQLQuery("TaskExeMgr4KBDB.queryDbInCfgById",
							configInfo)
							.setResultTransformer(
									Transformers.aliasToBean(DBConfig.class))
									.uniqueResult();
			syncWithUpsert(configInfo, session);
		} catch (Exception e) {
			e.printStackTrace();
		}
	}

	public void syncWithUpsert(HashMap<String,Object> configInfo,DBSession session) throws SQLException {
		String sourceTable = configInfo.get("source_table_name")+"";
		String  targetTable= configInfo.get("target_table_name")+"";
		String uniqueKey = targetTable+"tab_id";
		try  {
			//获取数据库连接
			CommonDBUtils dbutil = new CommonDBUtils();
			Map<String, Object> srcQueryMap= new HashMap();
			srcQueryMap.put("connect_id", configInfo.get("source_connect_id"));
			Map<String, Object> tarQueryMap= new HashMap();	
			String tarConnId= configInfo.get("target_connect_id")+"";
			tarConnId = tarConnId.replace("(", "").replace(")", "");
			tarQueryMap.put("connect_id",tarConnId);
			HashMap srcParam = (HashMap) session.createDySQLQuery("TaskExeMgr4KBDB.queryConnById",srcQueryMap).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();;
			Connection srcConn = dbutil.getDBConnection(srcParam);
			HashMap tarParam = (HashMap) session.createDySQLQuery("TaskExeMgr4KBDB.queryConnById",tarQueryMap).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();;
			Connection tarConn = dbutil.getDBConnection(srcParam);
			//获取字段映射
			List<FieldMappingConfig> fieldMapList = session.createDySQLQuery("TaskExeMgr4KBDB.queryFieldMappingByConfigId",configInfo)
					.setResultTransformer(Transformers.aliasToBean(FieldMappingConfig.class)).list();
			Set<FieldMappingConfig> fieldMapSet = new HashSet<>(fieldMapList);

			String selectSql = buildSelectSql(sourceTable,fieldMapSet,srcParam);
			String upsertSql = buildUpsertSql(targetTable, uniqueKey,fieldMapSet,tarParam);
			PreparedStatement selectStmt = srcConn.prepareStatement(selectSql);
			ResultSet rs = selectStmt.executeQuery();
			PreparedStatement upsertStmt = tarConn.prepareStatement(upsertSql);
			tarConn.setAutoCommit(false);
			int batchSize = 0;

			while (rs.next()) {
				// 设置UPSERT参数
				int paramIndex = 1;
				String uniqueID = generateRowID(rs);
				//最先设置id
				upsertStmt.setObject(paramIndex++, uniqueID);
				//设置其他字段参数
				for (FieldMappingConfig mappingCfg : fieldMapSet) {
					String srctField = mappingCfg.getSource_field();
					upsertStmt.setObject(paramIndex++, rs.getObject(srctField));
				}
				// 设置ON CONFLICT条件值
				// 设置UPDATE字段
				for (FieldMappingConfig mappingCfg : fieldMapSet) {
					String srctField = mappingCfg.getSource_field();
					upsertStmt.setObject(paramIndex++, rs.getObject(srctField));
				}

				upsertStmt.addBatch();
				if (++batchSize % 1000 == 0) {
					upsertStmt.executeBatch();
					tarConn.commit();
				}
			}
			upsertStmt.executeBatch();
			tarConn.commit();
		}catch(Exception e){
			e.printStackTrace();
		}
	}
	/**
	 * 拼接所有列生成id
	 * @param rs
	 * @return
	 * @throws Exception
	 */
	private String generateRowID(ResultSet rs) throws Exception{
		// 1. 拼接所有列值
		StringJoiner joiner = new StringJoiner("");
		ResultSetMetaData meta = rs.getMetaData();
		for (int i = 1; i <= meta.getColumnCount(); i++) {
			Object value = rs.getObject(i);
			joiner.add(value != null ? value.toString() : "NULL");
		}
		// 2. 生成MD5哈希
		MessageDigest md = MessageDigest.getInstance("MD5");
		byte[] hash = md.digest(joiner.toString().getBytes("UTF-8"));

		// 3. 转换为32位十六进制字符串
		StringBuilder hexString = new StringBuilder();
		for (byte b : hash) {
			hexString.append(String.format("%02x", b));
		}
		return hexString.toString();
	}
	
	/**
	 * 生成插入语句
	 * @param targetTable
	 * @param uniqueKey
	 * @param fieldMapSet
	 * @return
	 */
	private String buildUpsertSql(String targetTable, String uniqueKey,
			Set<FieldMappingConfig> fieldMapSet,HashMap tarParam) {
		String sql = "";
		String fields = uniqueKey;
		String placeholder = "?";
		String table = targetTable;
		if(tarParam.get("db_schema")!=null){
			table = tarParam.get("db_schema")+"."+targetTable;
		}
		String updateClause = "";
		for(FieldMappingConfig cfg:fieldMapSet){
			fields = fields+","+cfg.getTarget_field();
			placeholder = placeholder+",?";
			updateClause = updateClause+","+cfg.getTarget_field()+"=?";
		}
		updateClause = updateClause.substring(1);
		sql =String.format(
				"INSERT INTO %s (%s) VALUES (%s) " +
						"ON CONFLICT (%s) DO UPDATE SET %s",
						table, fields, placeholder, uniqueKey, updateClause
				);
		return sql;
	}
	/**
	 * 生成查询源表数据sql
	 * @param sourceTable
	 * @param fieldMapSet
	 * @return
	 */
	private String buildSelectSql(String sourceTable,
			Set<FieldMappingConfig> fieldMapSet,HashMap tarParam) {
		String fields = "";
		for(FieldMappingConfig cfg:fieldMapSet){
			fields = fields+","+cfg.getSource_field();
		}
		//去除开头逗号
		fields = fields.substring(1);

		String table = sourceTable;
		if(tarParam.get("db_schema")!=null){
			table = tarParam.get("db_schema")+"."+sourceTable;
		}
		return "select "+fields+" from "+table;
	}
}
