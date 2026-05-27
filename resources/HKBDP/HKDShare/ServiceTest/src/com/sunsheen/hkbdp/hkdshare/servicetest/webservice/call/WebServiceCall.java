package com.sunsheen.hkbdp.hkdshare.servicetest.webservice.call;

import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.sf.json.JSONObject;

import org.osoa.sca.annotations.Reference;

import com.sunsheen.hkbdp.hkdshare.servicetest.webservice.ValidMethods;
import com.sunsheen.hkbdp.hkdshare.servicetest.webservice.log.DBLogUtil;
//服务接口调用配置
public class WebServiceCall {
	private WebServicePub wspub;
	private String sstate;

	public WebServicePub getWspub() {
		return wspub;
	}
	@Reference
	public void setWspub(WebServicePub wspub) {
		this.wspub = wspub;
	}
	//调用发布的接口
	public Map call(Map map){
		Map rM = new HashMap();
		ValidMethods valid=new ValidMethods();
		//判断是服务调用还是测试
//		if(map.get("isTest")!=null&&map.get("isTest")!=""&&!map.get("isTest").equals("T")){
			String sid="";
			if(map.get("sid")!=null&&map.get("sid")!=""){
				 sid=map.get("sid").toString();
			}else{
				rM.put("retcode", "-2001");
				rM.put("retmsg", "服务ID缺失，请确认参数");
				return rM;
			}
			String uid=(String) map.get("uid");
			String pwd=(String)map.get("pwd");	
			String cid="";
			if(map.get("dataCode2")!=null&&!map.get("dataCode2").equals("")){
				cid=map.get("dataCode2").toString();
			}
			else if(map.get("dataCode")!=null&&!map.get("dataCode").equals("")){
				cid=map.get("dataCode").toString();
			}else{
				rM.put("retcode", "-2002");
				rM.put("retmsg", "资料集ID缺失，请确认参数");
				return rM;
			}
			rM=valid.validService(sid);
			if(rM.get("retcode").equals("R000")){
				rM.clear();
				rM=valid.validUser(uid, pwd);
				if(rM.get("retcode").equals("R000")){
					rM.clear();
					rM=valid.validPower(uid, sid, cid);
					if(rM.get("retcode").equals("R000")){
						if(map.get("mode")!=null  && "update".equals(map.get("mode"))){//更新操作需要验证字段权限
							rM.clear();
							rM=valid.validItem(uid,map.get("cid")+"", map.get("elements2")+"");
							if(rM.get("retcode").equals("R000")){
								//调用接口方法
								String content=wspub.wsPublish(JSONObject.fromObject(map).toString());
									rM.put("content", content);
									if(content.indexOf("造成原因")>-1){
										rM.put("retcode", "-7001");
										rM.put("retmsg", content);
										rM.put("content", content);
									}else{
										rM.put("retcode", "R000");
										rM.put("retmsg", "服务调用成功");
										rM.put("content", content);
									}
							}else{
								System.out.println("验证字段======"+rM.get("retmsg"));
								DBLogUtil savelogs = new DBLogUtil(getLogData(map));
								savelogs.send();
								return rM;
							}
						}
						else{
							//调用接口方法
							String content=wspub.wsPublish(JSONObject.fromObject(map).toString());
								rM.put("content", content);
								if(content.indexOf("造成原因")>-1){
									rM.put("retcode", "-7001");
									rM.put("retmsg", content);
									rM.put("content", content);
								}else{
									rM.put("retcode", "R000");
									rM.put("retmsg", "服务调用成功");
									rM.put("content", content);
								}
						}
					}else{
						System.out.println("验证权限======"+rM.get("retmsg"));
						DBLogUtil savelogs = new DBLogUtil(getLogData(map));
						savelogs.send();
						return rM;
					}
				}else{
					System.out.println("验证用户======"+rM.get("retmsg"));
					DBLogUtil savelogs = new DBLogUtil(getLogData(map));
					savelogs.send();
					return rM;
				}
			}else{
				System.out.println("验证服务======"+rM.get("retmsg"));
				DBLogUtil savelogs = new DBLogUtil(getLogData(map));
				savelogs.send();
				return rM;
			}
//		}else{
//			//调用接口方法
//			String content=wspub.wsPublish(JSONObject.fromObject(map).toString());
//			if(content.indexOf("造成原因")>-1){
//				rM.put("retcode", "E009");
//				rM.put("retmsg", content);
//				rM.put("content", content);
//			}else{
//				rM.put("retcode", "R000");
//				rM.put("retmsg", "服务调用成功");
//				rM.put("content", content);
//			}
//
//		}
		return rM;
	}
	public Map callHDFS(Map map){
		Map rM = new HashMap();
		ValidMethods valid=new ValidMethods();
		String uid=(String) map.get("userid");
		String pwd=(String)map.get("pwd");	
		String cid="";
		if(map.get("dataCode")!=null&& !map.get("dataCode").equals("")){
			cid=map.get("dataCode").toString();
		}else{
			rM.put("retcode", "E011");
			rM.put("retmsg", "资料集ID缺失，请确认参数");
			return rM;
		}
		rM=valid.validUser(uid, pwd);
		if(rM.get("retcode").equals("R000")){
			rM.clear();
			rM=valid.validCatalog(uid, cid);
			if(rM.get("retcode").equals("R000")){
				//调用接口方法
				//System.out.println("callMap====================="+map);
				String content=wspub.wsPublish(JSONObject.fromObject(map).toString());
					rM.put("content", content);
					if(content.indexOf("造成原因")>-1){
						rM.put("retcode", "E009");
						rM.put("retmsg", content);
						rM.put("content", content);
					}else{
						rM.put("retcode", "R000");
						rM.put("retmsg", "服务调用成功");
						rM.put("content", content);
					}
				
			}else{
				System.out.println("验证权限======"+rM.get("retmsg"));
				return rM;
			}
		}else{
			System.out.println("验证用户======"+rM.get("retmsg"));
			return rM;
		}
		return rM;
	}
	//学校项目调用发布的接口
	public Map callTxt(Map map){
		Map rM = new HashMap();
		//调用接口方法
		String content=wspub.wsPublish(JSONObject.fromObject(map).toString());
		if(content.indexOf("造成原因")>-1){
			rM.put("retcode", "E009");
			rM.put("retmsg", content);
			rM.put("content", content);
		}else{
			rM.put("retcode", "R000");
			rM.put("retmsg", "服务调用成功");
			rM.put("content", content);
		}
		return rM;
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
	    	 retData.put("all_time", "0");
	    }
	    else{
	    	 retData.put("all_time", data.get("all_time"));
	    }
	    if(data.get("data_amount")==null || "".equals(data.get("data_amount"))){
	    	 retData.put("data_amount", "0");
	    }
	    else{
	    	 retData.put("data_amount", data.get("data_amount"));
	    }
	    if(data.get("data_count")==null || "".equals(data.get("data_count"))){
	    	 retData.put("data_count", "0");
	    }
	    else{
	    	 retData.put("data_count", data.get("data_count"));
	    }
	    retData.put("state", data.get("state"));
	    if(data.get("isTest").equals("T")){
	    	retData.put("useway", "测试");
	    }else{
	    	retData.put("useway", "调用");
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
	   m.remove("pwd");
	   retData.put("call_param", m);
	   return retData;
	}
	
}
