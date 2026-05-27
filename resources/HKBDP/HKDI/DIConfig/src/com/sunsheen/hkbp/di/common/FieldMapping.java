package com.sunsheen.hkbp.di.common;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.remoting.WebRemote;

import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;
import com.sunsheen.jfids.util.IdsDataBaseUtil;

@Name("com.sunsheen.hkbp.di.common.FieldMapping")
public class FieldMapping {
	
	@WebRemote
	public static Map<String, Object> deletemappings(HashMap map){
		DBSession session=DataBaseUtil.getHibernateSession();
		System.out.println(map);
		Map<String, Object> retMsg = new HashMap<String, Object>();
			
		//任务id ，将任务下的字段映射数据删除
		String config_id="";
		if((String) map.get("config_id")!=null&&(String) map.get("config_id")!=""){
			config_id=(String) map.get("config_id");
		}
		
		//测试jar包
		//DBConfig config1 = (DBConfig) session.get(DBConfig.class, "qpYD38bzso65mjm4bWn9ZZrrh86dSNoa");
		
		
		String delete_in_config_fieldmapping = "delete from in_config_fieldmapping where in_db_config_id ='"+config_id+"'";
		try {
			session.createSQLQuery(delete_in_config_fieldmapping).executeUpdate();
			
			
			session.commit();
			retMsg.put("retcode", "1");
			retMsg.put("retmsg", "保存成功！");
		} catch (Exception e) {
			retMsg.put("retcode", "0");
			retMsg.put("retmsg", "保存失败！");
		}
		
		
		session.close();
		

		return retMsg;
	}
	
	@WebRemote
	public static Map<String, Object> addmappings(ArrayList list){
		System.out.println(list);
		DBSession session=IdsDataBaseUtil.getHibernateSession();
		//int state = [];
		
		Map<String, Object> retInfo = new HashMap<String, Object>();
		
		
		for(int a=0;a<list.size();a++){
			HashMap map=(HashMap) list.get(a);
			System.out.println(map);
			//long random=(long) (Math.random()*1000000000*1000000000+1);
			//System.out.println(random+"<<<<<<<<<<<<<<<");
			//主键  映射id
			String mappingid=(String) map.get("fieldmapping_id");
			//System.out.println(mappingid);
			//源字段英文名
			String sourfield=(String) map.get("sourcefield");
			//源字段中文名
			String sourfieldname=(String) map.get("sourcefieldname");
			//源字段类型
			String sourtype=(String) map.get("sourcefieldtype");
			//源字段数据长度
			Double sourlength=Double.parseDouble(map.get("sourcelength").toString());
			
			//目的字段英文名
			String field="";
			if((String) map.get("targetfield")!="" && (String) map.get("targetfield")!=null){
				field=(String) map.get("targetfield");
			}
			//目的字段中文名
			String fieldname="";
			if((String) map.get("targetfieldname")!="" && (String) map.get("targetfieldname")!=null){
				fieldname=(String) map.get("targetfieldname");
			}
			//目的字段类型
			String type="";
			if((String) map.get("targetfieldtype")!="" && (String) map.get("targetfieldtype")!=null){
				type=(String) map.get("targetfieldtype");
			}
			//目的字段数据长度
			Object length=0.0;
			if((Object) map.get("targetfieldlength")!=null && (Object) map.get("targetfieldlength")!=""){
				length=(Object) map.get("targetfieldlength");
			}
			//任务id
			String intaskid=(String) map.get("config_id");
		
			String sql = "insert into in_config_fieldmapping(in_config_fieldmapping_id,in_db_config_id,"
					+ "source_field,target_field,source_field_name,target_field_name,"
					+ "source_field_type,source_field_length,target_field_type,target_field_length"
					+") values('"+mappingid+"','"+intaskid+"','"+sourfield+"','"+field+
					"','"+sourfieldname+"','"+fieldname+"','"+sourtype+"','"+sourlength+"','"
					+type+"','"+length+"')";
			
			try{
				session.createSQLQuery(sql).executeUpdate();
				session.commit();
				retInfo.put("retcode", 1);
				retInfo.put("retmsg", "保存成功");
			}catch (Exception e) {
				// TODO: handle exception
				retInfo.put("retcode", 0);
				retInfo.put("retmsg", "保存失败");
			}
		}
		session.close();
		return retInfo;
	}
	
	
	public String ObjectToString(Object o)
	{
		return o==null?"":o.toString().trim();
	}
}
