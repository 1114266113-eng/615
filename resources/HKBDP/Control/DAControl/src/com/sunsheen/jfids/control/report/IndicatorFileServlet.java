package com.sunsheen.jfids.control.report;

import java.io.BufferedOutputStream;
import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.lang.reflect.Method;
import java.net.URLEncoder;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.apache.commons.lang.time.DateUtils;
import org.hibernate.transform.Transformers;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.sun.xml.internal.messaging.saaj.util.ByteOutputStream;
import com.sunsheen.hearken.common.commondb.CommonDBUtils;
import com.sunsheen.jfids.control.service.IndicatorService;
import com.sunsheen.jfids.control.service.impl.IndicatorServiceImpl;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.system.servlet.Servlet;
import com.sunsheen.jfids.util.DataBaseUtil;

import edu.emory.mathcs.backport.java.util.Arrays;
@Servlet(value = "/IndicatorFileServlet.svt",anonymous = true)
public class IndicatorFileServlet extends HttpServlet{
	protected void doGet(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd");
		String yestDay = df.format(DateUtils.addDays(new Date(), -1));
		String fileName = "支撑工具数据采集报表"+yestDay+".xlsx";
		resp.setCharacterEncoding("UTF-8");
		resp.setHeader("Content-disposition","attachment;filename="+ URLEncoder.encode(fileName, "UTF-8"));//设置头部信息
		resp.setContentType("text/html;charset=UTF-8");

		OutputStream outs=resp.getOutputStream();//获取文件输出IO流
		ByteArrayOutputStream outs1= new ByteArrayOutputStream(1024*1024*10);
		IndicatorService ids = new IndicatorServiceImpl();
		try {
			ids.fileDownload(outs1);
		} catch (Exception e) {
			// TODO 自动生成的 catch 块
			e.printStackTrace();
		}
		outs.write(outs1.toByteArray());
		//outs = outs1;
		//BufferedOutputStream bouts=new BufferedOutputStream(outs);
		//resp.setContentType("application/x-download");//设置response内容的类型 普通下载类型
		
//		outs.write(1000);
		outs.flush();
		//bouts.flush();//这里一定要调用flush()方法
		outs.close();
		//bouts.close();
		
		
	}

	protected void doPost(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		doGet(req, resp);
	}
	
	
}
