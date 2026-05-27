package com.sunsheen.jfids.bigdata.dhcomp.dataclean;

import java.math.BigInteger;
import java.util.List;
import java.util.Map;

import scala.math.BigDecimal;

import com.sunsheen.jfids.bigdata.datahandler.util.BigDecimalUtil;
import com.sunsheen.jfids.bigdata.datahandler.util.SqlExcuteForData;
import com.sunsheen.jfids.bigdata.datahandler.util.simplecomp.HearkenComponentDataFormatSimpleComp;
import com.sunsheen.jfids.bigdata.dhcomponentdata.FormattedData;
import com.sunsheen.jfids.bigdata.dhcomponentdata.FormattedEntity;
import com.sunsheen.jfids.pm.component.Component;
import com.sunsheen.jfids.pm.component.Result;
import com.sunsheen.jfids.pm.core.service.Execution;

public class DataAssociationAnalysisComponent extends AbstractDataComponent {

	@Override
	protected FormattedData dataDeal() {
		System.out.println("do DataAssociationAnalysisComponent");
		return datadistinct(this.formMap, this.streamData);
	}

	private FormattedData datadistinct(Map<String, Object> formMap,
			FormattedData streamData) {
		
		
		String tablename = (String)formMap.get("tablename");
		String fieldname1 = (String)formMap.get("fieldname1");//格式： '字段名=值'
		String fieldname2 = (String)formMap.get("fieldname2");//格式： '字段名=值'
		
		List<Map<String, Object>> fieldComb = getFiledComb(tablename, fieldname1, fieldname2);//获取字段组合
		
		for (Map<String, Object> m : fieldComb) {
			cul(tablename, fieldname1, fieldname2, (String)m.get(fieldname1), (String)m.get(fieldname2));//计算
		}
		
//		String sql = "INSERT INTO " + outtablename + " (" + fieldname + ") " +
//				"SELECT DISTINCT " + fieldname + " " +
//				"FROM " + tablename + "";
		
		
//		FormattedEntity formattedEntity = data.get(0).get("name");
//		String type = formattedEntity.getType();
//		String value = formattedEntity.getValue();
//		System.out.println("type : " + type);
//		System.out.println("value : " + value);
		
		FormattedData ret = new FormattedData();
//		Iterator<Map<String, FormattedEntity>> it = data.iterator();
//		while (it.hasNext()) {
//			Map<String, FormattedEntity> map = it.next();
//			for (Map<String, Object> row : gridFields) {
//				String fieldName = getString(row.get("name_item"));
//				if (fieldName == null)
//					throw new IllegalDataException("参数数据异常：列名为 null");
//				FormattedEntity entity = map.get(fieldName);
//				if (entity != null && entity.getValue() != null) {
//					if (entity.getType().equals("varchar") || entity.getType().equals("char") || entity.getType().equals("text")) {
//						entity.setValue(MD5Utils.getMD5(entity.getValue()));
//					}
//					map.put(fieldName, entity);
//				}
//			}
//			ret.add(map);
//		}
		return ret;
	}

	private void cul(String tablename, String fieldname1, String fieldname2, String v1, String v2) {
		// 总记录数
		int all = 0;
		int con1 = 0;
		int conBoth = 0;
		
		all = queryAllNum(tablename);
		
		if (all == 0) {
			System.out.println("总数据量为0，不可计算，方法退出");
			return;
		}
		
		//满足条件1 的记录数
		con1 = queryCon1(tablename, fieldname1, v1);
		
		//同时满足 condition1 和 condition2 的记录数
		
		conBoth = queryConBoth(tablename, fieldname1, v1, fieldname2, v2);
		
        float support = BigDecimalUtil.div(conBoth, all, 2);
        float confidence = con1 == 0 ? 0 : BigDecimalUtil.div(conBoth, con1, 2);

        System.out.println("支持度 (Support): " + support);
        System.out.println("置信度 (Confidence): " + confidence);
	}

	private List<Map<String, Object>> getFiledComb(String tablename, String fieldname1, String fieldname2) {
		
		String sql = "select distinct " + fieldname1 + ", " + fieldname2 + " from " + tablename + "";
		
		List<Map<String,Object>> datasBySql = SqlExcuteForData.getDatasBySql(sql);
		
		return datasBySql;
		
	}

	private int queryConBoth(String tablename, String fieldname1,
			String v1, String fieldname2, String v2) {
		
		String field1 = fieldname1;
		String value1 = v1;
		
		String field2 = fieldname2;
		String value2 = v2;
		
		String countCond1Sql = "SELECT COUNT(*) num FROM " + tablename + " WHERE " + field1 + " = '" + value1 + "' "
				+ "and " + field2 + " = '" + value2 + "'";
		
		List<Map<String, Object>> datasBySql = SqlExcuteForData.getDatasBySql(countCond1Sql);
		
		return ((BigInteger) datasBySql.get(0).get("num")).intValue();
		
	}

	private int queryCon1(String tablename, String fieldname1, String v1) {
		
		String field1 = fieldname1;
		String value1 = v1;
		String countCond1Sql = "SELECT COUNT(*) num FROM " + tablename + " WHERE " + field1 + " = '" + value1 + "'";
		
		List<Map<String, Object>> datasBySql = SqlExcuteForData.getDatasBySql(countCond1Sql);
		
		return ((BigInteger) datasBySql.get(0).get("num")).intValue();
	}

	private int queryAllNum(String tablename) {
		String totalSql = "SELECT COUNT(*) num FROM " + tablename;
		System.out.println("sql : " + totalSql);
		List<Map<String,Object>> datasBySql = SqlExcuteForData.getDatasBySql(totalSql);
		if (datasBySql.size() > 0) {
			return ((BigInteger) datasBySql.get(0).get("num")).intValue();
		} else {
			return 0;
		}
	}

}
