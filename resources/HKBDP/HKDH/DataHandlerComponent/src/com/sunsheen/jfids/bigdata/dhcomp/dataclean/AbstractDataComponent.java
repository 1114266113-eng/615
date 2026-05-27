package com.sunsheen.jfids.bigdata.dhcomp.dataclean;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.phoenix.schema.IllegalDataException;

import com.sunsheen.jfids.bigdata.dhcomponentdata.FormattedData;
import com.sunsheen.jfids.pm.component.Component;
import com.sunsheen.jfids.pm.component.Result;
import com.sunsheen.jfids.pm.core.service.Execution;

public abstract class AbstractDataComponent implements Component{
	
	private Processor process = new Processor();
	
	protected int error = 0;
	
	// 表格数据
	protected List<Map<String, Object>> gridFields;
	// 流式数据
	protected FormattedData streamData;
	// 表单数据
	protected Map<String,Object> formMap;
	
	@Override
	public Result run(Execution execution) {
		String stepName = execution.getJob().getJobName();
		String taskID = execution.getProcessDefinition().getId();
		System.out.println("[taskID-["+taskID+"]]步骤-["+stepName+"]-开始执行");
		Result result = new Result();
		// 获取上一节点结果
		FormattedData data = (FormattedData) execution.getResult().getValues()
				.get("data");
		// 获取当前构件参数列表
		List<Map<String, Object>> params = (List<Map<String, Object>>) execution.getJob().getModel()
				.getConfig().getParams();
		System.out.println("params size : " + params.size());
		
//		Object formAttr = new ArrayList<>();
		Object gridAttr = null;
		Object	formAttr = null;
		
		if (params.size() == 1) {
			System.out.println("表单赋值");
			formAttr = params.get(0).get("attribute");
			List<Map<String, Object>> a = (List<Map<String, Object>>)formAttr;
			for (Map<String, Object> m : a) {
				System.out.println("m : " + m);
			}
		}
		
		if (params.size() == 2) {
			System.out.println("表单表格赋值");
			gridAttr = params.get(0).get("attribute");
			formAttr = params.get(1).get("attribute");
		}
			
		// 数据转换处理
		if (null == gridAttr) {
			gridAttr = new ArrayList<>();
		}
		if (null == formAttr) {
			formAttr = new ArrayList<>();
		}
		System.out.println(gridAttr instanceof List<?>);
		System.out.println(formAttr instanceof List<?>);
		if (!(gridAttr instanceof List<?>) || !(formAttr instanceof List<?>) )
			throw new IllegalStateException("参数转换异常");
		
		this.gridFields = ((List<Map<String, Object>>)gridAttr);
		this.formMap = formsConvertToMap((List<Map<String, Object>>)formAttr);
		
		System.out.println("map : " + this.formMap);
		
		if (data == null) {
			data = new FormattedData();
		}
		
		this.streamData = data;
		
		process.input = data.size();
		// 数据处理
		data = dataDeal();
		process.output = data.size();
		process.error = error;
		
		
		// 返回数据包装
		System.out.println("[taskID-["+taskID+"]]步骤-["+stepName+"]-执行完毕！(I="+process.input+",O="+process.output+",E="+process.error+")");
		Map<Object, Object> retMap = new HashMap<>();
		retMap.put("retmsg", "已经将执行结果保存！");
		retMap.put("data", data);
		retMap.put("in", params);
		result.setStatus(Boolean.valueOf(true));
		result.getValues().putAll(retMap);
		return result;
	}
	
	private Map<String,Object> formsConvertToMap(List<Map<String, Object>> formMaps) {
		Map<String,Object> map = new HashMap<>();
		for(Map<String, Object> m : formMaps) {
			String key = getString(m.get("name"));
			if (key == null)
				continue;
			map.put(key,  getString(m.get("value")));
		}
		return map;
	}
	
	protected abstract FormattedData dataDeal();
	
	protected String getString(Object o) {
		if (o == null)
			return null;
		if (o instanceof String)
			return (String)o;
		return o.toString();
	}
	
	protected Integer getInt(Object o) {
		if (o == null) 
			throw new IllegalDataException("参数数据异常： 数据为 null  ");
		if (o instanceof Integer)
			return (Integer)o;
		if (o instanceof String)
			return Integer.parseInt(((String) o).trim());
		else
			throw new IllegalDataException("参数数据异常： 无法转换为整型  " + o);
	}	
	
	protected boolean getBoolean(Object value) {
		if (value != null && (value.equals("1") || value.equals("是")))
			return true;
		else
			return false;
	}
	
	protected List<Map<String, Object>> trimGridData(List<Map<String, Object>> gridFields) {
		List<Map<String, Object>> retList = new ArrayList<>();
		for (Map<String, Object> map : gridFields) {
			if (map == null || map.size() == 0)
				continue;
			retList.add(map);
		}
		return retList;
	}
	
	public class Processor{
		int input;
		int output;
		int error;
		public Processor(int input, int output,int error) {
			this.input = input;
			this.output = output;
			this.error = error;
		}
		public Processor() {}
		
	}

}
