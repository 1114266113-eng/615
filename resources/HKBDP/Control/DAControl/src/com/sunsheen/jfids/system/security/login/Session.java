package com.sunsheen.jfids.system.security.login;

import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.faces.context.FacesContext;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;

import org.jboss.seam.annotations.Name;

import com.sunsheen.jfids.system.servlet.SystemPageFilter;
import com.sunsheen.jfids.system.sysman.IDepartment;
import com.sunsheen.jfids.system.sysman.IRole;
import com.sunsheen.jfids.system.sysman.ISysUser;
import com.sunsheen.jfids.util.Debug;

/**
 * @author LCK
 */
@Name("Session")
public class Session {
	public static HttpSession getHttpSession() {
		HttpServletRequest request = SystemPageFilter.threadLocal.get();
		if (request != null) {
			return request.getSession();
		} else {
			return null;
		}
	}

	/**
	 * 
	 * <p>
	 * 说明:得到当前登录用户的对象
	 * </p>
	 * 
	 * @return
	 */
	public static ISysUser getCurrUser() {
		try {
			HttpServletRequest request = SystemPageFilter.threadLocal.get();
			if (request != null) {
				return (ISysUser) request.getSession().getAttribute("currUser");
			} else {
				return null;
			}
		} catch (Exception e) {
			FacesContext context = FacesContext.getCurrentInstance();
			Map sessionMap = context.getExternalContext().getSessionMap();
			Debug.info("获取Session的第一种方法失败：" + e.getMessage() + ",尝试第二种方式..."
					+ sessionMap.get("currUser"));
			return (ISysUser) sessionMap.get("currUser");
		}
//		 return (ISysUser) Component.getInstance("currUser",
//				 ScopeType.SESSION);
//		return new ISysUser(){
//
//			@Override
//			public String getAccount() {
//				// TODO 自动生成的方法存根
//				return null;
//			}
//
//			@Override
//			public List<IDepartment> getDepart() {
//				// TODO 自动生成的方法存根
//				return null;
//			}
//
//			@Override
//			public String getId() {
//				// TODO 自动生成的方法存根
//				return null;
//			}
//
//			@Override
//			public Map<String, Object> getInfo() {
//				// TODO 自动生成的方法存根
//				return null;
//			}
//
//			@Override
//			public String getMemo() {
//				// TODO 自动生成的方法存根
//				return null;
//			}
//
//			@Override
//			public String getPassword() {
//				// TODO 自动生成的方法存根
//				return null;
//			}
//
//			@Override
//			public Set<IRole> getRole() {
//				// TODO 自动生成的方法存根
//				return null;
//			}
//
//			@Override
//			public String getUsername() {
//				// TODO 自动生成的方法存根
//				return null;
//			}
//
//			@Override
//			public void setAccount(String arg0) {
//				// TODO 自动生成的方法存根
//				
//			}
//
//			@Override
//			public void setEmpid(String arg0) {
//				// TODO 自动生成的方法存根
//				
//			}
//
//			@Override
//			public void setId(String arg0) {
//				// TODO 自动生成的方法存根
//				
//			}
//
//			@Override
//			public void setMemo(String arg0) {
//				// TODO 自动生成的方法存根
//				
//			}
//
//			@Override
//			public void setSexname(String arg0) {
//				// TODO 自动生成的方法存根
//				
//			}
//
//			@Override
//			public void setUsername(String arg0) {
//				// TODO 自动生成的方法存根
//				
//			}};
		
	}
}
