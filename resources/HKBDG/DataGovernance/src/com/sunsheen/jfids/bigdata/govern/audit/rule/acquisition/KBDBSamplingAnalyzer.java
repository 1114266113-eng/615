package com.sunsheen.jfids.bigdata.govern.audit.rule.acquisition;

import org.apache.spark.sql.*;
import org.apache.spark.sql.types.*;
import org.apache.spark.api.java.JavaSparkContext;
import org.hibernate.transform.Transformers;
import org.jboss.seam.annotations.Name;

import com.sunsheen.hkbp.dataaccess.db.bean.DBConfig;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;

import java.util.*;
import java.sql.*;

import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.QueryParam;
import javax.ws.rs.core.MediaType;
	
public class KBDBSamplingAnalyzer {
    private SparkSession spark;
    
    public KBDBSamplingAnalyzer() {
        // 初始化Spark会话
    	this.spark = SparkSessionManager.getInstance();
    }
    
    // 动态抽样方法
    private Dataset<Row> sampleData(String tableName, long totalRows) {
        double sampleFraction = calculateSampleFraction(totalRows);
        String query = String.format(
            "(SELECT * FROM %s TABLESAMPLE BERNOULLI(%f)) t", 
            tableName, sampleFraction * 100);
            
        return spark.read()
            .format("jdbc")
            .option("url","jdbc:kingbase8://localhost:54321/bdst?currentSchema=bdst&binaryTransfer=false&blobAsString=true")
            .option("dbtable", query)
            .option("user","system")
            .option("password", "Jufeng2010@")
            .load();
    }
    
    // 根据数据量计算抽样比例
    private double calculateSampleFraction(long totalRows) {
        long targetSampleSize = (totalRows > 10_000_000) ? 
            (30 * 1000) : // 千万级数据30秒抽样约3万条
            (1 * 1000);   // 十万级数据秒级抽样约1千条
            
        return Math.min(1.0, (double)targetSampleSize / totalRows);
    }
    
    // 计算两列关联置信度
    public List<Map.Entry<String, Double>> analyzeColumns(String tableName, String col1, String col2) {
        
        List<Map.Entry<String, Double>> result = new ArrayList<>();
        try{
        // 1. 获取总行数
        long totalRows = getRowCount(tableName);
        
        // 2. 动态抽样
        Dataset<Row> sampledData = sampleData(tableName, totalRows);
        
        // 3. 计算置信度
        Dataset<Row> jointCount = sampledData.groupBy(col1, col2).count();
        Dataset<Row> col1Count = sampledData.groupBy(col1).count();
        
        // 关联计算
        Column joinExpr = jointCount.col(col1).equalTo(col1Count.col(col1));
        Dataset<Row> confidenceDF = jointCount.join(col1Count, joinExpr)
            .withColumnRenamed("count", "jointCount")
            .withColumnRenamed("count", "col1Count")
            .withColumn("confidence", 
                functions.expr("jointCount / col1Count"))
            .orderBy(functions.desc("confidence"))
            .limit(20);
        List<Row> rows = confidenceDF.collectAsList();
        for (Row row : rows) {
            String key = row.getString(0) + "->" + row.getString(1);
            Double value = row.getDouble(5);
            result.add(new AbstractMap.SimpleEntry<>(key, value));
        }
        }catch(Exception e){
        	e.printStackTrace();
        }
        // 收集结果
        return result;
    }
    
    // 获取表总行数
    private long getRowCount(String tableName) {
    	long rowCount =0;
    	try{
    	DBSession session = DataBaseUtil.getHibernateSession();
    	String sql = "SELECT COUNT(*) as num FROM " + tableName;
    	Map<String,Object> total = (Map<String, Object>) session.createSQLQuery(sql).setResultTransformer(
				Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();
           rowCount = total.get("num")!=null? Long.valueOf(total.get("num")+""): 0;
			
        } catch (Exception e) {
            e.printStackTrace();
        }
    	return rowCount ;
    }
    
    public void close() {
        spark.close();
    }
}
