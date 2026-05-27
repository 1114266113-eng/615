package com.sunsheen.hkbdp.hkdshare.servicetest.webservice.call;

import java.io.IOException;
import java.io.PrintWriter;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.hibernate.Query;
import org.hibernate.transform.Transformers;

import net.sf.json.JSONArray;
import net.sf.json.JSONObject;

import com.sunsheen.hkbdp.hkdshare.serviceconfig.manashare.HadleShareLog;
import com.sunsheen.hkbdp.hkdshare.serviceconfig.serviceAnalysis.DataTypeTo;
import com.sunsheen.hkbdp.hkdshare.serviceconfig.serviceAnalysis.HandleAnalysis;
import com.sunsheen.hkbdp.hkdshare.servicetest.webservice.TheNewIUDService;
import com.sunsheen.hkbdp.hkdshare.servicetest.webservice.TheNewWebService;
import com.sunsheen.hkbdp.hkdshare.servicetest.webservice.log.DBLogUtil;
import com.sunsheen.hkbdp.hkdshare.servicetest.webservice.log.ShareServiceCommons;
import com.sunsheen.jfids.bigplus.store.client.HDFSStoreClient;
import com.sunsheen.jfids.bigplus.store.client.IStoreClient;
import com.sunsheen.jfids.bigplus.store.path.IStorePath;
import com.sunsheen.jfids.bigplus.store.path.StorePathUtils;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.system.servlet.Servlet;
import com.sunsheen.jfids.util.CommonUtil;
import com.sunsheen.jfids.util.DataBaseUtil;



//@Servlet(value="/data/IUDdata.svt" ,anonymous=true)
//@SuppressWarnings("serial")
public class IUDWebServiceServlet2  extends HttpServlet{
	protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		DataTypeTo too = new DataTypeTo();
		response.setContentType("text/html;charset=utf-8");
		Map retMap1=new HashMap();
		String ip=request.getServerName();//如localhost,127.0.0.1
		String port=request.getServerPort()+"";
		String pname=request.getContextPath();
		String url="http://"+ip+":"+port+pname;	
		//判断是否是Rest接口调用
		String isRest="F";
		if(request.getParameter("isRest")!=null&&request.getParameter("isRest")!=""){
			isRest=request.getParameter("isRest");
		}
		//判断是否是服务测试
		String isTest="F";
		String dataCode=request.getParameter("dataCode");
		JSONArray array=new JSONArray() ;
		String mod=request.getParameter("mod");
		//服务id
		String sid=request.getParameter("sid");
		String userid="";
		String pwd="";
		String term="";
		String[] tempUpdate = null;
		if(mod.equals("insert")){
			userid=request.getParameter("userid1");
			pwd=request.getParameter("pwd1");
			try {
				array=JSONArray.fromObject(new String(request.getParameter("jsondata1").getBytes("ISO8859-1"),"UTF-8")) ;
			} catch (Exception e) {
				// TODO: handle exception
			}
		}else if(mod.equals("update")){
			userid=request.getParameter("userid2");
			pwd=request.getParameter("pwd2");
			term=new String(request.getParameter("term2").getBytes("ISO8859-1"),"UTF-8");
			tempUpdate = term.split("}");
			try {
				array=JSONArray.fromObject(new String(request.getParameter("jsondata2").getBytes("ISO8859-1"),"UTF-8")) ;
			} catch (Exception e) {
				// TODO: handle exception
			}
		}else{
			userid=request.getParameter("userid3");
			pwd=request.getParameter("pwd3");
			term=new String(request.getParameter("term3").getBytes("ISO8859-1"),"UTF-8");
		}
		Map m=new HashMap();
		//根据前台传入的参数查出实际需要的参数如:表名、服务ID、资料集ID等
		Map data=getDataCode(sid,dataCode,too);
		m.put("datacode",data.get("dataclassid"));
		m.put("dataCode",dataCode);
		//服务id
		m.put("sid", data.get("service_id"));
		//资料集id
		m.put("cid", data.get("comrescatalogid"));
		m.put("mode", mod);
		m.put("userid", userid);
		m.put("uid", userid);
		m.put("pwd", pwd);
		m.put("isMore", "F");
		m.put("url", url);
		m.put("userip", ip);
		m.put("isTest", isTest);
		m.put("term", term);
		//日志记录的参数List
		List<Map<String,Object>> list=new ArrayList<Map<String,Object>>();
		//返回信息
		StringBuffer sb=new StringBuffer(),sbDetail=new StringBuffer();
		//统计执行成功的条数
		int count=0;
		//执行新增或修改
		Date startDate = new Date();
		SimpleDateFormat sdf=new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
		long startTime = System.currentTimeMillis();//执行开始时间
		List<Map<String,Object>> listType = too.getList();
		if(mod.equals("insert")||mod.equals("update")){
			if(mod.equals("update") && array.size()!=tempUpdate.length-1){//修改时参数和数据的个数不一样
				PrintWriter pw=response.getWriter();
				//服务测试返回参数
				long endTime = System.currentTimeMillis();//执行SQL结束时间
			    float seconds = (endTime - startTime) / 1000F;//执行SQL耗时，单位为秒
			    Date endDate = new Date();
				Map retMap=new HashMap();
				retMap.put("resultCode","-3002");
				retMap.put("resultCount","0");
				retMap.put("requestTime", sdf.format(startDate));
				retMap.put("responseTime", sdf.format(endDate));
				retMap.put("takeTime", seconds);
				retMap.put("content","条件的个数和json数组的个数必须相等！");
				sb.append(JSONObject.fromObject(retMap));
				m.put("state", "00");
				m.put("data_count", "0");
				m.put("all_time", seconds);
			}else{//满足条件
				Map retMap2=new HashMap();
				List<Map<String,Object>> listInsert=new ArrayList<Map<String,Object>>();//记录新增数据日志
				for(int i=0;i<array.size();i++){
					String elements="";//字段
					String elements2="";//英文名
					//记录的主键值
					String uuid= UUID.randomUUID().toString().replaceAll("-", "");
					//日志记录参数Map对象
					Map logMap=new HashMap();
					logMap.put("service_id", data.get("service_id"));
					logMap.put("userid", userid);
					logMap.put("catalogname", data.get("dataclassid"));
					logMap.put("rowid", uuid);
					Map formData=(Map)array.getJSONObject(i);
					Map formDataNew=new HashMap();
					for(Object key:formData.keySet()){
						String nameitem=getNameItem(key.toString(),data.get("comrescatalogid").toString(),too);
						if(elements.equals("")){
							elements=nameitem+"";
						}else{
							elements+=","+nameitem;
						}
						if(elements2.equals("")){
							elements2=key.toString()+"";
						}else{
							elements2+=","+key.toString();
						}
						formDataNew.put(nameitem, formData.get(key));
					}
					formData.put("uuid",uuid);
					formDataNew.put("uuid",uuid);
					m.put("formData", formDataNew);
					m.put("elements", elements);
					m.put("elements2", elements2);
					try {
						m.put("term", tempUpdate[i].substring(2));
					} catch (Exception e) {//没有填入参数
						// TODO: handle exception
						m.put("term", "");
					}
					if(request.getParameter("isTest")!=null&&request.getParameter("isTest")!=""){
						isTest=request.getParameter("isTest");
					}
					//sql信息拼装加传递
					String sql = "";
					try {
						sql = new HandleAnalysis().anylisis(m,listType);
					} catch (Exception e) {
						// TODO 自动生成的 catch 块
						e.printStackTrace();
					}
					m.put("sql", sql);
					Map retMap=new HashMap();
					//是否是服务测试
					if(isRest.equals("F")){
						WebServiceCall wsc = CommonUtil.getServiceFromScaDomain("wsCallCompositeJ_comwsCall", WebServiceCall.class);
						retMap=wsc.call(m);
					}else{
						retMap=new RestCall().call(m);
					}
					array.getJSONObject(i).remove("uuid");
					if(retMap.get("retcode").equals("R000")){
						//新增日志记录
						if(mod.equals("insert")){
							listInsert.add(logMap);
						}
						count++;
						sbDetail.append("第"+(i+1)+"条数据："+array.getJSONObject(i).toString()+"操作成功!");
					}else{
						sbDetail.append("第"+(i+1)+"条数据："+array.getJSONObject(i).toString()+"操作失败！"+retMap.get("retmsg"));
					}
				}
				HadleShareLog saves = new HadleShareLog(listInsert);
				saves.insert();
				long endTime = System.currentTimeMillis();//执行SQL结束时间
			    float seconds = (endTime - startTime) / 1000F;//执行SQL耗时，单位为秒
			    Date endDate = new Date();
//				sb.append("执行json数据共"+array.size()+"条，其中操作成功："+count+"条,操作失败："+(array.size()-count)+"条，耗时："+seconds+"秒。具体详情如下\n");
				retMap2.put("resultCode","0");
				m.put("state", "11");
				if(array.size()!=count){
					retMap2.put("resultCode","-7001");
					m.put("state", "00");
				}
				m.put("data_count", count);
				m.put("all_time", seconds);
				retMap2.put("resultCount",array.size());
				retMap2.put("requestTime", sdf.format(startDate));
				retMap2.put("responseTime", sdf.format(endDate));
				retMap2.put("takeTime", seconds);
				retMap2.put("successNum", count);
				retMap2.put("failureNum", (array.size()-count));
				retMap2.put("returnMsg", sbDetail.toString());
				sb.append(JSONObject.fromObject(retMap2));
				if(mod.equals("insert")){
					ShareServiceCommons getshare = new ShareServiceCommons();
					getshare.getAll();
				}
			}
		//执行删除
		}else{
			Map retMap2=new HashMap();
			String sql = "";
			try {
				sql = new HandleAnalysis().anylisis(m,listType);
				DBSession ss=DataBaseUtil.getHibernateSession("JRK");
				List<Map<String,Object>> delList=ss.createSQLQuery("SELECT "+data.get("dataclassid")+"_id as rid "+sql).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
				List<Map<String,Object>> delFileList=new ArrayList<Map<String,Object>>();
				try {
					delFileList=ss.createSQLQuery("SELECT D_STORAGE_SITE "+sql).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
				} catch (Exception e) {
					// TODO: handle exception
					System.out.println("不是文件资料集");
				}
				ss.close();
				if(delList.size()>0){
					delList.get(0).put("catalogname", data.get("dataclassid"));
					delList.get(0).put("userid", userid);
					m.put("sql", "DELETE "+sql);
					Map retMap=new HashMap();
					//是否是服务测试
					if(isRest.equals("F")){
						WebServiceCall wsc = CommonUtil.getServiceFromScaDomain("wsCallCompositeJ_comwsCall", WebServiceCall.class);
						retMap=wsc.call(m);
					}else{
						retMap=new RestCall().call(m);
					}
					if(retMap.get("retcode").equals("R000")){
						//删除hdfs文件
						if(delFileList.size()>0 && delFileList.get(0).get("D_STORAGE_SITE")!=null && !"".equals(delFileList.get(0).get("D_STORAGE_SITE"))){
							IStoreClient storeClient = new HDFSStoreClient();
							for(int filesize = 0 ; filesize<delFileList.size() ; filesize++){//删除文件
					    		IStorePath sp = StorePathUtils.getStorePath(delFileList.get(filesize).get("D_STORAGE_SITE").toString());
					    		storeClient.delete(sp); 
							}
						}
						//删除日志记录
						HadleShareLog saves = new HadleShareLog(delList);
						saves.del();
						retMap2.put("resultCode","0");
						m.put("state", "11");
					}else{
						m.put("state", "00");
						sbDetail.append("删除参数为：【"+term+"】的情况下失败，"+retMap.get("retmsg"));
						retMap2.put("resultCode","-7001");
						retMap2.put("returnMsg", sbDetail.toString());
					}
					sbDetail.append("删除参数为：【"+term+"】的情况下共删除资料集数据"+delList.size()+"条");
				}else{
					m.put("state", "11");
					sbDetail.append("删除参数为：【"+term+"】的情况下无数据删除");
					retMap2.put("resultCode","0");
				}
				long endTime = System.currentTimeMillis();//执行SQL结束时间
			    float seconds = (endTime - startTime) / 1000F;//执行SQL耗时，单位为秒
			    Date endDate = new Date();
				retMap2.put("resultCount",delList.size());
				retMap2.put("requestTime", sdf.format(startDate));
				retMap2.put("responseTime", sdf.format(endDate));
				retMap2.put("takeTime", seconds);
				retMap2.put("returnMsg", sbDetail.toString());
				sb.append(JSONObject.fromObject(retMap2));
				m.put("data_count", delList.size());
				m.put("all_time", seconds);
				ShareServiceCommons getshare = new ShareServiceCommons();
				getshare.getAll();
			} catch (Exception e) {
				// TODO 自动生成的 catch 块
				m.put("state", "00");
				sbDetail.append("删除参数为：【"+term+"】的情况下失败，操作出现异常，造成原因【"+e.getCause()+"】");
				long endTime = System.currentTimeMillis();//执行SQL结束时间
			    float seconds = (endTime - startTime) / 1000F;//执行SQL耗时，单位为秒
			    Date endDate = new Date();
				retMap2.put("resultCount",0);
				retMap2.put("requestTime", sdf.format(startDate));
				retMap2.put("responseTime", sdf.format(endDate));
				retMap2.put("takeTime", seconds);
				retMap2.put("returnMsg", sbDetail.toString());
				sb.append(JSONObject.fromObject(retMap2));
				m.put("data_count", "0");
				m.put("all_time", seconds);
				//e.printStackTrace();
			}
			
		}
		//组装返回信息
//		if(sbDetail!=null&&!sbDetail.equals("")){
//			sb.append(sbDetail.toString());
//		}
		Map logs = getLogData(m);
		DBLogUtil savelogs = new DBLogUtil(logs);
		savelogs.send();
		PrintWriter pw=response.getWriter();
		//服务测试返回参数
		retMap1.put("content",sb.toString());
		pw.print(JSONObject.fromObject(retMap1));
		pw.flush();
		pw.close();
		
	}
	protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
		doGet(req, resp);
	}
	//获取单数据集的资料集表名、服务类型
	public static Map getDataCode(String serviceid,String tableEn,DataTypeTo too){
		List<Map<String,Object>> listType = new ArrayList<Map<String,Object>>();
		Map m=new HashMap();
		List<Map<String,Object>> listCatalogService = TheNewIUDService.getListCatalogService();
		for(int i = 0 ; i < listCatalogService.size() ; i++){
			Map<String,Object> maps = listCatalogService.get(i);
			if(serviceid.equals(maps.get("servicecode")) && tableEn.equals(maps.get("rescataen"))){//找到信息
				m=maps;
				break;
			}
		}
		List<Map<String,Object>> listCatalogItem = TheNewIUDService.getListCatalogItem();
		for(int i = 0 ; i < listCatalogItem.size() ; i++){
			Map<String,Object> maps = listCatalogItem.get(i);
			if(tableEn.equals(maps.get("rescataen"))){//找到信息
				listType.add(maps);
			}
		}
		too.setList(listType);//设置字段到转换
		return m;
		
	}
	//获取单数据集的字段名称
		public static String getNameItem(String elements,String rescatalogid,DataTypeTo too){
			String m="";
			Map<String,Object> result = new HashMap<String,Object>();
			List<Map<String,Object>> listCatalogItem = too.getList();
			for(int i = 0 ; i < listCatalogItem.size() ; i++){
				Map<String,Object> maps = listCatalogItem.get(i);
				if(rescatalogid.equals(maps.get("comrescatalogid")) && elements.toUpperCase().equals(maps.get("name_en").toString().toUpperCase())){//找到信息
					result=maps;
				}
			}
			try {
				m=result.get("name_item").toString();
			} catch (Exception e) {
				// TODO: handle exception
				m=elements;
			}
			return m;
			
		}
		//拼装日志数据
		public static Map getLogData(Map data){
			Map retData=new HashMap();
		    retData.put("service_log_id", UUID.randomUUID().toString().replaceAll("-", ""));
		    retData.put("service_id", data.get("sid"));
		    retData.put("dataclassid", data.get("cid"));
		    retData.put("userid", data.get("uid"));
		    retData.put("userip", data.get("userip"));
		    if(data.get("all_time")==null || "".equals(data.get("all_time"))){
		    	 retData.put("all_time", 0);
		    }
		    else{
		    	 retData.put("all_time", data.get("all_time"));
		    }
		    if(data.get("data_amount")==null || "".equals(data.get("data_amount"))){
		    	 retData.put("data_amount", 0);
		    }
		    else{
		    	 retData.put("data_amount", data.get("data_amount"));
		    }
		    if(data.get("data_count")==null || "".equals(data.get("data_count"))){
		    	 retData.put("data_count", 0);
		    }
		    else{
		    	 retData.put("data_count", data.get("data_count"));
		    }
		    retData.put("state", data.get("state"));
		    if(data.get("mode")!=null && "insert".equals(data.get("mode"))){
		    	retData.put("useway", "新增");
		    }
		    else if("update".equals(data.get("mode"))){
		    	retData.put("useway", "修改");
		    }
		    else{
		    	retData.put("useway", "删除");
		    }
		    Map m=new HashMap();
		   for(Object key:data.keySet()){
			   m.put(key, data.get(key));
		   }
		   m.remove("itemcodes");
		   m.remove("keys");
		   m.remove("url");
		   m.remove("sql");
		   m.remove("elements2");
		   m.remove("isTest");
		   m.remove("isMore");
		   m.remove("pwd");
		   m.remove("datacode");
		   retData.put("call_param", m);
		   return retData;
		}
}
