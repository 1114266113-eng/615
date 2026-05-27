package com.sunsheen.hkbp.dataaccess.strategy;

/**
 * 数据接入的上下文对象
 * 
 * @author caoliang
 *
 */
public class DataAccessContext {

	// 持有一个具体策略的对象
	private IDataAccessStrategy strategy;

	/**
	 * 构造函数，传入一个具体策略对象
	 * 
	 * @param strategy
	 *            具体策略对象
	 */
	public DataAccessContext(IDataAccessStrategy strategy) {
		this.strategy = strategy;
	}

	/**
	 * 策略方法
	 * 
	 * @throws Exception
	 */
	public AccessExecuteEntity contextInterface() throws Exception {
		return strategy.strategyInterface();
	}
	
	public IDataAccessStrategy getStrategy() {
		return strategy;
	}
}
