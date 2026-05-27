package com.sunsheen.jfids.bigdata.hkdi.ssdi.second;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;

import javax.servlet.ServletException;
import javax.servlet.ServletOutputStream;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.sunsheen.jfids.system.servlet.Servlet;

@Servlet("/data/ErrorFileDownloadServlet.svt")
public class ErrorFileDownloadServlet extends HttpServlet {

	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		try {
			req.setCharacterEncoding("utf-8");
			resp.setCharacterEncoding("utf-8");
			// 设置http输出格式
			resp.setContentType("text/html;charset=utf-8");
		} catch (UnsupportedEncodingException e1) {
			e1.printStackTrace();
		}
		System.out.println("下载错误文件 >>>>>>>>>>>>>>>>>>>>>>>>.");
		String file = req.getParameter("file");
		File f = new File(file);
		if (f.exists()) {
			FileInputStream fis = new FileInputStream(f);
			String filename = URLEncoder.encode(f.getName(), "utf-8"); // 解决中文文件名下载后乱码的问题
			byte[] b = new byte[fis.available()];
			fis.read(b);
			resp.setHeader("Content-Disposition", "attachment; filename="+
					 new String("格式有误的数据.csv".getBytes("utf-8"),"iso8859-1"));
			// 获取响应报文输出流对象
			ServletOutputStream out = resp.getOutputStream();
			// 输出
			out.write(b);
			out.flush();
			out.close();
			fis.close();
			f.delete();
		}
		
	}

	@Override
	protected void doPost(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		doGet(req, resp);
	}

	@Override
	public void init() throws ServletException {
		// TODO 自动生成的方法存根
		super.init();
	}
}
