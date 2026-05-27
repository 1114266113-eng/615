package com.sunsheen.jfids.bigdata.hkdi.ssdi.commons;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import edu.emory.mathcs.backport.java.util.Arrays;

public class Test {

	public static void main(String[] args) throws SQLException {
		m2();
	}
	public static void m2() throws SQLException {
		String driverName = "org.postgresql.Driver";
		String url = "jdbc:postgresql://172.18.130.101:5432/postgres";
		String userName = "gpadmin";
		String passwd = "gpadmin";
		Connection conn = CommonConnectionPool.getConnect(driverName, url,
				userName, passwd, "pg");
		List<Map<String,Object>> dataList = new ArrayList<>();
		Map<String,Object> map = new HashMap<>();
		map.put("A_ODS_TEST_082910TAB_ID", "1234566");
		map.put("TEST_COLUMN_082902", "1.1111");
		map.put("TEST_COLUMN_082903", 2);
		dataList.add(map);
		DBUtils.commonInsertByKeys(dataList, conn, "a_ods_test_082910", "public");
	}
	
	 
	public static void m1() throws SQLException {
		String sql = "insert into public.a_ods_test_082910"
				+ "(SYSISNEW,SYSIDENTIFIER,SYSSOURCEICVALUE,TEST_COLUMN_082902,SYSINBATCH,"
				+ "TEST_COLUMN_082903,SYSSOURCEID,A_ODS_TEST_082910TAB_ID,ID,SYSINTIME) "
				+ "values (?,?,?,?,?,?,?,?,?,?)  ";
		String driverName = "org.postgresql.Driver";
		String url = "jdbc:postgresql://172.18.130.101:5432/postgres";
		String userName = "gpadmin";
		String passwd = "gpadmin";
		Connection conn = CommonConnectionPool.getConnect(driverName, url,
				userName, passwd, "pg");
		conn.setAutoCommit(false);
		PreparedStatement pstm = conn.prepareStatement(sql);
		 
		pstm.setObject(1, null);
		pstm.setObject(2, null);
		pstm.setObject(3, null);
		pstm.setObject(4, null);
		pstm.setObject(5, null);
		pstm.setObject(6, null);
		pstm.setObject(7, null);
		pstm.setObject(8, "12365488");
		pstm.setObject(9, null);
		pstm.setObject(10, null);
		pstm.addBatch();
		int[] batchs = pstm.executeBatch();
		conn.commit();
		conn.setAutoCommit(true);
		System.out.println(Arrays.toString(batchs));
		pstm.close();
		conn.close();
	}

}
