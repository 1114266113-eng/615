package com.sunsheen.hkbp.rs.catalog.publish.factorys;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import com.sunsheen.hkbp.rs.catalog.publish.factorys.bean.ItemBean;
import com.sunsheen.hkbp.rs.catalog.publish.factorys.bean.TableBean;
import com.sunsheen.jfids.system.config.Configs;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;

public abstract class ADataBaseDDL implements IDataBaseDDL {

	protected TableBean tableBean = null;

	public String DDLTable(TableBean tableBean, Connection conn) {
		this.tableBean = tableBean;
		setFullDataType();// 设置ItemBean的元数据类型fulldatatype的值
		String ret = "success";

		/*
		 * String isExistTabble = (String)
		 * ParamSession.createSQLQuery(isExistSql) .setString(0,
		 * tableBean.getTableCode()).uniqueResult();
		 */
		try {
			PreparedStatement ps = null;
			ps = conn.prepareStatement(getTableName(tableBean.getTableSchema()));
			ps.setString(1, tableBean.getTableCode().toLowerCase());
			ResultSet isExistTabble = ps.executeQuery();
			if (isExistTabble.next()) {// 查看表名是否存在
				updateTableBean(conn);// 获取新增字段
				System.out.println("修改");
				ret = DataBaseDDLUtils.executeDDL(tableBean,
						getUpdate_templet(), getUpdate_error_templet(), conn);// 根据模板修改表
			} else {
				System.out.println("新增");
				ret = DataBaseDDLUtils.executeDDL(tableBean,
						getCreat_templet(), getCreat_error_templet(), conn);// 创建表
			}
			ps.close(); // 记住每执行一个语句记得关闭，否则会出现游标错误
		} catch (SQLException e) {
			e.printStackTrace();
			return e.getMessage();
		}
		return ret;

	}

	private void updateTableBean(Connection conn) {
		/* 已建表的字段信息，从数据库系统表中查询 */
		/*
		 * List<String> columnList = (List<String>) ParamSession
		 * .createSQLQuery(getQueryCoumnSql()) .setString(0,
		 * tableBean.getTableCode()).list();
		 */
		try {
			PreparedStatement ps = null;
			ps = conn.prepareStatement(getQueryCoumnSql());
			ps.setString(1, tableBean.getTableCode().toLowerCase());
			ResultSet rs = ps.executeQuery();
			List<ItemBean> addItemList = new ArrayList();
			// 结果集转LIST
			List<Map<String, Object>> columnList = new ArrayList<Map<String, Object>>();
			ResultSetMetaData md = rs.getMetaData(); // 获得结果集结构信息,元数据
			int columnCount = md.getColumnCount(); // 获得列数
			while (rs.next()) {
				Map<String, Object> rowData = new HashMap<String, Object>();
				for (int i = 1; i <= columnCount; i++) {
					rowData.put(md.getColumnName(i).toLowerCase(),
							rs.getObject(i));
				}
				columnList.add(rowData);
			}
			ps.close();
			// map转string
			List<String> list = new ArrayList<String>();
			for (Iterator iterator = columnList.iterator(); iterator.hasNext();) {
				Map<String, Object> map = (Map<String, Object>) iterator.next();
				list.add(map.get("column_name").toString());
			}
			// 比对字段信息，找出新增字段
			for (ItemBean s : tableBean.getItemBeanList()) {
				if (!list.contains(s.getComdataitemid().toLowerCase())) {
					addItemList.add(s);
				}
			}
			// 将新增字段信息set到bean中
			tableBean.setItemBeanList(addItemList);
		} catch (SQLException e) {
			// TODO 自动生成的 catch 块
			e.printStackTrace();
		}

	}

	protected abstract void setFullDataType();

	protected abstract String getQueryCoumnSql();

	protected abstract String getTableName(String tableSpace);

	protected abstract String getUpdate_error_templet();

	protected abstract String getUpdate_templet();

	protected abstract String getCreat_templet();

	protected abstract String getCreat_error_templet();
}
