package com.sunsheen.hkbp.rs.catalog.publish.factorys;


import java.sql.Connection;
import java.util.HashMap;

import com.sunsheen.hkbp.rs.catalog.publish.factorys.bean.TableBean;
import com.sunsheen.jfids.system.database.DBSession;

public interface IDataBaseDDL {
	
	public String DDLTable(TableBean tableBean,Connection conn) throws Exception;
	//public String DDLTableB(TableBean tableBean,DBSession ParamSession) throws Exception;

}
