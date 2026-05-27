package com.sunsheen.gbd.excelimport.imp;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.hibernate.transform.Transformers;

import com.sunsheen.gbd.excelimport.strategy.DataValidator;
import com.sunsheen.jfids.system.base.composite.dao.IDao;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.CommonUtil;

public class CommonDataValidator implements DataValidator {
	public static final IDao dao = CommonUtil.getServiceFromScaDomain("DaoComponent",IDao.class);
	@Override
	public boolean validate(Map<String,Object> data){
		
		return true;
	}

	@Override
	public boolean validateAll(String serialUID){
		return true;
	}
	
	@SuppressWarnings({ "unchecked", "rawtypes" })
	@Override
	public Map<String, Object> checkRow(String tableName, Map<String,Object> rowData, Map<String,Object> errorData,String input) {
		Map<String, Object> retMap = new HashMap<String, Object>();
		DBSession hibernateSession = (DBSession) dao.getSession();
		HashMap<String, Object> data = new HashMap<String, Object>();
		StringBuffer stringBuffer = new StringBuffer();
		data.put("data_class", tableName);
		boolean flag = true;	
		List<HashMap<String, Object>> list = hibernateSession.createDySQLQuery("Valid.selectConfigDetailByTableName", data).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
		//根据详细信息查询其验证方式

		for (int i = 0; i < list.size(); i++) {
			HashMap<String, Object> da = list.get(i);
			String fieldcode = da.get("fieldcode").toString();
			String fieldname = da.get("fieldname").toString();
			String tableid = da.get("verifywayid").toString();
			String datatype = da.get("datatype").toString();
			Integer length = (Integer) da.get("length");
			String value = rowData.get(fieldcode)+"";
			if(!"timestamp".equalsIgnoreCase(datatype)&&!"datetime".equalsIgnoreCase(datatype)&&!"time".equalsIgnoreCase(datatype)&&!"date".equalsIgnoreCase(datatype)&&value.length()>length&&length!=0){
				System.out.println("验证方式id："+value);
				stringBuffer.append("\""+fieldname+"\""+"字段过长！"+",");
				flag = false;
			}
			
			if (tableid == null || "".equals(tableid) || "null".equalsIgnoreCase(tableid)) {
				continue;
			}else{
				String[] ids = tableid.split(",");
				for (int j = 0; j < ids.length; j++) {
					data.clear();
					data.put("id", ids[j]);
					HashMap<String, Object> hashData = (HashMap<String, Object>) hibernateSession.createDySQLQuery("Valid.selectVerifywayid", data).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();
					String methpath = hashData.get("methpath").toString();
					String classPath = methpath.substring(0, methpath.lastIndexOf("."));
					String methodName = methpath.substring(methpath.lastIndexOf(".") + 1);
					System.out.println("验证方式为："+hashData.get("methname").toString());
					Object obj;
					boolean tag = false;
					if("录入".equals(input)){
						if(hashData.get("methvalid") != null || !"".equals(hashData.get("methvalid"))){
							tag = true;
						}
					}else{
						tag = true;
					}
					if(tag){
						try {
							obj = Class.forName(classPath).newInstance();
							System.out.println(obj);
							HashMap<String, Object> hashMap = (HashMap) (obj.getClass().getMethod(
									methodName,new Class[] { Object.class }).invoke(obj, rowData.get(fieldcode)));
							if(!"1".equals(hashMap.get("retcode"))){
								stringBuffer.append(hashMap.get("retmsg")+",");
								flag = false;
							}
						} catch (Exception e) {
							e.printStackTrace();
						}
					}
				}
			}
		}
		if(flag){
			retMap.put("retcode", "1");
		}else{
			retMap.put("retcode", "0");
			retMap.put("retmsg", stringBuffer.substring(0, stringBuffer.lastIndexOf(",")));
		}
		return retMap;
	}

	@Override
	public Map<String, Object> checkRowWS(String tableName, Map<String,Object> rowData, Map<String,Object> errorData,String input,List<Map<String, String>> fieldList) {

		
		
		Map<String, Object> retMap = new HashMap<String, Object>();
		List<Map<String, String>> list = fieldList;
		DBSession hibernateSession = (DBSession) dao.getSession();
		HashMap<String, Object> data = new HashMap<String, Object>();
		StringBuffer stringBuffer = new StringBuffer();
		data.put("data_class", tableName);

		boolean flag = true;
		List<Map<String, String>> ma = new ArrayList<Map<String, String>>();
		int num=0;
		 for (int i = 0; i < list.size(); i++) {  
			if(list.get(i).get("verifywayid")!=null && list.get(i).get("verifywayid").length()>0 ){
			Map<String, String>mm = list.get(i);
			 list.set((i),list.get(num));
		     list.set(num,mm);
			num++;

			}
	}
//		Map<String, String> da=new HashMap<String, String>();
//		String fieldcode=new String();
//		String tableid=new String();
//		String[] ids=new String[]{};
		//根据详细信息查询其验证方式
		for (int i = 0; i < num; i++) {
			if(list.get(i).get("verifywayid")!=null && list.get(i).get("verifywayid").length()>0 )
				System.out.println("list-------------"+list.get(i).get("verifywayid"));
				Map<String, String>da = list.get(i);		
			String fieldcode = da.get("fieldcode").toString();
			String tableid = da.get("verifywayid").toString();
			String[] ids = tableid.split(",");
			
			
			for (int j = 0; j < ids.length; j++) {
				data.clear();
				data.put("id", ids[j]);
				HashMap<String, Object> hashData = (HashMap<String, Object>) hibernateSession.createDySQLQuery("Valid.selectVerifywayid", data).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();
				String methpath = hashData.get("methpath")+"";
				String classPath = methpath.substring(0, methpath.lastIndexOf("."));
				String methodName = methpath.substring(methpath.lastIndexOf(".") + 1);
				Object obj;
				boolean tag = false;
				if("WebService接入".equals(input)){
					try {
						obj = Class.forName(classPath).newInstance();
						System.out.println(obj);
						HashMap<String, Object> hashMap = (HashMap) (obj.getClass().getMethod(
								methodName,new Class[] { Object.class }).invoke(obj, rowData.get(fieldcode)));
						if(!"1".equals(hashMap.get("retcode"))){
							stringBuffer.append(hashMap.get("retmsg")+",");
							flag = false;
						}
					} catch (Exception e) {
						e.printStackTrace();
					}
				}
			}
			
			
		}
		if(flag){
			retMap.put("retcode", "1");
		}else{
			retMap.put("retcode", "0");
			retMap.put("retmsg", stringBuffer.substring(0, stringBuffer.lastIndexOf(",")));
		}
		return retMap;
	}
}



