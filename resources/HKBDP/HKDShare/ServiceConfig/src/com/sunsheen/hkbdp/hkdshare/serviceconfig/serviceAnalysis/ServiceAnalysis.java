package com.sunsheen.hkbdp.hkdshare.serviceconfig.serviceAnalysis;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.jboss.seam.annotations.Name;

import com.sunsheen.hkbdp.hkdshare.serviceconfig.service.PutNullObj;


public class ServiceAnalysis{
	/*
	 * 单资料集解析
	 */
	public Map<String, Object> analysisControl(ArrayList<HashMap<String, Object>> data,List<Map<String,Object>> listType){
		Map<String, Object> ret = new HashMap<String, Object>();
		List<Map<String, Object>> ListResult=new ArrayList<Map<String, Object>>();
		try {
			for(int i =0; i < data.size() ; i++){//利用发射调用解析方法
					Class<ItemAnalysis> clz = ItemAnalysis.class;
					Method analysis = clz.getMethod(data.get(i).get("usename").toString(),new Class[]{HashMap.class,List.class});
					Object analysis_1 = analysis.invoke(new ItemAnalysis(), new Object[]{data.get(i),listType});
			        ListResult.add((Map<String, Object>) analysis_1);
			}
			/*
			 * 对应SQL语句中的六个部分
			 */
			String retall1="";
			String retall2="";
			String retall3="";
			String retall4="";
			String retall5="";
			String retall6="";
			for(int i = 0 ; i < ListResult.size() ; i++){
				if("01".equals(ListResult.get(i).get("retcode"))&&!"".equals(ListResult.get(i).get("retmsg"))){
					retall1=ListResult.get(i).get("retmsg").toString()+","+retall1;
				}
				else if("02".equals(ListResult.get(i).get("retcode"))){
					retall2=ListResult.get(i).get("retmsg").toString();
				}
				else if("03".equals(ListResult.get(i).get("retcode"))){
					retall3=ListResult.get(i).get("retmsg").toString()+" and "+retall3;
				}
				else if("04".equals(ListResult.get(i).get("retcode"))){
					retall4=ListResult.get(i).get("retmsg").toString();
				}
				else if("05".equals(ListResult.get(i).get("retcode"))){
					retall5=ListResult.get(i).get("retmsg").toString();
				}
				else if("06".equals(ListResult.get(i).get("retcode"))){
					retall6=ListResult.get(i).get("retmsg").toString();
				}
			}
			if(retall1.length()>1){
				retall1="SELECT "+retall1.substring(0, retall1.length()-1);
			}
			if(retall2.length()>1){
				retall2=" FROM "+retall2;
			}
			if(retall3.length()>4){
				retall3=" WHERE "+retall3.substring(0, retall3.length()-4);
			}
			if(retall4.length()>1){
				retall4=" GROUP BY "+retall4;
			}
			if(retall5.length()>1){
				retall5=" HAVING "+retall5;
			}
			if(retall6.length()>1){
				retall6=" ORDER BY "+retall6;
			}
			String retall=retall1+retall2+retall3+retall4+retall5+retall6;
    		ret.put("retcode", "1");
    		ret.put("retmsg", retall);
        } catch (Exception e) {
        	ret.put("retcode", "0");
    		ret.put("retmsg", "输出参数格式有误！");
            e.printStackTrace();
        }
		return ret;
	}
	/*
	 * 多资料集解析
	 */
	public Map<String, Object> analysisManyControl(ArrayList<HashMap<String, Object>> data,ArrayList<HashMap<String, Object>> dataRel,List<Map<String,Object>> listType){
		Map<String, Object> ret = new HashMap<String, Object>();
		List<Map<String, Object>> ListResult=new ArrayList<Map<String, Object>>();
		try {
			for(int i =0; i < data.size() ; i++){
					Class<ItemAnalysis> clz = ItemAnalysis.class;
					Method analysis = clz.getMethod(data.get(i).get("usename").toString(),new Class[]{HashMap.class});
					Object analysis_1 = analysis.invoke(new ItemAnalysis(), new Object[]{data.get(i),listType});
			        ListResult.add((Map<String, Object>) analysis_1);
			}
			StringBuffer sb = new StringBuffer();//有时间段时拼接里层
			StringBuffer sp = new StringBuffer();//无时间段时拼接里层
			for(int i =0; i < dataRel.size() ; i++){//拼接里层
				String catalog=PutNullObj.putnull(dataRel.get(i).get("catalog"));
				String result=PutNullObj.putnull(dataRel.get(i).get("result"));
				sp.append("SELECT "+result+" FROM "+catalog+" UNION ALL ");
			}
			/*
			 * 拼接最外层
			 * 
			 */
			String retall1="";
			String retall2="";
			String retall3="";
			String retall4="";
			String retall5="";
			String retall6="";
			for(int i = 0 ; i < ListResult.size() ; i++){
				if("01".equals(ListResult.get(i).get("retcode"))&&!"".equals(ListResult.get(i).get("retmsg"))){
					retall1=ListResult.get(i).get("retmsg").toString()+","+retall1;
				}
				else if("02".equals(ListResult.get(i).get("retcode"))){
					retall2=ListResult.get(i).get("retmsg").toString();
				}
				else if("03".equals(ListResult.get(i).get("retcode"))){
					retall3=ListResult.get(i).get("retmsg").toString()+" and "+retall3;
				}
				else if("04".equals(ListResult.get(i).get("retcode"))){
					retall4=ListResult.get(i).get("retmsg").toString();
				}
				else if("05".equals(ListResult.get(i).get("retcode"))){
					retall5=ListResult.get(i).get("retmsg").toString();
				}
				else if("06".equals(ListResult.get(i).get("retcode"))){
					retall6=ListResult.get(i).get("retmsg").toString();
				}
				else if("analysisTime".equals(ListResult.get(i).get("retcode"))){
					List<Map<String,Object>> listTime=(List<Map<String,Object>>)ListResult.get(i).get("retmsg");
						for(int m = 0; m < dataRel.size() ; m++){//拼接里层
							String catalog=PutNullObj.putnull(dataRel.get(m).get("catalog"));
							String result=PutNullObj.putnull(dataRel.get(m).get("result"));
							for(int j = 0 ; j < listTime.size() ; j++){
								Map<String,Object> mapTime=listTime.get(j);
								if(catalog.equals(mapTime.get("catalog")) && mapTime.get("date")!=null && !"".equals(mapTime.get("date"))){
									sb.append("SELECT "+result+" FROM "+catalog+" where "+mapTime.get("date")+" UNION ALL ");
									break;
								}
								else{
									if(j==listTime.size()-1){
										sb.append("SELECT "+result+" FROM "+catalog+" UNION ALL ");
									}
								}
							}
					}
				}
			}
			String resultIn = "";
			if(sb.toString().length()>0){
				resultIn = sb.toString().substring(0, sb.toString().length()-11);
			}
			if(sb.toString().length()==0){
				resultIn = sp.toString().substring(0, sp.toString().length()-11);
			}
			if(retall1.length()>1){
				retall1="SELECT "+retall1.substring(0, retall1.length()-1);
			}
			if(retall2.length()>1){
				retall2=" FROM "+retall2;
			}
			if(retall3.length()>4){
				retall3=" WHERE "+retall3.substring(0, retall3.length()-4);
			}
			if(retall4.length()>1){
				retall4=" GROUP BY "+retall4;
			}
			if(retall5.length()>1){
				retall5=" HAVING "+retall5;
			}
			if(retall6.length()>1){
				retall6=" ORDER BY "+retall6;
			}
			String retall=retall1+" FROM ("+resultIn+") A "+retall3+retall4+retall5+retall6;
    		ret.put("retcode", "1");
    		ret.put("retmsg", retall);
        } catch (Exception e) {
        	ret.put("retcode", "0");
    		ret.put("retmsg", "输入参数格式有误！");
            e.printStackTrace();
        }
		return ret;
	}
}
