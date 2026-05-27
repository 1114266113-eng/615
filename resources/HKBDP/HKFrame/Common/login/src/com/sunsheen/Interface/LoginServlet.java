package com.sunsheen.Interface;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.HashMap;
import java.util.Map;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.jboss.seam.security.Identity;

import com.alibaba.fastjson.JSONObject;
import com.sunsheen.jfids.dsi.sysman.security.login.LoginImpl;
import com.sunsheen.jfids.dsi.sysman.security.login.MD5;
import com.sunsheen.jfids.dsi.sysman.security.login.SysUser;
import com.sunsheen.jfids.gson.Gson;
import com.sunsheen.jfids.system.security.login.Session;
import com.sunsheen.jfids.system.servlet.Servlet;

@Servlet(value = "/data/Interface/login.svt",anonymous=true)  // 登录
public class LoginServlet extends HttpServlet{
	private static final long serialVersionUID = 1L;
//	private static final String CONTENT_TYPE = "text/html; charset=utf-8";

	public void init() throws ServletException {
	}
	public void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		doPost(request,response);	
	}

	@SuppressWarnings("unchecked")
	public void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {	
		JSONObject json = new JSONObject();
		Gson gson = new Gson();

		response.setCharacterEncoding("utf-8");
		response.setContentType("text/html;charset=utf-8");
		response.setHeader("Access-Control-Allow-Origin", "*");

		try{
			Identity identity = Identity.instance();

			Object dataStr = request.getParameter("data");
			System.out.println("data:"+dataStr);
			Map<String, Object> paramMap = null;
			if(null != dataStr && !"".equals(dataStr)){
				paramMap = gson.fromJson(dataStr.toString(), Map.class);
				
				identity.getCredentials().setPassword((String)paramMap.get("password"));
				identity.getCredentials().setUsername((String)paramMap.get("username"));
				LoginImpl login = new LoginImpl();
				HashMap<String, Object> data = new HashMap<String, Object>();
				data.put("account", identity.getCredentials().getUsername());
				MD5 m = new MD5();
				data.put("password",
						m.getMD5ofStr(identity.getCredentials().getPassword()));
			//	request.getSession().setAttribute("currUser", login.doLogin(identity, data));
				identity.login();
				if(identity.isLoggedIn()){
					json.put("retcode", "1");
					json.put("retmsg","登录成功。");
					
					SysUser currUser = new SysUser();
					currUser = (SysUser) Session.getCurrUser();
					json.put("executor", Session.getCurrUser().getDepart().get(0).getId());
					json.put("depid", Session.getCurrUser().getDepart().get(0).getId());  //部门ID
					json.put("depname", Session.getCurrUser().getDepart().get(0).getText()); //部门名称
					json.put("userid", Session.getCurrUser().getId());          //用户ID
					json.put("username", Session.getCurrUser().getUsername());  //用户名称
					json.put("roleId", currUser.getRole());  //用户名称
				}
				else{
					json.put("retcode", "0");
					json.put("retmsg", "登录失败,用户名或密码错误。");
				}
			}
		} catch (Exception e) {
			e.printStackTrace();
			json.put("retcode", "0");
			json.put("retmsg","登录异常。");
		}
		finally{		
			PrintWriter out = null;
			out = response.getWriter();
			out.println(json);
			out.flush();
			out.close();
		}
	}

}
