package com.sunsheen.hkbp.rs.rescatalogmanage.common;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.hibernate.transform.Transformers;
import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.remoting.WebRemote;

import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;

@Name("com.sunsheen.gbd.rs.restypecontrols.GetCode")
public class GetCode {
	@WebRemote
	public Map<String,Object> selectcode(HashMap<String,Object> data) {
		DBSession session = DataBaseUtil.getStatelessHibernateSession(); 
		Map<String,Object> ret=new HashMap<String,Object>();
		String[] strABC = new String[]{"A","B","C","D","E","F","G","H","I","J","K","L","M","N","O","P","Q","R","S","T","U","V","W"};
		String[] strABC2 = new String[]{"A","B","C","D","E","F","G","H","I","J","K","L","M","N","O","P","Q","R","S","T","U","V","W","X","Y","Z"};
		String[] strNum = new String[]{"0","1","2","3","4","5","6","7","8","9"};
		if("1".equals(data.get("grade"))){	//新增最低级类型
			List list=new ArrayList();
			for(int j=0;j<strABC.length;j++){
				list.add(strABC[j]);
			}
			int maxx = 2;
			data.put("minn",1);
			data.put("maxx",maxx);
			List<Map<String,Object>> datalist =session.createDySQLQuery("GetCode.selectGrade", data).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
			for(int i=0;i<datalist.size();i++){
				Map<String,Object> ids=datalist.get(i);
				  for(int j=0;j<list.size();j++){
				     if(list.get(j).equals(ids.get("id"))){
				    	 list.remove(j);
				    	 j--;
				     }
				   }
			}
				if(list.size() > 0){
					ret.put("code", list.get(0));
				}
		}
		else{//其他类别
			List list=new ArrayList();
			if("2".equals(data.get("grade"))){
				int maxx = 4;
//				data.put("minn",3);
				data.put("minn",3);
				data.put("maxx",maxx);
				for(int i = 0 ; i < strABC2.length; i ++){
					for (int j = 0 ; j < strNum.length ; j++){
						for (int m = 0 ; m < strNum.length ; m ++){
							String all=strABC2[i]+strNum[j]+strNum[m];
							list.add(all);
						}
					}
				}
			}
			else{
//				int minn = (Integer.parseInt(data.get("grade").toString()) - 1) *2;
				int maxx = data.get("code").toString().length()+1;
				data.put("minn",2);
				data.put("maxx",maxx);
					for (int j = 0 ; j < strNum.length ; j++){
						for (int m = 0 ; m < strNum.length ; m ++){
							String all=strNum[j]+strNum[m];
							list.add(all);
						}
					}
			}
			List<Map<String,Object>> datalist =session.createDySQLQuery("GetCode.selectGradeOther", data).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
			for(int i=0;i<datalist.size();i++){
				Map<String,Object> ids=datalist.get(i);
				  for(int j=0;j<list.size();j++){
				     if(list.get(j).equals(ids.get("id"))){
				    	 list.remove(j);
				    	 j--;
				     }
				   }
			}
				if(list.size() > 0){
					ret.put("code", list.get(0));
				}
		}
		
		return ret;
	}
}
