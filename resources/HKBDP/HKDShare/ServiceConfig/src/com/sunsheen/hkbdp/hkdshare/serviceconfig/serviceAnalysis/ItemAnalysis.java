package com.sunsheen.hkbdp.hkdshare.serviceconfig.serviceAnalysis;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.jboss.seam.annotations.Name;

import com.sunsheen.hkbdp.hkdshare.serviceconfig.service.PutNullObj;


public class ItemAnalysis {
	public Map<String, Object> analysisElements(HashMap<String, Object> datas,List<Map<String,Object>> listType) throws Exception{
		Map<String, Object> ret = new HashMap<String, Object>();
		String retData=PutNullObj.putnull(datas.get("data"));
		if(datas.get("data")!=null&&!"".equals(datas.get("data"))){
			StringBuffer sb = new StringBuffer();
			String[] temp = retData.split(",");
			for (int i = 0; i < temp.length; i++) {
				if (!"".equals(temp[i]) && temp[i] != null){
					if(temp[i].contains(" AS ")){
						 sb.append(DataTypeTo.noSignENtoType(temp[i].substring(0, temp[i].indexOf(" AS")),listType) + temp[i].substring(temp[i].indexOf(" AS")) + ",");
					}
					else if(temp[i].contains(" as ")){
						 sb.append(DataTypeTo.noSignENtoType(temp[i].substring(0, temp[i].indexOf(" as")),listType) + temp[i].substring(temp[i].indexOf(" as")) + ",");
					}
					else{
						 sb.append(DataTypeTo.noSignENtoType(temp[i],listType) + ",");
					}
				}
			}
			retData = sb.toString();
			String tp = retData.substring(retData.length() - 1, retData.length());
			if (",".equals(tp)){
				retData = retData.substring(0, retData.length() - 1);
			}
		}
		ret.put("retcode", datas.get("dataAnalysis"));
		ret.put("retmsg", retData);
		return ret;
	}
	public Map<String, Object> analysisDatacodes(HashMap<String, Object> datas,List<Map<String,Object>> listType) throws Exception{
		Map<String, Object> ret = new HashMap<String, Object>();
		String retData=PutNullObj.putnull(datas.get("data"));
		ret.put("retcode", datas.get("dataAnalysis"));
		ret.put("retmsg", retData);
		return ret;
	}
	public Map<String, Object> analysisMoreThan(HashMap<String, Object> datas,List<Map<String,Object>> listType) throws Exception{
		Map<String, Object> ret = new HashMap<String, Object>();
		String retData=null;
		if(datas.get("data")!=null && !"".equals(datas.get("data"))){
			retData=PutNullObj.putnull(datas.get("data_item"))+">"+DataTypeTo.toType(PutNullObj.putnull(datas.get("data")), PutNullObj.putnull(datas.get("data_item")),listType)+"";
		}
		ret.put("retcode", datas.get("dataAnalysis"));
		ret.put("retmsg", retData);
		return ret;
	}
	public Map<String, Object> analysisNoLessThan(HashMap<String, Object> datas,List<Map<String,Object>> listType) throws Exception{
		Map<String, Object> ret = new HashMap<String, Object>();
		String retData=null;
		if(datas.get("data")!=null && !"".equals(datas.get("data"))){
			retData=PutNullObj.putnull(datas.get("data_item"))+">="+DataTypeTo.toType(PutNullObj.putnull(datas.get("data")), PutNullObj.putnull(datas.get("data_item")),listType)+"";
		}
		ret.put("retcode", datas.get("dataAnalysis"));
		ret.put("retmsg", retData);
		return ret;
	}
	public Map<String, Object> analysisLessThan(HashMap<String, Object> datas,List<Map<String,Object>> listType) throws Exception{
		Map<String, Object> ret = new HashMap<String, Object>();
		String retData=null;
		if(datas.get("data")!=null && !"".equals(datas.get("data"))){
			retData=PutNullObj.putnull(datas.get("data_item"))+"<"+DataTypeTo.toType(PutNullObj.putnull(datas.get("data")), PutNullObj.putnull(datas.get("data_item")),listType)+"";
		}
		ret.put("retcode", datas.get("dataAnalysis"));
		ret.put("retmsg", retData);
		return ret;
	}
	public Map<String, Object> analysisNoMoreThan(HashMap<String, Object> datas,List<Map<String,Object>> listType) throws Exception{
		Map<String, Object> ret = new HashMap<String, Object>();
		String retData=null;
		if(datas.get("data")!=null && !"".equals(datas.get("data"))){
			retData=PutNullObj.putnull(datas.get("data_item"))+"<="+DataTypeTo.toType(PutNullObj.putnull(datas.get("data")), PutNullObj.putnull(datas.get("data_item")),listType)+"";
		}
		ret.put("retcode", datas.get("dataAnalysis"));
		ret.put("retmsg", retData);
		return ret;
	}
	public Map<String, Object> analysisCompare(HashMap<String, Object> datas,List<Map<String,Object>> listType) throws Exception{
		Map<String, Object> ret = new HashMap<String, Object>();
		String retData=null;
		if(datas.get("data")!=null && !"".equals(datas.get("data")) && datas.get("data_item")!=null && !"".equals(datas.get("data_item"))){
			retData=DataAnalysis.compare(datas.get("data").toString(),datas.get("data_item").toString(),listType);
		}
		ret.put("retcode", datas.get("dataAnalysis"));
		ret.put("retmsg", retData);
		return ret;
	}
	public Map<String, Object> analysisEqual(HashMap<String, Object> datas,List<Map<String,Object>> listType) throws Exception{
		Map<String, Object> ret = new HashMap<String, Object>();
		String retData=null;
		if(datas.get("data")!=null && !"".equals(datas.get("data"))){
			retData=PutNullObj.putnull(datas.get("data_item"))+"="+DataTypeTo.toType(PutNullObj.putnull(datas.get("data")), PutNullObj.putnull(datas.get("data_item")),listType)+"";
		}
		ret.put("retcode", datas.get("dataAnalysis"));
		ret.put("retmsg", retData);
		return ret;
	}
	public Map<String, Object> analysisNoEqual(HashMap<String, Object> datas,List<Map<String,Object>> listType) throws Exception{
		Map<String, Object> ret = new HashMap<String, Object>();
		String retData=null;
		if(datas.get("data")!=null && !"".equals(datas.get("data"))){
			retData=PutNullObj.putnull(datas.get("data_item"))+"!="+DataTypeTo.toType(PutNullObj.putnull(datas.get("data")), PutNullObj.putnull(datas.get("data_item")),listType)+"";
		}
		ret.put("retcode", datas.get("dataAnalysis"));
		ret.put("retmsg", retData);
		return ret;
	}
	public Map<String, Object> analysisIn(HashMap<String, Object> datas,List<Map<String,Object>> listType) throws Exception{
		Map<String, Object> ret = new HashMap<String, Object>();
		String retData=null;
		if(datas.get("data")!=null && !"".equals(datas.get("data")) && datas.get("data_item")!=null && !"".equals(datas.get("data_item"))){
			retData=DataAnalysis.allin(datas.get("data").toString(),datas.get("data_item").toString(),listType);
		}
		ret.put("retcode", datas.get("dataAnalysis"));
		ret.put("retmsg", retData);
		return ret;
	}
	public Map<String, Object> analysisNoIn(HashMap<String, Object> datas,List<Map<String,Object>> listType) throws Exception{
		Map<String, Object> ret = new HashMap<String, Object>();
		String retData=null;
		if(datas.get("data")!=null && !"".equals(datas.get("data")) && datas.get("data_item")!=null && !"".equals(datas.get("data_item"))){
			retData=DataAnalysis.allnoin(datas.get("data").toString(),datas.get("data_item").toString(),listType);
		}
		ret.put("retcode", datas.get("dataAnalysis"));
		ret.put("retmsg", retData);
		return ret;
	}
	public Map<String, Object> analysisLike(HashMap<String, Object> datas,List<Map<String,Object>> listType) throws Exception{
		Map<String, Object> ret = new HashMap<String, Object>();
		String retData=null;
		if(datas.get("data")!=null && !"".equals(datas.get("data"))){
			retData=PutNullObj.putnull(datas.get("data_item"))+" like '"+datas.get("data").toString()+"'";
		}
		ret.put("retcode", datas.get("dataAnalysis"));
		ret.put("retmsg", retData);
		return ret;
	}
	public Map<String, Object> analysisHour(HashMap<String, Object> datas,List<Map<String,Object>> listType) throws Exception{
		Map<String, Object> ret = new HashMap<String, Object>();
		String retData=null;
		if(datas.get("data")!=null && !"".equals(datas.get("data")) && datas.get("data_item")!=null && !"".equals(datas.get("data_item"))){
			retData=DataAnalysis.gethour(datas.get("data").toString(),datas.get("data_item").toString(),listType);
		}
		ret.put("retcode", datas.get("dataAnalysis"));
		ret.put("retmsg", retData);
		return ret;
	}
	public Map<String, Object> analysisMinutes(HashMap<String, Object> datas,List<Map<String,Object>> listType) throws Exception{
		Map<String, Object> ret = new HashMap<String, Object>();
		String retData=null;
		if(datas.get("data")!=null && !"".equals(datas.get("data")) && datas.get("data_item")!=null && !"".equals(datas.get("data_item"))){
			retData=DataAnalysis.getminutes(datas.get("data").toString(),datas.get("data_item").toString(),listType);
		}
		ret.put("retcode", datas.get("dataAnalysis"));
		ret.put("retmsg", retData);
		return ret;
	}
	public Map<String, Object> analysisCountData(HashMap<String, Object> datas,List<Map<String,Object>> listType) throws Exception{
		Map<String, Object> ret = new HashMap<String, Object>();
		String retData=null;
		if(datas.get("data")!=null && !"".equals(datas.get("data"))){
			retData=DataAnalysis.acountdata(datas.get("data").toString(),listType);
		}
		ret.put("retcode", datas.get("dataAnalysis"));
		ret.put("retmsg", retData);
		return ret;
	}
	public Map<String, Object> analysisGroupBy(HashMap<String, Object> datas,List<Map<String,Object>> listType) throws Exception{
		Map<String, Object> ret = new HashMap<String, Object>();
		String retData=PutNullObj.putnull(datas.get("data"));
		ret.put("retcode", datas.get("dataAnalysis"));
		ret.put("retmsg", retData);
		return ret;
	}
	public Map<String, Object> analysisHaving(HashMap<String, Object> datas,List<Map<String,Object>> listType) throws Exception{
		Map<String, Object> ret = new HashMap<String, Object>();
		String retData=null;
		if(datas.get("data")!=null && !"".equals(datas.get("data"))){
			retData=DataAnalysis.havingdata(datas.get("data").toString(),listType);
		}
		ret.put("retcode", datas.get("dataAnalysis"));
		ret.put("retmsg", retData);
		return ret;
	}
	public Map<String, Object> analysisOrder(HashMap<String, Object> datas,List<Map<String,Object>> listType) throws Exception{
		Map<String, Object> ret = new HashMap<String, Object>();
		String retData=null;
		if(datas.get("data")!=null && !"".equals(datas.get("data"))){
			retData=DataAnalysis.orderdata(datas.get("data").toString(),listType);
		}
		ret.put("retcode", datas.get("dataAnalysis"));
		ret.put("retmsg", retData);
		return ret;
	}
	public Map<String, Object> analysisManyIn(HashMap<String, Object> datas,List<Map<String,Object>> listType) throws Exception{
		Map<String, Object> ret = new HashMap<String, Object>();
		String retData=null;
		if(datas.get("data")!=null && !"".equals(datas.get("data"))){
			retData=DataAnalysis.inManydata(datas.get("data").toString(),listType);
		}
		ret.put("retcode", datas.get("dataAnalysis"));
		ret.put("retmsg", retData);
		return ret;
	}
	public Map<String, Object> analysisTime(HashMap<String, Object> datas,List<Map<String,Object>> listType) throws Exception{
		Map<String, Object> ret = new HashMap<String, Object>();
		List<Map<String, Object>> retData=new ArrayList<Map<String, Object>>();
		if(datas.get("data")!=null && !"".equals(datas.get("data")) && datas.get("detail_id")!=null && !"".equals(datas.get("detail_id"))){
			retData=DataAnalysis.subTimes(datas.get("data").toString(),datas.get("detail_id").toString(),listType);
		}
		ret.put("retcode", datas.get("dataAnalysis"));
		ret.put("retmsg", retData);
		return ret;
	}
}
