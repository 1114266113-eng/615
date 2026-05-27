package com.sunsheen.hkbdp.hkdshare.servicepublish;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.hibernate.transform.Transformers;
import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.remoting.WebRemote;

import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;
@Name("com.sunsheen.hkbdp.hkdshare.servicepublish.ServiceCheck")
public class ServiceCheck {
	@WebRemote
	public Map<String, Object> ItemCheck(HashMap<String, Object> datas) throws Exception{//服务接口检查
		DBSession session = DataBaseUtil.getHibernateSession();
		Map<String, Object> ret = new HashMap<String, Object>();
		List<Map<String, Object>> retList= new ArrayList<Map<String, Object>>();
		HashMap<String, Object> hashMap= new HashMap<String, Object>();
		String name=null;//服务名称
		String type=null;//服务类型
		String retmsg="";//返回信息
		String nameitem="";//参数对应字段
		List<HashMap<String, Object>> gridList = (List<HashMap<String, Object>>) datas.get("data");//所选服务信息
		if(gridList == null || gridList.isEmpty()){
			ret.put("retcode", '0');
			ret.put("retmsg", "所选数据为空！");
			return ret;
		}
		for (int i = 0; i < gridList.size(); i++) {
			hashMap = gridList.get(i);
			List<Map<String, Object>> listItem =session.createDySQLQuery("ServiceInfo.queryItemById", hashMap).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();//查询服务参数	
			List<Map<String, Object>> dataItem =session.createDySQLQuery("Item.queryDataItem", hashMap).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();//查询参数对应字段
			List<Map<String, Object>> NameItem =session.createDySQLQuery("Item.queryNameItem", hashMap).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();//查询资料集元数据
			List<Map<String, Object>> DataNeed=session.createDySQLQuery("ServiceData.datacodeNeed", hashMap).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();//查询参数是否必选
			List<Map<String, Object>> elementsNeed=session.createDySQLQuery("ServiceData.elementsNeed", hashMap).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();//查询参数是否必选
			try {
				if(hashMap.get("apply_type")!=null && hashMap.get("apply_type")!=""){//服务类型不为空
					type=(String) hashMap.get("apply_type");//服务类型
					name=(String) hashMap.get("servicename");//服务名称
					if(listItem.size()>0){//服务参数存在
						retList=retList(dataItem,NameItem);//对应字段不在资料集元数据里的数据
						if(retList.size()==0){
							retmsg=retmsg+"";
						}
						else{
							for(int j=0;j<retList.size();j++){
								if(retList.get(j).get("data_item") !=null && retList.get(j).get("data_item") !=""){
									nameitem=nameitem+" "+(String) retList.get(j).get("data_item");//参数列表不在资料集中的对应字段
								}
							}
							if(nameitem!=null && nameitem!=""){
								retmsg=nameitem+"不在资料集中";	
							}
							else{
								retmsg=retmsg+"";
							}
							//nameitem="";
						}	
						if("00".equals(type)){//查询	
							boolean flagdataCode=isExit(listItem,"dataitemcode","dataCode");//datacode是否存在
							boolean flagElem=isExit(listItem,"dataitemcode","elements");//elements是否存在
							boolean codeneed=isExit(DataNeed,"dataneed","必选参数");//datacode是否是必选参数
							boolean elementsneed=isExit(elementsNeed,"dataneed","必选参数");//elements是否是必选参数
							if(flagdataCode && flagElem && codeneed && elementsneed && retList.size()==0){
								ret.put("retcode", "1");
								//ret.put("retmsg", name+"检查通过！");
								retmsg=name+"检查通过！"+"\r\n"+retmsg;
								session.createDySQLQuery("ServiceInfo.updateState", hashMap).executeUpdate();//改变服务状态
							}
							else if(flagdataCode && flagElem && codeneed && !elementsneed) {
								ret.put("retcode", "0");
								retmsg=name+"elements参数不是必选参数 "+"\r\n"+retmsg;
							}
							else if(flagdataCode && flagElem && !codeneed && elementsneed) {
								ret.put("retcode", "0");
								retmsg=name+"dataCode参数不是必选参数 "+"\r\n"+retmsg;
							}
							else if(flagdataCode && flagElem && !codeneed && !elementsneed) {
								ret.put("retcode", "0");
								retmsg=name+"dataCode、elements参数不是必选参数 "+"\r\n"+retmsg;
							}
							else if(flagdataCode && !flagElem && codeneed) {
								ret.put("retcode", "0");
								retmsg=name+"缺少elements参数 "+"\r\n"+retmsg;
							}
							else if(flagdataCode && !flagElem && !codeneed) {
								ret.put("retcode", "0");
								retmsg=name+"缺少elements参数,且dataCode参数不是必选参数 "+"\r\n"+retmsg;
							}
							else if(!flagdataCode && flagElem && elementsneed) {
								ret.put("retcode", "0");
								retmsg=name+"缺少dataCode参数 "+"\r\n"+retmsg;
							}
							else if(!flagdataCode && flagElem && !elementsneed) {
								ret.put("retcode", "0");
								retmsg=name+"缺少dataCode参数,且elements参数不是必选参数 "+"\r\n"+retmsg;
							}
							else if(!flagElem && !flagdataCode){
								ret.put("retcode", "0");
								retmsg=name+"缺少dataCode和elements参数 "+"\r\n"+retmsg;
							}
							else{
								ret.put("retcode", "0");
								retmsg=name+retmsg;
							}
							retmsg=retmsg+"";
						}
						
						else if("11".equals(type)){//统计	
							boolean flagdataCode=isExit(listItem,"dataitemcode","dataCode");//datacode是否存在
							boolean flagElem=isExit(listItem,"dataitemcode","elements");//elements是否存在
							boolean flagtimeRange=isExit(listItem,"dataitemcode","timeRange");//timeRange是否是必选参数
							boolean codeneed=isExit(DataNeed,"dataneed","必选参数");//datacode是否是必选参数
							boolean elementsneed=isExit(elementsNeed,"dataneed","必选参数");//elements是否是必选参数
							if(flagdataCode && flagElem && flagtimeRange && codeneed && elementsneed && retList.size()==0){
								ret.put("retcode", "1");
								//ret.put("retmsg", name+"检查通过！");
								retmsg=name+"检查通过！"+"\r\n"+retmsg;
								session.createDySQLQuery("ServiceInfo.updateState", hashMap).executeUpdate();//改变服务状态
							}
							else if(!flagdataCode) {
								ret.put("retcode", "0");
								retmsg=name+"缺少dataCode参数 "+"\r\n"+retmsg;
							}
							else if(flagdataCode && flagElem && flagtimeRange && !codeneed && elementsneed) {
								ret.put("retcode", "0");
								retmsg=name+"dataCode参数不是必选参数"+"\r\n"+retmsg;
							}
							else if(flagdataCode && flagElem && flagtimeRange && codeneed && !elementsneed) {
								ret.put("retcode", "0");
								retmsg=name+"elements参数不是必选参数"+"\r\n"+retmsg;
							}
							else if(flagdataCode && flagElem && flagtimeRange && !codeneed && !elementsneed) {
								ret.put("retcode", "0");
								retmsg=name+"dataCode、elements参数不是必选参数"+"\r\n"+retmsg;
							}
							else if(!flagElem && flagtimeRange && codeneed) {
								ret.put("retcode", "0");
								retmsg=name+"缺少elements参数 "+"\r\n"+retmsg;
							}
							else if(!flagElem && flagtimeRange && !codeneed) {
								ret.put("retcode", "0");
								retmsg=name+"缺少elements参数,且dataCode参数不是必选参数 "+"\r\n"+retmsg;
							}
							else if(flagElem && flagtimeRange && !elementsneed) {
								ret.put("retcode", "0");
								retmsg=name+"elements参数不是必选参数 "+"\r\n"+retmsg;
							}
							else if(!flagtimeRange && codeneed && elementsneed){
								ret.put("retcode", "0");
								retmsg=name+"缺少timeRange参数 "+"\r\n"+retmsg;
							}
							else if(!flagtimeRange && !codeneed && elementsneed){
								ret.put("retcode", "0");
								retmsg=name+"缺少timeRange参数,且dataCode参数不是必选参数 "+"\r\n"+retmsg;
							}
							else if(!flagtimeRange && codeneed && !elementsneed){
								ret.put("retcode", "0");
								retmsg=name+"缺少timeRange参数,且elements参数不是必选参数  "+"\r\n"+retmsg;
							}
							else if(!flagtimeRange && !codeneed && !elementsneed){
								ret.put("retcode", "0");
								retmsg=name+"缺少timeRange参数,且dataCode、elements参数不是必选参数  "+"\r\n"+retmsg;
							}
							else if(!flagdataCode && !flagElem){
								ret.put("retcode", "0");
								retmsg=name+"缺少dataCode和elements参数 "+"\r\n"+retmsg;
							}
							else if(!flagdataCode && !flagtimeRange){
								ret.put("retcode", "0");
								retmsg=name+"缺少dataCode和timeRange参数 "+"\r\n"+retmsg;
							}
							else if(!flagElem && !flagtimeRange){
								ret.put("retcode", "0");
								retmsg=name+"缺少elements和timeRange参数 "+"\r\n"+retmsg;
							}
							else if(!flagElem && !flagtimeRange && !flagdataCode){
								ret.put("retcode", "0");
								retmsg=name+"缺少dataCode、elements和timeRange参数 "+"\r\n"+retmsg;
							}
							else{
								ret.put("retcode", "0");
								retmsg=name+retmsg;
							}
						}
					}
					else{
						ret.put("retcode", "0");
						//ret.put("retmsg", "参数为空");
						retmsg=retmsg+name+"参数为空"+"\r\n";
						}
					}
				else{
					ret.put("retcode", "0");
					//ret.put("retmsg", "服务类型为空");
					retmsg=retmsg+name+"服务类型为空"+"\r\n";
				}
			} catch (Exception e) {
				ret.put("retcode", "0");
				//ret.put("retmsg", "异常接口!");
				retmsg=retmsg+name+"异常接口!"+"\r\n";
				e.printStackTrace();
			}
		}
		ret.put("retmsg",retmsg);
		return ret;
	}
	
	/**
    *
    * @param list
    * @param key 要查找的字段名
    * @param val 要查找的值
    * @return 该字段下是否存在指定要查找的值
    */
   public boolean isExit(List<Map<String, Object>> list, String key, String val) {
       Map<String, Object> map;
       for(int i = 0; i < list.size(); i++) {
           map = list.get(i);
           if(map.containsKey(key)) {
               if(map.get(key).equals(val)) {
                   return true;
               }
           }
       }
       return false;
   }
   /**
    * 
    * @param srcList 
    * @param descList
    * @return srcList中不包含于descList的元素
    */
   public List<Map<String, Object>> retList(List<Map<String, Object>> srcList, List<Map<String, Object>> descList) {
       List<Map<String, Object>> rettList = new ArrayList<Map<String, Object>>();
       for(Map<String, Object> map : srcList) {
           if(!descList.contains(map)) {
               rettList.add(map);
           }
       }
       return rettList;
   }
}
