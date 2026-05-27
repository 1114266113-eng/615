package com.sunsheen.hkbdp.hkdshare.serviceconfig.manashare;

import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.sunsheen.hkbdp.hkdshare.serviceconfig.service.PutNullObj;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;

public class HadleShareLog {
	private List<Map<String, Object>> data;
    public HadleShareLog(List<Map<String, Object>> data) {
        super();
        this.data = data;
    }
    public List<Map<String, Object>> getData() {
        return data;
    }
    public void setData(List<Map<String, Object>> data) {
        this.data = data;
    }
    public void insert() {
        new Thread(){
            public void run() {
            	//DBSession session = DataBaseUtil.getHibernateSession();
        		//java.sql.Connection con = session.connection();//获取jdbc连接
            	java.sql.Connection con=DataBaseUtil.getConnection();
            	try {
        				con.setAutoCommit(false); // 插入数据库
        				SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");//设置日期格式
        				String dates=df.format(new Date());// new Date()为获取当前系统时间
        				PreparedStatement psss = null;
        				String sqlinsert="insert into share_data_handle " +
        							"(data_handle_id,catalogname,service_id,rowid,userid,handle_date)" +
        							"  values(?,?,?,?,(select ts_user_id from ts_user where account=?),?)";	
        				psss = con.prepareStatement(sqlinsert);
        				for(int i =0; i < data.size() ; i++){
        					UUID uuid1 =UUID.randomUUID();
        					String uuids = uuid1.toString().replace("-", "");
        					psss.setString(1, uuids);
        					psss.setString(2, PutNullObj.putnull(data.get(i).get("catalogname")));
        					psss.setString(3, PutNullObj.putnull(data.get(i).get("service_id")));
        					psss.setString(4, PutNullObj.putnull(data.get(i).get("rowid")));
        					psss.setString(5, PutNullObj.putnull(data.get(i).get("userid")));
        					psss.setString(6, dates);
        					psss.addBatch();
        				}
        				psss.executeBatch();
        				con.commit();
        				con.close();
        			} catch (SQLException e) {
        				e.printStackTrace();
        				//session.rollback();
        				try {
							con.rollback();
						} catch (SQLException e1) {
							// TODO 自动生成的 catch 块
							e1.printStackTrace();
						}
        			} finally{
	    				//session.close();
        				try {
							con.close();
						} catch (SQLException e) {
							// TODO 自动生成的 catch 块
							e.printStackTrace();
						}
	    			}
            }
        }.start();
    }
    public void del() {
        new Thread(){
            public void run() {
//            	DBSession session = DataBaseUtil.getHibernateSession();
//        		java.sql.Connection con = session.connection();//获取jdbc连接
        		java.sql.Connection con=DataBaseUtil.getConnection();
        		try {
        				con.setAutoCommit(false); // 插入数据库
        				PreparedStatement psss = null;
        				String sqlinsert="delete from share_data_handle where userid=(select ts_user_id from ts_user where account=?) and catalogname=? and rowid=?";	
        				psss = con.prepareStatement(sqlinsert);
        				for(int i =0; i < data.size() ; i++){
        					psss.setString(1, PutNullObj.putnull(data.get(0).get("userid")));
        					psss.setString(2, PutNullObj.putnull(data.get(0).get("catalogname")));
        					psss.setString(3, PutNullObj.putnull(data.get(i).get("RID")));
        					psss.addBatch();
        				}
        				psss.executeBatch();
        				con.commit();
        				con.close();
        			} catch (SQLException e) {
        				e.printStackTrace();
        				//session.rollback();
        				try {
							con.rollback();
						} catch (SQLException e1) {
							// TODO 自动生成的 catch 块
							e1.printStackTrace();
						}
        			}finally{
	    				//session.close();
        				try {
							con.close();
						} catch (SQLException e) {
							// TODO 自动生成的 catch 块
							e.printStackTrace();
						}
	    			}
            }
        }.start();
    }
	
}
