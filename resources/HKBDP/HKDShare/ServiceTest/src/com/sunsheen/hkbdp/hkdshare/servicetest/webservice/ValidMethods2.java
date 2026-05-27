package com.sunsheen.hkbdp.hkdshare.servicetest.webservice;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.hibernate.Query;
import org.hibernate.transform.Transformers;

import com.sunsheen.jfids.dsi.sysman.security.login.MD5;

public class ValidMethods2 {
	static String sstate;
	//验证服务
		public static Map validService(String serviceId){
			Map retMap=new HashMap();
			List<Map<String,Object>> listService1 = TheNewWebService.getListService();
			List<Map<String,Object>> listService = new ArrayList<Map<String,Object>>();
			for(int i = 0 ; i < listService1.size() ; i++){
				Map<String,Object> maps = listService1.get(i);
				if(serviceId.equals(maps.get("service_id")) || serviceId.equals(maps.get("servicecode"))){//满足条件
					Date nowDate = new Date();
					SimpleDateFormat sdf=new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
					try {
						Date startDate = sdf.parse(maps.get("startdate").toString());
						Date endDate = sdf.parse(maps.get("enddate").toString());
						if(!startDate.after(nowDate) && !nowDate.after(endDate)){//在时间范围内
							listService.add(maps);
							break;
						}
					} catch (Exception e) {
						// TODO: handle exception

					}
				}
			}
			int cnt=listService.size();
			if(cnt>0){
				if(serviceId!=null&&serviceId!=""){
					int flag=0;
					Map<String,Object> maps = listService.get(0);
					sstate=maps.get("state").toString();
					try{
							if(sstate!=null&&sstate!=""&&sstate.equals("11")){
								retMap.put("retcode", "R000");
								retMap.put("retmsg", "服务调用成功");
							}else if(sstate!=null&&sstate!=""&&sstate.equals("00")){
								retMap.put("retcode", "-2001");
								retMap.put("retmsg", "服务存在但已停止");
								return retMap;
							}else{
								retMap.put("retcode", "-2001");
								retMap.put("retmsg", "服务未开通，请确认服务标示码");
								return retMap;
							}
					}catch(Exception e){
						e.printStackTrace();
						retMap.put("retcode", "-2001");
						retMap.put("retmsg", "服务异常");
						return retMap;
					}
				}else{
					retMap.put("retcode", "-3002");
					retMap.put("retmsg", "未提供服务标示码[serviceId]");
					return retMap;
				}
			}else{
				retMap.put("retcode", "-2001");
				retMap.put("retmsg", "不在服务期");
				return retMap;
			}
			return retMap;
		}
		//验证用户
		public static Map validUser(String userid,String pwd){
			Map retMap=new HashMap();
			if(userid!=null&&userid!=""){
				if(pwd!=null&&pwd!=""){
					MD5 m=new MD5();
					String pwd1=m.getMD5ofStr(pwd);
					List<Map<String,Object>> listUser1 = TheNewWebService.getListUser();
					List<Map<String,Object>> listUser = new ArrayList<Map<String,Object>>();
					for(int i = 0 ; i < listUser1.size() ; i++){
						Map<String,Object> maps = listUser1.get(i);
						if(userid.equals(maps.get("ACCOUNT"))){//满足条件
							if(pwd.equals(maps.get("PASSWORD")) || pwd1.equals(maps.get("PASSWORD"))){
								listUser.add(maps);
								break;
							}
						}
					}
					int cnt=listUser.size();
					if(cnt>0){
						retMap.put("retcode", "R000");
						retMap.put("retmsg", "服务调用成功");
					}else{
						retMap.put("retcode", "-1002");
						retMap.put("retmsg", "访问的用户名或密码错误");
						return retMap;
					}
				}else{
					retMap.put("retcode", "-1003");
					retMap.put("retmsg", "未提供访问密码[userPwd]");
					return retMap;
				}
			}else{
				retMap.put("retcode", "-1001");
				retMap.put("retmsg", "未提供访问用户名[userID]");
				return retMap;
			}
			return retMap;
		}
		//验证权限(注意：catalogid 为传过来的资料集code)
		@SuppressWarnings("unchecked")
		public static Map validPower(String userid,String serviceid,String catalogid){
			Map retMap=new HashMap();
			//根据资料集code 查询资料集id
//			System.out.println("catalogid="+catalogid);
//			System.out.println("serviceid="+serviceid);
			List<Map<String,Object>> listUser1 = TheNewWebService.getListAllRoot();
			List<Map<String,Object>> list = new ArrayList<Map<String,Object>>();
			for(int i = 0 ; i < listUser1.size() ; i++){
				Map<String,Object> maps = listUser1.get(i);
				if(userid.equals(maps.get("account"))){//满足条件
					list.add(maps);
				}
				
			}
			int s=0,c=0;
			for(int i=0;i<list.size();i++){
				//System.out.println(serviceid+"--------------------"+list.get(i).get("servicecode"));
				//判断服务
				if(list.get(i).get("servicecode")!=null&&list.get(i).get("servicecode")!=""&&list.get(i).get("servicecode").equals(serviceid)){
					s=1;
				}
				if(list.get(i).get("service_id")!=null&&list.get(i).get("service_id")!=""&&list.get(i).get("service_id").equals(serviceid)){
					s=2;
				}
				//判断资料集：dataclassid是单数据集需要用到的，rescatacode是多数据集需要用到的
				if(list.get(i).get("dataclassid")!=null&&list.get(i).get("dataclassid")!=""){
						//System.out.println("rescatacode-------------------------"+list.get(i).get("rescatacode"));
						if(list.get(i).get("rescatacode")!=null&&list.get(i).get("rescatacode")!=""){
							//移除传过来(catalogid)中的有权限的资料集：得到无权限的资料集
							//单数据集
							catalogid=catalogid.replaceAll(list.get(i).get("dataclassid").toString(), "");
							//多数据集
							catalogid=catalogid.replaceAll(list.get(i).get("rescatacode").toString(), "");
						}
				}
				
			}
			catalogid=catalogid.replaceAll(",", "");
			if(!catalogid.equals("")){
				retMap.put("retcode", "-4001");
				retMap.put("retmsg", "用户无资料集【"+catalogid+"】权限");
				return retMap;
			}
			if(s==0){
				retMap.put("retcode", "-4001");
				retMap.put("retmsg", "用户无服务权限");
				return retMap;
			}
			int cnt=list.size();
			if(cnt>0){
				retMap.put("retcode", "R000");
				retMap.put("retmsg", "服务调用成功");
			}else{
				retMap.put("retcode", "-4001");
				retMap.put("retmsg", "用户未授权");
				return retMap;
			}
			return retMap;
			
		}
		//仅查询资料集权限
		public static Map validCatalog(String userid,String catalogid){
			Map retMap=new HashMap();
			//根据资料集code 查询资料集id
			System.out.println("catalogid="+catalogid);
			List<Map<String,Object>> listUser1 = TheNewIUDService.getListCatalogRoot();
			List<Map<String,Object>> list = new ArrayList<Map<String,Object>>();
			for(int i = 0 ; i < listUser1.size() ; i++){
				Map<String,Object> maps = listUser1.get(i);
				if(userid.equals(maps.get("account"))){//满足条件
					list.add(maps);
				}
				
			}
			int s=0,c=0;
			for(int i=0;i<list.size();i++){
				//System.out.println(serviceid+"--------------------"+list.get(i).get("servicecode"));
				//判断资料集：dataclassid是单数据集需要用到的，rescatacode是多数据集需要用到的
				if(list.get(i).get("dataclassid")!=null&&list.get(i).get("dataclassid")!=""){
						//System.out.println("rescatacode-------------------------"+list.get(i).get("rescatacode"));
						if(list.get(i).get("rescatacode")!=null&&list.get(i).get("rescatacode")!=""){
							//移除传过来(catalogid)中的有权限的资料集：得到无权限的资料集
							//单数据集
							catalogid=catalogid.replaceAll(list.get(i).get("dataclassid").toString(), "");
							//多数据集
							catalogid=catalogid.replaceAll(list.get(i).get("rescatacode").toString(), "");
						}
						if(list.get(i).get("rescataen")!=null&&list.get(i).get("rescataen")!=""){
							//移除传过来(catalogid)中的有权限的资料集：得到无权限的资料集
							//单数据集
							catalogid=catalogid.replaceAll(list.get(i).get("dataclassid").toString(), "");
							//多数据集
							catalogid=catalogid.replaceAll(list.get(i).get("rescataen").toString(), "");
						}
				}
				
			}
			catalogid=catalogid.replaceAll(",", "");
			if(!catalogid.equals("")){
				retMap.put("retcode", "-4001");
				retMap.put("retmsg", "用户无资料集【"+catalogid+"】权限");
				return retMap;
			}
			int cnt=list.size();
			if(cnt>0){
				retMap.put("retcode", "R000");
				retMap.put("retmsg", "服务调用成功");
			}else{
				retMap.put("retcode", "-4001");
				retMap.put("retmsg", "用户未授权");
				return retMap;
			}
			return retMap;
			
		}
		//修改操作时查询字段权限
				public static Map validItem(String userid,String catalogid,String items){
					Map retMap=new HashMap();
					//根据资料集code 查询资料集id
					List<Map<String,Object>> lists = TheNewIUDService.getListItemRoot();
					List<Map> list = new ArrayList<Map>();
					for(int i = 0 ; i < lists.size() ; i++){
						Map<String,Object> maps = lists.get(i);
						if(userid.equals(maps.get("account")) && catalogid.equals(maps.get("catalogid"))){//满足条件
							list.add(maps);
						}
					}
					int s=0,c=0;
					for(int i=0;i<list.size();i++){
						if(list.get(i).get("item")!=null&&list.get(i).get("item")!=""){
							StringBuffer sb1 = new StringBuffer();
							String[] temp1 = list.get(i).get("item").toString().split(",");
							String temp;
					        for (int j = 0; j < temp1.length; j++) {//按字段长度倒序排
					            for (int m = temp1.length - 1; m > j; m--) {
					                if (temp1[j].length() < temp1[m].length()) {
					                    temp = temp1[j];
					                    temp1[j] = temp1[m];
					                    temp1[m] = temp;
					                }
					            }
					        }
							for (int j = 0; j < temp1.length; j++) {
								items=replaceStringP(items,temp1[j],"");
							}
						}
					}
					String items2=items.replaceAll(",", "");
					if(!items2.equals("")){
						StringBuffer sb = new StringBuffer();
						String[] temp = items.split(",");
						for (int i = 0; i < temp.length; i++) {
						if (!"".equals(temp[i]) && temp[i] != null)
						  sb.append("'" + temp[i] + "',");
						}
						String result = sb.toString();
						String tp = result.substring(result.length() - 1, result.length());
						if (",".equals(tp)){
							result = result.substring(0, result.length() - 1);
						}
						else{
							
						}
						retMap.put("retcode", "-4001");
						retMap.put("retmsg", "用户无字段 [ "+result+" ] 权限");
						return retMap;
					}
					int cnt=list.size();
					if(cnt>0){
						retMap.put("retcode", "R000");
						retMap.put("retmsg", "服务调用成功");
					}else{
						retMap.put("retcode", "-4001");
						retMap.put("retmsg", "用户未授权");
						return retMap;
					}
					return retMap;
					
				}
				public static String replaceStringP(String source, String oldstring,   
						   String newstring){   
						Matcher m = Pattern.compile(oldstring, Pattern.CASE_INSENSITIVE).matcher(source);   
						String result=m.replaceAll(newstring); 
						return result; 
				}   

}
