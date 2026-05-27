package com.sunsheen.gbd.excelimport.handler;

import com.sunsheen.gbd.excelimport.strategy.PagedExcelResultCollector;


/**
 * 资源处理接口
 * @filename:
 * @filedescription:
 * @copyright:版权所有(C)2009-2050
 * @company:成都淞幸科技有限责任公司
 * @summary:
 * @othersummary:
 * @finisheddate:
 * @modifyrecords:
 * @version:1.0.0
 * @date:wugz/2015-2-25
 */
public interface ResourceHandler {
	/**
	 * 开始处理
	 * @return 返回导入结果对象
	 * @throws InstantiationException
	 * @throws IllegalAccessException
	 * @throws ClassNotFoundException
	 */
	public PagedExcelResultCollector handle() throws InstantiationException,IllegalAccessException,ClassNotFoundException;
}
