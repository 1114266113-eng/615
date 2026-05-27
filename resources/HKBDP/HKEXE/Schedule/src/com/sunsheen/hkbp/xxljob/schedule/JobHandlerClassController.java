package com.sunsheen.hkbp.xxljob.schedule;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

import javax.print.attribute.HashAttributeSet;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import com.lowagie.text.List;
/**
 * 获取指定注解的注解值集合
 * @author Administrator
 *
 */
@Controller
@RequestMapping(value="/jobhandlerclass")
public class JobHandlerClassController {
//	@Autowired
//	private JobHandlerClassBean serviceBean;
	@ResponseBody
	@RequestMapping(value="/list.sc")
	public ArrayList<Map<String, String>> pageList() {
		//System.out.println(serviceBean.getClassInstances());
		ArrayList<Map<String, String>> list = new ArrayList<Map<String,String>>();
		Map map1 = new HashMap<String, String>();
		map1.put("code", "demoJobHandler");
		map1.put("text", "demoJobHandler");
		Map map2 = new HashMap<String, String>();
		map2.put("code", "shardingJobHandler");
		map2.put("text", "shardingJobHandler");
		Map map3 = new HashMap<String, String>();
		map3.put("code", "DataInJobHandler");
		map3.put("text", "数据采集");
		Map map4 = new HashMap<String, String>();
		map4.put("code", "DataHandleJobHandler");
		map4.put("text", "数据处理");
		list.add(map1);
		list.add(map2);
		list.add(map3);
		list.add(map4);
		return list;
	}
}
