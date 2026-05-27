package com.sunsheen.jfids.bigdata.hkdts.tabletool;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.sunsheen.jfids.bigdata.common.message.ReturnT;
import com.sunsheen.jfids.bigdata.hbase.client.HBaseUtil;
import com.sunsheen.jfids.bigdata.hbase.phoenix.PhoenixUtil;

public class HBaseTableTool implements TableTool{

	@Override
	public Map<String, Object> createTable(Map<String, Object> map)
			throws Exception {
		Map resultMap = new HashMap();
		String tableName = map.get("tableName").toString();
		
		List familyList = (ArrayList)map.get("familys");
		String[] family = new String[familyList.size()];
		String phoenixFamily = "";
		for (int i = 0; i < familyList.size(); i++) {
			family[i] = ((Map)familyList.get(i)).get("family").toString();
			phoenixFamily +=",\""+((Map)familyList.get(i)).get("family").toString()+"\"";
		}
		
		HBaseUtil hbaseUtil = new HBaseUtil();
		ReturnT rt = hbaseUtil.tableCreate(tableName, family);
		//-----------------当h中创建成功的时候才会去p中创建
		if(rt.getCode()==200){//h中创建成功 
			String createPSql = "create table \""+tableName+"\" (\"ROW\" varchar primary key"+phoenixFamily+")";
			System.out.println("createPSql = "+createPSql);
			ReturnT rt2 = PhoenixUtil.doSql(createPSql);
			if(rt2.getCode()==200){
				resultMap.put("retcode", "200");
				resultMap.put("retmsg", "表创建成功！");
			}else{
				//p中创建表失败
				resultMap.put("retcode", "300");
				resultMap.put("retmsg", "警告！hbase表创建成功但phoenix关联hbase表失败！");
			}
		}else{//h中创建失败，不需在p中再创建
			resultMap.put("retcode", "200");
			resultMap.put("retmsg", "表创建失败！失败信息："+rt.getMsg());
		}
		return resultMap;
	}

}
