package com.sunsheen.hkbdp.hkdshare.servicetest.webservice.call;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.hibernate.Query;
import org.hibernate.transform.Transformers;

import net.sf.json.JSONObject;

import com.sunsheen.hkbdp.hkdshare.serviceconfig.serviceAnalysis.DataTypeTo;
import com.sunsheen.hkbdp.hkdshare.servicetest.webservice.MethodResolution;
import com.sunsheen.hkbdp.hkdshare.servicetest.webservice.TheNewIUDService;
import com.sunsheen.hkbdp.hkdshare.servicetest.webservice.TheNewManyService;
import com.sunsheen.hkbdp.hkdshare.servicetest.webservice.TheNewWebService;
import com.sunsheen.jfids.system.config.Configs;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.system.servlet.Servlet;
import com.sunsheen.jfids.util.CommonUtil;
import com.sunsheen.jfids.util.DataBaseUtil;



//@Servlet(value="/data/webservice.svt" ,anonymous=true)
//@SuppressWarnings("serial")
public class WebServiceCallServlet2  extends HttpServlet{
	protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		DataTypeTo too = new DataTypeTo();
		response.setContentType("text/html;charset=utf-8");
		String ip=request.getServerName();//如localhost,127.0.0.1
		String port=request.getServerPort()+"";
		String pname=request.getContextPath();
		String url="http://"+ip+":"+port+pname;	
		//System.out.println("url---------------------------------"+url);
		String urlQuery=request.getQueryString();
		Map<String,Object> returnMap = new HashMap();
		if(urlQuery==null || "".equals(urlQuery) || "isRest=T&".equals(urlQuery)){//post提交
			 Map properties = request.getParameterMap();
			    // 返回值Map
			    Iterator entries = properties.entrySet().iterator();
			    Map.Entry entry;
			    String name = "";
			    String value = "";
			    while (entries.hasNext()) {
			        entry = (Map.Entry) entries.next();
			        name = (String) entry.getKey();
			        Object valueObj = entry.getValue();
			        if(null == valueObj){
			            value = "";
			        }else if(valueObj instanceof String[]){
			            String[] values = (String[])valueObj;
			            for(int i=0;i<values.length;i++){
			                value = values[i] + ",";
			            }
			            value = value.substring(0, value.length()-1);
			        }else{
			            value = valueObj.toString();
			        }
			        returnMap.put(name, value);
			    }
		}
		//判断是否是Rest接口调用
		String isRest="F";
		//判断是否是多数据集
		String isMore="F";
		if(request.getParameter("isRest")!=null&&request.getParameter("isRest")!=""){
			isRest=request.getParameter("isRest");
		}
		if(request.getParameter("isMore")!=null&&request.getParameter("isMore")!=""){
			isMore=request.getParameter("isMore");
		}
		//判断是否是服务测试
		String isTest="F";
		String elements=request.getParameter("elements");
		String xx=request.getParameter("manyCodes");
		String dataCode=request.getParameter("dataCode");
		String dataFormat=request.getParameter("dataFormat");
		String orderBy=request.getParameter("orderBy");
		String rowCount=request.getParameter("rowCount");
		String dbType=Configs.get("Database.choose");
		//参数字段以逗号隔开
		String keys=request.getParameter("keys");
		//服务id
		String sid=request.getParameter("sid");
		//资料集code
		String cid=request.getParameter("cid");
		//System.out.println("sid===="+sid+"--------------cid===="+cid);
		Map m=new HashMap();
		Date startDate = new Date();
		long startTime = System.currentTimeMillis();//执行SQL开始时间
		m.put("startDate", startDate);
		m.put("startTime", startTime);
		m.put("url", url);
		//返回格式
		m.put("ctType", dataFormat);
		if(request.getParameter("isTest")!=null&&request.getParameter("isTest")!=""){
			isTest=request.getParameter("isTest");
			//m.put("ctType", "array");
		}
		
		//服务id
		m.put("sid", sid);
		//资料集id
		m.put("cid",cid);
		m.put("userip", ip);
		//System.out.println("密码===="+Session.getCurrUser().getPassword());
		//用户
		m.put("uid", request.getParameter("userid"));
		m.put("pwd", request.getParameter("pwd"));
		if(isMore.equals("T")){
			m.put("isMore", "T");
			//获取虚拟表关联的资料集和虚拟表(重命名的字段)
			Map data=getDataCodeByMore(sid,too);
			m.put("dataCode",data.get("dataCode"));
			m.put("dataCode2", data.get("dataCode2"));
			m.put("dataCode3", data.get("dataCode3"));
			m.put("elements", data.get("elements"));
			//服务类型00表示查询、11表示统计、20表示新增、25表示修改、30表示删除（用于判断是否需要group by）
			m.put("apply_type", data.get("apply_type"));
			m.put("cid", data.get("cids"));
			m.put("sid", data.get("service_id"));
		}else{
			m.put("isMore", "F");
			String[] eles=elements.split(",");
			List datas=getDataCode(sid,dataCode,eles,too);
			if(datas.size()<=1){//单数据集
				Map data = (Map) datas.get(0);
				m.put("dataCode",data.get("dataclassid"));
				m.put("apply_type", data.get("apply_type"));
				m.put("elements2", data.get("elements2"));
				m.put("elements", data.get("elements"));
				m.put("cid", data.get("comrescatalogid"));
				m.put("sid", data.get("service_id"));
				m.put("rescatacode", data.get("rescatacode"));
				m.put("countonly", data.get("countonly"));
			}
			else{//虚拟单数据集
				String dataclassid="";
				String dataclassid2="";
				String joinon="";
				String comrescatalogid="";
				String apply_type="";
				String elements2="";
				String elementss="";
				String service_id="";
				String str1="";
				String str2="";
				for(int i = 0 ; i < datas.size() ; i++){
					Map data2 = (Map) datas.get(i);
					if(i==0 && datas!=null && !"".equals(datas) && !"null".equals(datas)){
						apply_type=data2.get("apply_type").toString();
						service_id=data2.get("service_id").toString();
						elements2=elements2+","+data2.get("elements2");
						elementss=elementss+","+data2.get("elements");
					}
					else if (i > 0){//去除重复的字段，只保留主表的
						String[] temp1=null;
						String[] temp2=null;
						String str3=data2.get("elements3")+"";
						try {
							temp1=data2.get("elements").toString().split(",");
							temp2=data2.get("elements2").toString().split(",");
							for(int j=0;j<temp1.length;j++){
								if(!str3.contains(temp1[j])){
									str1=str1+","+temp1[j];
								}
							}
							for(int j=0;j<temp2.length;j++){
								if(!str3.contains(temp2[j].substring(0, temp2[j].indexOf(" as"))) && !elements2.contains(temp2[j].substring(temp2[j].indexOf(" as")+3))){
									str2=str2+","+temp2[j];
								}
							}
						} catch (Exception e) {
							// TODO: handle exception
						}
						
						if(str1.length()>1){
							data2.put("elements", str1.substring(1));
							elementss=elementss+","+data2.get("elements");
						}
						if(str2.length()>1){
							data2.put("elements2", str2.substring(1));
							elements2=elements2+","+data2.get("elements2");
						}
					}
					dataclassid=dataclassid+" LEFT JOIN "+data2.get("dataclassid");
					dataclassid2=dataclassid2+","+data2.get("dataclassid");
					joinon=joinon+","+data2.get("elements3");
					comrescatalogid=comrescatalogid+","+data2.get("comrescatalogid")+"";
				}
				dataclassid=dataclassid.substring(11);
				dataclassid2=dataclassid2.substring(1);
				joinon=joinon.substring(1);//拼接left join on
				StringBuffer sb = new StringBuffer();
				String[] temp = joinon.split(",");
				for (int i = 0; i < temp.length/2; i++) {
				if (!"".equals(temp[i]) && temp[i] != null)
				  sb.append(temp[i] + "=" + temp[i+temp.length/2] + " and ");
				}
				String result = sb.toString().substring(0,sb.toString().length()-4);
				comrescatalogid=comrescatalogid.substring(1);
				elements2=elements2.substring(1);
				elementss=elementss.substring(1);
				m.put("dataCode",dataclassid+" ON "+result);
				m.put("dataCode2",dataclassid2);//检查权限
				m.put("apply_type", apply_type);
				m.put("elements2", elements2);
				m.put("elements", elementss);
				m.put("cid", comrescatalogid);
				m.put("sid", service_id);
			}
		}
		
		//System.out.println("elements--------------------------------------------"+m.get("elements"));
		if(keys!=null && !"".equals(keys)){
			m.put("keys", new String(request.getParameter("keys").getBytes("ISO8859-1"),"UTF-8"));
			//所有的参数字段，并赋值
			String[] zds=keys.split(",");
			for(int i=0;i<zds.length;i++){
				m.put(zds[i], new String(request.getParameter(zds[i]).getBytes("ISO8859-1"),"UTF-8"));
			}
		}else if(urlQuery!=null && !"".equals(urlQuery) && !"isRest=T&".equals(urlQuery)){//get提交
			//url参数键值对
			keys="";
			try {
				String[] keyValues=urlQuery.split("&");
				for(int i=0;i<keyValues.length;i++){
					String[] key_value=keyValues[i].split("=");
					//基础字段不需要再传入解析
					if(key_value.length==2&&"dataFormat,sid,dataCode,userid,pwd,elements,rowCount,isMore".indexOf(key_value[0])<0){
						if(keys.equals("")){
							keys=key_value[0];
						}else{
							keys+=","+key_value[0];
						}
						//放参数字段和值
						m.put(key_value[0],key_value[1]);	
					}
				}
			} catch (Exception e) {
				// TODO: handle exception
			}
			m.put("keys",keys);
		}
		else{//post提交
			keys="";
			for (String key : returnMap.keySet()) {
				 if("dataFormat,sid,dataCode,userid,pwd,elements,rowCount,isMore".indexOf(key)<0){
					 if(keys.equals("")){
							keys=key;
						}else{
							keys+=","+key;
						}
					 m.put(key,returnMap.get(key));
				 }
			 }
			m.put("keys",keys);
		}
		m.put("orderBy", orderBy);
		PrintWriter pw=response.getWriter();
		//sql信息拼装加传递
		List<Map<String,Object>> listType = too.getList();
		String sql=new MethodResolution(m,listType).sql;
		if(sql != null && !"".equals(sql)){
			if(rowCount!=null&&!"".equals(rowCount)){
				if(!dbType.equals("oracle")){
					sql+=" limit "+rowCount;
				}else{
					sql="select * from ("+sql+") where rownum<="+rowCount;
				}
			}
			m.put("sql", sql);
			//是否是服务测试
			m.put("isTest", isTest);
			Map retMap=new HashMap();
			if(isRest.equals("F")){
				WebServiceCall wsc = CommonUtil.getServiceFromScaDomain("wsCallCompositeJ_comwsCall", WebServiceCall.class);
				retMap=wsc.call(m);
			}else{
				retMap=new RestCall().call(m);
			}
			//服务测试返回参数
			if(isTest.equals("T")){
				if(retMap.get("retcode").equals("R000")){
					retMap.put("sql", sql);
					retMap.put("content", retMap.get("content").toString());
					try {
						pw.print(JSONObject.fromObject(retMap));
					} catch (Exception e) {
						// TODO: handle exception
						Map retMap2=new HashMap();
						retMap2.put("content","服务器端异常,请联系管理员！");
						pw.print(JSONObject.fromObject(retMap2));
					}
				}else{
					retMap.put("content",retMap.toString());
					pw.print(JSONObject.fromObject(retMap));
				}
			}else{
				//服务调用成功的返回参数
				if(retMap.get("retcode").equals("R000")){
					pw.print(retMap.get("content").toString());
				}else{
					pw.print(retMap);
				}
			}
		}
		else{
			Map retMap=new HashMap();
			retMap.put("content","参数输入格式有误，若无误请联系管理员修改接口配置！");
			pw.print(JSONObject.fromObject(retMap));
		}
		pw.flush();
		pw.close();
	}
	protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
		doGet(req, resp);
	}
	
	//获取单数据集的资料集表名、服务类型
	public static List getDataCode(String serviceid,String tableEn,String[] eles,DataTypeTo too){
		List<Map<String,Object>> listType = new ArrayList<Map<String,Object>>();
		Map<String,Object> datas = new HashMap<String,Object>();
		/*
		 *查询是否是虚拟资料集 
		 */
		List m=new ArrayList();
		Map m1=new HashMap();
		m1.put("count", 0);
		List<Map<String,Object>> listInvented = TheNewWebService.getListInvented();
		for(int i = 0 ; i < listInvented.size() ; i++){
			Map<String,Object> maps = listInvented.get(i);
			if(serviceid.equals(maps.get("servicecode")) && tableEn.equals(maps.get("catalogen"))){//是虚拟资料集
				m1=maps;
				datas.put("invented_catalog_id",  m1.get("invented_catalog_id"));
				break;
			}
		}
		if(Integer.parseInt(m1.get("count").toString())>0){//是虚拟资料集
			String elements = "";
			String elements2 = "";
			String elements3 = "";
			String comrescatalogid = "";
			List<Map<String,Object>> listCatalog = TheNewWebService.getListInventedAll();
			List<Map<String,Object>> listInventedItme = TheNewWebService.getListInventedItem();
			for(int i = 0 ; i < listCatalog.size() ; i++){
				Map<String,Object> maps = listCatalog.get(i);
				if(m1.get("invented_catalog_id").toString().equals(maps.get("invented_catalog_id")) && serviceid.equals(maps.get("servicecode"))){//满足条件
					comrescatalogid = maps.get("comrescatalogid").toString();
					//拼接elements几个参数
					for (int j = 0; j < eles.length; j++) {//英文名等于list中的英文名，则进行字段的拼装
						if(eles[j].toUpperCase().equals(maps.get("name_en").toString().toUpperCase())){
							elements=elements+","+maps.get("dataclassid")+"."+maps.get("name_item");
							elements2=elements2+","+maps.get("dataclassid")+"."+maps.get("name_item")+" as "+maps.get("name_en");
						}
					}
					for (int k = 0 ; k < listInventedItme.size() ; k++){//单独拼接elements3
						if(maps.get("invented_catalog_id").toString().equals(listInventedItme.get(k).get("invented_catalog_id")) && comrescatalogid.equals(listInventedItme.get(k).get("rescatalogid")) && maps.get("name_item").toString().toUpperCase().equals(listInventedItme.get(k).get("dataitemcode"))){
							elements3=elements3+","+maps.get("dataclassid")+"."+maps.get("name_item");
						}
					}
					if((i < listCatalog.size()-1 && !comrescatalogid.equals(listCatalog.get(i+1).get("comrescatalogid"))) || i == listCatalog.size()-1){//每个资料集最后一个进行拼接全部参数
						Map m2=new HashMap();
						m2.put("comrescatalogid", maps.get("comrescatalogid"));
						m2.put("service_id", maps.get("service_id"));
						m2.put("servicecode", maps.get("servicecode"));
						m2.put("dataclassid", maps.get("dataclassid"));
						m2.put("apply_type", maps.get("apply_type"));
						if(elements.length()>1){
							elements=elements.substring(1);
						}
						if(elements2.length()>1){
							elements2=elements2.substring(1);
						}
						if(elements3.length()>1){
							elements3=elements3.substring(1);
						}
						m2.put("elements", elements);
						m2.put("elements2", elements2);
						m2.put("elements3", elements3);
						m.add(m2);
						elements = "";
						elements2 = "";
						elements3 = "";
					}
					listType.add(maps);
				}
			}
		}
		else{
			/*
			 * 不是虚拟资料集
			 */
			String elements = "";
			String elements2 = "";
			Map m2=new HashMap();
			int isFirst = 0;//判断是否第一个
			List<Map<String,Object>> listCatalog = TheNewWebService.getListCatalogAll();
			for(int i = 0 ; i < listCatalog.size() ; i++){
				Map<String,Object> maps = listCatalog.get(i);
				if(serviceid.equals(maps.get("servicecode")) && tableEn.equals(maps.get("rescataen"))){//满足条件
					if(isFirst==0){//拼接相同参数
						m2.put("comrescatalogid", maps.get("comrescatalogid"));
						m2.put("service_id", maps.get("service_id"));
						m2.put("servicecode", maps.get("servicecode"));
						m2.put("dataclassid", maps.get("dataclassid"));
						m2.put("apply_type", maps.get("apply_type"));
						m2.put("rescatacode", maps.get("rescatacode"));
						m2.put("countonly", maps.get("countonly"));
						isFirst++;
					}
					for (int j = 0; j < eles.length; j++) {//英文名等于list中的英文名，则进行字段的拼装
						if(eles[j].toUpperCase().equals(maps.get("name_en").toString().toUpperCase())){
							elements=elements+","+maps.get("name_item");
							elements2=elements2+","+maps.get("name_item")+" as "+maps.get("name_en");
						}
					}
					listType.add(maps);
				}
			}
			m2.put("elements", elements.substring(1));
			m2.put("elements2", elements2.substring(1));
			m.add(m2);
		}
		too.setList(listType);//设置字段到转换
		return m;
		
	}
	//获取多数据集的dataCode,elements,服务id,服务类型
	public static Map getDataCodeByMore(String serviceid,DataTypeTo too){
		List<Map<String,Object>> listType = new ArrayList<Map<String,Object>>();
		Map<String,Object> datas = new HashMap<String,Object>();
		Map m1=new HashMap();//查询是否有虚拟资料集
		List<Map<String,Object>> listInvented = TheNewManyService.getListInvented();
		for(int i = 0 ; i < listInvented.size() ; i++){
			Map<String,Object> maps = listInvented.get(i);
			if(serviceid.equals(maps.get("servicecode"))){//满足条件
				m1=maps;
				break;
			}
		}
		Map m=new HashMap();
		Map m2=new HashMap();
		List<Map<String,Object>> listCatalog = TheNewManyService.getListCatalogService();
		for(int i = 0 ; i < listCatalog.size() ; i++){
			Map<String,Object> maps = listCatalog.get(i);
			if(serviceid.equals(maps.get("servicecode"))){//满足条件
				m2=maps;
				break;
			}
		}
		if(m1!=null && m1.size()>0){//有虚拟资料集
			if(m2!=null && m2.size()>0){//也有普通资料集
				m.putAll(m2);
				m.put("dataCode3",m1.get("dataCode3"));
				m.put("dataCode2", m2.get("dataCode")+","+m1.get("dataCode2"));
			}
			else{
				m.putAll(m1);
			}
		}
		else{
			m2.put("dataCode2", m2.get("dataCode"));
			m.putAll(m2);;
		}
		StringBuffer sb = new StringBuffer();//拼装资料集英文名
		String[] temp = m.get("dataCode2").toString().split(",");
		List<Map<String,Object>> listCatalogItem = TheNewIUDService.getListCatalogItem();
		for(int i = 0 ; i < listCatalogItem.size() ; i++){
			Map<String,Object> maps = listCatalogItem.get(i);
			for(int j = 0 ; j < temp.length ; j++){
				if(temp[j].equals(maps.get("rescataen"))){//满足条件
					listType.add(maps);
				}
			}
		}
		too.setList(listType);//设置字段到转换
		return m;
		
	}
}
