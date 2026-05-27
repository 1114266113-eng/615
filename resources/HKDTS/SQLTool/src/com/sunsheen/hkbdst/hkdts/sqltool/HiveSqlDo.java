package com.sunsheen.hkbdst.hkdts.sqltool;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.sunsheen.jfids.bigdata.common.message.ReturnT;
import com.sunsheen.jfids.bigdata.hive.HiveUtil;
import com.sunsheen.jfids.bigdata.hive.common.config.HiveJDBCConfig;

public class HiveSqlDo implements SqlDo{
	@Override
	public Map<String,Object> doSql(Map<String,Object> map) throws Exception{
		ReturnT rtt = null;
		Map<String,Object> resultMap = new HashMap<String,Object>();
		//根据数据库信息获取数据库连接
		Connection con = getConnection(map);
		
		//判断语句是查询语句还是修好语句
		String sql = map.get("sql").toString();
		String page = map.get("thePage").toString();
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
				rtt = HiveUtil.getDataBySQL(con, sql);
				if(rtt.getCode()==ReturnT.FAIL_CODE){
					throw new Exception(rtt.getMsg());
				}
				//}catch(Exception e){
				//	throw new Exception(e.getMessage());
				//}
				List dataList = (ArrayList)rtt.getContent();
				System.out.println(dataList);
				resultMap.put("flag", "select");
				resultMap.put("data", dataList);
			}else{
//				rtt = HiveUtil.DDLSQL(con, sql);
//				
//				Map dataMap = (Map) rtt.getContent();
//				resultMap.put("flag", "other");
//				resultMap.put("data", dataMap);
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
		
		HiveJDBCConfig hiveConfig = null;
		Connection gpCon = null;
		hiveConfig = new HiveJDBCConfig("org.apache.hive.jdbc.HiveDriver", "jdbc:hive2://store02.hdp:10000/mydatabase?useUnicode=true&characterEncoding=UTF-8", "hive", "hive");
		gpCon = HiveUtil.getConn(hiveConfig).getContent();
		ReturnT rt = HiveUtil.getConn(hiveConfig);
		return (Connection) rt.getContent();
	}
}
