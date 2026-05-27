package com.sunsheen.gbd.excelimport.strategy;

import java.util.List;
import java.util.Map;

/**
 * 数据验证
 * @filename:
 * @filedescription:
 * @copyright:版权所有(C)2009-2050
 * @company:成都淞幸科技有限责任公司
 * @summary:
 * @othersummary:
 * @finisheddate:
 * @modifyrecords:
 * @version:1.0.0
 * @date:wugz/2015-2-28
 */
public interface DataValidator {
	/**
	 * 数据行验证
	 * @param data 待导入的数据行
	 * @return
	 */
	public boolean validate(Map<String,Object> data);

	/**
	 * 验证所有导入数据
	 * @param serialID 导入序列唯一号(用于数据验证)
	 * @return
	 */
	public boolean validateAll(String serialID);
	
	/**
	 * 数据行验证
	 * @param tableName
	 * @param rowData
	 * @param errorData
	 * @return
	 */
	public Map<String, Object> checkRow(String tableName, Map<String,Object> rowData, Map<String,Object> errorData,String input);

	public Map<String, Object> checkRowWS(String dataclassid,
			Map<String, Object> rowData, Map<String, Object> errorData,
			String string,List<Map<String, String>> fieldList);
}
