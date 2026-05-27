package com.sunsheen.hkbdp.hkdshare.servicetest.webservice;

import java.io.IOException;
import java.io.PrintWriter;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.sunsheen.jfids.system.servlet.Servlet;

@Servlet("/data/getData.svt")
public class ReqGridDataServlet extends HttpServlet {
			public static String gridData;
			
			protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
				response.setContentType("text/html;charset=utf-8");
				String sql=new String(request.getParameter("sql").getBytes("ISO8859-1"),"UTF-8");
				
				gridData=new ResolutionGridData().resData(sql);
				//System.out.println("data==="+gridData);
				PrintWriter pw=response.getWriter();
				pw.print(gridData);
				pw.flush();
				pw.close();
			}
			protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
				doGet(req, resp);
			}
}
