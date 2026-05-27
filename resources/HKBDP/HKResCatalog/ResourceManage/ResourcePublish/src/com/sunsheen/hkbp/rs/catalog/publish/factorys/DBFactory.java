package com.sunsheen.hkbp.rs.catalog.publish.factorys;

import com.sunsheen.jfids.system.config.Configs;

public class DBFactory {
	public IDataBaseDDL getDBByClassKey(String key){
			try {
				System.out.println("DBClass."+key);
				String keyClass = Configs.get("DBClass."+key);
				
				IDataBaseDDL db = (IDataBaseDDL) Class.forName(keyClass).newInstance();
				return db;
			} catch (InstantiationException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			} catch (IllegalAccessException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			} catch (ClassNotFoundException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
			return null;
		}
}
