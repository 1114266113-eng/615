package com.sunsheen.hkbdp.hkdshare.serviceconfig.service;

import java.io.File;
import java.io.FileInputStream;
import java.io.OutputStream;
import java.net.URI;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.io.IOUtils;
import org.hibernate.transform.Transformers;
import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.remoting.WebRemote;

import com.sunsheen.hearken.commonword.WordUtil;
import com.sunsheen.jfids.bigplus.store.client.HDFSStoreClient;
import com.sunsheen.jfids.bigplus.store.client.IStoreClient;
import com.sunsheen.jfids.bigplus.store.path.IStorePath;
import com.sunsheen.jfids.bigplus.store.path.StorePathUtils;
import com.sunsheen.jfids.system.config.Configs;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;
@Name("com.sunsheen.hkbdp.hkdshare.serviceconfig.service.ServiceWord")
public class ServiceWord {
	/*
	 * 存到HDFS
	 */
	@WebRemote
	public Map<String, Object> createServiceWordHDFS(HashMap<String, Object> data,HashMap<String, Object> dyData) {
		Map<String, Object> retMap = new HashMap<String, Object>();
		DBSession session = DataBaseUtil.getHibernateSession();
		try {
			//服务配置信息
			String webserurl=dyData.get("webserurl")+"";
			String resturl=dyData.get("resturl")+"";
			Map<String, Object> serviceData = (Map<String, Object>) session.createDySQLQuery("ServiceDocs.selectServiceById", dyData)
					.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();
			serviceData.put("webserurl", webserurl);
			serviceData.put("resturl", resturl);
			//服务参数信息
			List<Map<String, Object>> paramList = session.createDySQLQuery("ServiceDocs.selectDetail", dyData)
					.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
			//服务说明文档
			List<Map<String, Object>> docsList = session.createDySQLQuery("ServiceDocs.selectByServiceID", dyData)
					.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
			List<String []> callParams = new ArrayList<String[]>();//表格数据
			List<String []> returnPrams = new ArrayList<String[]>();
			int callIndex = 4;
			for (int i = 0; i < paramList.size(); i++) {
				Map<String, Object> paramMap = paramList.get(i);
				String [] param = new String[5];
				param[1] = PutNullObj.putnull(paramMap.get("dataitemname"));
				param[2] = PutNullObj.putnull(paramMap.get("dataitemcode"));
				param[3] = PutNullObj.putnull(paramMap.get("datatype"));
				param[4] = PutNullObj.putnull(paramMap.get("dataneed"));
				param[0] = ""+callIndex++;
				callParams.add(param);
			}
			//获取模板文档路径
			String systemPath = this.getClass().getClassLoader().getResource(".").getPath();
			String filePath = systemPath+Configs.get("TemplateConfigs.serviceTemplate");
			//创建文档工具类
			WordUtil wu = new WordUtil(filePath);
			//根据服务配置信息，替换服务说明
			wu.replaceAll(serviceData);
			//动态写入参数
			wu.writeTable(1, callParams);
			//另存服务文档，生成目标服务说明文档
			String targetPath = Configs.get("TemplateConfigs.serviceDocsPath");
			String serviceName = serviceData.get("servicename")+"接口说明文档.docx";
			String docID = UUID.randomUUID().toString().replaceAll("-", "");
			wu.finish(targetPath+File.separator+docID+".docx");
			String targetUrl = Configs.get("TemplateConfigs.serrviceUrl");//连接地址
			String docFile=targetPath+File.separator+docID+".docx";
			
			FileInputStream input = null;
			input = new FileInputStream(docFile);
			IStoreClient storeClient = new HDFSStoreClient();
			IStorePath sp = StorePathUtils.getStorePath(targetUrl+"/"+docID+".docx");
			storeClient.store(sp, input, true);
//			String doc_HDFS = com.sunsheen.jfids.bigplus.store.StoreUtils.writeToHDFS(input, serviceName).substring(5);
//			System.out.println("-------doc_HDFS---------"+doc_HDFS);
			//删除历史服务文档记录及硬盘上的文件
			for (int i = 0; i < docsList.size(); i++) {
				String serviceFilePath = docsList.get(i).get("doc_local_path")+File.separator+docsList.get(i).get("doc_local_name");
				File file = new File(serviceFilePath);
				if (file.exists() && file.isFile()) {
					file.delete();
				}
			}
			session.createDySQLQuery("ServiceDocs.delete", dyData).executeUpdate();
			//生成新的服务文档记录
			Map<String, Object> docMap = new HashMap<String, Object>();
			docMap.put("service_docs_id", docID);
			docMap.put("service_id", dyData.get("service_id"));
			docMap.put("doc_local_name", docID+".docx");
			docMap.put("doc_server_name", serviceName);
			docMap.put("doc_local_path", targetPath);
			session.createDySQLQuery("ServiceDocs.insert", docMap).executeUpdate();	
			retMap.put("retcode", "1");
			retMap.put("retmsg", "操作成功");
		} catch (Exception e) {
			retMap.put("retcode", "0");
			retMap.put("retmsg", "操作失败");
			e.printStackTrace();
		}
		return retMap;
	}
	/*
	 * 存到本地
	 */
	@WebRemote
	public Map<String, Object> createServiceWord(HashMap<String, Object> data,HashMap<String, Object> dyData) {
		Map<String, Object> retMap = new HashMap<String, Object>();
		DBSession session = DataBaseUtil.getHibernateSession();
		try {
			//服务配置信息
			String webserurl=dyData.get("webserurl")+"";
			String resturl=dyData.get("resturl")+"";
			System.out.println(webserurl+"xxxx"+webserurl.length());
			String serviceurl=webserurl.substring(0, webserurl.length()-19)+"/data/webservice.svt";
			Map<String, Object> serviceData = (Map<String, Object>) session.createDySQLQuery("ServiceDocs.selectServiceById", dyData)
					.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();
			if(serviceData==null){
				serviceData = new HashMap<String, Object>();	
			}
			serviceData.put("webserurl", webserurl);
			serviceData.put("resturl", resturl);
			serviceData.put("serviceurl", serviceurl);
			//服务参数信息
			List<Map<String, Object>> paramList = session.createDySQLQuery("ServiceDocs.selectDetail", dyData)
					.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
			//服务说明文档
			List<Map<String, Object>> docsList = session.createDySQLQuery("ServiceDocs.selectByServiceID", dyData)
					.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
			List<Map<String, Object>> catalogList=new ArrayList<Map<String, Object>>();
			List<Map<String, Object>> itemList=new ArrayList<Map<String, Object>>();
			if("theall".equals(serviceData.get("serviceway"))){//查询多数据集的虚拟资料集和虚拟字段信息
				System.out.println("xxxxxxxxxxxxxxxxxxxx");
				catalogList=session.createDySQLQuery("ServiceDocs.selectShareCatalog", dyData)
						.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
				itemList=session.createDySQLQuery("ServiceDocs.selectShareCatalogItem", dyData)
						.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
			}
			if("theonly".equals(serviceData.get("serviceway")) || "thefile".equals(serviceData.get("serviceway"))){//查询单数据集的关联资料集和公共字段信息
				System.out.println("yyyyyyyyyyyy");
				catalogList=session.createDySQLQuery("ServiceDocs.selectCatalog", dyData)
						.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
				itemList=session.createDySQLQuery("ServiceDocs.selectCatalogItem", dyData)
						.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
//				serviceData.put("ifmanyone", "");
//				for(int i = 0 ; i < catalogList.size(); i++){
//					if(Integer.parseInt(catalogList.get(i).get("countclassid").toString())>1){
//						Map<String, Object> mapCatalog = new HashMap<String,Object>();
//						mapCatalog.put("name_en", "rescatalogid");
//						mapCatalog.put("name", "资料集ID");
//						mapCatalog.put("datatype", "VARCHAR2");
//						mapCatalog.put("length", "32");
//						itemList.add(mapCatalog);
//						serviceData.put("ifmanyone", "【由于存在多个资料集共用一个物理表，请在查询条件中添加过滤rescatalogid(资料集ID)】");
//						break;
//					}
//				}
			}
			List<String []> callParams = new ArrayList<String[]>();//表格数据
			List<String []> catalogParams = new ArrayList<String[]>();//表格数据
			List<String []> itemParams = new ArrayList<String[]>();//表格数据
			DecimalFormat    df   = new DecimalFormat("######0"); 
			int callIndex = 6;
			for (int i = 0; i < paramList.size(); i++) {//第一个表格
				Map<String, Object> paramMap = paramList.get(i);
				String [] param = new String[5];
				param[1] = PutNullObj.putnull(paramMap.get("dataitemname"));
				param[2] = PutNullObj.putnull(paramMap.get("dataitemcode"));
				param[3] = PutNullObj.putnull(paramMap.get("content"));
				param[4] = PutNullObj.putnull(paramMap.get("dataneed"));
				param[0] = ""+callIndex++;
				callParams.add(param);
			}
			if("theall".equals(serviceData.get("serviceway"))){
				String [] param = new String[5];
				param[1] = "是否是多数据集";
				param[2] = "isMore";
				param[3] = "多数据集接口必选此参数，并赋值为T";
				param[4] = "必选参数";
				param[0] = ""+callIndex++;
				callParams.add(param);
			}
			int catalogIndex = 1;
			for (int i = 0; i < catalogList.size(); i++) {//第二个表格
				Map<String, Object> paramMap = catalogList.get(i);
				String [] param = new String[4];
				param[1] = PutNullObj.putnull(paramMap.get("rescataen"));
				param[2] = PutNullObj.putnull(paramMap.get("rescatacode"));
				param[3] = PutNullObj.putnull(paramMap.get("rescataname"));
				param[0] = ""+catalogIndex++;
				catalogParams.add(param);
			}
			int itemIndex = 1;
			for (int i = 0; i < itemList.size(); i++) {//第三个表格
				Map<String, Object> paramMap = itemList.get(i);
				String [] param = new String[5];
				param[1] = PutNullObj.putnull(paramMap.get("name_en"));
				param[2] = PutNullObj.putnull(paramMap.get("name"));
				param[3] = PutNullObj.putnull(paramMap.get("datatype"));
				if(paramMap.get("length")!=null && !"".equals(paramMap.get("length"))){
					param[4] =df.format(Double.valueOf(paramMap.get("length").toString()));
				}
				else{
					param[4] =df.format(Double.valueOf(0));
				}
				param[0] = ""+itemIndex++;
				itemParams.add(param);
			}
			//获取模板文档路径
			String systemPath = this.getClass().getClassLoader().getResource(".").getPath();
			String filePath = systemPath+Configs.get("TemplateConfigs.serviceTemplate");
//			String createfilePath = systemPath+"shareservice";
//			/*
//			 * 判断文件夹是否存在
//			 */
//			File files =new File(createfilePath);    
//			//如果文件夹不存在则创建    
//			if  (!files .exists()  && !files .isDirectory())      
//			{       
//			    System.out.println("//不存在");  
//			    files .mkdir();    
//			} else   
//			{  
//			    System.out.println("//目录存在");  
//			}  
			//创建文档工具类
			WordUtil wu = new WordUtil(filePath);
			//根据服务配置信息，替换服务说明
			wu.replaceAll(serviceData);
			//动态写入参数
			wu.writeTable(1, callParams);
			wu.writeTable(11, catalogParams);
			wu.writeTable(12, itemParams);
			//存HDFS
			String targetPath = Configs.get("TemplateConfigs.serviceDocsPath");
			String serviceName = serviceData.get("servicename")+"接口说明文档.docx";
			String docID = UUID.randomUUID().toString().replaceAll("-", "");
			wu.finish(targetPath+File.separator+docID+".docx");
			String targetUrl = Configs.get("TemplateConfigs.serrviceUrl");//连接地址
			String docFile=targetPath+File.separator+docID+".docx";
			
			try {
				 Configuration conf = new Configuration();  
			     FileSystem fs = FileSystem.get(URI.create(targetUrl), conf,"hdfs");  
			     if (!fs.exists(new Path(targetUrl))) { 
			    	 System.out.println("HDFS上该文件夹不存在！");
			         fs.mkdirs(new Path(targetUrl));  
			      }  
			       fs.close();  
			} catch (Exception e) {
				// TODO: handle exception
				e.printStackTrace();
				System.out.println("文件夹创建失败！");
			}
			FileInputStream input = null;
			input = new FileInputStream(docFile);
			//IStoreClient storeClient = new HDFSStoreClient();
			IStorePath sp = StorePathUtils.getStorePath(targetUrl+"/"+docID+".docx");
			//storeClient.store(sp, input, true);
			
			//----------------指定用户
			String location = sp.getStoreLocation();
			FileSystem fs = null;
		    Configuration conf = null;
			conf = new Configuration();
	        //conf.set("fs.defaultFS", "hdfs://store01.hdp:8020");
	        
	        fs = FileSystem.get(URI.create(location),conf,"hdfs"); //最后一个参数为用户名
	        OutputStream out = fs.create(new Path(location), true);
			IOUtils.copyBytes(input, out, 4096, true);
			fs.close();
			//--------------
			//另存服务文档，生成目标服务说明文档
//			String serviceName = serviceData.get("servicename")+"接口说明文档.docx";
//			String docID = UUID.randomUUID().toString().replaceAll("-", "");
//			wu.finish(createfilePath+File.separator+docID+".docx");
//			String docFile=createfilePath+File.separator+docID+".docx";
			
//			FileInputStream input = null;
//			input = new FileInputStream(docFile);
			//删除历史服务文档记录及硬盘上的文件
//			for (int i = 0; i < docsList.size(); i++) {
//				String serviceFilePath =createfilePath+"//"+docsList.get(i).get("doc_local_name");
//				File file = new File(serviceFilePath);
//				if (file.exists() && file.isFile()) {
//					file.delete();
//				}
//			}
			session.createDySQLQuery("ServiceDocs.delete", dyData).executeUpdate();
			//生成新的服务文档记录
			Map<String, Object> docMap = new HashMap<String, Object>();
			docMap.put("service_docs_id", docID);
			docMap.put("service_id", dyData.get("service_id"));
			docMap.put("doc_local_name", docID+".docx");
			docMap.put("doc_server_name", serviceName);
			docMap.put("doc_local_path", targetUrl);
			session.createDySQLQuery("ServiceDocs.insert", docMap).executeUpdate();	
			retMap.put("retcode", "1");
			retMap.put("retmsg", "操作成功");
		} catch (Exception e) {
			retMap.put("retcode", "0");
			retMap.put("retmsg", "操作失败");
			e.printStackTrace();
		}
		return retMap;
	}

}
