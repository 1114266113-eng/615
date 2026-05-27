package com.sunsheen.hearken.common.commondb;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.servlet.http.HttpServletRequest;

import org.hibernate.transform.Transformers;

import com.sunsheen.jfids.bigdata.greenplum.GPUtil;
import com.sunsheen.jfids.bigdata.hbase.client.HBaseUtil;
import com.sunsheen.jfids.system.base.composite.data.page.java.IPageDataListSource;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;

import edu.emory.mathcs.backport.java.util.Collections;

public class PageDataListComm implements IPageDataListSource{

	@Override
	public List getListData(HttpServletRequest arg0, Map<String, Object> arg1) {
		// TODO 自动生成的方法存根
		if(arg1.get("type").equals("getTablesList")){
			try {
				return getTablesList(arg1);
			} catch (Exception e) {
				// TODO 自动生成的 catch 块
				e.printStackTrace();
			}
		}else if(arg1.get("type").equals("getFieldsList")){
			try {
				return getFieldsList(arg1);
			} catch (Exception e) {
				// TODO 自动生成的 catch 块
				e.printStackTrace();
			}
		}else if(arg1.get("type").equals("getFieldsListBySql")){
			try {
				return getFieldsListBySql(arg1);
			} catch (Exception e) {
				// TODO 自动生成的 catch 块
				e.printStackTrace();
			}
		}else if(arg1.get("type").equals("getSourceFieldsList")){
			try {
				return getSourceFieldsList(arg1);
			} catch (Exception e) {
				// TODO 自动生成的 catch 块
				e.printStackTrace();
			}
		}else if(arg1.get("type").equals("getSourceFieldsListBySql")){
			try {
				return getSourceFieldsListBySql(arg1);
			} catch (Exception e) {
				// TODO 自动生成的 catch 块
				e.printStackTrace();
			}
		}else if(arg1.get("type").equals("getHBaseTablesList")){
			try {
				return getHBaseTablesList(arg1);
			} catch (Exception e) {
				// TODO 自动生成的 catch 块
				e.printStackTrace();
			}
		}else if(arg1.get("type").equals("getShareDataItemList")){
			try {
				return getShareDataItemList(arg1);
			} catch (Exception e) {
				// TODO 自动生成的 catch 块
				e.printStackTrace();
			}
		}else if(arg1.get("type").equals("onlyShareDoSelectGroupBy")){
			try {
				return getShareDataItemList(arg1);
			} catch (Exception e) {
				// TODO 自动生成的 catch 块
				e.printStackTrace();
			}
		}else if(arg1.get("type").equals("greenplumDITablesList")){//获取greenplum(接入库)的表信息
			try {
				return greenplumDITablesList(arg1);
			} catch (Exception e) {
				// TODO 自动生成的 catch 块
				e.printStackTrace();
			}
		}
		return null;
	}

	
	public List getTablesList(Map<String, Object> arg1) throws Exception{
		//根据连接id获得连接信息
		DBSession session = DataBaseUtil.getHibernateSession();
		HashMap connectMap = (HashMap) session.createDySQLQuery("ConnectionMgr.getConnMsgById", arg1)
				.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();
		session.close();
		CommonDBUtils util = new CommonDBUtils();
		return util.getFields(connectMap);
	}
	
	public List getFieldsList(Map<String, Object> arg1) throws Exception{
		//根据连接id获得连接信息
		DBSession session = DataBaseUtil.getHibernateSession();
		HashMap connectMap = (HashMap) session.createDySQLQuery("ConnectionMgr.getConnMsgById", arg1)
				.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();
		connectMap.put("dbTableId", arg1.get("dbTableId"));
		session.close();
		CommonDBUtils util = new CommonDBUtils();
		return util.getDatasCombo(connectMap);
	}
	
	/**
	 * 
	 * @param arg1
	 * @return
	 * @throws Exception
	 */
	public List getFieldsListBySql(Map<String, Object> arg1) throws Exception{
		//根据连接id获得连接信息
		DBSession session = DataBaseUtil.getHibernateSession();
		HashMap connectMap = (HashMap) session.createDySQLQuery("ConnectionMgr.getConnMsgById", arg1)
				.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();
		connectMap.put("sql_text", arg1.get("sql_text"));
		session.close();
		CommonDBUtils util = new CommonDBUtils();
		return util.getDatasComboBySql(connectMap);
	}
	
	public List getSourceFieldsList(Map<String, Object> arg1) throws Exception{
		//根据连接id获得连接信息
		DBSession session = DataBaseUtil.getHibernateSession();
		HashMap connectMap = (HashMap) session.createDySQLQuery("ConnectionMgr.getConnMsgById", arg1)
				.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();
		connectMap.put("dbTableId", arg1.get("dbTableId"));
		session.close();
		CommonDBUtils util = new CommonDBUtils();
		return util.getSourceFieldsCombo(connectMap);
	}
	
	/**
	 * 通过sql语句获得源字段信息
	 * @param arg1
	 * @return
	 * @throws Exception
	 */
	public List getSourceFieldsListBySql(Map<String, Object> arg1) throws Exception{
		//根据连接id获得连接信息
		DBSession session = DataBaseUtil.getHibernateSession();
		HashMap connectMap = (HashMap) session.createDySQLQuery("ConnectionMgr.getConnMsgById", arg1)
				.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();
		connectMap.put("sql_text", arg1.get("sql_text"));
		session.close();
		CommonDBUtils util = new CommonDBUtils();
		return util.getSourceFieldsComboBySql(connectMap);
	}
	
	public List getHBaseTablesList(Map<String, Object> arg1) throws Exception{
		List<Map<String,Object>> ResultList=new ArrayList<Map<String,Object>>();
		Map<String, Object> resultMap = null;
		System.setProperty("zookeeper.sasl.client", "false");
		HBaseUtil hbaseUtil = new HBaseUtil();
		List tableList = hbaseUtil.getTableNames();
		for (int i = 0; i < tableList.size(); i++) {
			if(tableList.get(i).toString().startsWith("SYSTEM.")){
				continue;
			}
			resultMap = new HashMap<String, Object>();
			resultMap.put("code", tableList.get(i).toString());
			resultMap.put("text", tableList.get(i).toString());
			ResultList.add(resultMap);
			
		}
		if(ResultList != null && ResultList.size() > 0) {
			Collections.sort(ResultList, new Comparator<Map>() {

				@Override
				public int compare(Map m1, Map m2) {
					int ret = 0;
					ret = m1.get("code").toString().compareTo(m2.get("code").toString());
					return ret;
				}
			});
		}
		
		return ResultList;
	}
	

	public List getShareDataItemList(Map<String, Object> arg1) throws Exception{
		List<Map<String,Object>> ResultList=new ArrayList<Map<String,Object>>();
		DBSession session = DataBaseUtil.getHibernateSession();
		String sql = "SELECT CODE,count,text FROM(SELECT dataitemid AS CODE,COUNT(dataitemid) as count,concat(NAME, '[', name_item, ']') AS text FROM com_class_item_rel WHERE rescataid IN ( "+
				arg1.get("rescatacode").toString()+
				" ) GROUP BY "+
		" CODE) a HAVING count="+arg1.get("length");
		List<Map<String,Object>> allList = (List<Map<String,Object>>)session.createSQLQuery(sql).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
		
		session.close();
		for (int i = 0; i < allList.size(); i++) {
			Map<String, Object> resultMap = new HashMap<String, Object>();
			resultMap.put("code", allList.get(i).get("CODE"));
			resultMap.put("text", allList.get(i).get("text"));
			resultMap.put("count", allList.get(i).get("count"));
			ResultList.add(resultMap);
			
		}
		
		
		return ResultList;
	}
	
	public List onlyShareDoSelectGroupBy(Map<String, Object> arg1) throws Exception{
		String zds = arg1.get("zds").toString();
		String cid = arg1.get("cid").toString();
		String types = arg1.get("types").toString();
		List<Map<String,Object>> ResultList=new ArrayList<Map<String,Object>>();
		DBSession session = DataBaseUtil.getHibernateSession();
		String sql = "select distinct(name_en) as code, name as text from com_class_item_rel where name_en in ("+
				zds+")";
//		#if($P.cid and $P.cid!="" and $P.types == "00")
//			and rescataid=(select comrescatalogid from com_rescatalog where rescataen='$P.cid')
//			#end
//			#if($P.cid and $P.cid!="" and $P.types == "11")
//			and rescataid in 
//			(select distinct(rescatalogid) from invented_detail where invented_catalog_id=
//			(select invented_catalog_id from invented_catalog where catalogen='$P.cid'))
//			#end
		if(cid!=null&&(!cid.equals(""))&&types.equals("00")){
			sql+=" and rescataid=(select comrescatalogid from com_rescatalog where rescataen='"+cid+"')";
		}
		if(cid!=null&&(!cid.equals(""))&&types.equals("11")){
			sql+=" and rescataid in (select distinct(rescatalogid) from invented_detail where invented_catalog_id="+
					"(select invented_catalog_id from invented_catalog where catalogen='"+cid+"'))";
		}
		List<Map<String,Object>> allList = (List<Map<String,Object>>)session.createSQLQuery(sql).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
		
		session.close();
		for (int i = 0; i < allList.size(); i++) {
			Map<String, Object> resultMap = new HashMap<String, Object>();
			resultMap.put("code", allList.get(i).get("code"));
			resultMap.put("text", allList.get(i).get("text"));
			ResultList.add(resultMap);
			
		}
		return ResultList;
	}
	
	/**
	 * 获取greemplum接入库的表信息
	 * @param arg1
	 * @return
	 * @throws Exception
	 */
	public List greenplumDITablesList(Map<String, Object> arg1) throws Exception{
		List<Map<String,Object>> ResultList=new ArrayList<Map<String,Object>>();
		Connection gpCon = GPUtil.getConn().getContent();
		DatabaseMetaData meta = gpCon.getMetaData();
		String[] types = {"TABLE"}; 
		ResultSet rs = null;
		rs=meta.getTables(null, "public", "%", types);
		while(rs.next()){
			Map<String, Object> resultMap = new HashMap<String, Object>();
			resultMap.put("code", rs.getString(3));
			resultMap.put("text", rs.getString(3));
			ResultList.add(resultMap);
		}
		GPUtil.closeConnection(gpCon);
		return ResultList;
		
	}
}
