package com.sunsheen.hkbdp.hkdshare.servicetest.webservice;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.hibernate.Query;
import org.hibernate.transform.Transformers;

import com.sunsheen.hkbdp.hkdshare.serviceconfig.serviceAnalysis.ServiceAnalysis;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;
//方法解析
public class MethodResolution {
	//静态变量（sql）
	public static String sql;
	public MethodResolution(Map map,List<Map<String,Object>> listType){
		//System.out.println("-----------------------"+map);
		if(map.get("isMore").equals("T")){
			getMoreSql(map,listType);
		}else{
			getSql(map,listType);
		}
	}
	//根据条件组装成sql
	public static String getSql(Map map,List<Map<String,Object>> listType){
		DBSession ss=DataBaseUtil.getHibernateSession();
		ArrayList<HashMap<String,Object>> list=new ArrayList<HashMap<String,Object>>();
		HashMap map1=new HashMap();
		//解析字段效果如:( select text,code )
		map1.put("data", map.get("elements2"));
		map1.put("data_item", "");
		map1.put("usename", "analysisElements");
		map1.put("dataAnalysis", "01");
		list.add(map1);
		//解析表 效果如( from ts_model )
		map1=new HashMap();
		map1.put("data",map.get("dataCode"));
		map1.put("data_item", "");
		map1.put("usename", "analysisDatacodes");
		map1.put("dataAnalysis", "02");
		list.add(map1);
		//判断服务类型是否是统计
		if(map.get("apply_type")!=null&&map.get("apply_type").equals("11")){
			//System.out.println(">>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>"+map.get("apply_type"));
			//解析group by 
			map1=new HashMap();
			map1.put("data",map.get("elements"));
			map1.put("data_item", "");
			map1.put("usename", "analysisGroupBy");
			map1.put("dataAnalysis", "04");
			list.add(map1);
		}
		//解析where 条件或者having 或者orderBy 或者groupBy
		int countonly = 0;
		if(map.get("keys")!=null&&map.get("keys")!=""){
			String[]  keys=map.get("keys").toString().split(",");
			String itemCodes="'";
			for(int i=0;i<keys.length;i++){
				if(itemCodes.equals("'")){
					itemCodes=itemCodes+keys[i]+"'";
				}else{
					itemCodes+=",'"+keys[i]+"'";
				}
			}
			map.put("itemcodes", itemCodes);
			String cid = null;//拼装资料集ID用以查询IN
			StringBuffer sb = new StringBuffer();
			String[] temp = map.get("cid").toString().split(",");
			for (int i = 0; i < temp.length; i++) {
			if (!"".equals(temp[i]) && temp[i] != null)
			  sb.append("'"+temp[i] + "',");
			}
			String result = sb.toString();
			String tp = result.substring(result.length() - 1, result.length());
			if (",".equals(tp))
				cid =result.substring(0, result.length() - 1);
			else
				cid =  result;
			//List<Map<String,Object>> methods=ss.createDySQLQuery("OnlyShareDo.selectMethods", map).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
			String selectMethodsSql = "select a.dataitemcode as datacode, (select name_item from com_data_item where comdataitemid=a.data_item) as data_item,"+
					" b.dataAnalysis, b.usename from share_service_item a, share_service c, share_item_handle b where"+
					" a.handleway=b.item_handle_id and a.service_id=c.service_id and (c.service_id='"+map.get("sid").toString()+"' or c.servicecode='"+
					map.get("sid").toString()+"')  and a.dataitemcode in ("+map.get("itemcodes").toString()+")";
			List<Map<String,Object>> methods = (List<Map<String,Object>>)ss.createSQLQuery(selectMethodsSql).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
			
			Query qy1=ss.createSQLQuery("select dataclassid from com_rescatalog where comrescatalogid in ("+cid+") ORDER BY Length(dataclassid)");
			List<Map<String,Object>> ClassList=qy1.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
			Query qy = null;
			if(ClassList.size()>1){//虚拟资料集
				qy=ss.createSQLQuery("select (case when count(name_item)>1 then concat('"+ClassList.get(0).get("dataclassid")+"','.',name_item) else concat(com_rescatalog.dataclassid,'.',name_item) end) as name_item, name_en,(case when name_item=name_en then 1 else 0 end) as ifpass from com_class_item_rel,com_rescatalog where rescataid in ("+cid+") "
						+ "and rescataid=comrescatalogid group by name_item ORDER BY Length(name_en) desc");
			}
			else{//普通资料集
				qy=ss.createSQLQuery("select DISTINCT(name_item), name_en,(case when name_item=name_en then 1 else 0 end) as ifpass from com_class_item_rel where rescataid in ("+cid+") ORDER BY Length(name_en) desc");
			}
			List<Map<String,Object>> ItemsEns=qy.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
			for(int i=0;i<methods.size();i++){
				map1=new HashMap();
				map1.put("data", map.get(methods.get(i).get("datacode")).toString());
				String temp3 = "";
				int count = 0;//记录替换了多少个
				Integer[] arr = new Integer[10];//去除已替换的
				List<Integer> listArr = Arrays.asList(arr);
				for(int j = 0 ; j < ItemsEns.size() ; j++){//判断是否英文名和字段名不一样，是则进行替换参数内容
					String name_en = ItemsEns.get(j).get("name_en").toString().toUpperCase();
					String name_item = ItemsEns.get(j).get("name_item").toString().toUpperCase();
					if(map1.get("data").toString().toUpperCase().contains(";")){//针对多条件里虚拟资料集
						String[] temp2 = map1.get("data").toString().split(";");
						for(int m = 0 ; m < temp2.length ; m++){
							if(temp2[m].contains(".") && !temp2[m].substring(temp2[m].indexOf(".")-1,temp2[m].indexOf(".")).matches("[0-9]{1,}")){
							}
							else if(temp2[m].toUpperCase().contains(name_en) && !listArr.contains(m)){
								String tem = replaceStringP(temp2[m],name_en,name_item);//进行替换
								temp3 = temp3+";"+tem;
								arr[count] = m;
								count++;
							}
						}
						if(count==temp2.length){//最后一个值结束
							map1.put("data",temp3.substring(1));
						}
					}
					else if(map1.get("data").toString().toUpperCase().contains(name_en)){
						map1.put("data",replaceStringP(map1.get("data").toString(),name_en,name_item));
						break;
					}
				}
				if("RESCATALOGID".equals((methods.get(i).get("datacode")).toString().toUpperCase())){//多个资料集用一个表且想查询其中某些资料集
					if(map.get("countonly")!=null && !"".equals(map.get("countonly"))){
						if(Integer.parseInt(map.get("countonly").toString())>1){//物理表存在的个数大于1
							countonly++;
							map1.put("data_item", "RESCATALOGID");
						}
						else{
							continue;
						}
					}
					else{//错选参数
						continue;
					}
				}
				else{
					map1.put("data_item", methods.get(i).get("data_item"));
				}
			    map1.put("usename", methods.get(i).get("usename"));
				map1.put("dataAnalysis", methods.get(i).get("dataanalysis"));
				list.add(map1);
			}
		}
		//单资料集是否存在多个资料集共用一个物理表
		if(map.get("countonly")!=null && !"".equals(map.get("countonly")) && countonly==0){
			if(Integer.parseInt(map.get("countonly").toString())>1){//物理表存在的个数大于1
				map1=new HashMap();
				map1.put("data",map.get("rescatacode"));
				map1.put("data_item", "RESCATALOGID");
				map1.put("usename", "analysisEqual");
				map1.put("dataAnalysis", "03");
				list.add(map1);
			}
		}
		ServiceAnalysis sa=new ServiceAnalysis();
		String analysisCode=(String) sa.analysisControl(list,listType).get("retcode");
		if(!"1".equals(analysisCode)){
			sql=null;
		}
		else{
			sql=(String) sa.analysisControl(list,listType).get("retmsg");
		}
		return sql;
	}
	//根据条件组装成多数据集的sql
		public static String getMoreSql(Map map,List<Map<String,Object>> listType){
			DBSession ss=DataBaseUtil.getHibernateSession();
			//前台获取的输入数据的解析(list1)
			ArrayList<HashMap<String,Object>> list1=new ArrayList<HashMap<String,Object>>();
			HashMap map1=new HashMap();
			//解析表 效果如( from ts_model )
			map1.put("data",map.get("dataCode"));
			map1.put("data_item", "");
			map1.put("usename", "analysisDatacodes");
			map1.put("dataAnalysis", "02");
			list1.add(map1);
			//判断服务类型是否是统计
			//System.out.println(">>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>"+map.get("apply_type"));
			if(map.get("apply_type")!=null&&map.get("apply_type").equals("11")){//统计，去除统计字段！！！
				StringBuffer sb = new StringBuffer();
				String[] temp = map.get("elements").toString().split(",");
				String[] temp1 = map.get("statEles").toString().split(",");
				for (int i = 0; i < temp.length; i++) {
					for(int j = 0; j < temp1.length; j++){
						if (temp[i] != null && temp1[j].substring(temp1[j].indexOf("_")+1).toUpperCase().equals(temp[i].toUpperCase())){//如果字段相等
							break;
						}
						else if(j==temp1.length-1){
							sb.append(temp[i] + ",");
						}
					}
				
				}
				String result = sb.toString();
				String tp = result.substring(result.length() - 1, result.length());
				if (",".equals(tp))
					result =result.substring(0, result.length() - 1);
				else
					result =  result;
				//解析group by 
				map1=new HashMap();
				map1.put("data",result);
				map1.put("data_item", "");
				map1.put("usename", "analysisGroupBy");
				map1.put("dataAnalysis", "04");
				list1.add(map1);
				//解析字段效果如:( select text,code )
				map1=new HashMap();
				map1.put("data", result);
				map1.put("data_item", "");
				map1.put("usename", "analysisElements");
				map1.put("dataAnalysis", "01");
				list1.add(map1);
			}
			else{
				map1=new HashMap();
				map1.put("data", map.get("elements"));
				map1.put("data_item", "");
				map1.put("usename", "analysisElements");
				map1.put("dataAnalysis", "01");
				list1.add(map1);
			}
			//解析where 条件或者having 或者orderBy 或者groupBy      keys表示的参数字段即url拼接的参数等号前面的字段（字符串）
			if(map.get("keys")!=null&&map.get("keys")!=""){
				String[]  keys=map.get("keys").toString().split(",");
				String itemCodes="'";
				for(int i=0;i<keys.length;i++){
					if(itemCodes.equals("'")){
						itemCodes=itemCodes+keys[i]+"'";
					}else{
						itemCodes+=",'"+keys[i]+"'";
					}
				}
				//System.out.println("itemcodes-----------------"+itemCodes);
				map.put("itemcodes", itemCodes);
				List<Map<String,Object>> methods=ss.createDySQLQuery("OnlyShareDo.selectManyMethods", map).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
				for(int i=0;i<methods.size();i++){
					map1=new HashMap();
					map1.put("data", map.get(methods.get(i).get("datacode")));
					map1.put("data_item", methods.get(i).get("data_item"));
				    map1.put("usename", methods.get(i).get("usename"));
					map1.put("dataAnalysis", methods.get(i).get("dataanalysis"));
					map1.put("detail_id", methods.get(i).get("detail_id"));
					list1.add(map1);
				}
			}
			//虚拟表映射关系(list2)
			Map<String, Object> dataMap=new HashMap<String, Object>();
			String[] elements=map.get("elements").toString().split(",");
			String eles="'";
			for(int i=0;i<elements.length;i++){
				if(eles.equals("'")){
					eles=eles+elements[i]+"'";
				}else{
					eles+=",'"+elements[i]+"'";
				}
			}
			ArrayList<HashMap<String,Object>> list2 = new ArrayList<HashMap<String,Object>>();
			if(map.get("dataCode")!=null && !"".equals(map.get("dataCode"))){//有非虚拟资料集
				String[] dataCodes=map.get("dataCode").toString().replaceAll("\"", "").split(",");
				String dcs="'";
				for(int i=0;i<dataCodes.length;i++){
					if(dcs.equals("'")){
						dcs=dcs+dataCodes[i]+"'";
					}else{
						dcs+=",'"+dataCodes[i]+"'";
					}
				}
				dataMap.put("dcs", dcs);//资料集英文名
				dataMap.put("eles", eles);//虚拟字段
				dataMap.put("sid", map.get("sid"));//服务ID
				list2=(ArrayList<HashMap<String, Object>>) ss.createDySQLQuery("MoreShareDo.selectList2", dataMap).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
				list2=changeOrder(list2);
			}
			if(map.get("dataCode3")!=null && !"".equals(map.get("dataCode3"))){//有虚拟资料集
				Query qy1=ss.createSQLQuery("SELECT a.catalogen as dataCode,"
						+ "(SELECT GROUP_CONCAT(DISTINCT(rescataen)) from com_rescatalog where comrescatalogid in (SELECT DISTINCT(rescatalogid) from invented_detail where invented_detail.invented_catalog_id=a.invented_catalog_id) ORDER BY length(rescataen)) as dataCode2,"
						+ "(SELECT GROUP_CONCAT(dataclassid,'.',dataitemcode)  from invented_detail,com_rescatalog where invented_detail.invented_catalog_id=a.invented_catalog_id and rescatalogid=comrescatalogid ORDER BY length(rescataen), invented_rel_id) as elements2,"
						+ "a.invented_catalog_id as cids,c.service_id,c.apply_type,GROUP_CONCAT(distinct d.dataitemcode) as elements,'11' as types FROM invented_catalog a,share_service_data b,share_service c,share_data_detail d WHERE a.invented_catalog_id = b.rescatalogid and b.service_catalog_id=c.service_catalog_id and c.service_catalog_id=d.service_catalog_id AND b.catalogtype='11' and  c.service_id=? group by a.catalogen");
				qy1.setString(0, map.get("sid").toString());
				List list3=qy1.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
				for(int i = 0 ; i < list3.size() ; i++){//查询拼装语句
					Map map3 = (Map) list3.get(i);
					HashMap<String,Object> mapResult = new HashMap<String,Object> ();
					String catalog="";
					String result="";
					String joinon=map3.get("elements2").toString();
					String[] dataCode2=map3.get("dataCode2").toString().split(",");
					String res="'";
					for(int j=0;j<dataCode2.length;j++){
						if(res.equals("'")){
							res=res+dataCode2[j]+"'";
						}else{
							res+=",'"+dataCode2[j]+"'";
						}
					}
					map3.put("dataCode2", res);
					map3.put("eles", eles);
					ArrayList<HashMap<String,Object>> listResult=(ArrayList<HashMap<String, Object>>) ss.createDySQLQuery("MoreShareDo.selectList3", map3).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
					if(listResult.size()>0){//存在数据
						for(int m = 0 ; m < listResult.size() ; m++){
							Map<String,Object> mapResult2 = listResult.get(m);
							catalog=catalog+" LEFT JOIN "+mapResult2.get("catalog");
							if(m==0){
								result=result+","+mapResult2.get("result");
							}
							else if(m>0){
								String[] temp1=mapResult2.get("result").toString().split(",");
								for(int j=0;j<temp1.length;j++){
									if(!joinon.contains(temp1[j].substring(0, temp1[j].indexOf(" as")))){
										result=result+","+temp1[j];
									}
								}
							}
						}
						catalog=catalog.substring(11);
						StringBuffer sb = new StringBuffer();
						String[] temp = joinon.split(",");
						for (int p = 0; p < temp.length/2; p++) {
						if (!"".equals(temp[p]) && temp[p] != null)
						  sb.append(temp[p] + "=" + temp[p+temp.length/2] + " and ");
						}
						String results = sb.toString().substring(0,sb.toString().length()-4);
						mapResult.put("catalog", catalog+" ON "+results);
						mapResult.put("result", result.substring(1));
						list2.add(mapResult);
					}
				}
			}
			
			//拼接参数
			ServiceAnalysis sa=new ServiceAnalysis();
			String analysisCode=(String) sa.analysisManyControl(list1,list2,listType).get("retcode");
			if(!"1".equals(analysisCode)){
				sql=null;
			}
			else{
				sql=(String) sa.analysisManyControl(list1,list2,listType).get("retmsg");
			}
			return sql;
		}
		//调整拼装的字段顺序以达到union时可以对应起来
		private static ArrayList<HashMap<String,Object>> changeOrder(ArrayList<HashMap<String,Object>> dataList){
			//标准顺序
			String[] bz={};
			if(dataList.get(0).get("result")!=null&&!dataList.get(0).get("result").equals("")){
				bz=dataList.get(0).get("result").toString().split(",");
			}
			//System.out.println("1-------------------"+dataList.get(0).get("result"));
			for(int i=1;i<dataList.size();i++){
				//待转换
				String[] dzh={};
				String tempStr="";
				if(dataList.get(i).get("result")!=null&&!dataList.get(i).get("result").equals("")){
						dzh=dataList.get(i).get("result").toString().split(",");
				}
				for(int k=0;k<bz.length;k++){
					for(int j=0;j<dzh.length;j++){
						if(dzh[j].indexOf(bz[k].split("as")[1].trim())>=0){
							if(tempStr.equals("")){
								tempStr=dzh[j];
							}else{
								tempStr+=","+dzh[j];
							}
						}
					}
				}
				dataList.get(i).put("result", tempStr);
				//System.out.println("2-------------------------"+tempStr);
			}
			return dataList;
		}
		public static String replaceStringP(String source, String oldstring,   
				   String newstring){   
				Matcher m = Pattern.compile(oldstring, Pattern.CASE_INSENSITIVE).matcher(source);   
				String result=m.replaceAll(newstring); 
				return result; 
		}   

}
