package com.sunsheen.hkbdp.hkdshare.servicetest.publish;

import java.lang.reflect.Method;
import java.util.Map;

import net.sf.json.JSONObject;

import com.sunsheen.hkbdp.hkdshare.servicetest.webservice.DBUtilByWebService;
import com.sunsheen.hkbdp.hkdshare.servicetest.webservice.RtContent;

public class WebServicePubImp  implements WebServicePub{

	@Override
	public String wsPublish(String  jsonstr ) {
		// TODO 自动生成的方法存根
		JSONObject json=JSONObject.fromObject(jsonstr);
		Map param=(Map)json;
		String content="";
		//String sql=json.getString("sql");
		if(param.get("mode")!=null && !param.get("mode").equals("")){
			content=new DBUtilByWebService(param).result.get("returnMsg")+""; 
		}else if(param.get("handle")!=null && !param.get("handle").equals("")){
			content=new DBUtilByWebService(param).result.get("returnMsg")+""; 
		}else{
			System.out.println("执行了");
			Map m=new DBUtilByWebService(param).result;
			//System.out.println("m-----------------"+m);
			if(m.get("returnCode").equals("0")){
					RtContent rtc=new RtContent();
					Method met;
					try {
						met = rtc.getClass().getDeclaredMethod("get"+captureName(json.getString("ctType")), Map.class);
						content=(String) met.invoke(rtc.getClass().newInstance(), m);
						//System.out.println("正常==========="+content);
					}  catch (Exception e) {
						// TODO 自动生成的 catch 块
						//System.out.println("异常==========="+content);
							content=e.getMessage();
					}
					
			}else{
				try {
					content=JSONObject.fromObject(m.toString()).toString();
				} catch (Exception e) {
					// TODO: handle exception
					content=m.toString();
				}
				
			}
		}
		//System.out.println("=========================="+content);
		return content;
	}
	public static String captureName(String name) {
        name = name.substring(0, 1).toUpperCase() + name.substring(1);
       return  name;
      
    }

}
