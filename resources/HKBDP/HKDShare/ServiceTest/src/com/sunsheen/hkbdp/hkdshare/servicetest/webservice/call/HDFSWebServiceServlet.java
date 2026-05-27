package com.sunsheen.hkbdp.hkdshare.servicetest.webservice.call;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.URI;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.servlet.ServletException;
import javax.servlet.ServletOutputStream;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.apache.commons.fileupload.FileItem;
import org.apache.commons.fileupload.FileItemFactory;
import org.apache.commons.fileupload.disk.DiskFileItemFactory;
import org.apache.commons.fileupload.servlet.ServletFileUpload;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.fs.Path;
import org.hibernate.Query;
import org.hibernate.transform.Transformers;
import org.jboss.seam.contexts.TestLifecycle;

import net.sf.json.JSONArray;
import net.sf.json.JSONObject;

import com.sunsheen.hkbdp.hkdshare.serviceconfig.serviceAnalysis.DataTypeTo;
import com.sunsheen.hkbdp.hkdshare.servicetest.webservice.log.DBLogUtil;
import com.sunsheen.jfids.bigplus.store.client.HDFSStoreClient;
import com.sunsheen.jfids.bigplus.store.client.IStoreClient;
import com.sunsheen.jfids.bigplus.store.path.IStorePath;
import com.sunsheen.jfids.bigplus.store.path.StorePathUtils;
import com.sunsheen.jfids.system.config.Configs;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.system.init.SystemInit;
import com.sunsheen.jfids.system.servlet.Servlet;
import com.sunsheen.jfids.util.CommonUtil;
import com.sunsheen.jfids.util.DataBaseUtil;

@Servlet(value="/data/HDFSWebService.svt" ,anonymous=true)
@SuppressWarnings("serial")
public class HDFSWebServiceServlet  extends HttpServlet{
	protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		DataTypeTo too = new DataTypeTo();
		response.setContentType("text/html;charset=utf-8");
		request.setCharacterEncoding("utf-8");
		response.setCharacterEncoding("utf-8");
		Map retMap=new HashMap();
		String ip=request.getServerName();//如localhost,127.0.0.1
		Map m=new HashMap();
        List<FileItem> items = new ArrayList();
		String handle=request.getParameter("handle");//操作方式，upload/download
		String dataCode=request.getParameter("dataCode");//资料集英文名
		m.put("handle", handle);
		m.put("dataCode", dataCode);
		m.put("userid", request.getParameter("userid"));
		m.put("pwd", request.getParameter("pwd"));
		m.put("userip", ip);
		String isRest="F";
		String isTest="F";
		if(request.getParameter("isRest")!=null&&request.getParameter("isRest")!=""){
			isRest=request.getParameter("isRest");
		}
		Map map1 = getUrl(dataCode);
		String Url = "null";
		if(map1.get("url")!=null && !"".equals(map1.get("url")) && !"null".equals(map1.get("url"))){
			Url = map1.get("url").toString();
		}
		String dir = Configs.get("TemplateConfigs.FormalHDFSPath")+ "/" + Url;
		m.put("dir", dir);//路径
		/*
		 * 上传
		 */
		InputStream is = null;
		if(request.getParameter("chooseFile")!=null && !"".equals(request.getParameter("chooseFile"))){//页面测试
			FileInputStream in=null;
			try {
				in = new FileInputStream(new File(Configs.get("TemplateConfigs.TempNetPath")+ "/" + new String(request.getParameter("chooseFile").getBytes("ISO8859-1"),"UTF-8")));
				is = in;
			} catch (FileNotFoundException e) {
				// TODO 自动生成的 catch 块
				e.printStackTrace();
				PrintWriter pw=response.getWriter();
	        	Map retMap1=new HashMap();
				retMap1.put("content","输入参数有误或不全！！！");
				pw.print(JSONObject.fromObject(retMap1));
				pw.flush();
				pw.close();
				
			}  
    		String HDFSPath = dir+ "/" + new String(request.getParameter("fileName").getBytes("ISO8859-1"),"UTF-8");
    		m.put("fileName", new String(request.getParameter("fileName").getBytes("ISO8859-1"),"UTF-8"));
            m.put("filePath", HDFSPath);  
		}
		else if(request.getParameter("input")!=null && !"".equals(request.getParameter("input"))){//C#客户端
			is = new ByteArrayInputStream(new String(request.getParameter("input").getBytes("ISO-8859-1"),"gb2312").getBytes());
    		String HDFSPath = dir+ "/" + request.getParameter("fileName");
    		m.put("fileName", request.getParameter("fileName"));
            m.put("filePath", HDFSPath);  
		}
		else if(handle!=null && "upload".equals(handle)){//JAVA客户端上传
			PrintWriter pw=response.getWriter();
	        FileItemFactory factory = new DiskFileItemFactory();  
	        ServletFileUpload upload = new ServletFileUpload(factory);  
	        File directory = null; 
	        try {  
	            items = upload.parseRequest(request);  
	            // 得到所有的文件  
	            Iterator<FileItem> it = items.iterator();  
	            while (it.hasNext()) {  
	                FileItem fItem = (FileItem) it.next();  
	                String fName = "";  
	                Object fValue = null;  
	                if (fItem.isFormField()) { // 普通文本框的值 
	                    fName = fItem.getFieldName();  
	                    fValue = fItem.getString("UTF-8");  
	                    m.put(fName, fValue);  
	                } else { // 获取上传文件的值 
	                    fName = fItem.getFieldName();  
	                    fValue = fItem.getInputStream();
	                    String name = fItem.getName();  
	                    if(name != null && !("".equals(name))) {
	                    	is = fItem.getInputStream();
	                		String HDFSPath = dir+ "/" + name;
	                		m.put("fileName", name);
	                        m.put("filePath", HDFSPath);  
	                    }  
	                }  
	            }  
	        } catch (Exception e) {  
	        	Map retMap1=new HashMap();
				retMap1.put("content","输入参数有误或不全！！！");
				pw.print(JSONObject.fromObject(retMap1));
				pw.flush();
				pw.close();
	        } 
	        if(m.get("filePath")==null || "".equals(m.get("filePath"))){
	        	Map retMap1=new HashMap();
				retMap1.put("content","输入参数有误或不全！！！");
				pw.print(JSONObject.fromObject(retMap1));
				pw.flush();
				pw.close();
	        }
		}
		else if("download".equals(handle)){//下载
			String fileName=new String(request.getParameter("fileName").getBytes("ISO8859-1"),"UTF-8");//文件名，加后缀
			String HDFSPath = dir+ "/" + fileName;
			System.out.println("下载地址："+HDFSPath);
			m.put("filePath", HDFSPath);  
			m.put("fileName", fileName);
			m.put("fileName2", request.getParameter("fileName"));//设置输出流头
		}
		else{
			PrintWriter pw=response.getWriter();
			Map retMap1=new HashMap();
			retMap1.put("content","输入参数有误或不全！！！");
			pw.print(JSONObject.fromObject(retMap1));
			pw.flush();
			pw.close();
		}
		
		if(isRest.equals("F")){
			WebServiceCall wsc = CommonUtil.getServiceFromScaDomain("wsCallCompositeJ_comwsCall", WebServiceCall.class);
			retMap=wsc.callHDFS(m);
		}else{
			retMap=new RestCall().callHDFS(m);
		}
		
		if(retMap.get("retcode").equals("R000")){
			Date startDate = new Date();
			SimpleDateFormat sdf=new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
			long startTime = System.currentTimeMillis();//执行开始时间
			if(handle!=null && "upload".equals(handle)){//上传
				try {
					 Configuration conf = new Configuration();  
				     FileSystem fs = FileSystem.get(URI.create(dir), conf);  
				     if (!fs.exists(new Path(dir))) { 
				    	 System.out.println("HDFS上该文件夹不存在！");
				         fs.mkdirs(new Path(dir));  
				      }  
				       fs.close();  
				} catch (Exception e) {
					// TODO: handle exception
					e.printStackTrace();
					System.out.println("文件夹创建失败！");
				}
				PrintWriter pw=response.getWriter();
				IStoreClient storeClient = new HDFSStoreClient();
	    		IStorePath sp = StorePathUtils.getStorePath(dir+"/"+m.get("fileName"));
	    		storeClient.store(sp, is, true); 
				String jsondata= new String(request.getParameter("jsondata").getBytes("ISO8859-1"),"UTF-8");
				saveData(dataCode,jsondata,dir+"/"+m.get("fileName"),too);
				long endTime = System.currentTimeMillis();//执行SQL结束时间
			    float seconds = (endTime - startTime) / 1000F;//执行SQL耗时，单位为秒
			    Date endDate = new Date();
			    StringBuffer sb=new StringBuffer(),sbDetail=new StringBuffer();
	    		Map retMap1=new HashMap();
	    		Map retMap2=new HashMap();
				retMap1.put("returnMsg","操作成功！");
				retMap1.put("resultCode","0");
				retMap1.put("resultCount","1");
				retMap1.put("requestTime", sdf.format(startDate));
				retMap1.put("responseTime", sdf.format(endDate));
				retMap1.put("takeTime", seconds);
				sb.append(JSONObject.fromObject(retMap1));
				retMap2.put("content",sb.toString());
				m.put("state", "11");
				m.put("data_count", "1");
				m.put("all_time", seconds);
				pw.print(JSONObject.fromObject(retMap2));
				pw.flush();
				pw.close();
			}
			else if("download".equals(handle)){
				response.reset();
				HDFSStoreClient client = new HDFSStoreClient();
				IStorePath storePath = StorePathUtils.getStorePath(m.get("filePath").toString());
				try {
					InputStream inputStream = client.read(storePath);
					response.addHeader("Content-Disposition", "attachment; filename=\"" + m.get("fileName2").toString() + "\"");
					response.setContentLength(inputStream.available());
					byte[] bytes = new byte[2048];
					ServletOutputStream outStream = response.getOutputStream();
					int readLength = 0;
					while ((readLength = inputStream.read(bytes)) != -1) {
						outStream.write(bytes, 0, readLength);
					}
					long endTime = System.currentTimeMillis();//执行SQL结束时间
				    float seconds = (endTime - startTime) / 1000F;//执行SQL耗时，单位为秒
					m.put("state", "11");
					m.put("data_count", "1");
					m.put("all_time", seconds);
					inputStream.close();
					outStream.flush();
					outStream.close();
				} catch (Exception e) {
					// TODO: handle exception
					e.printStackTrace();
					PrintWriter pw=response.getWriter();
					long endTime = System.currentTimeMillis();//执行SQL结束时间
				    float seconds = (endTime - startTime) / 1000F;//执行SQL耗时，单位为秒
				    Date endDate = new Date();
					Map retMap1=new HashMap();
					retMap1.put("returnMsg","File does not exist");
					retMap1.put("resultCode","-8002");
					retMap1.put("resultCount","0");
					retMap1.put("requestTime", sdf.format(startDate));
					retMap1.put("responseTime", sdf.format(endDate));
					retMap1.put("takeTime", seconds);
					m.put("state", "00");
					m.put("data_count", "0");
					m.put("all_time", seconds);
					pw.print(JSONObject.fromObject(retMap1));
					pw.flush();
					pw.close();
				}
			}
		}else{
			PrintWriter pw=response.getWriter();
			pw.print(retMap);
			pw.flush();
			pw.close();
		}
		Map logs = getLogData(m);
		DBLogUtil savelogs = new DBLogUtil(logs);
		savelogs.send();
	}
	protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
		doGet(req, resp);
	}
	/*
	 * 查询路径
	 */
	public static Map getUrl(String dataCode){
		Map ret = new HashMap();
		DBSession db=DataBaseUtil.getHibernateSession();
		Query qy=db.createSQLQuery("SELECT url from com_file_type_copy where com_file_type_copy.rescataen=? or com_file_type_copy.code=?");
		qy.setString(0, dataCode);
		qy.setString(1, dataCode);
		try {
			ret=(Map) qy.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list().get(0);
		} catch (Exception e) {
			// TODO: handle exception
		}
		return ret;
	}
	/*
	 * 保存数据
	 */
	public Map saveData(String dataCode,String jsondata,String filePath,DataTypeTo too){
		Map ret = new HashMap();
		List<Map<String,Object>> listType = new ArrayList<Map<String,Object>>();
		String elements="";
		String values="";
		JSONObject jsons = new JSONObject();
		DBSession db=DataBaseUtil.getHibernateSession();
		Query qy1=db.createSQLQuery("SELECT t.name_item,t.name_en, (case when (d.datetype is null or d.datetype='') then t.datatype else d.datetype end) AS datetype "
				+ "FROM (SELECT mydatatype, datetype,databasetype FROM com_data_type_mapping)d RIGHT JOIN "
				+ "(select a.name_item ,a.name_en,a.datatype FROM com_data_item a WHERE a.comdataitemid IN (select dataitemid from com_class_item_rel where rescataid in "
				+ "(select comrescatalogid from com_rescatalog where rescataen=?))) "
				+ "t ON t.datatype = d.mydatatype and d.databasetype='oracle'");
		qy1.setString(0, dataCode);
		listType=qy1.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();//查詢全部字段和類型
		too.setList(listType);//设置字段到转换
		List<Map<String,Object>> listTypes = too.getList();
		Query qy=db.createSQLQuery("SELECT comrescatalogid,dataclassid from com_rescatalog where rescataen=? or rescataen=?");
		qy.setString(0, dataCode);
		qy.setString(1, dataCode);
		Map m=(Map) qy.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list().get(0);
		try {
			jsons = JSONObject.fromObject(jsondata);
			Map formData = (Map) jsons;
			formData.remove("FILE_URL");//去除存放路径字段
			for(Object key:formData.keySet()){
				String nameitem=getNameItem(key.toString(),m.get("comrescatalogid").toString());
				if(elements.equals("")){
					elements=nameitem+"";
					values=DataTypeTo.toType(formData.get(key)+"",nameitem,listTypes);
				}else{
					elements+=","+nameitem;
					values+=","+DataTypeTo.toType(formData.get(key)+"",nameitem,listTypes);
				}
			}
			UUID uuid =UUID.randomUUID();
			String ID=uuid.toString().replace("-", "");//ID
			String sql = "INSERT INTO "+m.get("dataclassid").toString().toUpperCase()+" ("+m.get("dataclassid").toString()+"_ID,D_STORAGE_SITE,"+elements+") VALUES ('"+ID+"','"+filePath+"',"+values+")";
			saveOracle(sql);
		} catch (Exception e) {
			// TODO: handle exception
		}
		return ret;
	}
	/*
	 * 存入oracle
	 */
	public boolean saveOracle(String sql){
		DBSession ss = null;
		TestLifecycle.beginTest(SystemInit.getServletContext(),
				new HashMap());
		ss=DataBaseUtil.getStatelessHibernateSession("JRK");
//		DBSession ss=DataBaseUtil.getHibernateSession("JRK");
		try {
			Query query=ss.createSQLQuery(sql);
			query.executeUpdate();
			ss.commit();
		} catch (Exception e) {
			e.printStackTrace();
			// TODO: handle exception
			ss.rollback();
			return false;
		}
		return true;
		
	}
	//获取单数据集的字段名称
		public static String getNameItem(String elements,String rescatalogid){
			DBSession db=DataBaseUtil.getHibernateSession();
			String m="";
			//System.out.println(serviceid+"============="+tableEn);
			Query qy=db.createSQLQuery("SELECT name_item FROM com_class_item_rel where name_en=? and rescataid=?");
			qy.setString(0, elements);
			qy.setString(1, rescatalogid);
			Map<String,Object> result=(Map<String,Object>) qy.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();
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
		    retData.put("dataclassid", data.get("dataCode"));
		    retData.put("userid", data.get("userid"));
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
		    if(data.get("handle")!=null && "upload".equals(data.get("handle"))){
		    	 retData.put("useway", "文件上传");
		    }
		    else{
		    	 retData.put("useway", "文件下载");
		    }
		    Map m=new HashMap();
		   for(Object key:data.keySet()){
			   m.put(key, data.get(key));
		   }
		   m.remove("itemcodes");
		   m.remove("keys");
		   m.remove("url");
		   m.remove("sql");
		   m.remove("filePath");
		   m.remove("fileName2");
		   m.remove("pwd");
		   m.remove("dir");
		   retData.put("call_param", m);
		   return retData;
		}
			
}

