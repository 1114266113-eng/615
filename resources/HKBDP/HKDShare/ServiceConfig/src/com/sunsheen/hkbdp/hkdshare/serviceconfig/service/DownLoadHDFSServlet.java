package com.sunsheen.hkbdp.hkdshare.serviceconfig.service;

import java.io.IOException;
import java.io.InputStream;

import javax.servlet.ServletException;
import javax.servlet.ServletOutputStream;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;


import com.sunsheen.jfids.bigplus.store.client.HDFSStoreClient;
import com.sunsheen.jfids.bigplus.store.path.IStorePath;
import com.sunsheen.jfids.bigplus.store.path.StorePathUtils;
import com.sunsheen.jfids.system.security.login.Session;
import com.sunsheen.jfids.system.servlet.Servlet;

@Servlet("/data/downloadShareHDFSfile.svt")
public class DownLoadHDFSServlet extends HttpServlet {

	private static final long serialVersionUID = 1L;

	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		response.setContentType("text/html;charset=utf-8");
		String filepath = request.getParameter("pathArray");
		if (filepath == null) {
			return;
		}
		String fileName = FormatData.getFileName(filepath);
		String nameArray = request.getParameter("nameArray");
		// 拿到乱码反向查找 iso-8859-1 码表，获取原始数据，再构造一个字符串让它去查找UTF-8 码表，已得到正常数据
		filepath = new String(filepath.getBytes("iso-8859-1"), "UTF-8");
		
		String username = Session.getCurrUser().getUsername();
		try {
			HDFSStoreClient client = new HDFSStoreClient();
			IStorePath storePath = StorePathUtils.getStorePath(filepath);
			InputStream inputStream = client.read(storePath);
			response.addHeader("Content-Disposition", "attachment; filename=\"" + nameArray + "\"");
			response.setContentLength(inputStream.available());
			byte[] bytes = new byte[1024];
			ServletOutputStream outStream = response.getOutputStream();
			int readLength = 0;
			while ((readLength = inputStream.read(bytes)) != -1) {
				outStream.write(bytes, 0, readLength);
			}
			inputStream.close();
			outStream.flush();
			outStream.close();
		} catch (Exception e) {
			e.printStackTrace();
		}
		
	}

	@Override
	protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
		doGet(req, resp);
	}
}