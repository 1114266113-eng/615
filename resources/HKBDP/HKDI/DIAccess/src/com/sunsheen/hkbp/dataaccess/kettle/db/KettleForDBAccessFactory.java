package com.sunsheen.hkbp.dataaccess.kettle.db;

import com.sunsheen.hkbp.dataaccess.kettle.DataAccess;
import com.sunsheen.hkbp.dataaccess.kettle.KettleDataAccessFactory;

public class KettleForDBAccessFactory extends KettleDataAccessFactory{

	public DataAccess getDataAccess() {
		return new KettleForDBDataAccess();
	}

	
}
