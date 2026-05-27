package com.sunsheen.hkbp.rs.catalog.publish.factorys;

import java.math.BigInteger;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.hibernate.transform.Transformers;
import org.jboss.seam.ScopeType;
import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.Scope;
import org.jboss.seam.annotations.remoting.WebRemote;

import com.sunsheen.hearken.common.commondb.CommonDBUtils;
import com.sunsheen.hearken.common.log.SysLog;
import com.sunsheen.hearken.common.logic.utils.CommonUtils;
import com.sunsheen.hearken.common.var.ReturnMsg;
import com.sunsheen.hkbp.rs.catalog.publish.factorys.bean.ItemBean;
import com.sunsheen.hkbp.rs.catalog.publish.factorys.bean.TableBean;
import com.sunsheen.jfids.system.config.Configs;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;

@Name("com.sunsheen.hkbg.rs.catalog.publish.Publish")
@Scope(ScopeType.SESSION)
public class PublishsUtils {
	public Connection conn = null;

	/**
	 * 发布并且创建/修改物理表
	 * @param hashMap 待发布资源目录信息
	 * @param datas 待发布数据库连接信息集合
	 * @return
	 */
	@SuppressWarnings("unchecked")
	@WebRemote
	public Map<String, Object> publish(HashMap<String, Object> hashMap,
			List<Map<String, Object>> datas) {
		// 接收返回值
		Map<String, Object> retMap = new HashMap<String, Object>();
		String ret = "";
		// String database = Configs.get("Database.choose");// 数据库类型
		DBSession session = DataBaseUtil.getHibernateSession();// 业务库
		session.beginTransaction();//开始事务
		// 拼接传入数据库配置ID，用","连接
		String connectids = "";
		String newconnectids = "";// 新增数据连接ID
		List<String> list =getConnList(hashMap,session);//获得已发布成功的数据连接ID集合


		for (Map<String, Object> s : datas) {
			connectids += s.get("connect_id") + ",";// 获取已选数据库配置ID字符串
			if (!list.contains(s.get("connect_id").toString())) {
				newconnectids += s.get("connect_id") + ",";// 获取此次新增发布数据库配置ID
			}
		}

		// 生成表名
		hashMap.put("tableCode", getTableCode(hashMap));
		hashMap.put("connectids", newconnectids);//此次新增发布数据库连接参数
		if (!setCatalogInfo(session, hashMap)) {// 资源目录配置信息发布
			retMap.put("retcode", CommonUtils.FAILURE);
			retMap.put("retmsg", "操作失败！");
			session.rollback();
			return retMap;
		}

		try {

			List<ItemBean> dbParams = getDBParams((String) hashMap.get("id")); // 根据资源目录id获取数据库需要的元数据参数
			TableBean tableBean = new TableBean();
			tableBean.setItemBeanList(dbParams);
			tableBean.setTableCode((String) hashMap.get("tableCode"));
			tableBean.setTableName((String) hashMap.get("rescataname"));//中文名
			// 获得完整的数据库连接信息集合
			List<HashMap<String, Object>> ConnectParams = (List<HashMap<String, Object>>) session
					.createSQLQuery("select * from db_config_connect where connect_id=any(STRING_TO_ARRAY(?, ','))")
					.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP)
					.setString(0, connectids).list();
			//操作数据库
			for (HashMap<String, Object> map :ConnectParams) {
				ret=HandleTable(map,tableBean);
				if (!"success".equals(ret)) {
					retMap.put("retcode", ret);
					retMap.put("retmsg", "操作失败！");
					session.rollback();
					return retMap;
				}
			}

		} catch (Exception e) {
			session.rollback();
			retMap.put("retcode", CommonUtils.FAILURE);
			retMap.put("retmsg", "操作失败！");
			e.printStackTrace();
			session.close();
			return retMap;
		}finally{
			session.commit();
			session.close();
		}
		retMap.put("retcode", CommonUtils.SUCCESS);
		retMap.put("retmsg", "操作成功！");
		return retMap;
	}

	/**
	 * 仅发布，将资源目录信息和已发布资源目录信息关联，共用物理表，支持修改表
	 * @param hashMap 待发布资源目录信息
	 * @param relMap 已发布的正式资源目录信息/被关联资源目录信息
	 * @return
	 */
	@WebRemote
	public Map<String,Object> publishOnly(HashMap<String,Object> hashMap,HashMap<String,Object> relMap){
		// 接收返回值
		Map<String, Object> retMap = new HashMap<String, Object>();
		String ret = "";
		// String database = Configs.get("Database.choose");// 数据库类型
		DBSession session = DataBaseUtil.getHibernateSession();// 业务库
		// 拼接传入数据库配置ID，用","连接
		String connectids = "";
		List<String> list =getConnList(relMap,session);//获得关联资料集已发布成功的数据连接ID集合

		for (String s : list) {
			connectids += s + ",";// 获取已选数据库配置ID字符串
		}
		// 获取表名
		hashMap.put("tableCode", (String) relMap.get("dataclassid"));
		hashMap.put("connectids", "");//此次新增发布数据库连接参数
		if (!setCatalogInfo(session, hashMap)) {// 资料集配置信息发布
			retMap.put("retcode", CommonUtils.FAILURE);
			retMap.put("retmsg", "操作失败！");
			session.rollback();
			return retMap;
		}
		//关联资料集
		String resUpdateRecord = "update com_rescatalog_record set tabletype='gl' where comrescatalogid=?";
		String resUpdate = "update com_rescatalog set tabletype='gl' where comrescatalogid=?";
		session.createSQLQuery(resUpdate).setString(0, hashMap.get("id").toString()).executeUpdate();
		session.createSQLQuery(resUpdateRecord).setString(0, hashMap.get("id").toString()).executeUpdate();

		try {
			List<ItemBean> dbParams = getDBParams((String) relMap.get("id")); // 根据id获取数据库需要的元数据参数
			TableBean tableBean = new TableBean();
			tableBean.setItemBeanList(dbParams);
			tableBean.setTableCode((String) relMap.get("dataclassid"));
			tableBean.setTableName((String) relMap.get("rescataname"));//中文名
			// 获得完整的数据库连接信息集合
			@SuppressWarnings("unchecked")
			List<HashMap<String, Object>> ConnectParams = (List<HashMap<String, Object>>) session
			.createSQLQuery("select * from db_config_connect where connect_id=any(STRING_TO_ARRAY(?, ','))")
			.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP)
			.setString(0, connectids).list();
			for (HashMap<String, Object> map :ConnectParams) {
				ret=HandleTable(map,tableBean);
				if (!"success".equals(ret)) {
					retMap.put("retcode", ret);
					retMap.put("retmsg", "操作失败！");
					return retMap;
				}
			}


		} catch (Exception e) {
			session.rollback();
			retMap.put("retcode", CommonUtils.FAILURE);
			retMap.put("retmsg", "操作失败！");
			e.printStackTrace();
			session.close();
			return retMap;
		}
		if ("success".equals(ret)) {
			retMap.put("retcode", CommonUtils.SUCCESS);
			retMap.put("retmsg", "操作成功！");
		} else {
			retMap.put("retcode", CommonUtils.FAILURE);
			retMap.put("retmsg", "操作失败！");
		}
		session.commit();
		session.close();
		return retMap;
	}

	/**
	 * 获得已经发布成功的数据连接id集合
	 * @param hashMap
	 * @param session
	 * @return
	 */
	private List<String> getConnList(HashMap<String, Object> hashMap,DBSession session) {
		// 查询已发布成功的数据库配置ID
		@SuppressWarnings("unchecked")
		List<Map<String, Object>> hasconnectids = (List<Map<String, Object>>) session
		.createSQLQuery(
				"select connection_id from com_class_connection where class_id=?")
				.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP)
				.setString(0, hashMap.get("rescataen").toString()).list();

		List<String> list = new ArrayList<String>();// 获得List<String>类型的数据库连接ID集合
		for (Map<String, Object> idc : hasconnectids) {
			list.add(idc.get("connection_id").toString());
		}
		return list;
	}

	/**
	 * 操作数据库。jdbc连接数据库并创建/修改表结构
	 * @param map 数据库连接配置信息
	 * @param tableBean
	 * @return
	 */
	private String HandleTable(HashMap<String, Object> map,TableBean tableBean) throws Exception{
		String ret = "";// 接收返回值

		tableBean.setDataBaseType(map.get("database_type").toString().toLowerCase());

		//设置表存储模式（行、列）
		if(tableBean.getTableSchema()!=null){
			tableBean.setSaveType(Configs.get("CatalogConfig."+tableBean.getTableSchema()));
		}
		if(tableBean.getSaveType()==null||tableBean.getSaveType().equals("")){
			tableBean.setSaveType("row");
		}

		DBFactory factory = new DBFactory();
		IDataBaseDDL db = factory.getDBByClassKey(map.get("database_type").toString().toLowerCase());// 获取发布的数据库类型，仅支持postgre与oracle

		//------接入库建表
		CommonDBUtils DBUtil = new CommonDBUtils();
		conn = DBUtil.getDBConnection(map);// 数据库字段和封装方法字段名一致
		ret = db.DDLTable(tableBean, conn);// 操作数据库表的创建或修改
		//		if(!"success".equals(ret)){//若在接入库（ODS）创建表失败
		//			DBUtil.returnConnection();//返回数据库连接
		//			return ret;
		//		}
		//		if(tableBean.getTableSchema().equals("ods")){
		//			//-----dw库创建
		//			tableBean.setTableSchema("dw");
		//			//设置表存储模式（行、列）
		//			tableBean.setSaveType("row");
		//			ret = db.DDLTable(tableBean, conn);// 操作数据库表的创建或修改
		//		}
		DBUtil.returnConnection();//返回数据库连接	

		return ret;
	}
	/**
	 * 获取表英文名
	 * 
	 * @param hashMap
	 *            资料集详情
	 * @return 表英文名
	 */
	private String getTableCode(HashMap<String, Object> hashMap) {

		String tableCode = null;
		//2018-08-06修改，表名不再加TAB
		//tableCode = hashMap.get("rescataen").toString().toUpperCase().replace('.', '_')+"TAB";// 表代码(英文名),将资料集标识符处理后作为表名
		tableCode = hashMap.get("rescataen").toString().toLowerCase();
		return tableCode;
	}

	/**
	 * 将资料集版本记录表的信息发布到正式资料集
	 * 
	 * @param session
	 * @param hashMap
	 * @return
	 */
	private boolean setCatalogInfo(DBSession session,HashMap<String, Object> hashMap) {
		String id = (String) hashMap.get("id");// 资料集主键
		String code = (String) hashMap.get("rescatacode");// 资料集标识符
		String rescataname = (String) hashMap.get("rescataname");
		String connectids = (String) hashMap.get("connectids");
		String tableCode = null;

		tableCode = hashMap.get("tableCode").toString();// 表代码(英文名),将资料集标识符处理后作为表名

		String v = getVersion(session, code);// 获取版本号
		//session.beginTransaction();

		try {

			session.createSQLQuery("call setCatalogInfo(?,?,?,?)")
			.setString(0, id).setString(1, v).setString(2, tableCode)
			.setString(3, connectids).executeUpdate();
			SysLog.saveOpLog("资源目录发布", "0", "新增", "资源目录发布，" + rescataname,"com_rescatalog", id, "成功");
		} catch (Exception e) {
			SysLog.saveOpLog("资源目录发布", "0", "新增", "资源目录发布，" + rescataname,"com_rescatalog", id, "失败");
			e.printStackTrace();
			return false;
		}
		return true;
	}

	/**
	 * 生成版本号
	 * 
	 * @param session
	 * @param code
	 * @return
	 */
	private String getVersion(DBSession session, String code) {
		// 用于生成版本号
		String sql = "select count(*) from com_rescatalog_record where rescatacode=?";
		BigInteger con = (BigInteger) session.createSQLQuery(sql)
				.setString(0, code).uniqueResult();
		return con.intValue() + ".0";
	}

	/**
	 * 获取创建/修改物理表的所有字段
	 * @param id
	 *            资料集主键
	 * @return
	 */

	@SuppressWarnings("unchecked")
	private List<ItemBean> getDBParams(String id) {
		/* 元数据信息直接从关联表中取
		String itemsql = "select DISTINCT b.name_item AS comdataitemid, b.name as dataitemname, a.datatype, a.length, a.memo "
				+ "FROM com_data_item a,com_class_item_rel b WHERE a.comdataitemid=b.dataitemid and rescataid ='"
				+ id + "'";
		 */
		String itemsql = "select DISTINCT b.name_item AS comdataitemid, b.name as dataitemname, b.datatype, b.length, b.memo "
				+"FROM com_class_item_rel b WHERE  rescataid ='"+id+"'";
		List<ItemBean> itemList = DataBaseUtil.getHibernateSession()
				.createSQLQuery(itemsql)
				.setResultTransformer(Transformers.aliasToBean(ItemBean.class))
				.list();
		//--------18-07-05将默认字段放在vm模板文件中
		// 添加默认字段，处理标识字段sysidentifier.
		//		ItemBean sysidentifier = new ItemBean("sysidentifier", "数据处理标识",
		//				"varchar", "系统默认添加字段", new BigDecimal("2"));
		//		itemList.add(sysidentifier);
		//		
		//		//添加默认字段，源数据ID
		//		ItemBean syssourceid = new ItemBean("syssourceid", "源数据ID",
		//				"varchar", "系统默认添加字段", new BigDecimal("64"));
		//		itemList.add(syssourceid);
		return itemList;

	}

	//--------------------------------------18.07.05批量发布及建表
	@SuppressWarnings("unchecked")
	@WebRemote
	public Map<String, Object> publishs(HashMap<String, Object> formData,
			List<Map<String, Object>> gridData) {
		// 接收返回值
		Map<String, Object> retMap = new HashMap<String, Object>();
		HashMap<String,Object> paramsMap = null;
		String ret = "";
		DBSession session = DataBaseUtil.getHibernateSession();// 业务库

		for(int i=0;i<gridData.size();i++){//循环操作
			session.beginTransaction();//开始事务
			paramsMap = new HashMap<String, Object>();
			String create_user_id = com.sunsheen.jfids.system.security.login.Session.getCurrUser().getId();
			String create_user_name = com.sunsheen.jfids.system.security.login.Session.getCurrUser().getUsername();
			//首先初始化一些ID
			String comCatalogId = UUID.randomUUID().toString().replaceAll("-", "").substring(0, 32);//资源目录id
			String comClassConnectionId = UUID.randomUUID().toString().replaceAll("-", "").substring(0, 32);//表com_class_connect的主键
			//获取表名
			paramsMap.put("rescataen", gridData.get(i).get("targetTableName"));
			paramsMap.put("tableCode", getTableCode(paramsMap));
			paramsMap.put("connectids", Configs.get("CatalogConfig.connectionid"));
			paramsMap.put("comClassConnectionId", comClassConnectionId);
			paramsMap.put("comCatalogId", comCatalogId);
			paramsMap.put("create_user_id", create_user_id);
			paramsMap.put("create_user_name", create_user_name);
			System.out.println("create_user_id="+create_user_id+",create_user_name="+create_user_name);
			//资源目录配置信息发布
			if (!setCatalogsInfo(session, paramsMap,formData,(HashMap)gridData.get(i))) {// 资源目录配置信息发布
				retMap.put("retcode", CommonUtils.FAILURE);
				retMap.put("retmsg", "发布资源目录过程中出错！");
				session.rollback();
				return retMap;
			}else{
				session.commit();
			}
			//物理表新建

			try {

				List<ItemBean> dbParams = getDBParams(comCatalogId); // 根据资源目录id获取数据库需要的元数据参数
				TableBean tableBean = new TableBean();
				tableBean.setItemBeanList(dbParams);
				tableBean.setTableCode(getTableCode(paramsMap));
				tableBean.setTableName(gridData.get(i).get("catalogName").toString());//中文名
				//--设置表schema
				tableBean.setTableSchema(gridData.get(i).get("tabletype").toString());
				// 获得完整的数据库连接信息集合
				List<HashMap<String, Object>> ConnectParams = (List<HashMap<String, Object>>) session
						.createSQLQuery("select * from db_config_connect where connect_id=any(STRING_TO_ARRAY(?, ','))")
						.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP)
						.setString(0, Configs.get("CatalogConfig.connectionid")).list();
				//操作数据库
				for (HashMap<String, Object> map :ConnectParams) {
					ret=HandleTable(map,tableBean);
					if (!"success".equals(ret)) {
						retMap.put("retcode", ret);
						retMap.put("retmsg", "在键表过程中操作失败！");
						return retMap;
					}
				}

			} catch (Exception e) {
				retMap.put("retcode", CommonUtils.FAILURE);
				retMap.put("retmsg", "在键表过程中操作失败！");
				e.printStackTrace();
				return retMap;
			}finally{
				//session.close();
			}
			//			retMap.put("retcode", CommonUtils.SUCCESS);
			//			retMap.put("retmsg", "操作成功！");
			//			return retMap;
		}
		retMap.put("retcode", CommonUtils.SUCCESS);
		retMap.put("retmsg", "操作成功！");
		return retMap;


	}

	/**
	 * 新增资源目录信息
	 * @param session
	 * @param formData
	 * @param gridData
	 * @param paramsData
	 * @return
	 */
	public boolean setCatalogsInfo(DBSession session,HashMap<String, Object> paramsData,
			HashMap<String, Object> formData,HashMap<String, Object> gridData){

		String id = (String) paramsData.get("comCatalogId");// 资料集主键
		//String code = (String) paramsData.get("rescatacode");// 资料集标识符
		String rescataname = (String) paramsData.get("rescataname");
		//String connectids = (String) paramsData.get("connectids");
		//String tableCode = paramsData.get("tableCode").toString();// 表代码(英文名),将资料集标识符处理后作为表名

		try {
			//需要操作的表有：
			//com_rescatalog_record	com_rescatalog com_cata_type_rel com_cata_type_rel_record com_class_connection com_class_item_rel
			//新增资源目录表 com_rescatalog
			session.createDySQLQuery("CatalogsInsert.comRescatalogInsert", setComRescatalogMap(paramsData,formData,gridData)).executeUpdate();
			//新增资源目录表 com_rescatalog_record
			session.createDySQLQuery("CatalogsInsert.comRescatalogRecordInsert", setComRescatalogRecordMap(paramsData,formData,gridData)).executeUpdate();
			//新增资源目录分类表 com_cata_type_rel 
			session.createDySQLQuery("CatalogsInsert.comCataTypeRelInsert", setComCataTypeRelMap(paramsData,formData,gridData)).executeUpdate();
			//新增资源目录分类表 com_cata_type_rel_record
			session.createDySQLQuery("CatalogsInsert.comCataTypeRelRecordInsert", setComCataTypeRelRecordMap(paramsData,formData,gridData)).executeUpdate();
			//新增资源目录与数据库连接关联表 com_class_connection 
			session.createDySQLQuery("CatalogsInsert.comClassConnectionInsert", setComClassConnectionMap(paramsData,formData,gridData)).executeUpdate();
			//新增元数据与资料集关联表com_class_item_rel
			insertComClassItemReal(session,paramsData,formData,gridData);

			SysLog.saveOpLog("资源目录发布", "0", "新增", "资源目录发布，" + rescataname,"com_rescatalog", id, "成功");
		} catch (Exception e) {
			SysLog.saveOpLog("资源目录发布", "0", "新增", "资源目录发布，" + rescataname,"com_rescatalog", id, "失败");
			e.printStackTrace();
			return false;
		}
		return true;
	}

	public void insertComClassItemReal(DBSession session,HashMap<String, Object> paramsData,
			HashMap<String, Object> formData,HashMap<String, Object> gridData) throws Exception{
		//获取所有字段信息
		//DBSession session2 = DataBaseUtil.getHibernateSession();
		Map parMap = new HashMap();
		parMap.put("connect_id", formData.get("sourceConnect"));
		HashMap connectMap = (HashMap) session.createDySQLQuery("ConnectionMgr.getConnMsgById", parMap)
				.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();
		connectMap.put("dbTableId", gridData.get("sourceTableName"));
		//session2.close();
		CommonDBUtils util = new CommonDBUtils();
		List fieldsDatas = null;
		try {
			fieldsDatas = (List)util.getDatas(connectMap).get(0).get("resultInfo");
		} catch (Exception e) {
			// TODO 自动生成的 catch 块
			System.out.println("ERROR-获取源表字段信息失败");
			e.printStackTrace();
		}
		for (int i = 0; i < fieldsDatas.size(); i++) {
			session.createDySQLQuery("CatalogsInsert.comClassItemRelInsert", setComClassItemRelMap(paramsData,formData,gridData,(HashMap)fieldsDatas.get(i))).executeUpdate();
		}

	}

	/**
	 * 设置 com_rescatalog 表的参数 
	 * @param paramsData
	 * @param formData
	 * @param gridData
	 * @return
	 */
	public HashMap<String, Object> setComRescatalogMap(HashMap<String, Object> paramsData,
			HashMap<String, Object> formData,HashMap<String, Object> gridData){
		HashMap<String,Object> comRescatalogMap = new HashMap<String,Object>();
		comRescatalogMap.put("comrescatalogid", paramsData.get("comCatalogId"));
		comRescatalogMap.put("rescatacode", gridData.get("targetTableName"));
		comRescatalogMap.put("rescataen", gridData.get("targetTableName"));
		comRescatalogMap.put("rescataname", gridData.get("catalogName"));
		comRescatalogMap.put("dataclassid", paramsData.get("tableCode"));
		comRescatalogMap.put("dataclassname", gridData.get("catalogName"));
		comRescatalogMap.put("memo", gridData.get("catalogName"));
		comRescatalogMap.put("created_user_id", paramsData.get("created_user_id"));
		comRescatalogMap.put("created_user_name", paramsData.get("created_user_name"));
		comRescatalogMap.put("last_updated_user_id", paramsData.get("created_user_id"));
		comRescatalogMap.put("last_updated_user_name", paramsData.get("created_user_name"));
		return comRescatalogMap;
	}

	/**
	 * 设置 com_rescatalog_record 表的参数
	 * @param paramsData
	 * @param formData
	 * @param gridData
	 * @return
	 */
	public HashMap<String,Object> setComRescatalogRecordMap(HashMap<String, Object> paramsData,
			HashMap<String, Object> formData,HashMap<String, Object> gridData){
		HashMap<String,Object> comRescatalogRecordMap = new HashMap<String,Object>();
		comRescatalogRecordMap.put("comrescatalogid", paramsData.get("comCatalogId"));
		comRescatalogRecordMap.put("rescatacode", gridData.get("targetTableName"));
		comRescatalogRecordMap.put("rescataen", gridData.get("targetTableName"));
		comRescatalogRecordMap.put("rescataname", gridData.get("catalogName"));
		comRescatalogRecordMap.put("dataclassid", paramsData.get("tableCode"));
		comRescatalogRecordMap.put("dataclassname", gridData.get("catalogName"));
		comRescatalogRecordMap.put("memo", gridData.get("catalogName"));
		comRescatalogRecordMap.put("created_user_id", paramsData.get("created_user_id"));
		comRescatalogRecordMap.put("created_user_name", paramsData.get("created_user_name"));
		comRescatalogRecordMap.put("last_updated_user_id", paramsData.get("created_user_id"));
		comRescatalogRecordMap.put("last_updated_user_name", paramsData.get("created_user_name"));
		return comRescatalogRecordMap;
	}

	/**
	 * 设置  com_cata_type_rel 表的参数 
	 * @param paramsData
	 * @param formData
	 * @param gridData
	 * @return
	 */
	public HashMap<String, Object> setComCataTypeRelMap(HashMap<String, Object> paramsData,
			HashMap<String, Object> formData,HashMap<String, Object> gridData){
		HashMap<String, Object> comCataTypeRelMap = new HashMap<String, Object>();
		comCataTypeRelMap.put("rescatatypeid", formData.get("catalogType"));
		comCataTypeRelMap.put("rescataid", paramsData.get("comCatalogId"));
		comCataTypeRelMap.put("rescataname", gridData.get("catalogName"));
		comCataTypeRelMap.put("created_user_id", paramsData.get("created_user_id"));
		comCataTypeRelMap.put("created_user_name", paramsData.get("created_user_name"));
		comCataTypeRelMap.put("last_updated_user_id", paramsData.get("created_user_id"));
		comCataTypeRelMap.put("last_updated_user_name", paramsData.get("created_user_name"));
		return comCataTypeRelMap;
	}

	/**
	 * 设置 com_cata_type_rel_record 表的参数 
	 * @param paramsData
	 * @param formData
	 * @param gridData
	 * @return
	 */
	public HashMap<String, Object> setComCataTypeRelRecordMap(HashMap<String, Object> paramsData,
			HashMap<String, Object> formData,HashMap<String, Object> gridData){
		HashMap<String, Object> comCataTypeRelRecordMap = new HashMap<String, Object>();
		comCataTypeRelRecordMap.put("rescatatypeid", formData.get("catalogType"));
		comCataTypeRelRecordMap.put("rescataid", paramsData.get("comCatalogId"));
		comCataTypeRelRecordMap.put("rescataname", gridData.get("catalogName"));
		comCataTypeRelRecordMap.put("created_user_id", paramsData.get("created_user_id"));
		comCataTypeRelRecordMap.put("created_user_name", paramsData.get("created_user_name"));
		comCataTypeRelRecordMap.put("last_updated_user_id", paramsData.get("created_user_id"));
		comCataTypeRelRecordMap.put("last_updated_user_name", paramsData.get("created_user_name"));
		return comCataTypeRelRecordMap;
	}

	/**
	 * 设置 com_class_connection 表的参数 
	 * @param paramsData
	 * @param formData
	 * @param gridData
	 * @return
	 */
	public HashMap<String, Object> setComClassConnectionMap(HashMap<String, Object> paramsData,
			HashMap<String, Object> formData,HashMap<String, Object> gridData){
		HashMap<String, Object> comClassConnectionMap = new HashMap<String, Object>();
		comClassConnectionMap.put("class_connection_id", paramsData.get("comClassConnectionId"));
		comClassConnectionMap.put("class_id", gridData.get("targetTableName").toString().toLowerCase());
		comClassConnectionMap.put("connection_id", paramsData.get("connectids"));
		return comClassConnectionMap;
	}
	/**
	 * 设置 com_class_item_rel 表的参数
	 * @param paramsData
	 * @param formData
	 * @param gridData
	 * @return
	 */
	public HashMap<String, Object> setComClassItemRelMap(HashMap<String, Object> paramsData,
			HashMap<String, Object> formData,HashMap<String, Object> gridData,HashMap<String, Object> fieldsData){
		HashMap<String, Object> comClassItemRelMap = new HashMap<String, Object>();
		comClassItemRelMap.put("rescataid", paramsData.get("comCatalogId"));
		comClassItemRelMap.put("dataitemid", UUID.randomUUID().toString().replaceAll("-", "").substring(0, 32));
		comClassItemRelMap.put("name", fieldsData.get("remarks"));
		comClassItemRelMap.put("name_en", fieldsData.get("name_item"));
		comClassItemRelMap.put("name_item", fieldsData.get("name_item"));
		comClassItemRelMap.put("memo", fieldsData.get("remarks"));
		comClassItemRelMap.put("created_user_id", paramsData.get("created_user_id"));
		comClassItemRelMap.put("created_user_name", paramsData.get("created_user_name"));
		comClassItemRelMap.put("last_updated_user_id", paramsData.get("created_user_id"));
		comClassItemRelMap.put("last_updated_user_name", paramsData.get("created_user_name"));
		comClassItemRelMap.put("datatype", fieldsData.get("datatype"));
		comClassItemRelMap.put("length", fieldsData.get("length"));
		comClassItemRelMap.put("data_item_memo", fieldsData.get("remarks"));
		return comClassItemRelMap;
	}

	//--------------------------------------18.07.17批量发布及建表2.0
	@SuppressWarnings("unchecked")
	@WebRemote
	public Map<String, Object> publishCatalogs(HashMap<String, Object> hashMap1,
			List<Map<String, Object>> datas) {
		// 接收返回值
		Map<String, Object> retMap = new HashMap<String, Object>();
		retMap.put("retcode", ReturnMsg.SUCCESS_CODE);
		retMap.put("retmsg", "操作成功！");
		ArrayList gridDatasList = (ArrayList)hashMap1.get("gridDatas");
		String ret = "";
		DBSession session = DataBaseUtil.getHibernateSession();// 业务库
		StringBuffer sb = new StringBuffer();
		boolean reFlag = true;
		for(int i=0;i<gridDatasList.size();i++){//循环操作
			HashMap<String, Object> hashMap = (HashMap<String, Object>)gridDatasList.get(i);
			session.beginTransaction();//开始事务
			// 拼接传入数据库配置ID，用","连接
			String connectids = "";
			String newconnectids = "";// 新增数据连接ID
			List<String> list =getConnList(hashMap,session);//获得已发布成功的数据连接ID集合
			//指定了发布数据连接则使用指定的数据库连接，否则用默认连接
			if(hashMap.get("extend3")!=null){
				connectids = hashMap.get("extend3")+"";
				if (!list.contains(connectids)) {
					newconnectids += connectids;// 获取此次新增发布数据库配置ID
				}
			}else{
				for (Map<String, Object> s : datas) {
					connectids += s.get("connect_id") + ",";// 获取已选数据库配置ID字符串
					if (!list.contains(s.get("connect_id").toString())) {
						newconnectids += s.get("connect_id") + ",";// 获取此次新增发布数据库配置ID
					}
				}
			}

			// 生成表名
			hashMap.put("tableCode", getTableCode(hashMap));
			hashMap.put("connectids", newconnectids);//此次新增发布数据库连接参数
			if (!setCatalogInfo(session, hashMap)) {// 资源目录配置信息发布
				session.rollback();
				sb.append(hashMap.get("rescataname")+"["+hashMap.get("id")+"]:资料集配置信息发布失败！\n");
				reFlag=false;
				SysLog.saveOpLog("资料集发布", "1", "修改", "发布资料集"+hashMap.get("rescataname").toString(), "com_rescatalog_record", hashMap.get("id").toString(), "失败");
				//return retMap;
				continue;
			}

			try {

				List<ItemBean> dbParams = getDBParams((String) hashMap.get("id")); // 根据资源目录id获取数据库需要的元数据参数
				TableBean tableBean = new TableBean();
				tableBean.setItemBeanList(dbParams);
				tableBean.setTableCode((String) hashMap.get("tableCode"));
				tableBean.setTableName((String) hashMap.get("rescataname"));//中文名
				//--设置表schema
				tableBean.setTableSchema(hashMap.get("tabletype").toString());

				// 获得完整的数据库连接信息集合
				List<HashMap<String, Object>> ConnectParams = (List<HashMap<String, Object>>) session
						.createSQLQuery("select * from db_config_connect where connect_id=any(STRING_TO_ARRAY(?, ','))")
						.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP)
						.setString(0, connectids).list();
				//操作数据库
				for (HashMap<String, Object> map :ConnectParams) {
					ret=HandleTable(map,tableBean);
					if (!"success".equals(ret)) {
						//						retMap.put("retcode", ret);
						//						retMap.put("retmsg", "操作失败！");
						session.rollback();
						sb.append(hashMap.get("rescataname")+"["+hashMap.get("id")+"]:资料集建表失败："+ret+"\n");
						SysLog.saveOpLog("资料集发布", "1", "修改", "发布资料集"+hashMap.get("rescataname").toString(), hashMap.get("tableCode").toString(), hashMap.get("id").toString(), "失败");
						reFlag=false;
						continue;
					}
				}
				session.commit();
			} catch (Exception e) {
				session.rollback();
				e.printStackTrace();
				sb.append(hashMap.get("rescataname")+"["+hashMap.get("id")+"]:资料集建表失败："+e.getMessage()+"\n");
				SysLog.saveOpLog("资料集发布", "1", "修改", "发布资料集"+hashMap.get("rescataname").toString(), hashMap.get("tableCode").toString(), hashMap.get("id").toString(), "失败");
				reFlag=false;
			}
		}
		if(!reFlag){//说明存在错误
			retMap.put("retcode", ReturnMsg.FAIL_CODE);
			retMap.put("retmsg", "执行完毕！但有错误！其中:\n"+sb.toString()+"以上资料集发布失败。");
		}

		return retMap;
	}


	//-------------------2018-08-21  创建资源目录同时在ODS和DW中创建两套
	/**
	 * 发布并且创建/修改物理表
	 * @param hashMap 待发布资源目录信息
	 * @param datas 待发布数据库连接信息集合
	 * @return
	 */
	@SuppressWarnings("unchecked")
	@WebRemote
	public Map<String, Object> publishODS(HashMap<String, Object> hashMap,
			List<Map<String, Object>> datas) {
		// 接收返回值
		Map<String, Object> retMap = new HashMap<String, Object>();
		String ret = "";
		// String database = Configs.get("Database.choose");// 数据库类型
		DBSession session = DataBaseUtil.getHibernateSession();// 业务库
		session.beginTransaction();//开始事务
		// 拼接传入数据库配置ID，用","连接
		String connectids = "";
		String newconnectids = "";// 新增数据连接ID
		List<String> list =getConnList(hashMap,session);//获得已发布成功的数据连接ID集合


		for (Map<String, Object> s : datas) {
			connectids += s.get("connect_id") + ",";// 获取已选数据库配置ID字符串
			if (!list.contains(s.get("connect_id").toString())) {
				newconnectids += s.get("connect_id") + ",";// 获取此次新增发布数据库配置ID
			}
		}

		// 生成表名
		hashMap.put("tableCode", getTableCode(hashMap));
		hashMap.put("connectids", newconnectids);//此次新增发布数据库连接参数
		if (!setCatalogInfo(session, hashMap)) {// 资源目录配置信息发布
			retMap.put("retcode", CommonUtils.FAILURE);
			retMap.put("retmsg", "操作失败！");
			session.rollback();
			return retMap;
		}

		//---- ---- 


		try {

			List<ItemBean> dbParams = getDBParams((String) hashMap.get("id")); // 根据资源目录id获取数据库需要的元数据参数
			TableBean tableBean = new TableBean();
			tableBean.setItemBeanList(dbParams);
			tableBean.setTableCode((String) hashMap.get("tableCode"));
			tableBean.setTableName((String) hashMap.get("rescataname"));//中文名
			// 获得完整的数据库连接信息集合
			List<HashMap<String, Object>> ConnectParams = (List<HashMap<String, Object>>) session
					.createSQLQuery("select * from db_config_connect where connect_id=any(STRING_TO_ARRAY(?, ','))")
					.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP)
					.setString(0, connectids).list();
			//操作数据库
			for (HashMap<String, Object> map :ConnectParams) {
				ret=HandleTable(map,tableBean);
				if (!"success".equals(ret)) {
					retMap.put("retcode", ret);
					retMap.put("retmsg", "操作失败！");
					session.rollback();
					return retMap;
				}
			}

		} catch (Exception e) {
			session.rollback();
			retMap.put("retcode", CommonUtils.FAILURE);
			retMap.put("retmsg", "操作失败！");
			e.printStackTrace();
			session.close();
			return retMap;
		}finally{
			session.commit();
			session.close();
		}
		retMap.put("retcode", CommonUtils.SUCCESS);
		retMap.put("retmsg", "操作成功！");
		HashMap<String, Object> theRetMap = new HashMap<String, Object>();
		theRetMap.put("hashMap", hashMap);
		theRetMap.put("datas", datas);
		retMap.put("retDatas",theRetMap);
		return retMap;
	}


	/**
	 * 发布并且创建/修改物理表
	 * @param hashMap 待发布资源目录信息
	 * @param datas 待发布数据库连接信息集合
	 * @return
	 */
	@SuppressWarnings("unchecked")
	@WebRemote
	public Map<String, Object> publishDW(HashMap<String, Object> hashMap,
			List<Map<String, Object>> datas) {
		// 接收返回值
		Map<String, Object> retMap = new HashMap<String, Object>();
		String ret = "";
		// String database = Configs.get("Database.choose");// 数据库类型
		DBSession session = DataBaseUtil.getHibernateSession();// 业务库
		session.beginTransaction();//开始事务
		// 拼接传入数据库配置ID，用","连接
		String connectids = "";
		String newconnectids = "";// 新增数据连接ID
		List<String> list =getConnList(hashMap,session);//获得已发布成功的数据连接ID集合


		for (Map<String, Object> s : datas) {
			connectids += s.get("connect_id") + ",";// 获取已选数据库配置ID字符串
			if (!list.contains(s.get("connect_id").toString())) {
				newconnectids += s.get("connect_id") + ",";// 获取此次新增发布数据库配置ID
			}
		}

		// 生成表名
		hashMap.put("tableCode", getTableCode(hashMap));
		hashMap.put("connectids", newconnectids);//此次新增发布数据库连接参数
		if (!setCatalogInfo(session, hashMap)) {// 资源目录配置信息发布
			retMap.put("retcode", CommonUtils.FAILURE);
			retMap.put("retmsg", "操作失败！");
			session.rollback();
			return retMap;
		}

		//---- ---- 


		try {

			List<ItemBean> dbParams = getDBParams((String) hashMap.get("id")); // 根据资源目录id获取数据库需要的元数据参数
			TableBean tableBean = new TableBean();
			tableBean.setItemBeanList(dbParams);
			tableBean.setTableCode((String) hashMap.get("tableCode"));
			tableBean.setTableName((String) hashMap.get("rescataname"));//中文名
			// 获得完整的数据库连接信息集合
			List<HashMap<String, Object>> ConnectParams = (List<HashMap<String, Object>>) session
					.createSQLQuery("select * from db_config_connect where connect_id=any(STRING_TO_ARRAY(?, ','))")
					.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP)
					.setString(0, connectids).list();
			//操作数据库
			for (HashMap<String, Object> map :ConnectParams) {
				ret=HandleTable(map,tableBean);
				if (!"success".equals(ret)) {
					retMap.put("retcode", ret);
					retMap.put("retmsg", "操作失败！");
					session.rollback();
					return retMap;
				}
			}

		} catch (Exception e) {
			session.rollback();
			retMap.put("retcode", CommonUtils.FAILURE);
			retMap.put("retmsg", "操作失败！");
			e.printStackTrace();
			session.close();
			return retMap;
		}finally{
			session.commit();
			session.close();
		}
		retMap.put("retcode", CommonUtils.SUCCESS);
		retMap.put("retmsg", "操作成功！");
		return retMap;
	}
}
