package com.sunsheen.jfids.hkac.controller;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.servlet.http.HttpSession;

import org.codehaus.jackson.JsonNode;
import org.codehaus.jackson.map.ObjectMapper;
import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.remoting.WebRemote;

import com.alibaba.druid.proxy.jdbc.JdbcParameter.TYPE;
import com.sunsheen.jfids.hkac.entities.CompNode;
import com.sunsheen.jfids.hkac.entities.ReturnT;
import com.sunsheen.jfids.hkac.entities.CompNode.Payload;
import com.sunsheen.jfids.hkac.exceptions.CompXMLFileException;
import com.sunsheen.jfids.hkac.service.CompProcesser;
import com.sunsheen.jfids.hkac.service.CompXMLParser;
import com.sunsheen.jfids.hkac.util.StringUtil;
import com.sunsheen.jfids.slf4j.Logger;
import com.sunsheen.jfids.slf4j.LoggerFactory;
import com.sunsheen.jfids.system.config.Configs;
import com.sunsheen.jfids.system.security.login.Session;
/**
 * 分类管理
 * @author 14064
 *
 */
@Name("com.sunsheen.jfids.hkac.controller.ClassfyManagment")
public class ClassfyManagment {
	private static final Logger LOGGER = LoggerFactory.getLogger(ClassfyManagment.class);
	
	private static CompProcesser processer = ComponentConfiguration.processer;
	private static CompXMLParser parser = ComponentConfiguration.parser;
	public static final String TYPE = "hkda";
	
	private String xmlPathString = null;
	
	public ClassfyManagment() {
		HttpSession session = Session.getHttpSession(); 
		xmlPathString = session.getServletContext().getRealPath(Configs.get("Paths.xmlPath")); 
	}
	
	
	@WebRemote
	public ReturnT<?> add(Map<String, Object> params) {
		System.out.println(params);
		String classfy = (String) params.get("classfy");//分类名
		String memo = (String) params.get("memo");//备注
		
		try {
			if (StringUtil.isEmpty(classfy)) {
				return ReturnT.FAIL.setMsg("分类名不能为空");
			}
			Path xmlPath = Paths.get(xmlPathString, classfy +".xml");
			CompNode rootNode = new CompNode(classfy);
			rootNode.setMemo(memo);
			Payload rootpayload = new Payload();
			rootpayload.setType(TYPE);
			rootNode.setPayload(rootpayload);
			
			processer.addXML(rootNode, xmlPath);
			LOGGER.info("added successful!");
			System.out.println("added successful!");
			return ReturnT.SUCCESS.setMsg("保存成功");
		} catch(CompXMLFileException e){
			e.printStackTrace();
			LOGGER.error(e.getMessage());
			return ReturnT.FAIL.setMsg("该分类已存在");
		} catch (Exception e) {
			e.printStackTrace();
			LOGGER.error(e.getMessage());
			return ReturnT.FAIL.setMsg("保存失败:" + e.getMessage());
		}
		
	}
	@WebRemote
	public ReturnT<?> update(Map<String, Object> params) {
		System.out.println(params);
		String before = (String) params.get("before");//分类名
		String classfy = (String) params.get("classfy");//分类名
		String memo = (String) params.get("memo");//备注
		
		try {
			if (StringUtil.isEmpty(classfy)) {
				return ReturnT.FAIL.setMsg("分类名不能为空");
			}
			if (StringUtil.isEmpty(before)) {
				return ReturnT.FAIL.setMsg("原分类名不能为空");
			}
			Path xmlPath = Paths.get(xmlPathString, before +".xml");
			CompNode rootNode = new CompNode(classfy);
			rootNode.setMemo(memo);
			rootNode.getPayload().setType(TYPE);
			
			processer.updateupdateXML(rootNode, xmlPath);
			LOGGER.info("update successful!");
			System.out.println("update successful!");
			return ReturnT.SUCCESS.setMsg("修改成功");
		} catch(CompXMLFileException e){
			e.printStackTrace();
			LOGGER.error(e.getMessage());
			return ReturnT.FAIL.setMsg("该分类已存在");
		} catch (Exception e) {
			e.printStackTrace();
			LOGGER.error(e.getMessage());
			return ReturnT.FAIL.setMsg("修改失败:" + e.getMessage());
		}
		
	}
	@WebRemote
	public ReturnT<?> del(Map<String, Object> params) {
		System.out.println(params);
		String classfy = (String) params.get("classfy");//分类名
		
		try {
			if (StringUtil.isEmpty(classfy)) {
				return ReturnT.FAIL.setMsg("分类名不能为空");
			}
			Path xmlPath = Paths.get(xmlPathString, classfy +".xml");
			Files.delete(xmlPath);
			LOGGER.info("delete successful!");
			System.out.println("delete successful!");
			return ReturnT.SUCCESS.setMsg("删除成功");
		} catch(NoSuchFileException e){
			e.printStackTrace();
			LOGGER.error(e.getMessage());
			return ReturnT.FAIL.setMsg("删除失败：该分类不存在");
		} catch (Exception e) {
			e.printStackTrace();
			LOGGER.error(e.getMessage());
			return ReturnT.FAIL.setMsg("删除失败:" + e.getMessage());
		}
		
	}
	
	@WebRemote
	public ReturnT<?> addToClassify(Map<String, Object> params) {
		System.out.println(params);
		String classfy = (String) params.get("typeList");//分类名
		String path = (String) params.get("path");//待管理的算法路径
		
		try {
			if (StringUtil.isEmpty(classfy)) {
				return ReturnT.FAIL.setMsg("分类名不能为空");
			}
			if (StringUtil.isEmpty(path)) {
				return ReturnT.FAIL.setMsg("算法路径不能为空");
			}
			Path waiteManagePath = Paths.get(path);
			Path xmlPath = Paths.get(xmlPathString, classfy +".xml");
			CompNode waiteManage = parser.decode(waiteManagePath);
			waiteManage.setBelongto(classfy);
			if (processer.isExist(xmlPath, waiteManage)) {
				return ReturnT.FAIL.setMsg("算法已存在于该分类中");
			}
			System.out.println(CompXMLParser.mapper.writeValueAsString(waiteManage));
			processer.appendNode(waiteManage, xmlPath);
			Files.delete(waiteManagePath);
			LOGGER.info("addToClassify successful!");
			System.out.println("addToClassify successful!");
			return ReturnT.SUCCESS.setMsg("保存成功");
		} catch (Exception e) {
			e.printStackTrace();
			LOGGER.error(e.getMessage());
			return ReturnT.FAIL.setMsg(e.getMessage());
		}
		
	}
}
