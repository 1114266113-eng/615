package com.sunsheen.hkbp.dataaccess.strategy;
/**
 * 数据接入的策略的接口
 * @author wangbiao
 *
 */
public interface IDataAccessStrategy {
	/**
	 * 策略方法
	 */
	public AccessExecuteEntity strategyInterface() throws Exception;
}
