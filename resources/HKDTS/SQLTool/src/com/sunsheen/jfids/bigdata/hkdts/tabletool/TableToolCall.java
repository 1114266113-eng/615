package com.sunsheen.jfids.bigdata.hkdts.tabletool;

import java.util.HashMap;
import java.util.Map;

import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.remoting.WebRemote;

@Name("com.sunsheen.jfids.bigdata.hkdts.tabletool.TableToolCall")
public class TableToolCall {
	@WebRemote
	public Map<String,Object> createTable(Map<String,Object> map) {
		Map<String,Object> resultMap = new HashMap<String,Object>();
		resultMap.put("retcode", "200");
		resultMap.put("retmsg", "建表成功！");
		//首先判断数据库类型
		try{
			if("hbase".equals(map.get("dbType"))){
				TableTool tableTool = new HBaseTableTool();
				resultMap = tableTool.createTable(map);
			}
			return resultMap;
		}catch(Exception e){
			e.printStackTrace();
			resultMap.put("retcode", "500");
			resultMap.put("retmsg", "建表失败！失败信息："+e.getMessage());
			return resultMap;
		}
		
	}
}
