package com.sunsheen.jfids.bigdata.govern.metadata.standard;

import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.sunsheen.jfids.bigdata.common.message.ReturnT;

/**
 * 元数据执行类
 * @author wb
 *
 */
public class MetadataStandardHandler extends IMetadataStandardHandler {
	private static Logger logger = LoggerFactory.getLogger(MetadataStandardHandler.class);
	private IMetadataStandardHandler jobHandler;
	public MetadataStandardHandler(IMetadataStandardHandler jobHandler) {
		this.jobHandler = jobHandler;

	}
	@Override
	public ReturnT<String> execute(Map param) throws Exception {
		jobHandler.execute(param);
		System.out.println(param);
		return null;
	}

}
