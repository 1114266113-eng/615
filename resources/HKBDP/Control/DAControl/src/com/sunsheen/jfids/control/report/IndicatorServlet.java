package com.sunsheen.jfids.control.report;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.hibernate.transform.Transformers;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.sunsheen.hearken.common.commondb.CommonDBUtils;
import com.sunsheen.jfids.control.service.IndicatorService;
import com.sunsheen.jfids.control.service.impl.IndicatorByHttpApi;
import com.sunsheen.jfids.control.service.impl.IndicatorServiceImpl;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.system.servlet.Servlet;
import com.sunsheen.jfids.util.DataBaseUtil;
@Servlet(value = "/IndicatorServlet.svt",anonymous = true)
public class IndicatorServlet extends HttpServlet{
	protected void doGet(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		resp.setCharacterEncoding("UTF-8");
		resp.setHeader("content-type", "text/html;charset=UTF-8");
		String reqType = req.getParameter("reqType");
		// 使用反射机制获取在本类中声明了的方法
		HashMap<String,Object> reqMap = new HashMap<>();
		reqMap.put("start",req.getParameter("start"));
		reqMap.put("end",req.getParameter("end"));
		
		reqMap.put("system",req.getParameter("system"));
		reqMap.put("reqUrl",req.getParameter("reqUrl"));
		HashMap<String,Object> resMap = new HashMap<String,Object>();
		resMap.put("retCode", "200");
		Method method = null;
		try {
			if(reqType.equals("")){
				throw new Exception("获取调用方法失败！");
			}
            // 使用反射机制获取在本类中声明了的方法
            method = getClass().getDeclaredMethod(reqType, HashMap.class,HttpServletRequest.class);
            // 执行方法
            resMap = (HashMap<String,Object>)method.invoke(this, reqMap,req);
        } catch (Exception e) {
        	e.printStackTrace();
        	resMap.put("retCode", "500");
        	resMap.put("retMsg", "请求有误！"+e.getMessage());
        }
		
		PrintWriter pw = null;
		String jsonStr=JSON.toJSONString(resMap);
		
		pw = resp.getWriter();
		pw.write(jsonStr);
		pw.close();
	}

	protected void doPost(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		doGet(req, resp);
	}
	
	public HashMap<String,Object> getDataSize(HashMap data,HttpServletRequest req){
		HashMap<String,Object> resMsgMap = new HashMap<String,Object>();
		DBSession session = DataBaseUtil.getHibernateSession();
		List gridData = session.createDySQLQuery("DataFormWH.getDataSize",new HashMap()).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
		resMsgMap.put("retCode", "200");
		resMsgMap.put("retMsg", "查询成功");
		resMsgMap.put("retData",gridData);
		return resMsgMap;
	}
	
	public HashMap<String,Object> getCatalogsPie(HashMap data,HttpServletRequest req){
		HashMap<String,Object> resMsgMap = new HashMap<String,Object>();
		DBSession session = DataBaseUtil.getHibernateSession();
		List gridData = session.createDySQLQuery("DataFormWH.getCatalogsType",new HashMap()).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
		resMsgMap.put("retCode", "200");
		resMsgMap.put("retMsg", "查询成功");
		resMsgMap.put("retData",gridData);
		return resMsgMap;
	}
	
	public HashMap<String,Object> getTaskStatePie(HashMap data,HttpServletRequest req){
		HashMap<String,Object> resMsgMap = new HashMap<String,Object>();
		HashMap<String,Object> paramMap = new HashMap<String,Object>();
		paramMap.put("date",req.getParameter("start").toString());
		DBSession session = DataBaseUtil.getHibernateSession();
		List gridData = session.createDySQLQuery("DataFormWH.getTaskState",paramMap).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
		resMsgMap.put("retCode", "200");
		resMsgMap.put("retMsg", "查询成功");
		resMsgMap.put("retData",gridData);
		System.out.println(gridData);
		return resMsgMap;
	}
	
	
	public HashMap<String,Object> getTriggerStates(HashMap data,HttpServletRequest req){
		HashMap<String,Object> resMsgMap = new HashMap<String,Object>();
		resMsgMap.put("retCode", "200");
		resMsgMap.put("retMsg", "查询成功");
		Map<String, Object> datas = null;
		IndicatorService indiS = new IndicatorServiceImpl();
		try{
			datas = indiS.triggerStates(data);
		}catch (Exception e){
			resMsgMap.put("retCode", "500");
			resMsgMap.put("retMsg", "查询失败！");
			e.printStackTrace();
		}
		resMsgMap.put("retData",datas);
		return resMsgMap;
	}
	
	public HashMap<String,Object> getDatasNumByMonth(HashMap data,HttpServletRequest req){
		HashMap<String,Object> resMsgMap = new HashMap<String,Object>();
		resMsgMap.put("retCode", "200");
		resMsgMap.put("retMsg", "查询成功");
		Map<String, Object> datas = null;
		IndicatorService indiS = new IndicatorServiceImpl();
		try{
			datas = indiS.datasNumByMonth(data);
		}catch (Exception e){
			resMsgMap.put("retCode", "500");
			resMsgMap.put("retMsg", "查询失败！");
			e.printStackTrace();
		}
		resMsgMap.put("retData",datas);
		return resMsgMap;
	}
	
	public HashMap<String,Object> getCronNumByDay(HashMap data,HttpServletRequest req){
		HashMap<String,Object> resMsgMap = new HashMap<String,Object>();
		resMsgMap.put("retCode", "200");
		resMsgMap.put("retMsg", "查询成功");
		Map<String, Object> datas = null;
		IndicatorService indiS = new IndicatorServiceImpl();
		try{
			datas = indiS.cronNumByDay(data);
		}catch (Exception e){
			resMsgMap.put("retCode", "500");
			resMsgMap.put("retMsg", "查询失败！");
			e.printStackTrace();
		}
		resMsgMap.put("retData",datas);
		return resMsgMap;
	}
	
	/**
	 * 获取本月采集数据量分布（单数据集）
	 * @param data
	 * @param req
	 * @return
	 */
	public HashMap<String,Object> getDatasNumByMonthOneCatalog(HashMap data,HttpServletRequest req){
		HashMap<String,Object> resMsgMap = new HashMap<String,Object>();
		resMsgMap.put("retCode", "200");
		resMsgMap.put("retMsg", "查询成功");
		
		data.put("rescatalogId", req.getParameter("rescatalogId"));
		
		Map<String, Object> datas = null;
		IndicatorService indiS = new IndicatorServiceImpl();
		try{
			datas = indiS.datasNumByMonthOneCatalog(data);
		}catch (Exception e){
			resMsgMap.put("retCode", "500");
			resMsgMap.put("retMsg", "查询失败！");
			e.printStackTrace();
		}
		resMsgMap.put("retData",datas);
		return resMsgMap;
	}
	
	public HashMap<String,Object> getspeedOneCatalog(HashMap data,HttpServletRequest req){
		HashMap<String,Object> resMsgMap = new HashMap<String,Object>();
		resMsgMap.put("retCode", "200");
		resMsgMap.put("retMsg", "查询成功");
		
		data.put("rescatalogId", req.getParameter("rescatalogId"));
		
		Map<String, Object> datas = null;
		IndicatorService indiS = new IndicatorServiceImpl();
		try{
			datas = indiS.getspeedOneCatalog(data);
		}catch (Exception e){
			resMsgMap.put("retCode", "500");
			resMsgMap.put("retMsg", "查询失败！");
			e.printStackTrace();
		}
		resMsgMap.put("retData",datas);
		return resMsgMap;
	}
	
	//2019-03-18 指标监控
	public HashMap<String,Object> getIndMon(HashMap data,HttpServletRequest req){
		HashMap<String,Object> resMsgMap = new HashMap<String,Object>();
		resMsgMap.put("retCode", "200");
		resMsgMap.put("retMsg", "查询成功");
		
		data.put("rescatalogId", req.getParameter("rescatalogId"));
		
		Map<String, Object> datas = null;
		IndicatorByHttpApi indiS = new IndicatorByHttpApi();
		try{
			datas = indiS.getData(data);
			if(!datas.get("retCode").toString().contains("200")){
				resMsgMap.put("retCode", "500");
				resMsgMap.put("retMsg", "查询失败！");
			}
		}catch (Exception e){
			resMsgMap.put("retCode", "500");
			resMsgMap.put("retMsg", "查询失败！");
			e.printStackTrace();
		}
		resMsgMap.put("retData",datas);
		return resMsgMap;
	}
	
	public HashMap requestJsonToMap(HttpServletRequest request) throws Exception{
		
		BufferedReader streamReader = new BufferedReader( new InputStreamReader(request.getInputStream(), "UTF-8"));
		StringBuilder responseStrBuilder = new StringBuilder();
		String inputStr;
		while ((inputStr = streamReader.readLine()) != null){
			responseStrBuilder.append(inputStr);
		}
		return JSONObject.parseObject(responseStrBuilder.toString(), HashMap.class); 
	}
	
	//------------------------------------------------190320
	/**
	 * 采集定时情况
	 * @param data
	 * @param req
	 * @return
	 */
	public HashMap<String,Object> getTaskCron(HashMap data,HttpServletRequest req){
		HashMap<String,Object> resMsgMap = new HashMap<String,Object>();
		resMsgMap.put("retCode", "200");
		resMsgMap.put("retMsg", "查询成功");
		Map<String, Object> datas = null;
		IndicatorService indiS = new IndicatorServiceImpl();
		try{
			datas = indiS.taskCron(data);
		}catch (Exception e){
			resMsgMap.put("retCode", "500");
			resMsgMap.put("retMsg", "查询失败！");
			e.printStackTrace();
		}
		resMsgMap.put("retData",datas);
		return resMsgMap;
	}
	
	public HashMap<String,Object> getDisituation(HashMap data,HttpServletRequest req){
		HashMap<String,Object> resMsgMap = new HashMap<String,Object>();
		resMsgMap.put("retCode", "200");
		resMsgMap.put("retMsg", "查询成功");
		Map<String, Object> datas = null;
		IndicatorService indiS = new IndicatorServiceImpl();
		try{
			datas = indiS.disituation(data);
		}catch (Exception e){
			resMsgMap.put("retCode", "500");
			resMsgMap.put("retMsg", "查询失败！");
			e.printStackTrace();
		}
		resMsgMap.put("retData",datas);
		return resMsgMap;
	}
	
	public HashMap<String,Object> getDiDaySituation(HashMap data,HttpServletRequest req){
		HashMap<String,Object> resMsgMap = new HashMap<String,Object>();
		resMsgMap.put("retCode", "200");
		resMsgMap.put("retMsg", "查询成功");
		Map<String, Object> datas = null;
		IndicatorService indiS = new IndicatorServiceImpl();
		try{
			datas = indiS.diDaySituation(data);
		}catch (Exception e){
			resMsgMap.put("retCode", "500");
			resMsgMap.put("retMsg", "查询失败！");
			e.printStackTrace();
		}
		resMsgMap.put("retData",datas);
		return resMsgMap;
	}
	
	public HashMap<String,Object> getDiTask(HashMap data,HttpServletRequest req){
		HashMap<String,Object> resMsgMap = new HashMap<String,Object>();
		resMsgMap.put("retCode", "200");
		resMsgMap.put("retMsg", "查询成功");
		Map<String, Object> datas = null;
		IndicatorService indiS = new IndicatorServiceImpl();
		try{
			datas = indiS.diTask(data);
		}catch (Exception e){
			resMsgMap.put("retCode", "500");
			resMsgMap.put("retMsg", "查询失败！");
			e.printStackTrace();
		}
		resMsgMap.put("retData",datas);
		return resMsgMap;
	}
	
	public HashMap<String,Object> getDiRunTop(HashMap data,HttpServletRequest req){
		HashMap<String,Object> resMsgMap = new HashMap<String,Object>();
		resMsgMap.put("retCode", "200");
		resMsgMap.put("retMsg", "查询成功");
		Map<String, Object> datas = null;
		IndicatorService indiS = new IndicatorServiceImpl();
		try{
			datas = indiS.diRunTop(data);
		}catch (Exception e){
			resMsgMap.put("retCode", "500");
			resMsgMap.put("retMsg", "查询失败！");
			e.printStackTrace();
		}
		resMsgMap.put("retData",datas);
		return resMsgMap;
	}
	
	public HashMap<String,Object> getTotalDatas(HashMap data,HttpServletRequest req){
		HashMap<String,Object> resMsgMap = new HashMap<String,Object>();
		resMsgMap.put("retCode", "200");
		resMsgMap.put("retMsg", "查询成功");
		Map<String, Object> datas = null;
		IndicatorService indiS = new IndicatorServiceImpl();
		try{
			datas = indiS.getTotalDatas(data);
		}catch (Exception e){
			resMsgMap.put("retCode", "500");
			resMsgMap.put("retMsg", "查询失败！");
			e.printStackTrace();
		}
		resMsgMap.put("retData",datas);
		return resMsgMap;
	}
}
