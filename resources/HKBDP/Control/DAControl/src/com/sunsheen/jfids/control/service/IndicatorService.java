package com.sunsheen.jfids.control.service;

import java.io.OutputStream;
import java.util.Map;

public interface IndicatorService {
	public Map<String,Object> triggerStates(Map<String,String> map)throws Exception;
	public Map<String,Object> datasNumByMonth(Map<String,String> map)throws Exception;
	public Map<String,Object> cronNumByDay(Map<String,String> map)throws Exception;
	public void fileDownload(OutputStream os)throws Exception;
	
	/**
	 * 获取本月采集数据量分布（单数据集）
	 * @param map
	 * @return
	 * @throws Exception
	 */
	public Map<String,Object> datasNumByMonthOneCatalog(Map<String,String> map)throws Exception;
	
	public Map<String,Object> getspeedOneCatalog(Map<String,String> map)throws Exception;
	
	
	//---------------------------------------
	public Map<String,Object> taskCron(Map<String,String> map)throws Exception;
	
	public Map<String,Object> disituation(Map<String,String> map)throws Exception;
	
	public Map<String,Object> diDaySituation(Map<String,String> map)throws Exception;
	
	public Map<String,Object> diTask(Map<String,String> map)throws Exception; 
	
	public Map<String,Object> diRunTop(Map<String,String> map)throws Exception; 
	
	public Map<String,Object> getTotalDatas(Map<String,String> map)throws Exception; 
}
