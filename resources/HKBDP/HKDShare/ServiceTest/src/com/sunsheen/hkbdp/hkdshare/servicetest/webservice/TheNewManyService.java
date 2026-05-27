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

@Name("com.sunsheen.cn.meteobasicbd.webservice.TheNewManyService")
public class TheNewManyService {
	private static List<Map<String,Object>> listInvented = new ArrayList<Map<String,Object>>();//虚拟资料集与接口
	private static List<Map<String,Object>> listCatalogService = new ArrayList<Map<String,Object>>();//普通资料集与接口
	private static List<Map<String,Object>> listDataService = new ArrayList<Map<String,Object>>();//参数与接口
	private static List<Map<String,Object>> listCatalog2 = new ArrayList<Map<String,Object>>();//多数据集字段
	private static List<Map<String,Object>> listHaveInvented = new ArrayList<Map<String,Object>>();//有虚拟资料集
	private static List<Map<String,Object>> listCatalog3 = new ArrayList<Map<String,Object>>();//多数据集字段
	public static void setListInvented(List<Map<String,Object>> lists) {
		listInvented = lists;
	}
	public static List<Map<String,Object>> getListInvented() {
		return listInvented;
	}
	public static void setListCatalogService(List<Map<String,Object>> lists) {
		listCatalogService = lists;
	}
	public static List<Map<String,Object>> getListCatalogService() {
		return listCatalogService;
	}
	public static void setListDataService(List<Map<String,Object>> lists) {
		listDataService = lists;
	}
	public static List<Map<String,Object>> getListDataService() {
		return listDataService;
	}
	public static void setListCatalog2(List<Map<String,Object>> lists) {
		listCatalog2 = lists;
	}
	public static List<Map<String,Object>> getListCatalog2() {
		return listCatalog2;
	}
	public static void setListHaveInvented(List<Map<String,Object>> lists) {
		listHaveInvented = lists;
	}
	public static List<Map<String,Object>> getHaveInvented() {
		return listHaveInvented;
	}
	public static void setListCatalog3(List<Map<String,Object>> lists) {
		listCatalog3 = lists;
	}
	public static List<Map<String,Object>> getCatalog3() {
		return listCatalog3;
	}
	/*
	 * 查询并设置全部listmap值
	 */
	public static boolean setAll(){
		DBSession db=DataBaseUtil.getHibernateSession();
		try {
			//查询虚拟资料集与接口
			Query qy=db.createSQLQuery("SELECT GROUP_CONCAT(DISTINCT(a.catalogen)) as dataCode3,GROUP_CONCAT(DISTINCT(e.rescataen)) as dataCode2,"
					+ " a.invented_catalog_id as cids,c.service_id,c.servicecode,c.apply_type,GROUP_CONCAT(distinct d.dataitemcode) as elements,'11' as types"
					+ " FROM invented_catalog a,share_service_data b,share_service c,share_data_detail d,com_rescatalog e WHERE a.invented_catalog_id = b.rescatalogid and b.service_catalog_id=c.service_catalog_id and c.service_catalog_id=d.service_catalog_id AND b.catalogtype='11' AND e.comrescatalogid in (SELECT DISTINCT(rescatalogid) from invented_detail where invented_detail.invented_catalog_id=a.invented_catalog_id) group by c.service_id ORDER BY length(rescataen)");
			setListInvented(qy.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list());
			//查询普通资料集与接口
			Query qy1=db.createSQLQuery("SELECT GROUP_CONCAT(distinct a.rescataen) as dataCode,group_concat(distinct a.comrescatalogid) as cids,c.service_id,c.servicecode,c.apply_type,GROUP_CONCAT(distinct d.dataitemcode) as elements,'00' as types"
					+ " FROM com_rescatalog a,share_service_data b,share_service c,share_data_detail d WHERE a.comrescatalogid = b.rescatalogid and b.service_catalog_id=c.service_catalog_id and c.service_catalog_id=d.service_catalog_id AND b.catalogtype='00' group by c.service_id");
			setListCatalogService(qy1.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list());
			//查询参数与接口
			Query qy2=db.createSQLQuery("select a.dataitemcode as datacode,(select dataitemcode from share_data_detail where data_detail_id=a.data_item) as data_item,"
					+ " a.data_item as detail_id,c.servicecode,c.service_id,a.dataitemcode,b.dataAnalysis,b.usename"
					+ " from share_service_item a,share_service c,share_item_handle b where a.handleway=b.item_handle_id and a.service_id=c.service_id");
			setListDataService(qy2.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list());
			//查询多数据集字段
			Query qy3=db.createSQLQuery("SELECT d.dataclassid as catalog,a.datacode,b.data_detail_id,b.dataitemcode,d.rescataen,c.service_id,c.servicecode"
					+ " from share_service_data a,share_data_detail b,share_service c,com_rescatalog d"
					+ " where b.datarelid like concat('%',a.service_data_id,'%') and a.rescatalogid=d.comrescatalogid and b.service_catalog_id=c.service_catalog_id"
					+ " AND a.service_catalog_id=c.service_catalog_id and a.catalogtype='00' order by d.dataclassid,a.datacode");
			setListCatalog2(qy3.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list());
			//查询有虚拟资料集
			Query qy4=db.createSQLQuery("SELECT a.catalogen as dataCode,"
					+ " (SELECT GROUP_CONCAT(DISTINCT(rescataen)) from com_rescatalog where comrescatalogid in (SELECT DISTINCT(rescatalogid) from invented_detail where invented_detail.invented_catalog_id=a.invented_catalog_id) ORDER BY length(rescataen)) as dataCode2,"
					+ " (SELECT GROUP_CONCAT(dataclassid,'.',dataitemcode)  from invented_detail,com_rescatalog where invented_detail.invented_catalog_id=a.invented_catalog_id and rescatalogid=comrescatalogid ORDER BY length(rescataen), invented_rel_id) as elements2,"
					+ " a.invented_catalog_id as cids,c.service_id,c.apply_type,GROUP_CONCAT(distinct d.dataitemcode) as elements,'11' as types FROM invented_catalog a,share_service_data b,share_service c,share_data_detail d WHERE a.invented_catalog_id = b.rescatalogid"
					+ " and b.service_catalog_id=c.service_catalog_id and c.service_catalog_id=d.service_catalog_id AND b.catalogtype='11' group by a.catalogen");
			setListHaveInvented(qy4.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list());
			//查询多数据集字段
			Query qy5=db.createSQLQuery("SELECT d.dataclassid catalog,e.name_item,b.dataitemcode,d.rescataen"
					+ " FROM share_service_data a,share_data_detail b,share_service c,com_rescatalog d,com_class_item_rel e"
					+ " WHERE e.rescataid=d.comrescatalogid and e.name_item=a.datacode AND b.datarelid LIKE concat('%', a.service_data_id, '%')"
					+ " AND b.service_catalog_id = c.service_catalog_id AND a.service_catalog_id = c.service_catalog_id and a.catalogtype='11'"
					+ " ORDER BY length(d.dataclassid)");
			setListCatalog3(qy5.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list());
		} catch (Exception e) {
			// TODO: handle exception
			e.printStackTrace();
			return false;
		}
		return true;
	}
}
