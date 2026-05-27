package com.sunsheen.hkbdp.hkdshare.servicetest.webservice;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.hibernate.Query;
import org.hibernate.transform.Transformers;
import org.jboss.seam.annotations.Name;

import com.sunsheen.jfids.system.config.Configs;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;

@Name("com.sunsheen.cn.meteobasicbd.webservice.TheNewIUDService")
public class TheNewIUDService {
	private static List<Map<String,Object>> listCatalogService = new ArrayList<Map<String,Object>>();//普通资料集与接口
	private static List<Map<String,Object>> listCatalogItem = new ArrayList<Map<String,Object>>();//普通资料集与字段
	private static List<Map<String,Object>> listItemRoot = new ArrayList<Map<String,Object>>();//字段权限
	private static List<Map<String,Object>> listRowRoot = new ArrayList<Map<String,Object>>();//数据行权限
	private static List<Map<String,Object>> listUrl = new ArrayList<Map<String,Object>>();//数据文件路径
	private static List<Map<String,Object>> listCatalogRoot = new ArrayList<Map<String,Object>>();//资料集权限
	private static String HDFSPath = Configs.get("TemplateConfigs.FormalHDFSPath") ;//HDFS路径
	private static String NetPath = Configs.get("TemplateConfigs.TempNetPath") ;//HDFS路径
	public static void setListCatalogService(List<Map<String,Object>> lists) {
		listCatalogService = lists;
	}
	public static List<Map<String,Object>> getListCatalogService() {
		return listCatalogService;
	}
	public static void setListCatalogItem(List<Map<String,Object>> lists) {
		listCatalogItem = lists;
	}
	public static List<Map<String,Object>> getListCatalogItem() {
		return listCatalogItem;
	}
	public static void setListItemRoot(List<Map<String,Object>> lists) {
		listItemRoot = lists;
	}
	public static List<Map<String,Object>> getListItemRoot() {
		return listItemRoot;
	}
	public static void setListRowRoot(List<Map<String,Object>> lists) {
		listRowRoot = lists;
	}
	public static List<Map<String,Object>> getListRowRoot() {
		return listRowRoot;
	}
	public static void setListUrl(List<Map<String,Object>> lists) {
		listUrl = lists;
	}
	public static List<Map<String,Object>> getListUrl() {
		return listUrl;
	}
	public static void setListCatalogRoot(List<Map<String,Object>> lists) {
		listCatalogRoot = lists;
	}
	public static List<Map<String,Object>> getListCatalogRoot() {
		return listCatalogRoot;
	}
	public static String getHDFSPath() {
		return HDFSPath;
	}
	public static String getNetPath() {
		return NetPath;
	}
	/*
	 * 查询并设置全部listmap值
	 */
	public static boolean setAll(){
		DBSession db=DataBaseUtil.getHibernateSession();
		try {
			//查询普通资料集与接口
			Query qy=db.createSQLQuery("SELECT DISTINCT a.comrescatalogid,b.service_id,b.servicecode,a.rescataen,a.dataclassid,b.apply_type "
					+ " FROM com_rescatalog a,share_service b WHERE a.comrescatalogid = b.service_catalog_id and b.serviceway in ('theinsert','theupdate','thedel') order by a.comrescatalogid");
			setListCatalogService(qy.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list());
			//查询普通资料集与字段
			Query qy1=db.createSQLQuery("select a.comrescatalogid,a.rescatacode,a.rescataen,a.dataclassid,(select count(1) from com_rescatalog where com_rescatalog.dataclassid=a.dataclassid) as countonly,b.name_en,b.name_item,(case when b.name_item=b.name_en then 1 else 0 end) as ifpass,"
					+ " (case when ((SELECT com_data_type_mapping.datetype from com_data_type_mapping where com_data_type_mapping.mydatatype=e.datatype and com_data_type_mapping.databasetype='oracle') is null "
					+ " or (SELECT com_data_type_mapping.datetype from com_data_type_mapping where com_data_type_mapping.mydatatype=e.datatype and com_data_type_mapping.databasetype='oracle')='') then e.datatype else"
					+ " (SELECT com_data_type_mapping.datetype from com_data_type_mapping where com_data_type_mapping.mydatatype=e.datatype and com_data_type_mapping.databasetype='oracle') end) as datetype"
					+ " from com_rescatalog a,com_class_item_rel b,com_data_item e"
					+ " where a.comrescatalogid=b.rescataid and e.comdataitemid=b.dataitemid"
					+ " order by  a.comrescatalogid,Length(b.name_en) desc");
			setListCatalogItem(qy1.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list());
			//查询字段权限
			Query qy2=db.createSQLQuery("SELECT a.item,b.account,a.catalogid from share_service_user a,ts_user b where usetype='11' and  a.userid=b.ts_user_id ORDER BY a.userid");
			setListItemRoot(qy2.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list());
			//查询数据行权限
			Query qy3=db.createSQLQuery("select rowid,userid,(select account from ts_user where ts_user_id=userid) as account,catalogname from share_data_handle"
					+ " ORDER BY catalogname");
			setListRowRoot(qy3.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list());
			//查询数据文件路径
			Query qy4=db.createSQLQuery("SELECT url,rescataen,code from com_file_type_copy order by rescataen");
			setListUrl(qy4.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list());
			//查询资料集权限
			Query qy5=db.createSQLQuery("select al.* from(SELECT (select dataclassid from com_rescatalog where comrescatalogid=a.catalogid) as dataclassid,(select rescataen from com_rescatalog where comrescatalogid=a.catalogid) as rescataen,"
					+ " (select rescatacode from com_rescatalog where comrescatalogid=a.catalogid) as rescatacode,b.account from share_service_user a,ts_user b where usetype='11' and  a.userid=b.ts_user_id"
					+ " union SELECT (select dataclassid from com_rescatalog where comrescatalogid=a.catalogid) as dataclassid,(select rescataen from com_rescatalog where comrescatalogid=a.catalogid) as rescataen, "
					+ " (select rescatacode from com_rescatalog where comrescatalogid=a.catalogid) as rescatacode,b.account from share_service_role a,ts_user b where usetype='11' and a.roleid in (select ts_role_id from ts_role_emp where ts_role_emp.ts_user_id=b.ts_user_id)) al order by length(al.rescataen) desc");
			setListCatalogRoot(qy5.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list());
		} catch (Exception e) {
			// TODO: handle exception
			e.printStackTrace();
			return false;
		}
		return true;
	}
}
