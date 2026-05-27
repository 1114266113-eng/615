package com.sunsheen.hkbp.rs.rescatalogmanage.common;

import java.io.IOException;
import java.net.URI;
import java.util.HashMap;
import java.util.Map;

import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.fs.Path;
import org.hibernate.transform.Transformers;
import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.remoting.WebRemote;

import com.sunsheen.hearken.common.var.ReturnMsg;
import com.sunsheen.hkbp.commmon.hdfs.tools.CommonHdfs;
import com.sunsheen.hkbp.commmon.hdfs.tools.ContantsHdfs;
import com.sunsheen.jfids.system.config.Configs;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;

@Name("com.sunsheen.hkbp.rs.rescatalogmanage.common.HdfsCatalogOperate")
public class HdfsCatalogOperate {
	private DBSession session = DataBaseUtil.getHibernateSession();
	@WebRemote
	//hdfs上新增文件夹
	public Map<String,Object> createHdfsCatalog(Map<String,Object> map){
		Map<String,Object> retMap=new HashMap<String,Object>();
		Map<String,Object> getMap=null;
		String path="/"+map.get("text").toString();
		String id=map.get("belongto").toString();
		while(true){
			getMap=getRowData(id);
			if(getMap.get("belongto").equals("root")){
				break;
			}else{
				id=getMap.get("belongto").toString();
				path="/"+getMap.get("text").toString()+path;
			}
		}
		path=Configs.get("CatalogHdfsRoot.root")+path;
		System.setProperty("HADOOP_USER_NAME", "hdfs");
		boolean flag = CommonHdfs.mkdir(path);
		if(flag){
			retMap.put("retcode", 1);
		}else{
			retMap.put("retcode", 0);
		}
		return retMap;
	}
	@WebRemote
	//hdfs上重命名文件夹
	public Map<String,Object> renameHdfsCatalog(Map<String,Object> map){
		Map<String,Object> retMap=new HashMap<String,Object>();
		Map<String,Object> getMap=null;
		String oldName=getRowData(map.get("id").toString()).get("text").toString();
		System.out.println(oldName);
		String path="/"+map.get("text").toString();
		String id=map.get("belongto").toString();
		while(true){
			getMap=getRowData(id);
			if(getMap.get("belongto").equals("root")){
				break;
			}else{
				id=getMap.get("belongto").toString();
				path="/"+getMap.get("text").toString()+path;
			}
		}
		path=Configs.get("CatalogHdfsRoot.root")+path;
		String oldPath=path.substring(0,path.lastIndexOf("/")+1)+oldName;
		System.setProperty("HADOOP_USER_NAME", "hdfs");
		boolean flag = CommonHdfs.renamedir(oldPath, path);
		if(flag){
			retMap.put("retcode", 1);
		}else{
			retMap.put("retcode", 0);
		}
		return retMap;
	}
	@WebRemote
	//hdfs上删除目录
	public Map<String,Object> delHdfsCatalog(Map<String,Object> map){
		Map<String,Object> retMap=new HashMap<String,Object>();
		Map<String,Object> getMap=null;
		String path="/"+map.get("text").toString();
		String id=map.get("belongto").toString();
		while(true){
			getMap=getRowData(id);
			if(getMap.get("belongto").equals("root")){
				break;
			}else{
				id=getMap.get("belongto").toString();
				path="/"+getMap.get("text").toString()+path;
			}
		}
		path=Configs.get("CatalogHdfsRoot.root")+path;
		System.setProperty("HADOOP_USER_NAME", "hdfs");
		boolean flag = CommonHdfs.delFile(path);
		if(flag){
			retMap.put("retcode", 1);
		}else{
			retMap.put("retcode", 0);
		}
		return retMap;
	}
	
	//查询数据库表中一条记录
	private Map<String,Object> getRowData(String id){
		Map<String,Object> retMap=null;
		retMap=(Map<String, Object>) session.createSQLQuery("select * from com_rescatalog_type where id='"+id+"'").setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();
		return retMap;
	}
/*	public static void main(String[] agrs){
		System.setProperty("HADOOP_USER_NAME", "hdfs");
		Configuration cfg = new Configuration();
		try {
			FileSystem fs = FileSystem.get(URI.create("hdfs://172.18.130.100:8020"), cfg);
			fs.rename(new Path("/testuser/liupei/test4"),new Path("/testuser/liupei/test4"));
		} catch (IOException e) {
			e.printStackTrace();
		}
	}*/
}
