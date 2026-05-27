package com.sunsheen.jfids.bigdata.dhcomponent;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;


import com.sunsheen.jfids.bigdata.dhcomponentdata.FormattedData;
import com.sunsheen.jfids.bigdata.dhcomponentdata.FormattedDataEffect;
import com.sunsheen.jfids.bigdata.dhcomponentdata.FormattedEntity;
import com.sunsheen.jfids.pm.component.Component;
import com.sunsheen.jfids.pm.component.Result;
import com.sunsheen.jfids.pm.core.service.Execution;

/**
 * 字符串替换构件
 * 
 * @author lz
 *
 */
public class StringReplaceTransForm implements Component {

	@Override
	public Result run(Execution execution) {
		Result result = new Result();
		// 获取当前构件配置参数
		Map<String, Object> params = execution.getJob().getModel().getConfig()
				.getParams().get(0);
		// 获取上一节点结果
		FormattedData data = (FormattedData) execution.getResult().getValues()
				.get("data");
		List<Map<String, Object>> fileds = (List<Map<String, Object>>) params
				.get("attribute");
//		String batchNumber = "";
//		String dataclassid = "";
		List<Map<String, Object>> list = (List<Map<String, Object>>) execution
				.getResult().getValues().get("in");
//		for (Map<String, Object> map : list) {
//			if ("batchNumber".equals(map.get("name"))) {
//				batchNumber = (String) map.get("value");
//			}
//			if ("dataclassid".equals(map.get("name"))) {
//				dataclassid = (String) map.get("value");
//			}
//		}
		// 获取当前构件配置参数
//		DBSession session = DataBaseUtil.getHibernateSession();
//		Map<String, Object> param = new HashMap<String, Object>();
//		param.put("dataclassid", dataclassid.replace("'", ""));
//		// 资料集id
//		// String batchNumber = (String) params.get(0).get("dataclassid");
//		// 根据资料集id获取数据库连接信息
//		HashMap<String, Object> targetMap = (HashMap<String, Object>) session
//				.createDySQLQuery("DBConnect.DBInfo", param)
//				.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP)
//				.uniqueResult();// 查询数据库连接信息
		FormattedData newData = new FormattedData();
		FormattedDataEffect fde = new FormattedDataEffect();
		int i = 0;
		int index = 0;
		while (data != null) {
			if (data.size() <= index) {
				break;
			}
//			if ("ORACLE".equals(targetMap.get("database_type"))) {
//				data.get(i).remove("RN");
//			} else if ("MYSQL".equals(targetMap.get("database_type"))) {
//
//			} else if ("SQLSERVER".equals(targetMap.get("database_type"))) {
//
//			} else if ("POSTGRESQL".equals(targetMap.get("database_type"))) {
//
//			}
			fde.inputRow++;
			boolean falg = true;
			for (Map<String, Object> field : fileds) {
				String inputField = (String) field.get("inputField");
				String outputField = (String) field.get("outputField");
				String search = (String) field.get("search");
				String target = (String) field.get("target");
				FormattedEntity entity = data.get(index).get(inputField);
				if (entity != null && entity.getValue() != null) {
					String value = entity.getValue().replace(search, target);
					data.get(index).put(outputField,
							new FormattedEntity(entity.getType(), value));
					if (falg && value != null
							&& !value.equals(entity.getValue())) {
						fde.effectRow++;
						falg = false;
					}
				} else {
					data.get(index).put(outputField, entity);
				}

			}
			index++;
		}
		// 执行结果存放

		Map<Object, Object> retMap = new HashMap();
		retMap.put("retmsg", "已经将执行结果保存！");
		retMap.put("data", data);
		retMap.put("in", execution.getResult().getValues().get("in"));
		result.setStatus(Boolean.valueOf(true));
		// 存放执行结果传递给下一个节点构件
		result.getValues().putAll(retMap);
		return result;
	}

	private static String[][] test = { { "id", "code", "count" },
			{ "1", "5,q", "2" }, { "2", "333,33,3", "2" },
			{ "3", "ddd,xx,33,3,3", "2" } };

	public static FormattedData getTestData() {
		FormattedData data = new FormattedData();
		for (int i = 1; i < test.length; i++) {
			Map<String, FormattedEntity> map = new LinkedHashMap();
			for (int j = 0; j < test[i].length; j++) {
				FormattedEntity entiy = new FormattedEntity("String",
						test[i][j]);
				map.put(test[0][j], entiy);
			}
			data.add(map);
		}
		return data;
	}

}
