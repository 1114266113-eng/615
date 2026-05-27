package com.sunsheen.hkbp.rs.catalog.publish.factorys;

import java.util.ArrayList;
import java.util.List;

import com.sunsheen.hkbp.rs.catalog.publish.factorys.bean.ItemBean;
import com.sunsheen.hkbp.rs.catalog.publish.factorys.bean.TableBean;
import com.sunsheen.jfids.system.config.Configs;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;

public abstract class BDataBaseDDLNotUse implements IDataBaseDDL {

	
	protected TableBean tableBean = null;

	public String DDLTableB(TableBean tableBean,DBSession ParamSession) {
		this.tableBean = tableBean;
		setFullDataType();// 设置ItemBean的元数据类型fulldatatype的值
		String ret1 = "success";
		String ret = "success";
		String isExistSql = getTableName(); // 查看表名是否存在

		String isExistTabble = (String) ParamSession.createSQLQuery(isExistSql)
				.setString(0, tableBean.getTableCode()).uniqueResult();

		if (isExistTabble != null && isExistTabble != "") {
			updateTableBean(ParamSession);//获取新增字段
			ret = DataBaseDDLUtils.executeDDLB(tableBean, getUpdate_templet(),
					getUpdate_error_templet(), ParamSession);// 根据模板修改表
		} else {
			ret = DataBaseDDLUtils.executeDDLB(tableBean, getCreat_templet(),
					getCreat_error_templet(), ParamSession);// 创建表
		}
		if("fail".equals(ret)||"fail".equals(ret1)){
			return "fail";
		}else{
			return ret;
		}
	}

	private void updateTableBean(DBSession ParamSession) {
		/* 已建表的字段信息，从数据库系统表中查询 */
		List<String> columnList = (List<String>) ParamSession
				.createSQLQuery(getQueryCoumnSql())
				.setString(0, tableBean.getTableCode()).list();
		List<ItemBean> addItemList = new ArrayList();
		// 比对字段信息，找出新增字段
		for (ItemBean s : tableBean.getItemBeanList()) {
			if (!columnList.contains(s.getComdataitemid())) {
				addItemList.add(s);
			}
		}
		// 将新增字段信息set到bean中
		tableBean.setItemBeanList(addItemList);
	}

	protected abstract void setFullDataType();

	protected abstract String getQueryCoumnSql();
	
	protected abstract String getTableName();

	protected abstract String getUpdate_error_templet();

	protected abstract String getUpdate_templet();

	protected abstract String getCreat_templet();

	protected abstract String getCreat_error_templet();
}
