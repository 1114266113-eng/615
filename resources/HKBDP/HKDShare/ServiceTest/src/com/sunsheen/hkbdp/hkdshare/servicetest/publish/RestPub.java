package com.sunsheen.hkbdp.hkdshare.servicetest.publish;
import java.lang.reflect.Method;
import java.net.URLDecoder;
import java.util.Map;

import javax.servlet.http.HttpServletRequest;
import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.Response;

import net.sf.json.JSONObject;

import com.sunsheen.hkbdp.hkdshare.servicetest.webservice.DBUtilByWebService;
import com.sunsheen.hkbdp.hkdshare.servicetest.webservice.RtContent;
   
@Path("/RestPub")  
public class RestPub { 
	//注入HttpServletRequest
	@Context 
	HttpServletRequest request;
	   public RestPub(){
		   
	   } 
	   @POST
	   @GET
	    @Path("/test")  
	    public Response printMessage() { 
		   String jsonstr=request.getParameter("jsonstr");
	    	//System.out.println("............................"+jsonstr);
	    	JSONObject json=JSONObject.fromObject(URLDecoder.decode(jsonstr));
	    	String content="";
	    	System.out.println("json--------------------"+json);
			Map param=(Map)json;
			if(param.get("mode")!=null && !param.get("mode").equals("")){
				content=new DBUtilByWebService(param).result.get("returnMsg")+""; 
			}else{
				Map m=new DBUtilByWebService(param).result;
				
				if(m.get("returnCode").equals("0")||m.get("returnCode").equals("-1")){
						RtContent rtc=new RtContent();
						Method met;
						try {
							//反射调用解析格式的方法如：xml、html、json等
							met = rtc.getClass().getDeclaredMethod("get"+captureName(json.getString("ctType")), Map.class);
							content=(String) met.invoke(rtc.getClass().newInstance(), m);
						}  catch (Exception e) {
							// TODO 自动生成的 catch 块
								content="当前无该类型【"+json.getString("ctType")+"】的解析方法，请检查dataFormat参数(当前仅支持html、txt、json、jsonp、xml、array)";
						}
				}else{
					content=m.toString();
				}
			}
			//System.out.println("=========================="+content);
			return Response.status(200).entity(content).build();  
		}
		public static String captureName(String name) {
	        name = name.substring(0, 1).toUpperCase() + name.substring(1);
	       return  name;
	      
	    }
        
} 