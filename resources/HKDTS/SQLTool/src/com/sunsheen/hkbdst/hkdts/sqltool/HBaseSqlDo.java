package com.sunsheen.hkbdst.hkdts.sqltool;

import java.sql.Connection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.sunsheen.jfids.bigdata.hbase.phoenix.PhoenixUtil;

public class HBaseSqlDo implements SqlDo{
	@Override
	public Map<String,Object> doSql(Map<String,Object> map) throws Exception{
		Map<String,Object> resultMap = new HashMap<String,Object>();
		
		//判断语句是查询语句还是修好语句
		String sql = map.get("sql").toString();
		//String page = map.get("thePage").toString();
		if(sql!=""&&sql!=null){
			if(sql.indexOf(";")>=0){
				sql = sql.replace(";", "");
			}
			if("select".equals(sql.split(" ")[0].toLowerCase())){//查询语句
				//做分页操作
				if(sql.indexOf("limit")<0&&sql.indexOf("LIMIT")<0){
					sql +=" limit 10";
				}else if(sql.indexOf("select count(a.*) as tcount from (")>=0){
					
				}
				//try{
				System.out.println("sql=="+sql);
				List dataList  = PhoenixUtil.get(sql);
				System.out.println(dataList);
				resultMap.put("flag", "select");
				resultMap.put("data", dataList);
			}else{
				throw new Exception("不支持查询外的语句！");
			}
		}
		//重新组装数据
		
		
		//执行语句
		return resultMap;
	}

	@Override
	public Connection getConnection(Map<String, Object> map) throws Exception {
		// TODO 自动生成的方法存根
		return null;
	}
}
