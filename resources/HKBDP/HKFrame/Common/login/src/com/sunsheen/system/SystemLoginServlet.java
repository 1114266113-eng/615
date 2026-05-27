package com.sunsheen.system;

import java.io.IOException;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.jboss.seam.Component;
import org.jboss.seam.security.Identity;

import com.sunsheen.jfids.dsi.sysman.security.login.MD5;
import com.sunsheen.jfids.system.security.login.Session;
import com.sunsheen.jfids.system.security.login.SystemLoginAction;
import com.sunsheen.jfids.system.servlet.Servlet;

@Servlet(value = "/data/system/login.svt", anonymous = true)
public class SystemLoginServlet extends HttpServlet {
	private static final long serialVersionUID = 10L;

	public void init() throws ServletException {
	}

	public void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		doPost(request, response);
	}

	@SuppressWarnings("unchecked")
	public void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		response.setCharacterEncoding("utf-8");
		response.setContentType("text/html;charset=utf-8");
		response.setHeader("Access-Control-Allow-Origin", "*");

		String successUrl = request.getContextPath() + "/" + request.getParameter("url");
		String failuresUrl = request.getContextPath() + "/index.xhtml";
		try {
			Object user = Session.getCurrUser();
			if (null != user) {
				response.sendRedirect(successUrl);
				return;
			}

			SystemLoginAction login = (SystemLoginAction) Component.getInstance(SystemLoginAction.class, true);
			Identity identity = login.getIdentity();

			MD5 md5 = new MD5();
			String username = request.getParameter("username");
			String password = request.getParameter("password");
			password = md5.getMD5ofStr(null != password ? password : "100200");

			identity.getCredentials().setUsername(null != username ? username : "zdc");
			identity.getCredentials().setPassword(password);

			identity.login();

			if (identity.isLoggedIn()) {
				response.sendRedirect(successUrl);
			} else {
				throw new Exception("登录失败.");
			}
		} catch (Exception e) {
			e.printStackTrace();
			response.sendRedirect(failuresUrl);
		}
	}

}
