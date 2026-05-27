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

import net.sf.json.JSONArray;
import net.sf.json.JSONObject;


import com.sunsheen.jfids.bigplus.store.client.HDFSStoreClient;
import com.sunsheen.jfids.bigplus.store.client.IStoreClient;
import com.sunsheen.jfids.bigplus.store.path.IStorePath;
import com.sunsheen.jfids.bigplus.store.path.StorePathUtils;
import com.sunsheen.jfids.dsi.sysman.security.login.MD5;
import com.sunsheen.jfids.system.config.Configs;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.system.servlet.Servlet;
import com.sunsheen.jfids.util.CommonUtil;
import com.sunsheen.jfids.util.DataBaseUtil;

@Servlet(value="/data/HDFSHandle.svt" ,anonymous=true)
@SuppressWarnings("serial")
public class HDFSHandleServlet  extends HttpServlet{
	protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		response.setContentType("text/html;charset=utf-8");//x.substring(x.lastIndexOf("/")+1)
		request.setCharacterEncoding("utf-8");
		response.setCharacterEncoding("utf-8");
		Map retMap=new HashMap();
		Map m=new HashMap();
        List<FileItem> items = new ArrayList();
		String handle=request.getParameter("handle");//操作方式，upload/download/delete
		m.put("handle", handle);
		m.put("userid", request.getParameter("userid"));
		m.put("pwd", request.getParameter("pwd"));
		String dir = Configs.get("TemplateConfigs.HandleHDFSPath");//HDFS路径前缀
		//返回信息
		StringBuffer sb=new StringBuffer(),sbDetail=new StringBuffer();
		//执行新增或修改
		Date startDate = new Date();
		SimpleDateFormat sdf=new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
		long startTime = System.currentTimeMillis();//执行开始时间
		/*
		 * 上传
		 */
		InputStream is = null;
		if(request.getParameter("chooseFile")!=null && !"".equals(request.getParameter("chooseFile"))){//页面测试
			FileInputStream in=null;
			PrintWriter pw=response.getWriter();
			try {
				in = new FileInputStream(new File(Configs.get("TemplateConfigs.TempNetPath")+ "/" + new String(request.getParameter("chooseFile").getBytes("ISO8859-1"),"UTF-8")));
				is = in;
			} catch (FileNotFoundException e) {
				// TODO 自动生成的 catch 块
				e.printStackTrace();
				long endTime = System.currentTimeMillis();//执行SQL结束时间
			    float seconds = (endTime - startTime) / 1000F;//执行SQL耗时，单位为秒
			    Date endDate = new Date();
	        	Map retMap1=new HashMap();
				retMap1.put("resultCode","-3002");
				retMap1.put("resultCount","0");
				retMap1.put("requestTime", sdf.format(startDate));
				retMap1.put("responseTime", sdf.format(endDate));
				retMap1.put("takeTime", seconds);
				retMap1.put("content","输入参数有误或不全！！！");
				sb.append(JSONObject.fromObject(retMap1));
				retMap.put("content",sb.toString());
				pw.print(JSONObject.fromObject(retMap));
				pw.flush();
				pw.close();
				
			}  
//    		String HDFSPath = dir+ "/" + new String(request.getParameter("fileName").getBytes("ISO8859-1"),"UTF-8");
//    		m.put("fileName", new String(request.getParameter("fileName").getBytes("ISO8859-1"),"UTF-8"));
//            m.put("filePath", HDFSPath);  
		}
		else if(request.getParameter("input")!=null && !"".equals(request.getParameter("input"))){//C#客户端
			is = new ByteArrayInputStream(new String(request.getParameter("input").getBytes("ISO-8859-1"),"gb2312").getBytes());
//    		String HDFSPath = dir+ "/" + request.getParameter("fileName");
//    		m.put("fileName", request.getParameter("fileName"));
//            m.put("filePath", HDFSPath);  
		}
		else if(handle!=null && "upload".equals(handle)){//JAVA客户端上传
			String filePath=new String(request.getParameter("filePath").getBytes("ISO8859-1"),"UTF-8");//文件全路径，加后缀
			dir=dir+filePath.substring(0,filePath.lastIndexOf("/"));
            m.put("fileName", filePath.substring(filePath.lastIndexOf("/")+1));  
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
//	                		String HDFSPath = dir+ "/" + name;
//	                		m.put("fileName", name);
//	                        m.put("filePath", HDFSPath);  
	                    }  
	                }  
	            }  
	        } catch (Exception e) {  
				long endTime = System.currentTimeMillis();//执行SQL结束时间
			    float seconds = (endTime - startTime) / 1000F;//执行SQL耗时，单位为秒
			    Date endDate = new Date();
	        	Map retMap1=new HashMap();
				retMap1.put("resultCode","-3002");
				retMap1.put("resultCount","0");
				retMap1.put("requestTime", sdf.format(startDate));
				retMap1.put("responseTime", sdf.format(endDate));
				retMap1.put("takeTime", seconds);
				retMap1.put("content","输入参数有误或不全！！！");
				sb.append(JSONObject.fromObject(retMap1));
				retMap.put("content",sb.toString());
				pw.print(JSONObject.fromObject(retMap));
				pw.flush();
				pw.close();
	        } 
		}
		else if("download".equals(handle)){//下载
			String filePath=new String(request.getParameter("filePath").getBytes("ISO8859-1"),"UTF-8");//文件全路径，加后缀
			String HDFSPath = dir + filePath;
			m.put("filePath", HDFSPath);  
			m.put("fileName", HDFSPath.substring(HDFSPath.lastIndexOf("/")+1));
		}
		else if("delete".equals(handle)){//删除
			String filePath=new String(request.getParameter("filePath").getBytes("ISO8859-1"),"UTF-8");//文件全路径，加后缀
			String HDFSPath = dir + filePath;
			m.put("filePath", HDFSPath); 
			m.put("fileName", HDFSPath.substring(HDFSPath.lastIndexOf("/")+1));
		}else{
			PrintWriter pw=response.getWriter();
			long endTime = System.currentTimeMillis();//执行SQL结束时间
		    float seconds = (endTime - startTime) / 1000F;//执行SQL耗时，单位为秒
		    Date endDate = new Date();
        	Map retMap1=new HashMap();
			retMap1.put("resultCode","-3002");
			retMap1.put("resultCount","0");
			retMap1.put("requestTime", sdf.format(startDate));
			retMap1.put("responseTime", sdf.format(endDate));
			retMap1.put("takeTime", seconds);
			retMap1.put("content","输入参数有误或不全！！！");
			sb.append(JSONObject.fromObject(retMap1));
			retMap.put("content",sb.toString());
			pw.print(JSONObject.fromObject(retMap));
			pw.flush();
			pw.close();
		}
		retMap=validUser(m.get("userid")+"", m.get("pwd")+"");//验证权限
		if(retMap.get("retcode").equals("R000")){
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
				long endTime = System.currentTimeMillis();//执行SQL结束时间
			    float seconds = (endTime - startTime) / 1000F;//执行SQL耗时，单位为秒
			    Date endDate = new Date();
	        	Map retMap1=new HashMap();
				retMap1.put("resultCode","0");
				retMap1.put("resultCount","1");
				retMap1.put("requestTime", sdf.format(startDate));
				retMap1.put("responseTime", sdf.format(endDate));
				retMap1.put("takeTime", seconds);
				retMap1.put("content","操作成功！");
				sb.append(JSONObject.fromObject(retMap1));
				retMap.put("content",sb.toString());
				pw.print(JSONObject.fromObject(retMap));
				pw.flush();
				pw.close();
			}
			else if("download".equals(handle)){
				response.reset();
				HDFSStoreClient client = new HDFSStoreClient();
				IStorePath storePath = StorePathUtils.getStorePath(m.get("filePath").toString());
				InputStream inputStream = client.read(storePath);
				response.addHeader("Content-Disposition", "attachment; filename=\"" + m.get("fileName").toString() + "\"");
				response.setContentLength(inputStream.available());
				byte[] bytes = new byte[2048];
				ServletOutputStream outStream = response.getOutputStream();
				int readLength = 0;
				while ((readLength = inputStream.read(bytes)) != -1) {
					outStream.write(bytes, 0, readLength);
				}
				inputStream.close();
				outStream.flush();
				outStream.close();
			}
			else if("delete".equals(handle)){
				PrintWriter pw=response.getWriter();
				IStoreClient storeClient = new HDFSStoreClient();
	    		IStorePath sp = StorePathUtils.getStorePath(m.get("filePath").toString());
	    		Map retMap1=new HashMap();
	    		try {//判断是否存在该文件
	    			InputStream inputStream = storeClient.read(sp);
	    			retMap1.put("resultCount","1");
				} catch (Exception e) {
					// TODO: handle exception
					retMap1.put("resultCount","0");
				}
	    		storeClient.delete(sp); 
	    		long endTime = System.currentTimeMillis();//执行SQL结束时间
			    float seconds = (endTime - startTime) / 1000F;//执行SQL耗时，单位为秒
			    Date endDate = new Date();
				retMap1.put("resultCode","0");
				retMap1.put("requestTime", sdf.format(startDate));
				retMap1.put("responseTime", sdf.format(endDate));
				retMap1.put("takeTime", seconds);
				retMap1.put("content","操作成功！");
				sb.append(JSONObject.fromObject(retMap1));
				retMap.put("content",sb.toString());
				pw.print(JSONObject.fromObject(retMap));
				pw.flush();
				pw.close();
			}
		}else{
			PrintWriter pw=response.getWriter();
			retMap.put("content",retMap);
			pw.print(JSONObject.fromObject(retMap));
			pw.flush();
			pw.close();
		}
	}
	protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
		doGet(req, resp);
	}
	//验证用户以及权限
	public static Map validUser(String userid,String pwd){
		DBSession ss=DataBaseUtil.getHibernateSession();
		Map retMap=new HashMap();
		if(userid!=null&&userid!=""){
			if(pwd!=null&&pwd!=""){
				MD5 m=new MD5();
				pwd=m.getMD5ofStr(pwd);
				Query qy=ss.createSQLQuery("select * from ts_user where account=? and password=?");//查询用户
				qy.setString(0, userid);
				qy.setString(1, pwd);
				int cnt=qy.list().size();
				if(cnt>0){
					Query qy2=ss.createSQLQuery("select * from share_service_user where usetype='12' and userid=(select ts_user_id from ts_user where account=?)");//查询用户权限
					qy2.setString(0, userid);
					int cnt2=qy2.list().size();
					if(cnt2>0){
						retMap.put("retcode", "R000");
						retMap.put("retmsg", "服务调用成功");
					}
					else{
						retMap.put("retcode", "-1004");
						retMap.put("retmsg", "该用户没有操作HDFS权限");
						return retMap;
					}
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
}

