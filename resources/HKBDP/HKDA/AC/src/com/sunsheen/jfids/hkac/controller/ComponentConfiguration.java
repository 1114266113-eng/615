package com.sunsheen.jfids.hkac.controller;

import java.io.File;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.servlet.http.HttpSession;

import org.codehaus.jackson.JsonNode;
import org.codehaus.jackson.map.ObjectMapper;
import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.remoting.WebRemote;

import com.sunsheen.jfids.hkac.entities.CompNode;
import com.sunsheen.jfids.hkac.entities.ReturnT;
import com.sunsheen.jfids.hkac.entities.CompNode.Payload;
import com.sunsheen.jfids.hkac.exceptions.CompXMLFileException;
import com.sunsheen.jfids.hkac.exceptions.CompXMLNodeNotFoundException;
import com.sunsheen.jfids.hkac.service.CompLayer;
import com.sunsheen.jfids.hkac.service.CompProcesser;
import com.sunsheen.jfids.hkac.service.CompXMLParser;
import com.sunsheen.jfids.hkac.util.StringUtil;
import com.sunsheen.jfids.slf4j.Logger;
import com.sunsheen.jfids.slf4j.LoggerFactory;
import com.sunsheen.jfids.system.config.Configs;
import com.sunsheen.jfids.system.security.login.Session;

@Name("com.sunsheen.jfids.hkac.controller.ComponentConfiguration")
public class ComponentConfiguration {
	private static final Logger LOGGER = LoggerFactory.getLogger(ComponentConfiguration.class);
	
	private static final String RETURN_RETCODE = "retCode";
	private static final String RETURN_RETMSG = "retMsg";
	private Map<String, Object> PARAM_DIALOG = null;//参数：/config/dialog
	public static final String PARAM_TYPE = "custom";//参数:/config/type
	public static final String PARAMS_KEY = "key";
	public static final String PARAMS_NAME = "name";
	public static final String PARAMS_VALUE = "value";
	public static final String PARAMS_DESC_KEY_VALUE = "desc";
	public static final String PARAMS_USECASE_KEY_VALUE = "usecase";
	public static final String PARAMS_CLASS_KEY_VALUE = "class";
	public static final String PARAMS_NODENAME_KEY_VALUE = "nodeName";
	public static final String PARAMS_NODENAME_NAME_VALUE = "节点名";
	public static final String PARAMS_CLASS_NAME_VALUE = "实现类";
	public static final String PARAMS_COMPONENT_KEY_VALUE = "component";
	
	public static CompProcesser processer = new CompProcesser();
	public static CompXMLParser parser = new CompXMLParser();
	
	private String xmlPathString = null;
	
	public ComponentConfiguration() {
		PARAM_DIALOG = new HashMap<>();
		PARAM_DIALOG.put("url", Configs.get("Params.url"));
		PARAM_DIALOG.put("width", Integer.valueOf(Configs.get("Params.width")));
		PARAM_DIALOG.put("height", Integer.valueOf(Configs.get("Params.height")));//dialog
		HttpSession session = Session.getHttpSession(); 
		xmlPathString = session.getServletContext().getRealPath(Configs.get("Paths.xmlPath")); 
	}
	
	/**
	 * 增加算法或构件节点（不能增加分类节点）
	 * @param params
	 * @return
	 */
	@WebRemote
	public ReturnT<?> add(Map<String, Object> params) {
		String root = (String) params.get("classfy");//文件名
		String algorithm = (String) params.get("algorithm");//算法名
		String impl = (String) params.get(PARAMS_CLASS_KEY_VALUE);//实现类
		String component = (String) params.get("component");//构件名
		String desc = (String) params.get(PARAMS_DESC_KEY_VALUE);//参数描述
		String usecase = (String) params.get(PARAMS_USECASE_KEY_VALUE);//使用场景
		List<Map<String, Object>> param_prarms = null;//参数：/config/params
		try {
			System.out.println(params);
			if (StringUtil.isEmpty(root)) {
				return ReturnT.FAIL.setMsg("分类名不能为空");
			}
			if (StringUtil.isEmpty(algorithm)) {
				return ReturnT.FAIL.setMsg("算法名不能为空");
			}
			if (StringUtil.isEmpty(component)) {
				return ReturnT.FAIL.setMsg("构件名不能为空");
			}
			if (StringUtil.isEmpty(impl)) {
				return ReturnT.FAIL.setMsg("实现类不能为空");
			}
			
			Map<String, Object> configs = new HashMap<>();
			configs.put("type", PARAM_TYPE);
			configs.put("dialog", PARAM_DIALOG);
			param_prarms = new ArrayList<Map<String,Object>>();
			param_prarms.add(generate(PARAMS_DESC_KEY_VALUE, "", desc));//params
			param_prarms.add(generate(PARAMS_USECASE_KEY_VALUE, "", usecase));//params
			param_prarms.add(generate(PARAMS_CLASS_KEY_VALUE, PARAMS_CLASS_NAME_VALUE, impl));//params
			param_prarms.add(generate(PARAMS_NODENAME_KEY_VALUE, PARAMS_NODENAME_NAME_VALUE, component));
			configs.put("params",  param_prarms);
			
			Path xmlPath = Paths.get(xmlPathString, root +".xml");
			CompNode waiteAddComp = new CompNode(component, parser.mapper.valueToTree(configs));//待增加的构件
			waiteAddComp.setBelongto(algorithm);
			CompNode waiteAddAl = new CompNode(algorithm, Collections.singletonList(waiteAddComp));//待增加的算法
			waiteAddAl.getPayload().setImplementClass(impl);
			waiteAddAl.setBelongto(root);//算法的所属即为分类
			processer.appendNode(waiteAddAl, xmlPath);
			
			LOGGER.info("added successful!");
			System.out.println("added successful!");
			return ReturnT.SUCCESS.setMsg("保存成功");
		} catch(CompXMLFileException e){
			e.printStackTrace();
			System.out.println(e);
			LOGGER.error(e.getMessage());
			return ReturnT.FAIL.setMsg("保存失败：分类不存在");
		} catch (Exception e) {
			e.printStackTrace();
			System.out.println(e);
			LOGGER.error(e.getMessage());
			return ReturnT.FAIL.setMsg("保存失败：" + e.getMessage());
		}
		
	}
	
	private Map<String, Object> generate(String key, String name, String value){
		Map<String, Object> data = new HashMap<>();
		data.put(PARAMS_KEY, key);
		data.put(PARAMS_NAME, name);
		data.put(PARAMS_VALUE, value);
		return data;
		
	}
	/**
	 * 修改算法或构件节点（不能修改分类节点）
	 * @param params
	 * @return
	 */
	@WebRemote
	public ReturnT<?> update(Map<String, Object> params) {
		String root = (String) params.get("classfy");//文件名
		String algorithm = (String) params.get("algorithm");//算法名
		String impl = (String) params.get(PARAMS_CLASS_KEY_VALUE);//实现类
		String component = (String) params.get("component");//构件名
		String desc = (String) params.get(PARAMS_DESC_KEY_VALUE);//参数描述
		String usecase = (String) params.get(PARAMS_USECASE_KEY_VALUE);//使用场景
		String updateType = (String) params.get("updateType");//修改类型：即layer
		String before = (String) params.get("before");//修改前的id
		List<Map<String, Object>> param_prarms = null;//参数：/config/params
		try {
			System.out.println(params);
			if (StringUtil.isEmpty(updateType)) {
				return ReturnT.FAIL.setMsg("必须参数不能为空");
			}
			if (StringUtil.isEmpty(before)) {
				return ReturnT.FAIL.setMsg("必须参数不能为空");
			}
			if (StringUtil.isEmpty(root)) {
				return ReturnT.FAIL.setMsg("分类名不能为空");
			}
			if (StringUtil.isEmpty(algorithm)) {
				return ReturnT.FAIL.setMsg("算法名不能为空");
			}
			if (updateType.equals(CompLayer.LAYER_3) && StringUtil.isEmpty(component)) {
				return ReturnT.FAIL.setMsg("构件名不能为空");
			}
			if (StringUtil.isEmpty(impl)) {
				return ReturnT.FAIL.setMsg("实现类不能为空");
			}
			
			
			Path xmlPath = Paths.get(xmlPathString, root +".xml");
			CompNode waiteUpdate = null;
			if (updateType.equals(CompLayer.LAYER_2)) {
				//如果是修改算法
				waiteUpdate = new CompNode(algorithm);
			}else if (updateType.equals(CompLayer.LAYER_3)) {
				//如果是修改构件
				Map<String, Object> configs = new HashMap<>();
				configs.put("type", PARAM_TYPE);
				configs.put("dialog", PARAM_DIALOG);
				param_prarms = new ArrayList<Map<String,Object>>();
				param_prarms.add(generate(PARAMS_DESC_KEY_VALUE, "", desc));//params
				param_prarms.add(generate(PARAMS_USECASE_KEY_VALUE, "", usecase));//params
				param_prarms.add(generate(PARAMS_CLASS_KEY_VALUE, PARAMS_CLASS_NAME_VALUE, impl));//params
				param_prarms.add(generate(PARAMS_NODENAME_KEY_VALUE, PARAMS_NODENAME_NAME_VALUE, component));
				configs.put("params",  param_prarms);
				CompNode child = new CompNode(component, parser.mapper.valueToTree(configs));//待修改的构件
				waiteUpdate = new CompNode(algorithm, Collections.singletonList(child));//待修改的构件
			}
			waiteUpdate.getPayload().setImplementClass(impl);
			processer.updateNode(waiteUpdate, before, xmlPath, updateType);
			
			LOGGER.info("update successful!");
			System.out.println("update successful!");
			return ReturnT.SUCCESS.setMsg("修改成功");
		} catch(CompXMLFileException e){
			e.printStackTrace();
			System.out.println(e);
			LOGGER.error(e.getMessage());
			return ReturnT.FAIL.setMsg("修改失败：分类不存在");
		} catch (Exception e) {
			e.printStackTrace();
			System.out.println(e);
			LOGGER.error(e.getMessage());
			return ReturnT.FAIL.setMsg("修改失败：" + e.getMessage());
		}
	}
	/**
	 * 删除算法或构件节点（不能删除分类节点）
	 * @param params
	 * @return
	 */
	@WebRemote
	public ReturnT<?> del(Map<String, Object> params) {
		String root = (String) params.get("classfy");//文件名
		String algorithm = (String) params.get("algorithm");//算法名
		String component = (String) params.get("component");//构件名
		String deleteType = (String) params.get("updateType");//删除类型
		try {
			System.out.println(params);
			if (StringUtil.isEmpty(root)) {
				return ReturnT.FAIL.setMsg("分类名不能为空");
			}
			if (StringUtil.isEmpty(algorithm)) {
				return ReturnT.FAIL.setMsg("算法名不能为空");
			}
			if (CompLayer.LAYER_3.equals(deleteType) && StringUtil.isEmpty(component)) {
				return ReturnT.FAIL.setMsg("构件名不能为空");
			}
			CompNode waiteDelComp = null;//待增加的构件
			CompNode waiteDelAl = null;//待增加的算法
			if (CompLayer.LAYER_3.equals(deleteType)) {
				waiteDelComp = new CompNode(component);
				waiteDelAl = new CompNode(algorithm, Collections.singletonList(waiteDelComp));
			} else {
				waiteDelAl = new CompNode(algorithm);
			}
			
			Path xmlPath = Paths.get(xmlPathString, root +".xml");
			processer.deleteNode(waiteDelAl, xmlPath, deleteType);
			
			LOGGER.info("deleted successful!");
			System.out.println("deleted successful!");
			return ReturnT.SUCCESS.setMsg("删除成功");
		} catch(CompXMLFileException e){
			e.printStackTrace();
			System.out.println(e);
			LOGGER.error(e.getMessage());
			return ReturnT.FAIL.setMsg("保存失败：分类不存在");
		} catch (Exception e) {
			e.printStackTrace();
			System.out.println(e);
			LOGGER.error(e.getMessage());
			return ReturnT.FAIL.setMsg("保存失败：" + e.getMessage());
		}
	}
	
	public static void main(String[] args) {
		System.out.println(Collections.singletonList(null));
	}
}
