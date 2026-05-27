package com.sunsheen.jfids.bigdata.govern.metadata.standard;

import java.util.Map;

import com.sunsheen.jfids.bigdata.common.message.ReturnT;

/**
 * 元数据规范执行接口
 * @author wb
 *
 */
public abstract class IMetadataStandardHandler {
	/** success */
	public static final ReturnT<String> SUCCESS = new ReturnT<String>(200, null);
	/** fail */
	public static final ReturnT<String> FAIL = new ReturnT<String>(500, null);
	/** fail retry */
	public static final ReturnT<String> FAIL_RETRY = new ReturnT<String>(501, null);


	/**
	 * execute handler, invoked when executor receives a scheduling request
	 *
	 * @param param
	 * @return
	 * @throws Exception
	 */
	public abstract ReturnT<String> execute(Map param) throws Exception;


	/**
	 * init handler, invoked when JobThread init
	 */
	public void init() {
		// TODO
	}


	/**
	 * destroy handler, invoked when JobThread destroy
	 */
	public void destroy() {
		// TODO
	}
}
