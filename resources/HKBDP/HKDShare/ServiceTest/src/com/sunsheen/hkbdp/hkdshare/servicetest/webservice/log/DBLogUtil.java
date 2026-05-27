package com.sunsheen.hkbdp.hkdshare.servicetest.webservice.log;

import java.util.HashMap;
import java.util.Map;

import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;



public class DBLogUtil {
	  	private Map data;
	    public DBLogUtil(Map data) {
	        super();
	        this.data = data;
	    }
	    public Map getData() {
	        return data;
	    }
	    public void setData(Map data) {
	        this.data = data;
	    }
	    public void send() {
	        new Thread(){
	            public void run() {
	    			DBSession ss=DataBaseUtil.getHibernateSession();
	    			try{
	    				ss.beginTransaction();
	    				System.out.println(data);
	    				int i=ss.createDySQLQuery("Log.insertLog", data).executeUpdate();
	    				ss.commit();
	    			}catch(Exception e){
	    				e.printStackTrace();
	    				ss.rollback();
	    			}
	    			finally{
	    				ss.close();
	    			}
	            }
	        }.start();
	    }
//		public static Map insertLog(Map data){
//			DBSession ss=DataBaseUtil.getHibernateSession();
//			HashMap retMap=new HashMap();
//			retMap.put("retcode", "0");
//			retMap.put("retmsg", "日志更新成功");
//			try{
//				ss.beginTransaction();
//				int i=ss.createDySQLQuery("Log.insertLog", data).executeUpdate();
//				if(i<=0){
//					retMap.put("retcode", "-1");
//					retMap.put("retmsg", "日志更新失败！");
//				}
//				ss.commit();
//			}catch(Exception e){
//				retMap.put("retcode", "-1");
//				retMap.put("retmsg", "日志更新失败！");
//				e.printStackTrace();
//				ss.rollback();
//			}
//			return retMap;
//			
//		}
}
