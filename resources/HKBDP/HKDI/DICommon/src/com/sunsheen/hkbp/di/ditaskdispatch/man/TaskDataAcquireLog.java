package com.sunsheen.hkbp.di.ditaskdispatch.man;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Map;
import java.util.UUID;

import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;

/**
 * 接入--写入批次日志数据
 * @author Administrator
 *
 */
public class TaskDataAcquireLog {
	public static int doSomething(Map<String,Object> map){
		try {
			DBSession session = DataBaseUtil.getHibernateSession();
			String inbatid=UUID.randomUUID().toString().replace("-", "").substring(0,32);
			String taskid=map.get("taskid").toString();
			String task_name=map.get("task_name").toString();
			int successnum=(int)map.get("successnum");
			int failnum=(int)map.get("failnum");
			String batch=map.get("batch").toString();
			String starttime=map.get("starttime").toString();
			String endtime=map.get("endtime").toString();
			//intempordate
			String inway=map.get("inway").toString();
			String dataclassid=map.get("dataclassid").toString();
			String dataclassname=map.get("dataclassname").toString();
			Date date=new Date();
			SimpleDateFormat sdf=new SimpleDateFormat("yyy-MM-dd HH-mm-ss");
			String now=sdf.format(date);
			//creation_date
			int ret=session.createSQLQuery("insert into in_batch(in_batch_id,taskid,"
					+ "successnum,failnum,batch,starttime,endtime"
					+ ",inway,dataclassid,dataclassname,creation_date) "
					+ "values('"+inbatid+"','"+taskid+"',"+successnum+","+failnum+",'"+batch+"','"+starttime+"','"
					+ endtime+"','"+inway+"','"+dataclassid+"','"+dataclassname+"',CURRENT_DATE())").executeUpdate();
			return ret;
		} catch (Exception e) {
			e.printStackTrace();
			return 0;
		}
	}
}
