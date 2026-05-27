package com.sunsheen.hkbdp.hkdshare.servicetest.webservice;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.hibernate.Query;
import org.hibernate.transform.Transformers;
import org.jboss.seam.annotations.Name;

import com.sunsheen.jfids.system.config.Configs;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;

@Name("com.sunsheen.cn.meteobasicbd.webservice.TheNewWebService")
public class TheNewWebService {
	private static List<Map<String,Object>> listInvented = new ArrayList<Map<String,Object>>();//虚拟资料集与接口
	private static List<Map<String,Object>> listInventedAll = new ArrayList<Map<String,Object>>();//虚拟资料集、字段与接口
	private static List<Map<String,Object>> listCatalogAll = new ArrayList<Map<String,Object>>();//普通资料集、字段与接口
	private static List<Map<String,Object>> listServiceItem = new ArrayList<Map<String,Object>>();//接口参数详情
	private static List<Map<String,Object>> listService = new ArrayList<Map<String,Object>>();//服务
	private static List<Map<String,Object>> listUser = new ArrayList<Map<String,Object>>();//用户
	private static List<Map<String,Object>> listAllRoot = new ArrayList<Map<String,Object>>();//服务和资料集权限
	private static List<Map<String,Object>> listInventedItem = new ArrayList<Map<String,Object>>();//虚拟资料集字段信息
	private static List<Map<String,Object>> listCatalog = new ArrayList<Map<String,Object>>();//资料集
	private static String space = Configs.get("Database.choose") ;//业务库种类
	public static void setListInvented(List<Map<String,Object>> lists) {
		listInvented = lists;
	}
	public static List<Map<String,Object>> getListInvented() {
		return listInvented;
	}
	public static void setListInventedAll(List<Map<String,Object>> lists) {
		listInventedAll = lists;
	}
	public static List<Map<String,Object>> getListInventedAll() {
		return listInventedAll;
	}
	public static void setListCatalogAll(List<Map<String,Object>> lists) {
		listCatalogAll = lists;
	}
	public static List<Map<String,Object>> getListCatalogAll() {
		return listCatalogAll;
	}
	public static void setListServiceItem(List<Map<String,Object>> lists) {
		listServiceItem = lists;
	}
	public static List<Map<String,Object>> getListServiceItem() {
		return listServiceItem;
	}
	public static void setListService(List<Map<String,Object>> lists) {
		listService = lists;
	}
	public static List<Map<String,Object>> getListService() {
		return listService;
	}
	public static void setListUser(List<Map<String,Object>> lists) {
		listUser = lists;
	}
	public static List<Map<String,Object>> getListUser() {
		return listUser;
	}
	public static void setListAllRoot(List<Map<String,Object>> lists) {
		listAllRoot = lists;
	}
	public static List<Map<String,Object>> getListAllRoot() {
		return listAllRoot;
	}
	public static void setListInventedItem(List<Map<String,Object>> lists) {
		listInventedItem = lists;
	}
	public static List<Map<String,Object>> getListInventedItem() {
		return listInventedItem;
	}
	public static void setListCatalog(List<Map<String,Object>> lists) {
		listCatalog = lists;
	}
	public static List<Map<String,Object>> getListCatalog() {
		return listCatalog;
	}
	public static String getSpace() {
		return space;
	}
	/*
	 * 查询并设置全部listmap值
	 */
	public static boolean setAll(){
		DBSession db=DataBaseUtil.getHibernateSession();
		try {
			//查询虚拟资料集与接口
			Query qy=db.createSQLQuery("SELECT 1 as count,a.service_id,a.servicecode,b.catalogen,b.invented_catalog_id "
					+ " FROM share_service a,invented_catalog b where b.invented_catalog_id in "
					+ " (SELECT rescatalogid from share_rescatalog_detail where type='11' and service_id=a.service_id) order by a.service_id");
			setListInvented(qy.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list());
			//查询虚拟资料集、字段与接口
			Query qy1=db.createSQLQuery("select c.service_id,c.servicecode,c.apply_type,d.catalogen,d.invented_catalog_id,a.comrescatalogid,a.rescatacode,a.rescataen,a.dataclassid,b.name_en,b.name_item,(case when b.name_item=b.name_en then 1 else 0 end) as ifpass,"
					+ " (case when ((SELECT com_data_type_mapping.datetype from com_data_type_mapping where com_data_type_mapping.mydatatype=e.datatype and com_data_type_mapping.databasetype='oracle') is null "
					+ " or (SELECT com_data_type_mapping.datetype from com_data_type_mapping where com_data_type_mapping.mydatatype=e.datatype and com_data_type_mapping.databasetype='oracle')='') then e.datatype else"
					+ " (SELECT com_data_type_mapping.datetype from com_data_type_mapping where com_data_type_mapping.mydatatype=e.datatype and com_data_type_mapping.databasetype='oracle') end) as datetype "
					+ " from com_rescatalog a,com_class_item_rel b,share_service c,invented_catalog d,com_data_item e"
					+ " where a.comrescatalogid=b.rescataid and d.invented_catalog_id in (SELECT rescatalogid from share_rescatalog_detail where type='11' and service_id=c.service_id)"
					+ " and a.comrescatalogid in (SELECT DISTINCT(rescatalogid) from invented_detail where invented_catalog_id=d.invented_catalog_id) and c.apply_type in('00','11')"
					+ " and e.comdataitemid=b.dataitemid order by c.service_id,d.invented_catalog_id,Length(a.dataclassid),length(b.name_en) desc");
			setListInventedAll(qy1.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list());
			//查询普通资料集、字段与接口
			Query qy2=db.createSQLQuery("select c.service_id,c.servicecode,c.apply_type,a.comrescatalogid,a.rescatacode,a.rescataen,a.dataclassid,(select count(1) from com_rescatalog where com_rescatalog.dataclassid=a.dataclassid) as countonly,b.name_en,b.name_item,(case when b.name_item=b.name_en then 1 else 0 end) as ifpass,"
					+ " (case when ((SELECT com_data_type_mapping.datetype from com_data_type_mapping where com_data_type_mapping.mydatatype=e.datatype and com_data_type_mapping.databasetype='oracle') is null "
					+ " or (SELECT com_data_type_mapping.datetype from com_data_type_mapping where com_data_type_mapping.mydatatype=e.datatype and com_data_type_mapping.databasetype='oracle')='') then e.datatype else"
					+ " (SELECT com_data_type_mapping.datetype from com_data_type_mapping where com_data_type_mapping.mydatatype=e.datatype and com_data_type_mapping.databasetype='oracle') end) as datetype  "
					+ " from com_rescatalog a,com_class_item_rel b,share_service c,com_data_item e"
					+ " where a.comrescatalogid=b.rescataid and a.comrescatalogid in (SELECT rescatalogid from share_rescatalog_detail where type='00' and service_id=c.service_id)"
					+ " and c.apply_type in('00','11')"
					+ " and e.comdataitemid=b.dataitemid order by  c.service_id,a.comrescatalogid,length(b.name_en) desc");
			setListCatalogAll(qy2.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list());
			//查询接口参数详情
			Query qy3=db.createSQLQuery("select c.service_id,c.servicecode,a.dataitemcode as datacode,(select name_item from com_data_item where comdataitemid=a.data_item) as data_item,b.dataAnalysis,b.usename          "
					+ " from share_service_item a,share_service c,share_item_handle b     "
					+ " where a.handleway=b.item_handle_id and a.service_id=c.service_id order by c.service_id,a.dataitemcode");
			setListServiceItem(qy3.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list());
			//查询服务
			Query qy4=db.createSQLQuery("select * from share_service order by service_id");
			setListService(qy4.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list());
			//查询用户
			Query qy5=db.createSQLQuery("select * from ts_user order by ts_user_id");
			setListUser(qy5.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list());
			//查询服务和资料集权限
			Query qy6=db.createSQLQuery("SELECT al.* from(select (select servicecode from share_service where service_id=a.service_id) as servicecode,a.service_id,(select dataclassid from com_rescatalog where comrescatalogid=a.catalogid) as dataclassid,(select rescataen from com_rescatalog where comrescatalogid=a.catalogid) as rescatacode,b.account from share_service_user a,ts_user b where  a.userid=b.id"
					+ " union select (select servicecode from share_service where service_id=a.service_id) as servicecode,a.service_id,(select dataclassid from com_rescatalog where comrescatalogid=a.catalogid) as dataclassid,(select rescataen from com_rescatalog where comrescatalogid=a.catalogid) as rescatacode,b.account from share_service_role a,ts_user b where  a.roleid in (select roleid from ts_userrole where ts_userrole.userid=b.id))al"
					+ " ORDER BY length(al.rescatacode) desc");
			setListAllRoot(qy6.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list());
			//查询虚拟资料集的elements3
			Query qy7=db.createSQLQuery("SELECT * from invented_detail ORDER BY invented_catalog_id,rescatalogid,dataitemcode");
			setListInventedItem(qy7.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list());
			//查询普通资料集
			Query qy8=db.createSQLQuery("select * from com_rescatalog ORDER BY Length(dataclassid)");
			setListCatalog(qy8.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list());
		} catch (Exception e) {
			// TODO: handle exception
			e.printStackTrace();
			return false;
		}
		return true;
	}
}
