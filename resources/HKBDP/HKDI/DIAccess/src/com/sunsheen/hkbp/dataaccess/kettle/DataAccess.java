package com.sunsheen.hkbp.dataaccess.kettle;

import java.util.Map;

import com.sunsheen.hkbp.dataaccess.strategy.DataAccessContext;

/**
 * 由工厂方法IDataAccessFactory创建数据接入的对象
 * @author caoliang
 *
 */
public interface DataAccess {
	Map<String,Object> access(DataAccessContext context) throws Exception;
}
