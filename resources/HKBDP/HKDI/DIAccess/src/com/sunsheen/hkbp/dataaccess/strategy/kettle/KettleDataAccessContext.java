package com.sunsheen.hkbp.dataaccess.strategy.kettle;

import com.sunsheen.hkbp.dataaccess.strategy.DataAccessContext;
import com.sunsheen.hkbp.dataaccess.strategy.IDataAccessStrategy;


/**
 * 
 * @author caoliang
 *
 */
public class KettleDataAccessContext extends DataAccessContext{

	public KettleDataAccessContext(IDataAccessStrategy strategy) {
		super(strategy);
	}

}
