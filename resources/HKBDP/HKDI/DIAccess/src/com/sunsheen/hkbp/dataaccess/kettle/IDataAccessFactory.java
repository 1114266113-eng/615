package com.sunsheen.hkbp.dataaccess.kettle;

/**
 * 
 * 定义数据接入的工厂接口类 
 * @author wangbiao
 *
 */
public interface IDataAccessFactory {

	DataAccess getDataAccess();
}
