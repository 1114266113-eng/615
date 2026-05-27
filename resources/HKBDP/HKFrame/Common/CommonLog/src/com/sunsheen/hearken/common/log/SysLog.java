package com.sunsheen.hearken.common.log;

import java.util.HashMap;
import java.util.UUID;

import org.jboss.seam.ScopeType;
import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.Scope;
import org.jboss.seam.annotations.remoting.WebRemote;

import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;
@Name("com.sunsheen.gbd.log.SysLog")
@Scope(ScopeType.SESSION)
public class SysLog {
	/**
	 * 
	 * @param model_name 模块名称
	 * @param handle_type 操作类型 （0：新增；1：修改；2：删除；3：查询）
	 * @param handle_name 操作名（新增或修改或删除）
	 * @param describes 操作详细说明
	 * @param handle_target 操作目标（指操作的对象，即表名）
	 * @param marjoy_key 操作表的主键值
	 * @param status 操作状态（成功/失败）
	 * @return 成功返回true,否则返回false
	 * @author LiuHL
	 * @
	 */
	@WebRemote
	public static boolean saveOpLog(String model_name, String handle_type,String handle_name, String describes, String handle_target,
			 String marjoy_key, String status) {
		DBSession session = DataBaseUtil.getStatelessHibernateSession();
		try {
			HashMap<String, Object> map = new HashMap<String, Object>();
			if("插入".equals(handle_name))
			{
				handle_name="新增";
			}
			map.put("handle_type", handle_type);
			map.put("handle_name", handle_name);
			map.put("handle_target", handle_target);
			map.put("describes", describes);
			map.put("marjoy_key", marjoy_key);
			map.put("status", status);
			map.put("model_name", model_name);
			map.put("handle_id", UUID.randomUUID().toString().replace("-", ""));
			int n = session.createDySQLQuery("Handle.syslogInsert", map).executeUpdate();
			if (n > 0) {
				return true;
			}
			return false;
		} catch (Exception e) {
			e.printStackTrace();
			return false;
		}finally{
			session.close();
		}
	}
	
	@WebRemote
	public static boolean saveLoginLog(String model_name, String handle_type,String handle_name, String describes, String handle_target,
			 String marjoy_key, String status, String userid, String username ,String userIp) {
		DBSession session = DataBaseUtil.getHibernateSession();
		try {
			HashMap<String, Object> map = new HashMap<String, Object>();
			if("插入".equals(handle_name))
			{
				handle_name="新增";
			}
			map.put("handle_type", handle_type);
			map.put("handle_name", handle_name);
			map.put("handle_target", handle_target);
			map.put("describes", describes);
			map.put("marjoy_key", marjoy_key);
			map.put("status", status);
			map.put("model_name", model_name);
			map.put("handle_id", UUID.randomUUID().toString().replace("-", ""));
			map.put("userid", userid);
			map.put("username", username);
			map.put("userip", userIp);
			int n = session.createDySQLQuery("Handle.LoginlogInsert", map).executeUpdate();
			if (n > 0) {
				return true;
			}
			return false;
		} catch (Exception e) {
			e.printStackTrace();
			return false;
		}
	}
	
}
