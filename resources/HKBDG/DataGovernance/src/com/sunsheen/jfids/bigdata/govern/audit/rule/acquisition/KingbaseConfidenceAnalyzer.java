package com.sunsheen.jfids.bigdata.govern.audit.rule.acquisition;

import com.sunsheen.jfids.util.DataBaseUtil;

import java.sql.*;
import java.text.DecimalFormat;
import java.util.*;
import java.util.Map.Entry;

public class KingbaseConfidenceAnalyzer {
	private static final String JDBC_URL = "jdbc:kingbase8://localhost:54321/your_db";
	private static final String USER = "your_user";
	private static final String PASSWORD = "your_pass";
	private static final int POOL_SIZE = 5;

	public static void main(String[] args) {
		Connection conn =null;
		try {

			String tableName = "your_table";
			String timeColumn = "create_time";
			String col1 = "category";
			String col2 = "brand";
			List<Map.Entry<String, Double>> results =null;// analyzeConfidence( tableName, timeColumn, col1);

			System.out.println("Top 20 associations by confidence:");
			// 1. 创建结果副本避免修改原集合
			List<Map.Entry<String, Double>> sortedResults = new ArrayList<>(results);
			// 2. 按值降序排序
			Collections.sort(sortedResults, Collections.reverseOrder(Map.Entry.comparingByValue()));

			// 3. 计算实际需要输出的元素数量（不超过20个）
			int outputSize = Math.min(20, sortedResults.size());
			// 4. 使用for循环遍历输出
			for (int i = 0; i < outputSize; i++) {
				Map.Entry<String, Double> entry = sortedResults.get(i);
				System.out.printf("%s: %.4f%n", entry.getKey(), entry.getValue());
			}
		} catch (Exception e) {
			e.printStackTrace();
		} finally {
			if (conn != null)
				try {
					conn.close();
				} catch (SQLException e) {
					// TODO 自动生成的 catch 块
					e.printStackTrace();
				}
		}
	}

	public static Map<String, Object> analyzeConfidence(String tableName, String col1, String col2) throws SQLException {
		Connection conn =null;
		List<Map<String, Object>> result = new ArrayList<>();
		Map<String, Object> ret = new HashMap();
		ret.put("retcode", "1");
		ret.put("retmsg", "操作成功！");
		try{
			conn = getConnection();
			long totalRows = getRowCount(conn, tableName);
			// 动态抽样策略
			String timeColumn="created_time";
			String sampleQuery = getSampleQuery(totalRows, timeColumn,tableName);
			String jointCountQuery = String.format("SELECT %s, %s, COUNT(*) FROM %s GROUP BY %s, %s", col1, col2, tableName, col1, col2);
			String col1CountQuery = String.format("SELECT %s, COUNT(*) FROM %s GROUP BY %s", col1, tableName, col1);
			// 执行抽样查询
			ResultSet sampleRs = executeQuery(conn, sampleQuery);
			ResultSet jointRs = executeQuery(conn, jointCountQuery);
			ResultSet col1Rs = executeQuery(conn, col1CountQuery);
			// 计算置信度
			Map<String, Long> jointMap = new HashMap<>();
			Map<String, Long> col1Map = new HashMap<>();

			while (jointRs.next()) {
				jointMap.put(jointRs.getString(1) + "->" + jointRs.getString(2), jointRs.getLong(3));
			}

			while (col1Rs.next()) {
				col1Map.put(col1Rs.getString(1), col1Rs.getLong(2));
			}
			for (Entry<String, Long> entry : jointMap.entrySet()) {
				Map<String, Object> temp = new HashMap();
				String key = entry.getKey();
				String[] parts = key.split("->");
				if (col1Map.containsKey(parts[0])) {
					double confidence = (double)entry.getValue() / col1Map.get(parts[0]);
					DecimalFormat df = new DecimalFormat("#0.00");
					System.out.println(entry.getValue()+"/"+col1Map.get(parts[0])+"="+df.format(confidence));
					temp.put("data", key);
					temp.put("confidence", df.format(confidence));
					result.add(temp);
				}
				// 不需要显式处理null，因为只有符合条件的才会被添加
			}


		}catch(Exception e){
			e.printStackTrace();
			ret.put("retcode", "0");
			ret.put("retmsg", "操作失败！");
			return ret;
		}finally {
			if (conn != null)
				try {
					conn.close();
				} catch (SQLException e) {
					// TODO 自动生成的 catch 块
					e.printStackTrace();
				}
		} 
		if(result.size()>0){
			ret.put("retdata", result);
		}
		return ret;
	}

	private static Connection getConnection() throws SQLException {
		Connection conn = DataBaseUtil.getHibernateSession().getSession()
				.getSessionFactory().getConnectionProvider()
				.getConnection();
		return conn;
	}

	private static long getRowCount(Connection conn, String tableName) throws SQLException {
		try (Statement stmt = conn.createStatement();
				ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM " + tableName)) {
			if (rs.next()) return rs.getLong(1);
			return 0;
		}
	}

	private static String getSampleQuery(long totalRows, String timeColumn,String tableName) {
		if (totalRows <= 100_000) {
			return String.format("SELECT * FROM %s", tableName);
		} else if (totalRows <= 10_000_000) {
			return String.format("SELECT * FROM (SELECT *, ROW_NUMBER() OVER (PARTITION BY EXTRACT(EPOCH FROM %s)::bigint ORDER BY RANDOM()) AS rn FROM %s) t WHERE rn = 1", 
					timeColumn, tableName);
		} else {
			return String.format("SELECT * FROM (SELECT *, ROW_NUMBER() OVER (PARTITION BY (EXTRACT(EPOCH FROM %s)::bigint/30) ORDER BY RANDOM()) AS rn FROM %s) t WHERE rn = 1", 
					timeColumn, tableName);
		}
	}

	private static ResultSet executeQuery(Connection conn, String query) throws SQLException {
		Statement stmt = conn.createStatement();
		return stmt.executeQuery(query);
	}
}
