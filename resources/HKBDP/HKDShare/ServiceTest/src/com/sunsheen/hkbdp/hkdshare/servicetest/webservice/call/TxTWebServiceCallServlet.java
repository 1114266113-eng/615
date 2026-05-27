package com.sunsheen.hkbdp.hkdshare.servicetest.webservice.call;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.hibernate.Query;
import org.hibernate.transform.Transformers;

import net.sf.json.JSONObject;

import com.sunsheen.hkbdp.hkdshare.serviceconfig.check.CreateTxt;
import com.sunsheen.hkbdp.hkdshare.serviceconfig.serviceAnalysis.DataTypeTo;
import com.sunsheen.hkbdp.hkdshare.servicetest.webservice.MethodResolution;
import com.sunsheen.jfids.system.config.Configs;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.system.servlet.Servlet;
import com.sunsheen.jfids.util.CommonUtil;
import com.sunsheen.jfids.util.DataBaseUtil;



@Servlet(value="/data/txtwebservice.svt" ,anonymous=true)
@SuppressWarnings("serial")
public class TxTWebServiceCallServlet  extends HttpServlet{
	protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		DataTypeTo too = new DataTypeTo();
		response.setContentType("text/html;charset=utf-8");
		String ip=request.getServerName();//如localhost,127.0.0.1
		String port=request.getServerPort()+"";
		String pname=request.getContextPath();
		String url="http://"+ip+":"+port+pname;	
		//System.out.println("url---------------------------------"+url);
		String urlQuery=request.getQueryString();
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
		String isTest="T";
		String elements=request.getParameter("elements");
		String dataCode=request.getParameter("dataCode");
		String dataFormat="txtfile";
		String orderBy=request.getParameter("orderBy");
		String rowCount = "100";//默认为100条
		if(request.getParameter("rowCount")!=null && !"".equals(request.getParameter("rowCount"))){
			rowCount=request.getParameter("rowCount");
		}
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
			m.put("apply_tpye", data.get("apply_type"));
			m.put("cid", data.get("cids"));
			m.put("sid", data.get("service_id"));
		}else{
			m.put("isMore", "F");
			String[] eles=elements.split(",");
			String es="'";
			for(int i=0;i<eles.length;i++){
				if(es.equals("'")){
					es+=eles[i]+"'";
				}else{
					es+=",'"+eles[i]+"'";
				}
			}
			
			List datas=getDataCode(sid,dataCode,es);
			if(datas.size()<=1){//单数据集
				Map data = (Map) datas.get(0);
				m.put("dataCode",data.get("dataclassid"));
				m.put("apply_type", data.get("apply_type"));
				m.put("elements2", data.get("elements2"));
				m.put("elements", data.get("elements"));
				m.put("cid", data.get("comrescatalogid"));
				m.put("sid", data.get("service_id"));
				m.put("rescataname", data.get("rescataname"));
				m.put("elementsname", data.get("elementsname"));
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
					if(i==0){
						apply_type=data2.get("apply_type").toString();
						service_id=data2.get("service_id").toString();
						elements2=elements2+","+data2.get("elements2");
						elementss=elementss+","+data2.get("elements");
					}
					else if (i > 0){//去除重复的字段，只保留主表的
						String[] temp1=data2.get("elements").toString().split(",");
						String[] temp2=data2.get("elements2").toString().split(",");
						String str3=data2.get("elements3")+"";
						for(int j=0;j<temp1.length;j++){
							if(!str3.contains(temp1[j])){
								str1=str1+","+temp1[j];
							}
						}
						if(str1.length()>1){
							data2.put("elements", str1.substring(1));
							elementss=elementss+","+data2.get("elements");
						}
						for(int j=0;j<temp2.length;j++){
							if(!str3.contains(temp2[j].substring(0, temp2[j].indexOf(" as")))){
								str2=str2+","+temp2[j];
							}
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
		
		if(keys!=null && keys!=""){
			m.put("keys", keys);
			//所有的参数字段，并赋值
			String[] zds=keys.split(",");
			for(int i=0;i<zds.length;i++){
				m.put(zds[i], request.getParameter(zds[i]));
			}
		}else{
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
//						m.put(key_value[0],key_value[1]);	
					}
				}
			} catch (Exception e) {
				// TODO: handle exception
			}
			m.put("keys",keys);
		}
		m.put("orderBy", orderBy);
		PrintWriter pw=response.getWriter();
		//sql信息拼装加传递
		List<Map<String,Object>> listType = too.getList();
		String sql=new MethodResolution(m,listType).sql;
		if(sql != null && !"".equals(sql)){
			if(!rowCount.equals("")){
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
				retMap=wsc.callTxt(m);
			}else{
				retMap=new RestCall().callTxt(m);
			}
			//服务测试返回参数
			if(isTest.equals("T")){
				retMap.put("sql", sql);
				CreateTxt creatt = new CreateTxt();
				String temp1 = m.get("rescataname") +"\r\n"+ retMap.get("content").toString().substring(retMap.get("content").toString().indexOf("key=")+4);//linux换行符为\n
				try {
					String[] eles=elements.split(",");
					String[] elesname= m.get("elementsname").toString().split(",");
					for(int i=0;i<eles.length;i++){
						for(int j=0;j<elesname.length;j++){
							if(eles[i].equals(elesname[j].substring(elesname[j].indexOf("as")+3))){
								temp1=temp1.replaceAll(eles[i].toUpperCase(), elesname[j].substring(0,elesname[j].indexOf(" as")));
							}
						}
					}
					Map retTxt = creatt.createServicetxt(temp1,m.get("rescataname").toString());
					if(retMap.get("retcode").equals("1")){//成功保存成文件
						
					}
				} catch (Exception e) {
					// TODO 自动生成的 catch 块
					e.printStackTrace();
				}
				retMap.put("content", retMap.get("content").toString());
				pw.print(JSONObject.fromObject(retMap));
			}else{
				//服务调用成功的返回参数
				if(retMap.get("retcode").equals("R000")){
					pw.print(retMap.get("content").toString());
				}else{
					pw.print(retMap.get("content").toString());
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
	public static List getDataCode(String serviceid,String tableEn,String eles){
		List<Map<String,Object>> listType = new ArrayList<Map<String,Object>>();
		Map<String,Object> datas = new HashMap<String,Object>();
		DBSession db=DataBaseUtil.getHibernateSession();
		/*
		 *查询是否是虚拟资料集 
		 */
		List m=new ArrayList();
		Map m1=new HashMap();
		m1.put("count", 0);
		Query qy1=db.createSQLQuery("SELECT count(1) AS count,invented_catalog_id FROM invented_catalog WHERE invented_catalog_id in"
				+ " (SELECT rescatalogid from share_rescatalog_detail where type='11' and service_id=(select service_id from share_service where servicecode=?))"
				+ " and catalogen=? GROUP BY invented_catalog_id");
		qy1.setString(0, serviceid);
		qy1.setString(1, tableEn);
		try {
			m1=(Map) qy1.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list().get(0);
			datas.put("invented_catalog_id",  m1.get("invented_catalog_id"));
		} catch (Exception e) {
			// TODO: handle exception
		}
		if(Integer.parseInt(m1.get("count").toString())>0){//是虚拟资料集
			Query qy=db.createSQLQuery("select distinct  a.comrescatalogid,b.service_id,(select group_concat(a.dataclassid,'.',el.name_item  ORDER BY field(el.name_en,"+eles+")) from (select rescataid,name_item,name_en from com_class_item_rel where name_en in ("+eles+")) el where el.rescataid = a.comrescatalogid) as elements ,"
					+ " (select group_concat(a.dataclassid,'.',el2.name_item,' as ', el2.name_en  ORDER BY field(el2.name_en,"+eles+")) from (select rescataid,name_item,name_en from com_class_item_rel where name_en in ("+eles+")) el2 where el2.rescataid = a.comrescatalogid) as elements2 ,"
							+ "(SELECT group_concat(a.dataclassid,'.',name_item) FROM com_class_item_rel WHERE rescataid = a.comrescatalogid AND name_item IN (SELECT DISTINCT(dataitemcode) from invented_detail where invented_catalog_id=? and rescatalogid=a.comrescatalogid ORDER BY invented_rel_id) order by name_en) AS elements3,"
							+ "a.dataclassid ,b.apply_type from com_rescatalog a,share_service b ,share_rescatalog_detail c where  b.service_id=c.service_id and b.servicecode=? AND a.comrescatalogid in (SELECT DISTINCT(rescatalogid) from invented_detail where invented_catalog_id=?)"
							+ " ORDER BY Length(dataclassid)");
			qy.setString(0, m1.get("invented_catalog_id").toString());
			qy.setString(1, serviceid);
			qy.setString(2, m1.get("invented_catalog_id").toString());
			System.out.println("query---------------------2");
			m=qy.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
		}
		else{
			/*
			 * 不是虚拟资料集
			 */
			Query qy=db.createSQLQuery("select distinct  a.comrescatalogid,b.service_id,(select group_concat(el.name_item) from(select name_item from com_class_item_rel where rescataid=(select comrescatalogid from com_rescatalog where rescataen=?) and name_en in ("+eles+") ORDER BY field(name_en,"+eles+")) el) as elements ,"
					+ " (select group_concat(el2.name_item,' as ', el2.name_en) from(select name_item,name_en from com_class_item_rel where rescataid=(select comrescatalogid from com_rescatalog where rescataen=?) and name_en in ("+eles+") ORDER BY field(name_en,"+eles+")) el2) as elements2 ,"
							+ "a.dataclassid ,b.apply_type,a.rescatacode,(select count(1) from com_rescatalog where com_rescatalog.dataclassid=a.dataclassid) as countonly,"
							+ "(select group_concat(el2.name,' as ', el2.name_en) from(select name,name_en from com_class_item_rel where rescataid=(select comrescatalogid from com_rescatalog where rescataen=?) and name_en in ("+eles+") ORDER BY field(name_en,"+eles+")) el2) as elementsname "
							+ "from com_rescatalog a,share_service b ,share_rescatalog_detail c where  b.service_id=c.service_id and a.comrescatalogid=rescatalogid and b.servicecode=? and a.rescataen=?");
			qy.setString(0, tableEn);
			qy.setString(1, tableEn);
			qy.setString(2, tableEn);
			qy.setString(3, serviceid);
			qy.setString(4, tableEn);
			Map m2=new HashMap();
			m2=(Map)qy.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list().get(0);
			m.add(m2);
			datas.put("rescataen", tableEn);
			listType=db.createDySQLQuery("DataAnalysis.getonly_catalog", datas).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();//查詢全部字段和類型
		}
		return m;
		
	}
	//获取多数据集的dataCode,elements,服务id,服务类型
	public static Map getDataCodeByMore(String serviceid,DataTypeTo too){
		List<Map<String,Object>> listType = new ArrayList<Map<String,Object>>();
		Map<String,Object> datas = new HashMap<String,Object>();
		DBSession db=DataBaseUtil.getHibernateSession();
		Map m1=new HashMap();//查询是否有虚拟资料集
		Query qy1=db.createSQLQuery("SELECT GROUP_CONCAT(DISTINCT(a.catalogen)) as dataCode3,"
				+ "GROUP_CONCAT(DISTINCT(e.rescataen)) as dataCode2,"
				+ "a.invented_catalog_id as cids,c.service_id,c.apply_type,GROUP_CONCAT(distinct d.dataitemcode) as elements,'11' as types FROM invented_catalog a,share_service_data b,share_service c,share_data_detail d,com_rescatalog e WHERE a.invented_catalog_id = b.rescatalogid and b.service_catalog_id=c.service_catalog_id and c.service_catalog_id=d.service_catalog_id AND b.catalogtype='11' AND e.comrescatalogid in (SELECT DISTINCT(rescatalogid) from invented_detail where invented_detail.invented_catalog_id=a.invented_catalog_id) and  c.servicecode=? group by c.service_id ORDER BY length(rescataen)");
		qy1.setString(0, serviceid);
		m1=(Map)qy1.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list().get(0);
		Map m=new HashMap();
		Query qy=db.createSQLQuery("SELECT GROUP_CONCAT(distinct a.rescataen) as dataCode,group_concat(distinct a.comrescatalogid) as cids,c.service_id,c.apply_type,GROUP_CONCAT(distinct d.dataitemcode) as elements,'00' as types FROM com_rescatalog a,share_service_data b,share_service c,share_data_detail d WHERE a.comrescatalogid = b.rescatalogid and b.service_catalog_id=c.service_catalog_id and c.service_catalog_id=d.service_catalog_id AND b.catalogtype='00' and  c.servicecode=? group by c.service_id");
		qy.setString(0, serviceid);
		Map m2=new HashMap();
		m2=(Map) qy.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list().get(0);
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
		for (int i = 0; i < temp.length; i++) {
		if (!"".equals(temp[i]) && temp[i] != null)
		  sb.append("'" +temp[i]+ "',");
		}
		String result = sb.toString();
		String tp = result.substring(result.length() - 1, result.length());
		if (",".equals(tp)){
			result = result.substring(0, result.length() - 1);
		}else{
		}
		datas.put("rescataen", result);
		listType=db.createDySQLQuery("DataAnalysis.getlAll_catalog", datas).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();//查詢全部字段和類型
		too.setList(listType);//设置字段到转换
		return m;
		
	}
}
