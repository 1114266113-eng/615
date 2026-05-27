package com.sunsheen.jfids.bigdata.dhcomp.dataclean;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import com.sunsheen.jfids.bigdata.dhcomponentdata.FormattedData;
import com.sunsheen.jfids.bigdata.dhcomponentdata.FormattedEntity;
import com.sunsheen.jfids.pm.component.Component;
import com.sunsheen.jfids.pm.component.Result;
import com.sunsheen.jfids.pm.core.service.Execution;

public class EmptyDataCheckComponent implements Component{

	@Override
	public Result run(Execution execution) {
		// TODO 自动生成的方法存根
		Result result = new Result();
		// 获取上一节点结果
		FormattedData data = (FormattedData) execution.getResult().getValues()
				.get("data");
		// 获取当前构件参数列表
		List<Map<String, Object>> params = execution.getJob().getModel()
				.getConfig().getParams();
		//获取需要检查的字段列表
		List<Map<String,Object>> fieldList = (List<Map<String,Object>>)params.get(0).get("attribute");
		//循环源数据
		
		Iterator<Map<String, FormattedEntity>> iterator = data.iterator();
		while(iterator.hasNext()){
			Map<String, FormattedEntity> shapeEntity = iterator.next();
			for (Map<String, Object> map : fieldList) {
				String fieldValue = shapeEntity.get(map.get("tablename").toString().toLowerCase()+"__"+map.get("name_item").toString().toLowerCase()).getValue();
				
				if(fieldValue==null||fieldValue.equals("")){//该字段为空
		            iterator.remove();
		        }
			}
		        
		}
		Map<Object, Object> retMap = new HashMap();
		retMap.put("retmsg", "已经将执行结果保存！");
		retMap.put("data", data);
		retMap.put("in", params);
		result.getValues().putAll(retMap);
		return result;
	}

}
