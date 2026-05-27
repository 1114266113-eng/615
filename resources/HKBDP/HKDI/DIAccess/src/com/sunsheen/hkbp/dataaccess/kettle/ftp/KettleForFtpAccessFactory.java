package com.sunsheen.hkbp.dataaccess.kettle.ftp;

import com.sunsheen.hkbp.dataaccess.kettle.DataAccess;
import com.sunsheen.hkbp.dataaccess.kettle.KettleDataAccessFactory;

public class KettleForFtpAccessFactory extends KettleDataAccessFactory{

	public DataAccess getDataAccess() {
		return new KettleForFtpDataAccess();
	}

}
