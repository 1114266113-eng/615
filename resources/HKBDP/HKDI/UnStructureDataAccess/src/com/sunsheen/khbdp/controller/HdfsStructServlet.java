package com.sunsheen.khbdp.controller;

 

import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.UnsupportedEncodingException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ForkJoinPool;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

 


import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.sunsheen.jfids.system.config.Configs;
import com.sunsheen.jfids.system.security.login.Session;
import com.sunsheen.jfids.system.servlet.Servlet;

@Servlet(value = "/data/HdfsStructServlet.svt", anonymous = true)
public class HdfsStructServlet extends HttpServlet {
	public void doGet(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		try {
			req.setCharacterEncoding("utf-8");
			resp.setCharacterEncoding("utf-8");
		} catch (UnsupportedEncodingException e1) {
			e1.printStackTrace();
		}

		String baseDir = Configs.configMapping.get("CommonHdfs.baseDir")
				.toString();
		String account = Session.getCurrUser().getAccount();
		String userDir = baseDir + "/"+ account;

		ForkJoinPool forkJoinPool = new ForkJoinPool();
		HdfsDirStructCompute compute = new HdfsDirStructCompute(userDir, 1, 1, null);
		CommonTreeModel model = null;
		try {
			model = forkJoinPool.submit(compute).get();
		} catch (InterruptedException e) {
			e.printStackTrace();
		} catch (ExecutionException e) {
			e.printStackTrace();
		}

		List<CommonTreeModel> treeList = new ArrayList<>();
		treeList.add(model);
		String retData = JSON.toJSONString(treeList, SerializerFeature.WriteNullListAsEmpty, SerializerFeature.WriteNullStringAsEmpty);
//		System.out.println(retData);
		PrintWriter out = null;
		try {
			out = resp.getWriter();
		} catch (IOException e) { // TODO Auto-generated catch block
			e.printStackTrace();
		}
		out.println(retData);
		out.flush();
		// 必须有这行，不然页面不会显示 out.close();

	}

	public void doPost(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		doGet(req, resp);
	}

	public void init() throws ServletException {
		String account = Session.getCurrUser().getAccount();
		System.setProperty("HADOOP_USER_NAME", "hdfs");// 设置用户
	}
}
