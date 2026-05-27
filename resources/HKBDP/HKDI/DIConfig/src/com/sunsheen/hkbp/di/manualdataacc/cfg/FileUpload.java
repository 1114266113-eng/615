package com.sunsheen.hkbp.di.manualdataacc.cfg;



import java.io.File;
import java.io.FileInputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.remoting.WebRemote;







import com.sunsheen.hearken.common.config.ReadConfig;
import com.sunsheen.hkbp.di.ditaskdispatch.man.TaskDataAcquireLog;
import com.sunsheen.jfids.bigplus.store.StoreUtils;
import com.sunsheen.jfids.system.config.Configs;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;
/**
 * @since  2017/6/21
 * @author liupei
 *
 */
@Name("com.sunsheen.hkbp.di.manualdataacc.cfg.FileUpload")
public class FileUpload {
	@WebRemote
	public Map<String,Object> fileUpload(Map<String,Object> map){
		Map<String,Object> retMap=new HashMap<String, Object>();
		Map<String, Object> taskInfo=new HashMap<String, Object>();
		try {
			DBSession session=DataBaseUtil.getHibernateSession();
			//
			SimpleDateFormat sdf=new SimpleDateFormat("yyy-MM-dd HH-mm-ss");
			SimpleDateFormat sdf1=new SimpleDateFormat("yyyMMddHHmmss");
			SimpleDateFormat sdf2=new SimpleDateFormat("yyy-MM-dd HH-mm-ss");
			Date date=new Date();
			String starttime=sdf.format(date);
			String batch=sdf1.format(date);
			//
			String str=map.get("hdfs_file_name").toString();
			String strs[]=str.split("\\|");
			String fileName=strs[0];
			String realName=strs[1];
			String filePath=ReadConfig.getConfig("FielUpLoadPath.fileupdir")+"/"+realName;
			//String filePath=ReadConfig.getConfig("FielUpLoadPath.fileupdir")+"/"+realName;
			File file=new File(filePath);
			long s=file.length();
			String size=String.valueOf(s);
			FileInputStream is=new FileInputStream(file);
			//文件上传到hdfs
			String hdfsPath=ReadConfig.getConfig("FielUpLoadPath.hdfsip")+map.get("hdfs_dir_address")+"/"+fileName;
			//String hdfsPath=ReadConfig.getConfig("FielUpLoadPath.hdfsip")+ReadConfig.getConfig("FielUpLoadPath.hdfspath")+map.get("hdfs_dir_address")+"/"+fileName;
			/*----旧的方式
			IStoreClient storeClient = new HDFSStoreClient();
			IStorePath sp = StorePathUtils.getStorePath(hdfsPath);
			storeClient.store(sp, is, true);
			*/
			//调用封装的jar-
			StoreUtils.write(hdfsPath, is, true);
			
			
			is.close();
			file.delete();
			String configid=UUID.randomUUID().toString().substring(0,31);
			session.createSQLQuery("insert into in_unsda_config(configid,hdfs_file_name,hdfs_dir_address,"
					+ "creation_date,memo,hdfs_file_size) values('"+configid+"','"+fileName+"','"+hdfsPath
					+"',CURRENT_DATE(),'"+map.get("memo")+"','"+size+"')").executeUpdate();
			retMap.put("retCode", 1);
			retMap.put("retMes", "文件上传成功");
			//
			taskInfo.put("taskid", configid);
			taskInfo.put("task_name", fileName);
			taskInfo.put("successnum", 1);
			taskInfo.put("failnum", 0);
			taskInfo.put("batch", batch);
			taskInfo.put("starttime", starttime);
			Date date2=new Date();
			String endtime=sdf2.format(date2);
			taskInfo.put("endtime", endtime);
			taskInfo.put("inway", "fileup");
			taskInfo.put("dataclassid", "");
			taskInfo.put("dataclassname", "");
			int ret=TaskDataAcquireLog.doSomething(taskInfo);
			if(ret!=0){
				System.out.println("添加数据日志成功！");
			}else{
				System.out.println("添加数据日志失败！");
			}
			return retMap;
		} catch (Exception e) {
			retMap.put("retCode", 0);
			retMap.put("retMes", "文件上传失败");
			e.printStackTrace();
			return retMap;
		}
	}
}
