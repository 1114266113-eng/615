package com.sunsheen.hkbp.rs.resource;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
/**
 * 解析查询语句
 * @author BingYu
 *
 */
public class AnalysisSelectSqlScriptToCreateGPTable {
	public Map<String,Object> getTableImfo(String filePath,Connection conn){
		Map<String, Object> ret = new HashMap<String,Object>();
		ret.put("retcode", "200");
        
		ret = getSqlString(filePath);//获取sql语句
        if(ret.get("retcode").equals("500")){
        	return ret;
        }   
        ret = getFieldsInfo(conn,ret.get("retdata").toString());//获取元数据
        if(ret.get("retcode").equals("500")){
        	return ret;
        }
        return ret;
    }
	
	/**
	 * 解析传入的文件路径的文件内容，获取语句
	 * @param filePath
	 * @return
	 */
	private Map<String,Object> getSqlString(String filePath){
		Map<String, Object> ret = new HashMap<String,Object>();
		ret.put("retcode", "200");
		File file = new File(filePath);
        Long fileLength = file.length();
        byte[] filecontent = new byte[fileLength.intValue()];
        FileInputStream fis = null;
        String fileDetail = "";
		try {
			fis = new FileInputStream(file);
		} catch (FileNotFoundException e) {
			// TODO 自动生成的 catch 块
			e.printStackTrace();
			ret.put("retcode", "500");
			ret.put("retmsg", "获取文件异常："+e.getMessage());
			return ret;
		}
        try {
			fis.read(filecontent);
			fis.close();
		} catch (IOException e) {
			// TODO 自动生成的 catch 块
			e.printStackTrace();
			ret.put("retcode", "500");
			ret.put("retmsg", "文件读取异常！"+e.getMessage());
			return ret;
		}
        try {
			fileDetail = new String(filecontent, "UTF-8");
		} catch (UnsupportedEncodingException e) {
			// TODO 自动生成的 catch 块
			e.printStackTrace();
			ret.put("retcode", "500");
			ret.put("retmsg", "文件转换异常！"+e.getMessage());
			return ret;
		}
        String sql = "select anasql.* from ("+fileDetail+")anasql where 1=0";
        ret.put("retdata", sql);
        return ret;
	}
	
	/**
	 * 根据数据库连接及sql语句获取元数据
	 * @param conn
	 * @param sql
	 * @return
	 */
	private Map<String,Object> getFieldsInfo(Connection conn,String sql){
		Map<String, Object> ret = new HashMap<String,Object>();
		ret.put("retcode", "200");
		List<Map<String,Object>> listMap=new ArrayList<>();
		//数据库操作
        ResultSet res = null;
        ResultSetMetaData rsmd = null;
        
        try {
			res = conn.prepareStatement(sql).executeQuery();
			rsmd = res.getMetaData();
			
			for (int i = 1;i<=rsmd.getColumnCount();i++) {

				String columnName = rsmd.getColumnName(i);// 列名
				String dataTypeName = rsmd.getColumnTypeName(i);
				//int columnSize = rsmd.get
				String remarks = rsmd.getColumnLabel(i);
				String tableName = rsmd.getTableName(i);// 表名
				
				int columnPrecision =rsmd.getPrecision(i);
				int columnScale = rsmd.getScale(i);//列精度(小数点)
				//对描述需要进行处理。过滤掉特殊字符
				if (remarks == null) {
					remarks = columnName;
				}else{
					String regEx="[`~!@#$%^&*()+=|{}':;'\\[\\].<>/?~！@#￥%……&*（）——+|{}【】‘；：”“’。，、？]"; 
					Pattern p = Pattern.compile(regEx); 
					remarks = p.matcher(remarks).replaceAll("").trim();
				}
				Map<String, Object> resultMap = new HashMap<String, Object>();
				resultMap.put("tablename_en", tableName);
				resultMap.put("name_item", columnName);
				resultMap.put("datatype", dataTypeName);
				resultMap.put("length", columnPrecision);
				resultMap.put("columnScale", columnScale);
				resultMap.put("columnPrecision", columnPrecision);
				resultMap.put("remarks", remarks);
				listMap.add(resultMap);
			}
		} catch (SQLException e) {
			// TODO 自动生成的 catch 块
			e.printStackTrace();
			ret.put("retcode", "500");
			ret.put("retmsg", "数据库处理有误！"+e.getMessage());
		}finally{
			try {
				res.close();
			} catch (SQLException e) {
				// TODO 自动生成的 catch 块
				e.printStackTrace();
			}
		}
        ret.put("retdata", listMap);
		return ret;
	}
}
