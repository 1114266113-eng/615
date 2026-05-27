package com.sunsheen.jfids.bigdata.ssdi.second.further;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.hibernate.transform.Transformers;

import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;

public class SourceDataFieldParse {
	//
	public static List<Map<String,String>> execute(String source_id){
		String sql = "select name as target_name,name_item as target_field ,datatype as target_type"
				+ "  from com_class_item_rel where rescataid='"+source_id+"'";
		DBSession session = DataBaseUtil.getHibernateSession();
		List<Map<String,String>> list = session.createSQLQuery(sql)
				.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
		return list;
	}

}

 