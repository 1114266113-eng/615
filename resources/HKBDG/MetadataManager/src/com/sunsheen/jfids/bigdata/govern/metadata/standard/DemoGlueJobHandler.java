package com.sunsheen.jfids.bigdata.govern.metadata.standard; 
 
import java.util.Map; 
 



import org.hibernate.transform.Transformers;

import com.sunsheen.jfids.bigdata.common.message.ReturnT; 
import com.sunsheen.jfids.bigdata.govern.metadata.standard.IMetadataStandardHandler; 
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;
 
public class DemoGlueJobHandler extends IMetadataStandardHandler { 
 @Override 
 public ReturnT<String> execute(Map param) throws Exception { 
	 DBSession dbSession = DataBaseUtil.getStatelessHibernateSession();
	 String sql = "select count(1) sum from com_data_item where name_item = '"+param.get("field_code")+"'";
	 Map map = (Map) dbSession.createSQLQuery(sql).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();
	 if(Integer.parseInt((String) map.get("sum"))>0){
		 return new ReturnT<>(ReturnT.FAIL_CODE, param.get("field_code")+"元数据已存在系统中"); 
	 }
  return ReturnT.SUCCESS; 
 } 
}