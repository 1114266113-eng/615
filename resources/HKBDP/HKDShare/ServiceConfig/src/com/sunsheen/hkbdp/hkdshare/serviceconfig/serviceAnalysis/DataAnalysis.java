package com.sunsheen.hkbdp.hkdshare.serviceconfig.serviceAnalysis;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.hibernate.transform.Transformers;
import org.jboss.seam.annotations.Name;



import com.sunsheen.hkbdp.hkdshare.serviceconfig.service.PutNullObj;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;

public class DataAnalysis {
	public  static String compare(String str,String data_item,List<Map<String,Object>> listType) throws Exception{//取值范围
		String ret = null;
		String ret1 = null;
		String ret2 = null;
		int only=str.indexOf(",");
		int strlength=str.length();
		String zuo=str.substring(0, 1);
		String you=str.substring(strlength-1, strlength);
		String left=str.substring(1, only);
		String right=str.substring(only+1, strlength-1);
		if(left!=null && !"".equals(left)){
			if("(".equals(zuo)){
				ret1=data_item+">"+DataTypeTo.toType(left,data_item,listType)+"";
			}
			else{
				ret1=data_item+">="+DataTypeTo.toType(left,data_item,listType)+"";
			}
		}
		if(right!=null && !"".equals(right)){
			if(")".equals(you)){
				ret2=data_item+"<"+DataTypeTo.toType(right,data_item,listType)+"";
			}
			else{
				ret2=data_item+"<="+DataTypeTo.toType(right,data_item,listType)+"";
			}
		}
		if(ret1==null)
		{
			ret=ret2;
		}
		if(ret2==null)
		{
			ret=ret1;
		}
		if(ret1!=null&&ret2!=null){
			ret=ret1+" and "+ret2;
		}
		return ret;
	}
	public static String allin(String str,String data_item,List<Map<String,Object>> listType) throws Exception{//在范围内
		String ret = null;
		StringBuffer sb = new StringBuffer();
		String[] temp = str.split(",");
		for (int i = 0; i < temp.length; i++) {
		if (!"".equals(temp[i]) && temp[i] != null)
		  sb.append("'" +DataTypeTo.toType(temp[i],data_item,listType)+ "',");
		}
		String result = sb.toString();
		String tp = result.substring(result.length() - 1, result.length());
		if (",".equals(tp)){
			ret =data_item+" in (" +result.substring(0, result.length() - 1)+")";
		}else{
			ret =  result;
		}
		ret = ret.replaceAll("\'TO_DATE", "TO_DATE").replaceAll("hh24:mi:ss\'\\)\'", "hh24:mi:ss\'\\)").replaceAll("\'\'", "\'");
		return ret;
	}
	public static String allnoin(String str,String data_item,List<Map<String,Object>> listType) throws Exception{//不在范围内
		String ret = null;
		StringBuffer sb = new StringBuffer();
		String[] temp = str.split(",");
		for (int i = 0; i < temp.length; i++) {
		if (!"".equals(temp[i]) && temp[i] != null)
		  sb.append("'" + temp[i] + "',");
		}
		String result = sb.toString();
		String tp = result.substring(result.length() - 1, result.length());
		if (",".equals(tp))
			ret =data_item+" not in (" +result.substring(0, result.length() - 1)+")";
		else
			ret =  result;
		return ret;
	}
	public static String gethour(String str,String data_item,List<Map<String,Object>> listType) throws Exception{//小时取整
		String ret = null;
		int hour=Integer.parseInt(str);
		for(int i=1;i<25;i++){
			if(i%hour==0){
				if(i>=1 && i <10){
					ret="'0"+i+":00:00',"+ret;
				}
				else if(i==24){
					ret="'00:00:00',"+ret;
				}
				else{
					ret="'"+i+":00:00',"+ret;
				}
			}
		}
		ret=ret.substring(0,ret.length()-5);
		ret="TO_CHAR("+data_item+",'hh24:mi:ss') in ("+ret+")";
		return ret;
	}
	public static String getminutes(String str,String data_item,List<Map<String,Object>> listType) throws Exception{//分钟取整
		String ret = null;
		int minutes=Integer.parseInt(str);
		for(int i=1;i<61;i++){
			if(i%minutes==0){
				if(i>=1 && i <10){
					ret="'0"+i+":00',"+ret;
				}
				else if(i==60){
					ret="'00:00',"+ret;
				}
				else{
					ret="'"+i+":00',"+ret;
				}
			}
		}
		ret=ret.substring(0,ret.length()-5);
		ret="TO_CHAR("+data_item+",'mi:ss') in ("+ret+")";
		return ret;
	}
	public static String acountdata(String str,List<Map<String,Object>> listType) throws Exception{//拆分统计字段
		String ret = null;
		StringBuffer sb = new StringBuffer();
		String[] temp = str.split(",");
		for (int i = 0; i < temp.length; i++) {
		if (!"".equals(temp[i]) && temp[i] != null)
		  sb.append(temp[i].replaceFirst("_", "(") + ") AS "+temp[i].substring(0,temp[i].indexOf("_")+1)+DataTypeTo.enToitem(temp[i].substring(temp[i].indexOf("_")+1),listType)+",");
		}
		String result = sb.toString();
		String tp = result.substring(result.length() - 1, result.length());
		if (",".equals(tp))
			ret =result.substring(0, result.length() - 1);
		else
			ret =  result;
		return ret;
	}
	public static String acountdata2(String str,List<Map<String,Object>> listType) throws Exception{//拆分统计字段供条件使用
		String ret = null;
		StringBuffer sb = new StringBuffer();
		String[] temp = str.split(",");
		for (int i = 0; i < temp.length; i++) {
		if (!"".equals(temp[i]) && temp[i] != null)
		  sb.append(temp[i].replaceFirst("_", "(") + "),");
		}
		String result = sb.toString();
		String tp = result.substring(result.length() - 1, result.length());
		if (",".equals(tp))
			ret =result.substring(0, result.length() - 1).replaceFirst("_", "(");
		else
			ret =  result;
		return ret;
	}
	public static String havingdata(String str,List<Map<String,Object>> listType) throws Exception{//统计过滤分析
		String ret = null;
		StringBuffer sb = new StringBuffer();
		String[] temp = str.split(";");
		for (int i = 0; i < temp.length; i++) {
		if (!"".equals(temp[i]) && temp[i] != null){
			int left=temp[i].indexOf(":");
			int all=temp[i].length();
			String str1=temp[i].substring(0, left);//取字段信息
			String str2=temp[i].substring(left+1, all);//取数据
			String str3=acountdata2(str1,listType);//格式化字段信息
			String str4=null;
			if(str2.indexOf("[")!=-1 || str2.indexOf("(")!=-1){//取范围
				str4=compare(str2,str3,listType);
			}
			else{
//				str4=str3+" in ("+str2+")";
				str4=allin(str2,str3,listType);
			}
			sb.append(str4+" and ");
		}
		}
		String result = sb.toString();
		String tp = result.substring(result.length() - 4, result.length());
		if ("and ".equals(tp))
			ret =result.substring(0, result.length() - 5);
		else
			ret =  result;
		return ret;
	}
	public static String orderdata(String str,List<Map<String,Object>> listType) throws Exception{//排序
		String ret = null;
		ret=str.replace(":", " ");
		return ret;
	}
	public static String inManydata(String str,List<Map<String,Object>> listType) throws Exception{//多个条件分析
		String ret = null;
		StringBuffer sb = new StringBuffer();
		String[] temp = str.split(";");
		for (int i = 0; i < temp.length; i++) {
		if (!"".equals(temp[i]) && temp[i] != null){
			int left=temp[i].indexOf(":");
			int all=temp[i].length();
			String str1=temp[i].substring(0, left);//取字段信息
			String str2=temp[i].substring(left+1, all);//取数据
			String str4=null;
			if(str2.indexOf("[")!=-1 || str2.indexOf("(")!=-1){//取范围
				str4=compare(str2,str1,listType);
			}
			else{
//				str4=str1+" in ("+str2+")";
				str4=allin(str2,str1,listType);
			}
			sb.append(str4+" and ");
		}
		}
		String result = sb.toString();
		String tp = result.substring(result.length() - 4, result.length());
		if ("and ".equals(tp))
			ret =result.substring(0, result.length() - 5);
		else
			ret =  result;
		return ret;
	}
	public static List<Map<String, Object>> subTimes(String str,String detail_id,List<Map<String,Object>> listType) throws Exception{//多数据集时间分段分析
		DBSession session = DataBaseUtil.getHibernateSession();
		DBSession sessionJrk = DataBaseUtil.getHibernateSession("JRK");
		Map<String, Object> hashMap = new HashMap<String, Object>();
		hashMap.put("detail_id", detail_id);
		List<Map<String, Object>> listItem =session.createDySQLQuery("AnalysisTime.slectData", hashMap).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();//查询字段信息
		String dateStart="";//开始日期
		String dateEnd="";//结束日期
		List<Map<String, Object>> ret = new ArrayList<Map<String, Object>>();
		String[] temp = str.split(",");
		if (!"".equals(temp[0]) && temp[0] != null){
			dateStart=temp[0].substring(1,temp[0].length()-1);
		}
		if (!"".equals(temp[1]) && temp[1] != null){
			dateEnd=temp[1].substring(0,temp[1].length()-2);
		}
		hashMap.put("dateStart", dateStart);
		hashMap.put("dateEnd", dateEnd);
		Map<String, Object> MapDate =(Map<String, Object>) sessionJrk.createDySQLQuery("MoreShareDo.getAnysisAnyTime", hashMap).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();//查询时间段信息
		/*
		 * 判断时间段是否存在并且正确
		 * M分、H小时、D天、MON月
		 */
		Map<String, Object> M1=compareTimes(PutNullObj.putnull(MapDate.get("STARTM1")),PutNullObj.putnull(MapDate.get("ENDM1")),listType);
		Map<String, Object> M2=compareTimes(PutNullObj.putnull(MapDate.get("STARTM2")), PutNullObj.putnull(MapDate.get("ENDM2")),listType);
		Map<String, Object> H1=compareTimes(PutNullObj.putnull(MapDate.get("STARTH1")), PutNullObj.putnull(MapDate.get("ENDH1")),listType);
		Map<String, Object> H2=compareTimes(PutNullObj.putnull(MapDate.get("STARTH2")), PutNullObj.putnull(MapDate.get("ENDH2")),listType);
		Map<String, Object> D1=compareTimes(PutNullObj.putnull(MapDate.get("STARTD1")), PutNullObj.putnull(MapDate.get("ENDD1")),listType);
		Map<String, Object> D2=compareTimes(PutNullObj.putnull(MapDate.get("STARTD2")), PutNullObj.putnull(MapDate.get("ENDD2")),listType);
		Map<String, Object> MON=compareTimes(PutNullObj.putnull(MapDate.get("STARTMON")), PutNullObj.putnull(MapDate.get("ENDMON")),listType);
		StringBuffer sbM = new StringBuffer();//分钟的拼接
		StringBuffer sbH = new StringBuffer();//小时的拼接
		StringBuffer sbD = new StringBuffer();//天的拼接
		for(int i = 0 ; i < listItem.size() ; i++){
			Map<String, Object> Maps=listItem.get(i);
			if("mi".equals(Maps.get("type"))){
				Map<String, Object> MapRet=new HashMap<String,Object>();//结果信息
				MapRet.put("catalog", Maps.get("catalog"));
				if(M1.size()>0 && M2.size()>0){
					sbM.append("(("+PutNullObj.putnull(Maps.get("datacode"))+" > "+M1.get("date1")+" and "+PutNullObj.putnull(Maps.get("datacode"))+" <= "+M1.get("date2")+")"
							+" OR ("+PutNullObj.putnull(Maps.get("datacode"))+" > "+M2.get("date1")+" and "+PutNullObj.putnull(Maps.get("datacode"))+" <= "+M2.get("date2")+"))");
				}
				else if(M1.size()>0&& M2.size()==0){
					sbM.append(PutNullObj.putnull(Maps.get("datacode"))+" > "+M1.get("date1")+" and "+PutNullObj.putnull(Maps.get("datacode"))+" <= "+M1.get("date2"));
				}
				else if(M2.size()>0&&M1.size()==0){
					sbM.append(PutNullObj.putnull(Maps.get("datacode"))+" > "+M2.get("date1")+" and "+PutNullObj.putnull(Maps.get("datacode"))+" <= "+M2.get("date2"));
				}
				MapRet.put("date",sbM);
				ret.add(MapRet);
			}
			else if("hh".equals(Maps.get("type"))){
				Map<String, Object> MapRet=new HashMap<String,Object>();//结果信息
				MapRet.put("catalog", Maps.get("catalog"));
				if(H1.size()>0 && H2.size()>0){
					sbH.append("(("+PutNullObj.putnull(Maps.get("datacode"))+" > "+H1.get("date1")+" and "+PutNullObj.putnull(Maps.get("datacode"))+" <= "+H1.get("date2")+")"
							+" OR ("+PutNullObj.putnull(Maps.get("datacode"))+" > "+H2.get("date1")+" and "+PutNullObj.putnull(Maps.get("datacode"))+" <= "+H2.get("date2")+"))");
				}
				else if(H1.size()>0&& H2.size()==0){
					sbH.append(PutNullObj.putnull(Maps.get("datacode"))+" > "+H1.get("date1")+" and "+PutNullObj.putnull(Maps.get("datacode"))+" <= "+H1.get("date2"));
				}
				else if(H2.size()>0&&H1.size()==0){
					sbH.append(PutNullObj.putnull(Maps.get("datacode"))+" > "+H2.get("date1")+" and "+PutNullObj.putnull(Maps.get("datacode"))+" <= "+H2.get("date2"));
				}
				MapRet.put("date",sbH);
				ret.add(MapRet);
			}
			else if("dd".equals(Maps.get("type"))){
				Map<String, Object> MapRet=new HashMap<String,Object>();//结果信息
				MapRet.put("catalog", Maps.get("catalog"));
				if(D1.size()>0 && D2.size()>0){
					sbD.append("(("+PutNullObj.putnull(Maps.get("datacode"))+" > "+D1.get("date1")+" and "+PutNullObj.putnull(Maps.get("datacode"))+" <= "+D1.get("date2")+")"
							+" OR ("+PutNullObj.putnull(Maps.get("datacode"))+" > "+D2.get("date1")+" and "+PutNullObj.putnull(Maps.get("datacode"))+" <= "+D2.get("date2")+"))");
				}
				else if(D1.size()>0&& D2.size()==0){
					sbD.append(PutNullObj.putnull(Maps.get("datacode"))+" > "+D1.get("date1")+" and "+PutNullObj.putnull(Maps.get("datacode"))+" <= "+D1.get("date2"));
				}
				else if(D2.size()>0&&D1.size()==0){
					sbD.append(PutNullObj.putnull(Maps.get("datacode"))+" > "+D2.get("date1")+" and "+PutNullObj.putnull(Maps.get("datacode"))+" <= "+D2.get("date2"));
				}
				MapRet.put("date",sbD);
				ret.add(MapRet);
			}
			else if("mm".equals(Maps.get("type"))){
				if(MON.size()>0){
					Map<String, Object> MapRet=new HashMap<String,Object>();//结果信息
					MapRet.put("catalog", Maps.get("catalog"));
					MapRet.put("date", PutNullObj.putnull(Maps.get("datacode"))+" > "+MON.get("date1")+" and "+PutNullObj.putnull(Maps.get("datacode"))+" <= "+MON.get("date2"));
					ret.add(MapRet);
				}
			}
		}
		return ret;
	}
	public static Map<String, Object> compareTimes(String date1,String date2,List<Map<String,Object>> listType) throws Exception{//比较两个时间段是否符合规范
		Map<String, Object> ret = new HashMap<String, Object>();
		if(date1==null || "".equals(date1) || date2==null || "".equals(date2)){
			System.out.println("时间段有空");
		}
		else{
			SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");  
			Date dates1 = null;
			Date dates2 = null;
			try {  
			    dates1 = sdf.parse(date1);
			    dates2 = sdf.parse(date2);
			} catch (ParseException e) {  
			    e.printStackTrace();  
			}  
			if(dates1.getTime()<dates2.getTime()){
				ret.put("date1","TO_DATE('"+date1.substring(0, date1.length()-2)+"',\'YYYY-MM-DD hh24:mi:ss\')");
				ret.put("date2","TO_DATE('"+date2.substring(0, date2.length()-2)+"',\'YYYY-MM-DD hh24:mi:ss\')");
			}
			else{
				System.out.println("时间段前后不符");
			}
		}
		return ret;
	}
}

