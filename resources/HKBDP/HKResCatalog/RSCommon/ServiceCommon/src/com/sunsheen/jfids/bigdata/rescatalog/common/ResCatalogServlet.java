package com.sunsheen.jfids.bigdata.rescatalog.common;

import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Connection;
import java.util.HashMap;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.hibernate.transform.Transformers;

import com.alibaba.fastjson.JSON;
import com.sunsheen.jfids.bigdata.common.message.ReturnT;
import com.sunsheen.jfids.bigdata.greenplum.GPUtil;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.system.servlet.Servlet;
import com.sunsheen.jfids.util.DataBaseUtil;

@Servlet(value = "/resCatalogServlet.svt",anonymous = true)
public class ResCatalogServlet extends HttpServlet{
	protected void doGet(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		doPost(req, resp);
	}

	protected void doPost(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		resp.setCharacterEncoding("UTF-8");
		resp.setHeader("content-type", "text/html;charset=UTF-8");
		String reqType = req.getParameter("reqType");
		HashMap<String,Object> resMap = new HashMap<String,Object>();
		
		if(reqType.equals("checkRCIsUsed")){
			resMap = checkRCIsUsed(req);
		}else if(reqType.equals("deleteCatalog")){
			resMap = deleteCatalog(req);
		}
		
		PrintWriter pw = null;
		String jsonStr=JSON.toJSONString(resMap);
		
		pw = resp.getWriter();
		pw.write(jsonStr);
		pw.close();
		
	}
	
	/**
	 * 检查当前的资料集是否被使用了
	 * @param req
	 * @return
	 */
	public HashMap<String,Object> checkRCIsUsed(HttpServletRequest req){
		//检查该资料集是否已经被使用，并且相关任务正在执行
		HashMap<String,Object> resMsgMap = new HashMap<String,Object>();
		resMsgMap.put("retCode", "200");
		resMsgMap.put("retMsg", "该资料集未被使用！");
		DBSession session=DataBaseUtil.getHibernateSession();
		String resCatalogId = req.getParameter("comrescatalogid");
		HashMap<String,Object> paramMap = new HashMap<String,Object>();
		paramMap.put("id", resCatalogId);
		HashMap targetMap = (HashMap<String, Object>) session.createDySQLQuery("ResCataLogDelete.checkIsUsed",paramMap).
				setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();//查询接入任务信息
		if(!targetMap.get("con").toString().equals("0")){//说明被使用了
			resMsgMap.put("retCode", "201");
			resMsgMap.put("retMsg", "该资料集已被使用！");
		}
		
		return resMsgMap;
	}
	
	/**
	 * 删除当前的资料集
	 * 需要删除6张表的信息，包括：
	 * 1.com_rescatalog				资料集信息表
	 * 2.com_rescatalog_record		资料集信息历史表
	 * 3.com_cata_type_rel			资料集-资源目录关联表
	 * 4.com_cata_type_rel_record	资料集-资源目录股关联历史表
	 * 5.com_class_connection		资料集-数据库连接关联表
	 * 6.com_class_item_rel			资料集-元数据关联表
	 * @param req
	 * @return
	 */
	public HashMap<String,Object> deleteCatalog(HttpServletRequest req){
		Connection gpConnection = null;
		HashMap<String,Object> resMsgMap = new HashMap<String,Object>();
		resMsgMap.put("retCode", "200");
		resMsgMap.put("retMsg", "删除成功！");
		//JSON jsonData = JSONreq.getParameter("paramsData");
		String resCatalogId = req.getParameter("comrescatalogid");
		DBSession session=DataBaseUtil.getHibernateSession();
		//首先查询资料集信息
		HashMap<String, Object> dataMap = new HashMap<String, Object>();
		HashMap<String,Object> paramMap = new HashMap<String,Object>();
		paramMap.put("id", resCatalogId);
		dataMap.put("resCatalogId", resCatalogId);
		HashMap targetMap = (HashMap<String, Object>) session.createDySQLQuery("ResCataLogDelete.getResCataLogInfo",paramMap).
				setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();//查询接入任务信息
		session.beginTransaction();
		//删除资料集信息
		paramMap.put("class_id", targetMap.get("rescataen").toString());
		try{
			session.createDySQLQuery("ResCataLogDelete.deleteComRescatalog", paramMap).executeUpdate();
			session.createDySQLQuery("ResCataLogDelete.deleteComRescatalogRecord", paramMap).executeUpdate();
			session.createDySQLQuery("ResCataLogDelete.deleteComCataTypeRel", paramMap).executeUpdate();
			session.createDySQLQuery("ResCataLogDelete.deleteComCataTypeRelRecord", paramMap).executeUpdate();
			session.createDySQLQuery("ResCataLogDelete.deleteComClassConnection", paramMap).executeUpdate();
			session.createDySQLQuery("ResCataLogDelete.deleteComClassItemRel", paramMap).executeUpdate();
			//删除物理表
			gpConnection = GPUtil.getConn().getContent();
			String tableName = targetMap.get("dataclassid").toString();
			if(targetMap.get("tabletype")!=null&&!targetMap.get("tabletype").toString().equals("")){
				tableName = targetMap.get("tabletype").toString()+"."+tableName;
			}
			ReturnT rt = GPUtil.dropTable(gpConnection, tableName, false);
			if(rt.getCode()!=ReturnT.SUCCESS_CODE){
				if(!rt.getMsg().contains("表不存在")){
					throw new Exception(rt.getMsg());
				}
			}
			session.commit();
		}catch (Exception e){
			resMsgMap.put("retCode", "500");
			resMsgMap.put("retMsg", "删除失败！"+e.getMessage());
			session.rollback();
		}finally{
			GPUtil.closeConnection(gpConnection);
		}
		return resMsgMap;
	}
}
