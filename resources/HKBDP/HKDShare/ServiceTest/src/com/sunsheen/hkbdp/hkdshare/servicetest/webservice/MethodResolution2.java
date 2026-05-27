package com.sunsheen.hkbdp.hkdshare.servicetest.webservice;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;


import com.sunsheen.hkbdp.hkdshare.serviceconfig.serviceAnalysis.ServiceAnalysis;
//方法解析
public class MethodResolution2 {
	//静态变量（sql）
	public static String sql;
	public MethodResolution2(Map map,List<Map<String,Object>> listType){
		//System.out.println("-----------------------"+map);
		if(map.get("isMore").equals("T")){
			getMoreSql(map,listType);
		}else{
			getSql(map,listType);
		}
	}
	//根据条件组装成sql
	public static String getSql(Map map,List<Map<String,Object>> listType){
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
		String[]  keys = null;
		if(map.get("keys")!=null&&map.get("keys")!=""){
			keys=map.get("keys").toString().split(",");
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
			List<Map<String,Object>> methods1 = TheNewWebService.getListServiceItem();
			List<Map<String,Object>> methods = new ArrayList<Map<String,Object>>();
			for(int i = 0 ; i < methods1.size() ; i++){
				Map<String,Object> maps = methods1.get(i);
				if(map.get("sid").toString().equals(maps.get("servicecode")) || map.get("sid").toString().equals(maps.get("service_id"))){//满足条件
					for(int j = 0 ; j < keys.length ; j++){
						if(keys[j].equals(maps.get("datacode"))){
							methods.add(maps);
						}
					}
				}
			}
			List<Map<String,Object>> ClassList1=TheNewWebService.getListCatalog();
			List<Map<String,Object>> ClassList = new ArrayList<Map<String,Object>>();
			for(int i = 0 ; i < ClassList1.size() ; i++){
				Map<String,Object> maps = ClassList1.get(i);
				for(int j = 0 ; j < temp.length ; j++){
					if(temp[j].equals(maps.get("comrescatalogid"))){
						ClassList.add(maps);
					}
				}
			}
			List<Map<String,Object>> ItemsEns1 = listType;
			List<Map<String,Object>> ItemsEns = new ArrayList<Map<String,Object>>();
			if(ClassList.size()>1){//虚拟资料集
				for(int i = 0 ; i < ItemsEns1.size() ;i++){
					Map<String,Object> maps = ItemsEns1.get(i);
					if(i==ItemsEns1.size()-1){
						Map<String,Object> map2 = new HashMap<String,Object>();
						map2.put("name_en", maps.get("name_en"));
						map2.put("name_item", maps.get("dataclassid")+"."+maps.get("name_item"));
						ItemsEns.add(map2);
						break;
					}
					for(int j = ItemsEns1.size()-1 ; j > i ; j--){
						if(ItemsEns1.get(i).get("name_item").toString().equals(ItemsEns1.get(j).get("name_item"))){//确定字段是否为主表
							Map<String,Object> map2 = new HashMap<String,Object>();
							map2.put("name_en", maps.get("name_en"));
							map2.put("name_item", ClassList.get(0).get("dataclassid")+"."+maps.get("name_item"));
							ItemsEns.add(map2);
							break;
						}
						else if(j==i+1){//不是重复字段
							Map<String,Object> map2 = new HashMap<String,Object>();
							map2.put("name_en", maps.get("name_en"));
							map2.put("name_item", maps.get("dataclassid")+"."+maps.get("name_item"));
							ItemsEns.add(map2);
						}
					}
				}
			}
			else{//普通资料集
				ItemsEns=ItemsEns1;
			}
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
				map1.put("dataAnalysis", methods.get(i).get("dataAnalysis"));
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
		Map<String,Object> ret = sa.analysisControl(list,listType);
		if(!"1".equals(ret.get("retcode"))){
			sql=null;
		}
		else{
			sql=ret.get("retmsg").toString();
		}
		return sql;
	}
	//根据条件组装成多数据集的sql
		public static String getMoreSql(Map map,List<Map<String,Object>> listType){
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
				List<Map<String,Object>> methods = new ArrayList<Map<String,Object>>();
				List<Map<String,Object>> listDataService = TheNewManyService.getListDataService();
				for(int i = 0 ; i < listDataService.size() ; i++){
					Map<String,Object> maps = listDataService.get(i);
					if(map.get("sid").equals(maps.get("servicecode")) || map.get("sid").equals(maps.get("service_id"))){//满足条件
						for(int j = 0 ; j < keys.length ;j++){
							if(keys[j].equals(maps.get("dataitemcode"))){
								methods.add(maps);
							}
						}
					}
				}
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
				List<Map<String,Object>> list22=TheNewManyService.getListCatalog2();
				String result = "";
				String comrescatalogid = "";
				for(int i = 0 ; i < list22.size() ; i++){
					Map<String,Object> maps = list22.get(i);
					if(map.get("sid").equals(maps.get("service_id")) || map.get("sid").equals(maps.get("servicecode"))){//满足条件
						comrescatalogid = maps.get("catalog").toString();
						//拼接几个参数
						for (int j = 0; j < dataCodes.length; j++) {//英文名等于list中的英文名，则进行字段的拼装
							if(dataCodes[j].equals(maps.get("rescataen"))){
								for(int m = 0 ; m < elements.length ; m++){//判断字段
									if(elements[m].toUpperCase().equals(maps.get("dataitemcode").toString().toUpperCase())){//满足条件
										result=result+","+maps.get("datacode")+" as "+maps.get("dataitemcode");
									}
								}
							}
						}
						if((i < list22.size()-1 && !comrescatalogid.equals(list22.get(i+1).get("catalog"))) || i == list22.size()-1){//最后一个进行拼接
							HashMap<String,Object> maplist2 = new HashMap<String,Object>();
							maplist2.put("result", result.substring(1));
							maplist2.put("catalog", maps.get("catalog"));
							list2.add(maplist2);
						}
					}
				}
				list2=changeOrder(list2);
			}
			if(map.get("dataCode3")!=null && !"".equals(map.get("dataCode3"))){//有虚拟资料集
				List<Map<String,Object>> list33=TheNewManyService.getHaveInvented();
				List<Map<String,Object>> list3=new ArrayList<Map<String,Object>>();
				for(int i = 0 ; i < list33.size() ; i++){
					Map<String,Object> maps = list33.get(i);
					if(map.get("sid").equals(maps.get("service_id"))){
						list3.add(maps);
					}
				}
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
					List<Map<String,Object>> listResult1=TheNewManyService.getCatalog3();
					String result1 = "";
					String comrescatalogid = "";
					ArrayList<HashMap<String,Object>> listResult=new ArrayList<HashMap<String,Object>>();
					for(int j = 0 ; j < listResult1.size() ; j++){
						Map<String,Object> maps = listResult1.get(j);
						if(map.get("sid").equals(maps.get("service_id")) || map.get("sid").equals(maps.get("servicecode"))){//满足条件
							comrescatalogid = maps.get("catalog").toString();
							//拼接几个参数
							for (int p = 0; p < dataCode2.length; p++) {//英文名等于list中的英文名，则进行字段的拼装
								if(dataCode2[p].equals(maps.get("rescataen"))){
									for(int m = 0 ; m < elements.length ; m++){//判断字段
										if(elements[m].toUpperCase().equals(maps.get("dataitemcode").toString().toUpperCase())){//满足条件
											result1=result1+","+maps.get("datacode")+" as "+maps.get("dataitemcode");
										}
									}
								}
							}
							if((j < listResult1.size()-1 && !comrescatalogid.equals(listResult1.get(j+1).get("catalog"))) || j == listResult1.size()-1){//最后一个进行拼接
								HashMap<String,Object> maplist2 = new HashMap<String,Object>();
								maplist2.put("result", result1.substring(1));
								maplist2.put("catalog", maps.get("catalog"));
								list3.add(maplist2);
							}
						}
					}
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
			Map<String,Object> ret=sa.analysisManyControl(list1,list2,listType);
			if(!"1".equals(ret.get("retcode"))){
				sql=null;
			}
			else{
				sql=ret.get("retmsg").toString();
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
