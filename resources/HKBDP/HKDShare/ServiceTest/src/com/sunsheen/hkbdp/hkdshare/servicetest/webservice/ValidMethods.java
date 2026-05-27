package com.sunsheen.hkbdp.hkdshare.servicetest.webservice;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.hibernate.Query;
import org.hibernate.transform.Transformers;

import com.sunsheen.jfids.dsi.sysman.security.login.MD5;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;

public class ValidMethods {
	static String sstate;
	//验证服务
		public static Map validService(String serviceId){
			DBSession ss=DataBaseUtil.getHibernateSession();
			Map retMap=new HashMap();
			Query qy=ss.createSQLQuery("select * from share_service where (service_id=? or servicecode=?) and (current_timestamp() between startdate and enddate)");
			qy.setString(0, serviceId);
			qy.setString(1, serviceId);
			int cnt=qy.list().size();
			if(cnt>0){
				if(serviceId!=null&&serviceId!=""){
					int flag=0;
					String sql="select state  from share_service where service_id=? or servicecode=?";
					Query query=ss.createSQLQuery(sql);
					query.setString(0, serviceId);
					query.setString(1, serviceId);
					sstate=(String) query.uniqueResult();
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
			DBSession ss=DataBaseUtil.getHibernateSession();
			Map retMap=new HashMap();
			if(userid!=null&&userid!=""){
				if(pwd!=null&&pwd!=""){
					MD5 m=new MD5();
					String pwd1=m.getMD5ofStr(pwd);
					Query qy=ss.createSQLQuery("select * from ts_user where account=? and (password=? or password=?)");
					qy.setString(0, userid);
					qy.setString(1, pwd);
					qy.setString(2, pwd1);
					int cnt=qy.list().size();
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
			DBSession ss=DataBaseUtil.getHibernateSession();
			Map retMap=new HashMap();
			//根据资料集code 查询资料集id
			System.out.println("catalogid="+catalogid);
			System.out.println("serviceid="+serviceid);
			System.out.println("userid="+userid);
			Query qy=ss.createSQLQuery("SELECT al.* from(select (select servicecode from share_service where service_id=a.service_id) as servicecode,a.service_id,(select dataclassid from com_rescatalog where comrescatalogid=a.catalogid) as dataclassid,(select rescataen from com_rescatalog where comrescatalogid=a.catalogid) as rescatacode from share_service_user a,ts_user b where  a.userid=b.id and account=? "
					+ "union select (select servicecode from share_service where service_id=a.service_id) as servicecode,a.service_id,(select dataclassid from com_rescatalog where comrescatalogid=a.catalogid) as dataclassid,(select rescataen from com_rescatalog where comrescatalogid=a.catalogid) as rescatacode from share_service_role a,ts_user b where  a.roleid in (select roleid from ts_role_emp where ts_role_emp.ts_user_id=b.id) and account=?)al "
					+ "ORDER BY length(al.rescatacode) desc");
			qy.setString(0, userid);
			qy.setString(1, userid);
			List<Map> list=qy.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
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
			int cnt=qy.list().size();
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
			DBSession ss=DataBaseUtil.getHibernateSession();
			Map retMap=new HashMap();
			//根据资料集code 查询资料集id
			System.out.println("catalogid="+catalogid);
			Query qy=ss.createSQLQuery("select al.* from(SELECT (select dataclassid from com_rescatalog where comrescatalogid=a.catalogid) as dataclassid,(select rescataen from com_rescatalog where comrescatalogid=a.catalogid) as rescataen,"
					+ "(select rescatacode from com_rescatalog where comrescatalogid=a.catalogid) as rescatacode from share_service_user a,ts_user b where usetype='11' and  a.userid=b.id and account=? "
					+ "union SELECT (select dataclassid from com_rescatalog where comrescatalogid=a.catalogid) as dataclassid,(select rescataen from com_rescatalog where comrescatalogid=a.catalogid) as rescataen, "
					+ "(select rescatacode from com_rescatalog where comrescatalogid=a.catalogid) as rescatacode from share_service_role a,ts_user b where usetype='11' and a.roleid in (select roleid from ts_userrole where ts_role_emp.ts_user_id=b.id) and account=?) al order by length(al.rescataen) desc");
			qy.setString(0, userid);
			qy.setString(1, userid);
			List<Map> list=qy.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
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
			int cnt=qy.list().size();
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
					DBSession ss=DataBaseUtil.getHibernateSession();
					Map retMap=new HashMap();
					//根据资料集code 查询资料集id
					Query qy=ss.createSQLQuery("SELECT a.item from share_service_user a,ts_user b where usetype='11' and  a.userid=b.ts_user_id and account=? and a.catalogid=?");
					qy.setString(0, userid);
					qy.setString(1, catalogid);
					List<Map> list=qy.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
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
					int cnt=qy.list().size();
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
