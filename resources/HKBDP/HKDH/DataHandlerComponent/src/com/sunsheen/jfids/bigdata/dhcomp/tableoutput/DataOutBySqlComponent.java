package com.sunsheen.jfids.bigdata.dhcomp.tableoutput;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.util.HashMap;
import java.util.List;
import java.util.Map;








import com.sunsheen.jfids.bigdata.dhcomponentdata.FormattedData;
import com.sunsheen.jfids.bigdata.dhcomponentdata.FormattedDataEffect;
import com.sunsheen.jfids.pm.component.Component;
import com.sunsheen.jfids.pm.component.Result;
import com.sunsheen.jfids.pm.core.service.Execution;
import com.sunsheen.jfids.system.config.Configs;

/**
 * 批次数据接入处理构件
 * 
 * @author wb
 *
 */
public class DataOutBySqlComponent implements Component {

	@Override
	public Result run(Execution execution) {
		Result result = new Result();
		// 获取当前构件参数列表
		List<Map<String, Object>> params = execution.getJob().getModel()
				.getConfig().getParams();
		String sqlText = "";

		for (Map<String, Object> map : params) {
			if ("sqltext".equals(map.get("name"))) {
				sqlText = (String) map.get("value");
			}
		}
		String driver = Configs.get("DataInConfigs.didriver");
		String url = Configs.get("DataInConfigs.diurl");
		String username = Configs.get("DataInConfigs.diusername");
		String password = Configs.get("DataInConfigs.dipassword");
		// 连续数据库
		Connection connection = null;
		PreparedStatement prep = null;

		FormattedData data = new FormattedData();
		// Map<String,Object> data = new HashMap<String,Object>();

		FormattedDataEffect fde = new FormattedDataEffect();
		// 转换后数据
		try {
			// 加载驱动程序
			Class.forName(driver);
			connection = DriverManager.getConnection(url, username, password);
			

			

			prep = connection.prepareStatement(sqlText);
			// prep.setString(1, batchNumber);
			// 执行语句
			int resultF = prep.executeUpdate();
			
			
			prep.close();
			
			fde.effectRow = 0;
			// 执行结果存放
			Map<Object, Object> retMap = new HashMap();
			retMap.put("retmsg", "已经将执行结果保存！");
			retMap.put("data", data);
			retMap.put("in", params);
			result.setStatus(Boolean.valueOf(true));
			// 存放执行结果传递给下一个节点构件
			result.getValues().putAll(retMap);
			
		} catch (Exception e) {
			e.printStackTrace();
			throw new RuntimeException("数据查询异常！",e);
		} finally {
			try {
				if (prep != null) {
					prep.close();
				}
				if (connection != null) {
					connection.close();
				}
			} catch (Exception e2) {
				e2.printStackTrace();
			}

		}
		return result;
	}
}