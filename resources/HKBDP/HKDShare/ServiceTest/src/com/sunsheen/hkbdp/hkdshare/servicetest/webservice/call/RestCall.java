package com.sunsheen.hkbdp.hkdshare.servicetest.webservice.call;

import java.io.IOException;
import java.net.URLEncoder;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.sf.json.JSONObject;

import org.apache.http.HttpResponse;
import org.apache.http.client.ClientProtocolException;
import org.apache.http.client.HttpClient;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.DefaultHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.util.EntityUtils;

import com.sunsheen.hkbdp.hkdshare.servicetest.publish.WebServicePubImp;
import com.sunsheen.hkbdp.hkdshare.servicetest.webservice.ValidMethods;
import com.sunsheen.hkbdp.hkdshare.servicetest.webservice.log.DBLogUtil;
import com.sunsheen.jfids.util.DataBaseUtil;

public class RestCall {
	String sstate;
	ValidMethods valid=new ValidMethods();
	private CloseableHttpClient httpClient = HttpClients.createDefault(); 
	public Map call(Map map){
		WebServicePubImp wspub=new WebServicePubImp();
		Map rM = new HashMap();
		ValidMethods valid=new ValidMethods();
		//判断是服务调用还是测试
		if(map.get("isTest")!=null&&map.get("isTest")!=""&&!map.get("isTest").equals("T")){
			String sid="";
			if(map.get("sid")!=null&&map.get("sid")!=""){
				 sid=map.get("sid").toString();
			}else{
				rM.put("retcode", "E010");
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
				rM.put("retcode", "E011");
				rM.put("retmsg", "资料集ID缺失，请确认参数");
				return rM;
			}
			System.out.println("sid="+sid);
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
							//System.out.println("callMap====================="+map);
							String content=visitRest(JSONObject.fromObject(map).toString());
								rM.put("content", content);
							}else{
								System.out.println("验证字段======"+rM.get("retmsg"));
								DBLogUtil savelogs = new DBLogUtil(map);
								savelogs.send();
								return rM;
							}
						}
						else{
							String content=visitRest(JSONObject.fromObject(map).toString());
							rM.put("content", content);
						}
					}else{
						System.out.println("验证权限======"+rM.get("retmsg"));
						DBLogUtil savelogs = new DBLogUtil(map);
						savelogs.send();
						return rM;
					}
				}else{
					System.out.println("验证用户======"+rM.get("retmsg"));
					DBLogUtil savelogs = new DBLogUtil(map);
					savelogs.send();
					return rM;
				}
			}else{
				System.out.println("验证服务======"+rM.get("retmsg"));
				DBLogUtil savelogs = new DBLogUtil(map);
				savelogs.send();
				return rM;
			}
		}else{
			//调用接口方法
			String content=visitRest(JSONObject.fromObject(map).toString());
				rM.put("retcode", "R000");
				rM.put("retmsg", "服务调用成功");
				rM.put("content", content);
		
			
		}
		return rM;
	}
	//学校调用
	public Map callTxt(Map map){
		WebServicePubImp wspub=new WebServicePubImp();
		Map rM = new HashMap();
		//调用接口方法
		String content=visitRest(JSONObject.fromObject(map).toString());
		rM.put("retcode", "R000");
		rM.put("retmsg", "服务调用成功");
		rM.put("content", content);
		return rM;
	}
	
	public Map callHDFS(Map map){
		Map rM = new HashMap();
		ValidMethods valid=new ValidMethods();
		String uid=(String) map.get("userid");
		String pwd=(String)map.get("pwd");	
		String cid="";
		if(map.get("dataCode")!=null&&!map.get("dataCode").equals("")){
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
				String content=visitRest(JSONObject.fromObject(map).toString());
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
	//访问Rest接口
	public String  visitRest(String StringEntity){
			String strResult="";
			HttpClient httpclient = new DefaultHttpClient();
			String smsUrl=JSONObject.fromObject(StringEntity).getString("url")+"/api/rest/RestPub/test?jsonstr="+URLEncoder.encode(StringEntity);
			System.out.println("StringEntity"+StringEntity);
			System.out.println("smsUrl"+smsUrl);
			HttpPost httppost = new HttpPost(smsUrl);
			try {
					//httppost.addHeader("Content-type", "application/x-www-form-urlencoded");	
					//httppost.setEntity(new StringEntity(StringEntity,"UTF-8"));
					HttpResponse response = httpclient.execute(httppost);
					//System.out.println("code============"+response.getStatusLine().getStatusCode());
					if (response.getStatusLine().getStatusCode() == 200) {
						//读返回数据
						String conResult = EntityUtils.toString(response
								.getEntity());
						strResult+=conResult;
					} else {
						String err = response.getStatusLine().getStatusCode()+"";
						strResult += "调用失败:"+err;
					}
			} catch (ClientProtocolException e) {
				e.printStackTrace();
			} catch (IOException e) {
				e.printStackTrace();
			}finally{
		        // 当不再需要HttpClient实例时,关闭连接管理器以确保释放所有占用的系统资源 
				httpclient.getConnectionManager().shutdown();
		    }
			//System.out.println("strResult[======"+strResult);
			return strResult;		 
		}
	//拼装日志数据
		public static Map getLogData(Map data){
				Map retData=new HashMap();
			    retData.put("service_log_id", UUID.randomUUID().toString().replaceAll("-", ""));
			    retData.put("service_id", data.get("sid"));
			    retData.put("dataclassid", data.get("cid"));
			    retData.put("userid", data.get("uid"));
			    retData.put("userip", data.get("userip"));
			    retData.put("data_amount",0);
			    retData.put("all_time",0);
			    retData.put("data_count", 0);
			    retData.put("state", "00");
			    retData.put("useway", "调用");
			    Map m=new HashMap();
			   for(Object key:data.keySet()){
				   m.put(key, data.get(key));
			   }
			   m.remove("itemcodes");
			   m.remove("keys");
			   m.remove("url");
			   m.remove("sql");
			    retData.put("call_param", m);
				return retData;
			}
}
