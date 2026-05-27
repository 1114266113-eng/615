package com.sunsheen.hkbdp.hkdshare.serviceconfig.check;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.hibernate.transform.Transformers;
import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.remoting.WebRemote;

import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;

@Name("com.sunsheen.hkbdp.hkdshare.serviceconfig.check.CheckService")
public class CheckService {

	DBSession session = DataBaseUtil.getHibernateSession();
	Map<String, Object> ret = new HashMap<String, Object>();
	List<Map<String, Object>> retList = new ArrayList<Map<String, Object>>();
	List<Map<String, Object>> retList_ = new ArrayList<Map<String, Object>>();
	HashMap<String, Object> hashMap = new HashMap<String, Object>();
	String name = null;// 服务名称
	String type = null;// 服务类型
	String retmsg = "";// 返回信息
	String nameitem = "";// 参数对应字段
	String nameitem_ = "";// 参数对应字段
	
	@WebRemote
	public Map<String, Object> IsServiceNullCheck(HashMap<String, Object> datas)
			throws Exception {
		List<HashMap<String, Object>> gridList = (List<HashMap<String, Object>>) datas
				.get("data");// 所选服务信息

		if (gridList == null || gridList.isEmpty()) {
			ret.put("retcode", '0');
			ret.put("retmsg", "所选数据为空！");
			return ret;
		}
		for (int i = 0; i < gridList.size(); i++) {
			hashMap = gridList.get(i);
			List<Map<String, Object>> listItem =session.createDySQLQuery("ServiceInfo.queryItemById", hashMap).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();//查询服务参数
			List<Map<String, Object>> dataItem =session.createDySQLQuery("Item.queryDataItem", hashMap).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();//查询参数对应字段
			List<Map<String, Object>> NameItem =session.createDySQLQuery("Item.queryNameItem", hashMap).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();//查询资料集元数据
			List<Map<String, Object>> InventedItem =session.createDySQLQuery("Item.queryInventedItem", hashMap).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();//查询虚拟资料集元数据
			
			try {
				type = (String) hashMap.get("apply_type");// 服务类型
				name = (String) hashMap.get("servicename");// 服务名称
				
				if (hashMap.get("apply_type") != null&& hashMap.get("apply_type") != ""&&"theonly".equals(hashMap.get("serviceway"))) {// 服务类型不为空
					
					Class<?> clazz = Class.forName("com.sunsheen.hkbdp.hkdshare.serviceconfig.check.CheckService");
					
					Method method = clazz.getMethod("IsDatacodeNullCheck",new HashMap<String, Object>().getClass());
					method.invoke(clazz.newInstance(),datas);
					
					Method method1 = clazz.getMethod("IsElementsNullCheck",new HashMap<String, Object>().getClass());
					method1.invoke(clazz.newInstance(),datas);
					
					Method method2 = clazz.getMethod("IsHourSeparateNullCheck",new HashMap<String, Object>().getClass());
					method2.invoke(clazz.newInstance(),datas);
					
					Method method3 = clazz.getMethod("IsMinSeparateNullCheck",new HashMap<String, Object>().getClass());
					method3.invoke(clazz.newInstance(),datas);
					
					Method method4 = clazz.getMethod("IsStaLevelsNullCheck",new HashMap<String, Object>().getClass());
					method4.invoke(clazz.newInstance(),datas);
					
					Method method5 = clazz.getMethod("IsOrderByNullCheck",new HashMap<String, Object>().getClass());
					method5.invoke(clazz.newInstance(),datas);
					
					Method method6 = clazz.getMethod("IsEleValueRangesNullCheck",new HashMap<String, Object>().getClass());
					method6.invoke(clazz.newInstance(),datas);
					
					Method method7 = clazz.getMethod("IsMinStaIdNullCheck",new HashMap<String, Object>().getClass());
					method7.invoke(clazz.newInstance(),datas);
					
					Method method8 = clazz.getMethod("IsMaxStaIdNullCheck",new HashMap<String, Object>().getClass());
					method8.invoke(clazz.newInstance(),datas);
					
					Method method9 = clazz.getMethod("IsAdminCodesNullCheck",new HashMap<String, Object>().getClass());
					method9.invoke(clazz.newInstance(),datas);
					
					Method method10 = clazz.getMethod("IsTimesNullCheck",new HashMap<String, Object>().getClass());
					method10.invoke(clazz.newInstance(),datas);
					
					Method method11 = clazz.getMethod("IsManyCodesNullCheck",new HashMap<String, Object>().getClass());
					method11.invoke(clazz.newInstance(),datas);
					
					if(listItem.size()>0){//服务参数存在
						retList=retList(dataItem,NameItem);//对应字段不在资料集元数据里的数据
						retList_=retList(dataItem,InventedItem);//对应字段不在虚拟资料集元数据里的数据
						if(retList.size()==0){
							retmsg=method.invoke(clazz.newInstance(),datas)+"";
							
							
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
						}
						
						if(retList_.size()==0){
							retmsg=method.invoke(clazz.newInstance(),datas)+"";
							
							
						}
						else{
							for(int j=0;j<retList_.size();j++){
								if(retList_.get(j).get("invented_item") !=null && retList.get(j).get("invented_item") !=""){
									nameitem_=nameitem_+" "+(String) retList_.get(j).get("invented_item");//参数列表不在虚拟资料集中的对应字段
								}
							}
							if(nameitem_!=null && nameitem_!=""){
								retmsg=nameitem_+"不在虚拟资料集中";	
							}
							else{
								retmsg=retmsg+"";
							}	
						}
					
				} 
				}else {
					ret.put("retcode", "0");
					// ret.put("retmsg", "服务类型为空");
					retmsg = retmsg + name + "服务类型为空" + "\r\n";
				}
			} catch (Exception e) {
				ret.put("retcode", "0");
				// ret.put("retmsg", "异常接口!");
				retmsg = retmsg + name + "异常接口!" + "\r\n";
				e.printStackTrace();
			}
		}

		ret.put("retmsg", retmsg);
		
		return ret;
	}

	
	@WebRemote
	public Map<String, Object> IsDatacodeNullCheck(HashMap<String, Object> datas)throws Exception {
		List<HashMap<String, Object>> gridList = (List<HashMap<String, Object>>) datas.get("data");//所选服务信息
		for (int i = 0; i < gridList.size(); i++) {
			hashMap = gridList.get(i);
			
			List<Map<String, Object>> listItem =session.createDySQLQuery("ServiceInfo.queryItemById", hashMap).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();//查询服务参数
			List<Map<String, Object>> DataNeed=session.createDySQLQuery("ServiceData.datacodeNeed", hashMap).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();//查询参数是否必选
			try {
				type = (String) hashMap.get("apply_type");// 服务类型
				name = (String) hashMap.get("servicename");// 服务名称
			if("00".equals(type)){//查询	
				boolean flagdataCode=isExit(listItem,"dataitemcode","dataCode");//datacode是否存在
				boolean codeneed=isExit(DataNeed,"dataneed","必选参数");//datacode是否是必选参数
			
				if(flagdataCode&& codeneed  ){
					ret.put("retcode", "1");
					
					//ret.put("retmsg", name+"检查通过！");
					retmsg=name+"检查通过！"+retmsg;
					
					session.createDySQLQuery("ServiceInfo.updateState", hashMap).executeUpdate();//改变服务状态
				}
				else if(flagdataCode && !codeneed ) {
					ret.put("retcode", "0");
					retmsg=name+"dataCode参数不是必选参数 "+"\r\n"+retmsg;
				}
				else if(!flagdataCode){
					ret.put("retcode", "0");
					retmsg=name+"缺少dataCode参数 "+"\r\n"+retmsg;
				}
				else{
					ret.put("retcode", "0");
					retmsg=name+retmsg;
				}
				retmsg=retmsg+"";
			}
			else if("11".equals(type)){//统计	
				boolean flagdataCode=isExit(listItem,"dataitemcode","dataCode");//datacode是否存在
				boolean codeneed=isExit(DataNeed,"dataneed","必选参数");//datacode是否是必选参数
				if(flagdataCode&&codeneed ){
					ret.put("retcode", "1");
					//ret.put("retmsg", name+"检查通过！");
					retmsg=name+"检查通过！"+"\r\n"+retmsg;
					session.createDySQLQuery("ServiceInfo.updateState", hashMap).executeUpdate();//改变服务状态
				}
				else if(flagdataCode && !codeneed ) {
					ret.put("retcode", "0");
					retmsg=name+"dataCode参数不是必选参数 "+"\r\n"+retmsg;
				}
				else if(!flagdataCode) {
					ret.put("retcode", "0");
					retmsg=name+"缺少dataCode参数 "+"\r\n"+retmsg;
				}
				else{
					ret.put("retcode", "0");
					retmsg=name+retmsg;
				}
			}
			else{
				ret.put("retcode", "0");
				//ret.put("retmsg", "参数为空");
				retmsg=retmsg+name+"参数为空"+"\r\n";
				}
			}
			catch (Exception e) {
				ret.put("retcode", "0");
				//ret.put("retmsg", "异常接口!");
				retmsg=retmsg+name+"异常接口!"+"\r\n";
				e.printStackTrace();
			}
		}
		ret.put("retmsg",retmsg);
		
		return ret;
	}
	
	@WebRemote
	public Map<String, Object> IsElementsNullCheck(HashMap<String, Object> datas)throws Exception {
		List<HashMap<String, Object>> gridList = (List<HashMap<String, Object>>) datas.get("data");//所选服务信息
		for (int i = 0; i < gridList.size(); i++) {
			hashMap = gridList.get(i);
			List<Map<String, Object>> listItem =session.createDySQLQuery("ServiceInfo.queryItemById", hashMap).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();//查询服务参数
			List<Map<String, Object>> elementsNeed=session.createDySQLQuery("ServiceData.elementsNeed", hashMap).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();//查询参数是否必选
			try {
				type = (String) hashMap.get("apply_type");// 服务类型
				name = (String) hashMap.get("servicename");// 服务名称
			if("00".equals(type)){//查询	
				boolean flagElem=isExit(listItem,"dataitemcode","elements");//elements是否存在
				boolean elementsneed=isExit(elementsNeed,"dataneed","必选参数");//elements是否是必选参数
				if(flagElem && elementsneed ){
					ret.put("retcode", "1");
					//ret.put("retmsg", name+"检查通过！");
					retmsg=name+"检查通过！"+"\r\n"+retmsg;
					session.createDySQLQuery("ServiceInfo.updateState", hashMap).executeUpdate();//改变服务状态
				}
				else if(flagElem && !elementsneed ) {
					ret.put("retcode", "0");
					retmsg=name+"elements参数不是必选参数 "+"\r\n"+retmsg;
				}
				else if(!flagElem){
					ret.put("retcode", "0");
					retmsg=name+"缺少elements参数 "+"\r\n"+retmsg;
				}
				else{
					ret.put("retcode", "0");
					retmsg=name+retmsg;
				}
				retmsg=retmsg+"";
			}
			else if("11".equals(type)){//统计	
				boolean flagElem=isExit(listItem,"dataitemcode","elements");//elements是否存在
				boolean elementsneed=isExit(elementsNeed,"dataneed","必选参数");//elements是否是必选参数
				if(flagElem && elementsneed ){
					ret.put("retcode", "1");
					//ret.put("retmsg", name+"检查通过！");
					retmsg=name+"检查通过！"+"\r\n"+retmsg;
					session.createDySQLQuery("ServiceInfo.updateState", hashMap).executeUpdate();//改变服务状态
				}
				else if(flagElem && !elementsneed ) {
					ret.put("retcode", "0");
					retmsg=name+"elements参数不是必选参数 "+"\r\n"+retmsg;
				}
				else if(!flagElem) {
					ret.put("retcode", "0");
					retmsg=name+"缺少elements参数 "+"\r\n"+retmsg;
				}
				else{
					ret.put("retcode", "0");
					retmsg=name+retmsg;
				}
			}
			else{
				ret.put("retcode", "0");
				//ret.put("retmsg", "参数为空");
				retmsg=retmsg+name+"参数为空"+"\r\n";
				}
			}
			catch (Exception e) {
				ret.put("retcode", "0");
				//ret.put("retmsg", "异常接口!");
				retmsg=retmsg+name+"异常接口!"+"\r\n";
				e.printStackTrace();
			}
		}
		ret.put("retmsg",retmsg);
		return ret;
	}
			
	@WebRemote
	public Map<String, Object> IsHourSeparateNullCheck(HashMap<String, Object> datas)throws Exception {
		List<HashMap<String, Object>> gridList = (List<HashMap<String, Object>>) datas.get("data");//所选服务信息
		for (int i = 0; i < gridList.size(); i++) {
			hashMap = gridList.get(i);
			List<Map<String, Object>> listItem =session.createDySQLQuery("ServiceInfo.queryItemById", hashMap).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();//查询服务参数
			List<Map<String, Object>> hourSeparateNeed=session.createDySQLQuery("ServiceData.hourSeparateNeed", hashMap).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();//查询参数是否必选
			try {
				type = (String) hashMap.get("apply_type");// 服务类型
				name = (String) hashMap.get("servicename");// 服务名称
			if("00".equals(type)){//查询	
				boolean flaghourSeparate=isExit(listItem,"dataitemcode","hourSeparate");//hourSeparate是否存在
				boolean hourSeparateneed=isExit(hourSeparateNeed,"dataneed","可选参数");//hourSeparate是否是必选参数
				if(flaghourSeparate && hourSeparateneed ){
					ret.put("retcode", "1");
					//ret.put("retmsg", name+"检查通过！");
					retmsg=name+"检查通过！"+"\r\n"+retmsg;
					session.createDySQLQuery("ServiceInfo.updateState", hashMap).executeUpdate();//改变服务状态
				}
				else if(flaghourSeparate && !hourSeparateneed ) {
					ret.put("retcode", "0");
					retmsg=name+"hourSeparate参数不是可选参数 "+"\r\n"+retmsg;
				}
				else if(!flaghourSeparate){
					ret.put("retcode", "0");
					retmsg=name+"缺少hourSeparate参数 "+"\r\n"+retmsg;
				}
				else{
					ret.put("retcode", "0");
					retmsg=name+retmsg;
				}
				retmsg=retmsg+"";
			}
			else if("11".equals(type)){//统计	
				boolean flaghourSeparate=isExit(listItem,"dataitemcode","hourSeparate");//hourSeparate是否存在
				boolean hourSeparateneed=isExit(hourSeparateNeed,"dataneed","可选参数");//hourSeparate是否是必选参数
				if(flaghourSeparate && hourSeparateneed ){
					ret.put("retcode", "1");
					//ret.put("retmsg", name+"检查通过！");
					retmsg=name+"检查通过！"+"\r\n"+retmsg;
					session.createDySQLQuery("ServiceInfo.updateState", hashMap).executeUpdate();//改变服务状态
				}
				else if(flaghourSeparate && !hourSeparateneed ) {
					ret.put("retcode", "0");
					retmsg=name+"hourSeparate参数不是可选参数 "+"\r\n"+retmsg;
				}
				else if(!flaghourSeparate) {
					ret.put("retcode", "0");
					retmsg=name+"缺少hourSeparate参数 "+"\r\n"+retmsg;
				}
				else{
					ret.put("retcode", "0");
					retmsg=name+retmsg;
				}
			}
			else{
				ret.put("retcode", "0");
				//ret.put("retmsg", "参数为空");
				retmsg=retmsg+name+"参数为空"+"\r\n";
				}
			}
			catch (Exception e) {
				ret.put("retcode", "0");
				//ret.put("retmsg", "异常接口!");
				retmsg=retmsg+name+"异常接口!"+"\r\n";
				e.printStackTrace();
			}
		}
		ret.put("retmsg",retmsg);
		return ret;
	}
	
	@WebRemote
	public Map<String, Object> IsMinSeparateNullCheck(HashMap<String, Object> datas)throws Exception {
		List<HashMap<String, Object>> gridList = (List<HashMap<String, Object>>) datas.get("data");//所选服务信息
		for (int i = 0; i < gridList.size(); i++) {
			hashMap = gridList.get(i);
			List<Map<String, Object>> listItem =session.createDySQLQuery("ServiceInfo.queryItemById", hashMap).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();//查询服务参数
			List<Map<String, Object>> minSeparateNeed=session.createDySQLQuery("ServiceData.minSeparateNeed", hashMap).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();//查询参数是否必选
			try {
				type = (String) hashMap.get("apply_type");// 服务类型
				name = (String) hashMap.get("servicename");// 服务名称
			if("00".equals(type)){//查询	
				boolean flagminSeparate=isExit(listItem,"dataitemcode","minSeparate");//minSeparate是否存在
				boolean minSeparateneed=isExit(minSeparateNeed,"dataneed","可选参数");//minSeparate是否是必选参数
				if(flagminSeparate && minSeparateneed ){
					ret.put("retcode", "1");
					//ret.put("retmsg", name+"检查通过！");
					retmsg=name+"检查通过！"+"\r\n"+retmsg;
					session.createDySQLQuery("ServiceInfo.updateState", hashMap).executeUpdate();//改变服务状态
				}
				else if(flagminSeparate && !minSeparateneed ) {
					ret.put("retcode", "0");
					retmsg=name+"minSeparate参数不是可选参数 "+"\r\n"+retmsg;
				}
				else if(!flagminSeparate){
					ret.put("retcode", "0");
					retmsg=name+"缺少minSeparate参数 "+"\r\n"+retmsg;
				}
				else{
					ret.put("retcode", "0");
					retmsg=name+retmsg;
				}
				retmsg=retmsg+"";
			}
			else if("11".equals(type)){//统计	
				boolean flagminSeparate=isExit(listItem,"dataitemcode","minSeparate");//minSeparate是否存在
				boolean minSeparateneed=isExit(minSeparateNeed,"dataneed","可选参数");//minSeparate是否是必选参数
				if(flagminSeparate && minSeparateneed ){
					ret.put("retcode", "1");
					//ret.put("retmsg", name+"检查通过！");
					retmsg=name+"检查通过！"+"\r\n"+retmsg;
					session.createDySQLQuery("ServiceInfo.updateState", hashMap).executeUpdate();//改变服务状态
				}
				else if(flagminSeparate && !minSeparateneed ) {
					ret.put("retcode", "0");
					retmsg=name+"minSeparate参数不是可选参数 "+"\r\n"+retmsg;
				}
				else if(!flagminSeparate) {
					ret.put("retcode", "0");
					retmsg=name+"缺少minSeparate参数 "+"\r\n"+retmsg;
				}
				else{
					ret.put("retcode", "0");
					retmsg=name+retmsg;
				}
			}
			else{
				ret.put("retcode", "0");
				//ret.put("retmsg", "参数为空");
				retmsg=retmsg+name+"参数为空"+"\r\n";
				}
			}
			catch (Exception e) {
				ret.put("retcode", "0");
				//ret.put("retmsg", "异常接口!");
				retmsg=retmsg+name+"异常接口!"+"\r\n";
				e.printStackTrace();
			}
		}
		ret.put("retmsg",retmsg);
		return ret;
	}
	
	@WebRemote
	public Map<String, Object> IsStaLevelsNullCheck(HashMap<String, Object> datas)throws Exception {
		List<HashMap<String, Object>> gridList = (List<HashMap<String, Object>>) datas.get("data");//所选服务信息
		for (int i = 0; i < gridList.size(); i++) {
			hashMap = gridList.get(i);
			List<Map<String, Object>> listItem =session.createDySQLQuery("ServiceInfo.queryItemById", hashMap).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();//查询服务参数
			List<Map<String, Object>> staLevelsNeed=session.createDySQLQuery("ServiceData.staLevelsNeed", hashMap).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();//查询参数是否必选
			try {
				type = (String) hashMap.get("apply_type");// 服务类型
				name = (String) hashMap.get("servicename");// 服务名称
			if("00".equals(type)){//查询	
				boolean flagstaLevels=isExit(listItem,"dataitemcode","staLevels");//staLevels是否存在
				boolean staLevelsneed=isExit(staLevelsNeed,"dataneed","可选参数");//staLevels是否是必选参数
				if(flagstaLevels && staLevelsneed ){
					ret.put("retcode", "1");
					//ret.put("retmsg", name+"检查通过！");
					retmsg=name+"检查通过！"+"\r\n"+retmsg;
					session.createDySQLQuery("ServiceInfo.updateState", hashMap).executeUpdate();//改变服务状态
				}
				else if(flagstaLevels && !staLevelsneed ) {
					ret.put("retcode", "0");
					retmsg=name+"staLevels参数不是可选参数 "+"\r\n"+retmsg;
				}
				else if(!flagstaLevels){
					ret.put("retcode", "0");
					retmsg=name+"缺少staLevels参数 "+"\r\n"+retmsg;
				}
				else{
					ret.put("retcode", "0");
					retmsg=name+retmsg;
				}
				retmsg=retmsg+"";
			}
			else if("11".equals(type)){//统计	
				boolean flagstaLevels=isExit(listItem,"dataitemcode","staLevels");//staLevels是否存在
				boolean staLevelsneed=isExit(staLevelsNeed,"dataneed","可选参数");//staLevels是否是必选参数
				if(flagstaLevels && staLevelsneed ){
					ret.put("retcode", "1");
					//ret.put("retmsg", name+"检查通过！");
					retmsg=name+"检查通过！"+"\r\n"+retmsg;
					session.createDySQLQuery("ServiceInfo.updateState", hashMap).executeUpdate();//改变服务状态
				}
				else if(flagstaLevels && !staLevelsneed ) {
					ret.put("retcode", "0");
					retmsg=name+"staLevels参数不是可选参数 "+"\r\n"+retmsg;
				}
				else if(!flagstaLevels) {
					ret.put("retcode", "0");
					retmsg=name+"缺少staLevels参数 "+"\r\n"+retmsg;
				}
				else{
					ret.put("retcode", "0");
					retmsg=name+retmsg;
				}
			}
			else{
				ret.put("retcode", "0");
				//ret.put("retmsg", "参数为空");
				retmsg=retmsg+name+"参数为空"+"\r\n";
				}
			}
			catch (Exception e) {
				ret.put("retcode", "0");
				//ret.put("retmsg", "异常接口!");
				retmsg=retmsg+name+"异常接口!"+"\r\n";
				e.printStackTrace();
			}
		}
		ret.put("retmsg",retmsg);
		return ret;
	}
	
	@WebRemote
	public Map<String, Object> IsOrderByNullCheck(HashMap<String, Object> datas)throws Exception {
		List<HashMap<String, Object>> gridList = (List<HashMap<String, Object>>) datas.get("data");//所选服务信息
		for (int i = 0; i < gridList.size(); i++) {
			hashMap = gridList.get(i);
			List<Map<String, Object>> listItem =session.createDySQLQuery("ServiceInfo.queryItemById", hashMap).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();//查询服务参数
			List<Map<String, Object>> orderByNeed=session.createDySQLQuery("ServiceData.orderByNeed", hashMap).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();//查询参数是否必选
			try {
				type = (String) hashMap.get("apply_type");// 服务类型
				name = (String) hashMap.get("servicename");// 服务名称
			if("00".equals(type)){//查询	
				boolean flagorderBy=isExit(listItem,"dataitemcode","orderBy");//orderBy是否存在
				boolean orderByneed=isExit(orderByNeed,"dataneed","可选参数");//orderBy是否是必选参数
				if(flagorderBy && orderByneed ){
					ret.put("retcode", "1");
					//ret.put("retmsg", name+"检查通过！");
					retmsg=name+"检查通过！"+"\r\n"+retmsg;
					session.createDySQLQuery("ServiceInfo.updateState", hashMap).executeUpdate();//改变服务状态
				}
				else if(flagorderBy && !orderByneed ) {
					ret.put("retcode", "0");
					retmsg=name+"orderBy参数不是可选参数 "+"\r\n"+retmsg;
				}
				else if(!flagorderBy){
					ret.put("retcode", "0");
					retmsg=name+"缺少orderBy参数 "+"\r\n"+retmsg;
				}
				else{
					ret.put("retcode", "0");
					retmsg=name+retmsg;
				}
				retmsg=retmsg+"";
			}
			else if("11".equals(type)){//统计	
				boolean flagorderBy=isExit(listItem,"dataitemcode","orderBy");//orderBy是否存在
				boolean orderByneed=isExit(orderByNeed,"dataneed","可选参数");//orderBy是否是必选参数
				if(flagorderBy && orderByneed ){
					ret.put("retcode", "1");
					//ret.put("retmsg", name+"检查通过！");
					retmsg=name+"检查通过！"+"\r\n"+retmsg;
					session.createDySQLQuery("ServiceInfo.updateState", hashMap).executeUpdate();//改变服务状态
				}
				else if(flagorderBy && !orderByneed ) {
					ret.put("retcode", "0");
					retmsg=name+"orderBy参数不是可选参数 "+"\r\n"+retmsg;
				}
				else if(!flagorderBy) {
					ret.put("retcode", "0");
					retmsg=name+"缺少orderBy参数 "+"\r\n"+retmsg;
				}
				else{
					ret.put("retcode", "0");
					retmsg=name+retmsg;
				}
			}
			else{
				ret.put("retcode", "0");
				//ret.put("retmsg", "参数为空");
				retmsg=retmsg+name+"参数为空"+"\r\n";
				}
			}
			catch (Exception e) {
				ret.put("retcode", "0");
				//ret.put("retmsg", "异常接口!");
				retmsg=retmsg+name+"异常接口!"+"\r\n";
				e.printStackTrace();
			}
		}
		ret.put("retmsg",retmsg);
		return ret;
	}
	
	
	@WebRemote
	public Map<String, Object> IsEleValueRangesNullCheck(HashMap<String, Object> datas)throws Exception {
		List<HashMap<String, Object>> gridList = (List<HashMap<String, Object>>) datas.get("data");//所选服务信息
		for (int i = 0; i < gridList.size(); i++) {
			hashMap = gridList.get(i);
			List<Map<String, Object>> listItem =session.createDySQLQuery("ServiceInfo.queryItemById", hashMap).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();//查询服务参数
			List<Map<String, Object>> eleValueRangesNeed=session.createDySQLQuery("ServiceData.eleValueRangesNeed", hashMap).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();//查询参数是否必选
			try {
				type = (String) hashMap.get("apply_type");// 服务类型
				name = (String) hashMap.get("servicename");// 服务名称
			if("00".equals(type)){//查询	
				boolean flageleValueRanges=isExit(listItem,"dataitemcode","eleValueRanges");//eleValueRanges是否存在
				boolean eleValueRangesneed=isExit(eleValueRangesNeed,"dataneed","可选参数");//eleValueRanges是否是必选参数
				if(flageleValueRanges && eleValueRangesneed ){
					ret.put("retcode", "1");
					//ret.put("retmsg", name+"检查通过！");
					retmsg=name+"检查通过！"+"\r\n"+retmsg;
					session.createDySQLQuery("ServiceInfo.updateState", hashMap).executeUpdate();//改变服务状态
				}
				else if(flageleValueRanges && !eleValueRangesneed ) {
					ret.put("retcode", "0");
					retmsg=name+"eleValueRanges参数不是可选参数 "+"\r\n"+retmsg;
				}
				else if(!flageleValueRanges){
					ret.put("retcode", "0");
					retmsg=name+"缺少eleValueRanges参数 "+"\r\n"+retmsg;
				}
				else{
					ret.put("retcode", "0");
					retmsg=name+retmsg;
				}
				retmsg=retmsg+"";
			}
			else if("11".equals(type)){//统计	
				boolean flageleValueRanges=isExit(listItem,"dataitemcode","eleValueRanges");//eleValueRanges是否存在
				boolean eleValueRangesneed=isExit(eleValueRangesNeed,"dataneed","可选参数");//eleValueRanges是否是必选参数
				if(flageleValueRanges && eleValueRangesneed ){
					ret.put("retcode", "1");
					//ret.put("retmsg", name+"检查通过！");
					retmsg=name+"检查通过！"+"\r\n"+retmsg;
					session.createDySQLQuery("ServiceInfo.updateState", hashMap).executeUpdate();//改变服务状态
				}
				else if(flageleValueRanges && !eleValueRangesneed ) {
					ret.put("retcode", "0");
					retmsg=name+"eleValueRanges参数不是可选参数 "+"\r\n"+retmsg;
				}
				else if(!flageleValueRanges) {
					ret.put("retcode", "0");
					retmsg=name+"缺少eleValueRanges参数 "+"\r\n"+retmsg;
				}
				else{
					ret.put("retcode", "0");
					retmsg=name+retmsg;
				}
			}
			else{
				ret.put("retcode", "0");
				//ret.put("retmsg", "参数为空");
				retmsg=retmsg+name+"参数为空"+"\r\n";
				}
			}
			catch (Exception e) {
				ret.put("retcode", "0");
				//ret.put("retmsg", "异常接口!");
				retmsg=retmsg+name+"异常接口!"+"\r\n";
				e.printStackTrace();
			}
		}
		ret.put("retmsg",retmsg);
		return ret;
	}
	
	@WebRemote
	public Map<String, Object> IsMinStaIdNullCheck(HashMap<String, Object> datas)throws Exception {
		List<HashMap<String, Object>> gridList = (List<HashMap<String, Object>>) datas.get("data");//所选服务信息
		for (int i = 0; i < gridList.size(); i++) {
			hashMap = gridList.get(i);
			List<Map<String, Object>> listItem =session.createDySQLQuery("ServiceInfo.queryItemById", hashMap).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();//查询服务参数
			List<Map<String, Object>> minStaIdNeed=session.createDySQLQuery("ServiceData.minStaIdNeed", hashMap).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();//查询参数是否必选
			try {
				type = (String) hashMap.get("apply_type");// 服务类型
				name = (String) hashMap.get("servicename");// 服务名称
			if("00".equals(type)){//查询	
				boolean flagminStaId=isExit(listItem,"dataitemcode","minStaId");//minStaId是否存在
				boolean minStaIdneed=isExit(minStaIdNeed,"dataneed","可选参数");//minStaId是否是必选参数
				if(flagminStaId && minStaIdneed ){
					ret.put("retcode", "1");
					//ret.put("retmsg", name+"检查通过！");
					retmsg=name+"检查通过！"+"\r\n"+retmsg;
					session.createDySQLQuery("ServiceInfo.updateState", hashMap).executeUpdate();//改变服务状态
				}
				else if(flagminStaId && !minStaIdneed ) {
					ret.put("retcode", "0");
					retmsg=name+"minStaId参数不是可选参数 "+"\r\n"+retmsg;
				}
				else if(!flagminStaId){
					ret.put("retcode", "0");
					retmsg=name+"缺少minStaId参数 "+"\r\n"+retmsg;
				}
				else{
					ret.put("retcode", "0");
					retmsg=name+retmsg;
				}
				retmsg=retmsg+"";
			}
			else if("11".equals(type)){//统计	
				boolean flagminStaId=isExit(listItem,"dataitemcode","minStaId");//minStaId是否存在
				boolean minStaIdneed=isExit(minStaIdNeed,"dataneed","可选参数");//minStaId是否是必选参数
				if(flagminStaId && minStaIdneed ){
					ret.put("retcode", "1");
					//ret.put("retmsg", name+"检查通过！");
					retmsg=name+"检查通过！"+"\r\n"+retmsg;
					session.createDySQLQuery("ServiceInfo.updateState", hashMap).executeUpdate();//改变服务状态
				}
				else if(flagminStaId && !minStaIdneed ) {
					ret.put("retcode", "0");
					retmsg=name+"minStaId参数不是可选参数 "+"\r\n"+retmsg;
				}
				else if(!flagminStaId) {
					ret.put("retcode", "0");
					retmsg=name+"缺少minStaId参数 "+"\r\n"+retmsg;
				}
				else{
					ret.put("retcode", "0");
					retmsg=name+retmsg;
				}
			}
			else{
				ret.put("retcode", "0");
				//ret.put("retmsg", "参数为空");
				retmsg=retmsg+name+"参数为空"+"\r\n";
				}
			}
			catch (Exception e) {
				ret.put("retcode", "0");
				//ret.put("retmsg", "异常接口!");
				retmsg=retmsg+name+"异常接口!"+"\r\n";
				e.printStackTrace();
			}
		}
		ret.put("retmsg",retmsg);
		return ret;
	}
	
	@WebRemote
	public Map<String, Object> IsMaxStaIdNullCheck(HashMap<String, Object> datas)throws Exception {
		List<HashMap<String, Object>> gridList = (List<HashMap<String, Object>>) datas.get("data");//所选服务信息
		for (int i = 0; i < gridList.size(); i++) {
			hashMap = gridList.get(i);
			List<Map<String, Object>> listItem =session.createDySQLQuery("ServiceInfo.queryItemById", hashMap).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();//查询服务参数
			List<Map<String, Object>> maxStaIdNeed=session.createDySQLQuery("ServiceData.maxStaIdNeed", hashMap).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();//查询参数是否必选
			try {
				type = (String) hashMap.get("apply_type");// 服务类型
				name = (String) hashMap.get("servicename");// 服务名称
			if("00".equals(type)){//查询	
				boolean flagmaxStaId=isExit(listItem,"dataitemcode","maxStaId");//maxStaId是否存在
				boolean maxStaIdneed=isExit(maxStaIdNeed,"dataneed","可选参数");//maxStaId是否是必选参数
				if(flagmaxStaId && maxStaIdneed ){
					ret.put("retcode", "1");
					//ret.put("retmsg", name+"检查通过！");
					retmsg=name+"检查通过！"+"\r\n"+retmsg;
					session.createDySQLQuery("ServiceInfo.updateState", hashMap).executeUpdate();//改变服务状态
				}
				else if(flagmaxStaId && !maxStaIdneed ) {
					ret.put("retcode", "0");
					retmsg=name+"maxStaId参数不是可选参数 "+"\r\n"+retmsg;
				}
				else if(!flagmaxStaId){
					ret.put("retcode", "0");
					retmsg=name+"缺少maxStaId参数 "+"\r\n"+retmsg;
				}
				else{
					ret.put("retcode", "0");
					retmsg=name+retmsg;
				}
				retmsg=retmsg+"";
			}
			else if("11".equals(type)){//统计	
				boolean flagmaxStaId=isExit(listItem,"dataitemcode","maxStaId");//maxStaId是否存在
				boolean maxStaIdneed=isExit(maxStaIdNeed,"dataneed","可选参数");//maxStaId是否是必选参数
				if(flagmaxStaId && maxStaIdneed ){
					ret.put("retcode", "1");
					//ret.put("retmsg", name+"检查通过！");
					retmsg=name+"检查通过！"+"\r\n"+retmsg;
					session.createDySQLQuery("ServiceInfo.updateState", hashMap).executeUpdate();//改变服务状态
				}
				else if(flagmaxStaId && !maxStaIdneed ) {
					ret.put("retcode", "0");
					retmsg=name+"maxStaId参数不是可选参数 "+"\r\n"+retmsg;
				}
				else if(!flagmaxStaId) {
					ret.put("retcode", "0");
					retmsg=name+"缺少maxStaId参数 "+"\r\n"+retmsg;
				}
				else{
					ret.put("retcode", "0");
					retmsg=name+retmsg;
				}
			}
			else{
				ret.put("retcode", "0");
				//ret.put("retmsg", "参数为空");
				retmsg=retmsg+name+"参数为空"+"\r\n";
				}
			}
			catch (Exception e) {
				ret.put("retcode", "0");
				//ret.put("retmsg", "异常接口!");
				retmsg=retmsg+name+"异常接口!"+"\r\n";
				e.printStackTrace();
			}
		}
		ret.put("retmsg",retmsg);
		return ret;
	}
	
	@WebRemote
	public Map<String, Object> IsAdminCodesNullCheck(HashMap<String, Object> datas)throws Exception {
		List<HashMap<String, Object>> gridList = (List<HashMap<String, Object>>) datas.get("data");//所选服务信息
		for (int i = 0; i < gridList.size(); i++) {
			hashMap = gridList.get(i);
			List<Map<String, Object>> listItem =session.createDySQLQuery("ServiceInfo.queryItemById", hashMap).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();//查询服务参数
			List<Map<String, Object>> adminCodesNeed=session.createDySQLQuery("ServiceData.adminCodesNeed", hashMap).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();//查询参数是否必选
			try {
				type = (String) hashMap.get("apply_type");// 服务类型
				name = (String) hashMap.get("servicename");// 服务名称
			if("00".equals(type)){//查询	
				boolean flagadminCodes=isExit(listItem,"dataitemcode","adminCodes");//adminCodes是否存在
				boolean adminCodesneed=isExit(adminCodesNeed,"dataneed","可选参数");//adminCodes是否是必选参数
				if(flagadminCodes && adminCodesneed ){
					ret.put("retcode", "1");
					//ret.put("retmsg", name+"检查通过！");
					retmsg=name+"检查通过！"+"\r\n"+retmsg;
					session.createDySQLQuery("ServiceInfo.updateState", hashMap).executeUpdate();//改变服务状态
				}
				else if(flagadminCodes && !adminCodesneed ) {
					ret.put("retcode", "0");
					retmsg=name+"adminCodes参数不是可选参数 "+"\r\n"+retmsg;
				}
				else if(!flagadminCodes){
					ret.put("retcode", "0");
					retmsg=name+"缺少adminCodes参数 "+"\r\n"+retmsg;
				}
				else{
					ret.put("retcode", "0");
					retmsg=name+retmsg;
				}
				retmsg=retmsg+"";
			}
			else if("11".equals(type)){//统计	
				boolean flagadminCodes=isExit(listItem,"dataitemcode","adminCodes");//adminCodes是否存在
				boolean adminCodesneed=isExit(adminCodesNeed,"dataneed","可选参数");//adminCodes是否是必选参数
				if(flagadminCodes && adminCodesneed ){
					ret.put("retcode", "1");
					//ret.put("retmsg", name+"检查通过！");
					retmsg=name+"检查通过！"+"\r\n"+retmsg;
					session.createDySQLQuery("ServiceInfo.updateState", hashMap).executeUpdate();//改变服务状态
				}
				else if(flagadminCodes && !adminCodesneed ) {
					ret.put("retcode", "0");
					retmsg=name+"adminCodes参数不是可选参数 "+"\r\n"+retmsg;
				}
				else if(!flagadminCodes) {
					ret.put("retcode", "0");
					retmsg=name+"缺少adminCodes参数 "+"\r\n"+retmsg;
				}
				else{
					ret.put("retcode", "0");
					retmsg=name+retmsg;
				}
			}
			else{
				ret.put("retcode", "0");
				//ret.put("retmsg", "参数为空");
				retmsg=retmsg+name+"参数为空"+"\r\n";
				}
			}
			catch (Exception e) {
				ret.put("retcode", "0");
				//ret.put("retmsg", "异常接口!");
				retmsg=retmsg+name+"异常接口!"+"\r\n";
				e.printStackTrace();
			}
		}
		ret.put("retmsg",retmsg);
		return ret;
	}
	
	@WebRemote
	public Map<String, Object> IsTimesNullCheck(HashMap<String, Object> datas)throws Exception {
		List<HashMap<String, Object>> gridList = (List<HashMap<String, Object>>) datas.get("data");//所选服务信息
		for (int i = 0; i < gridList.size(); i++) {
			hashMap = gridList.get(i);
			List<Map<String, Object>> listItem =session.createDySQLQuery("ServiceInfo.queryItemById", hashMap).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();//查询服务参数
			List<Map<String, Object>> timesNeed=session.createDySQLQuery("ServiceData.timesNeed", hashMap).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();//查询参数是否必选
			try {
				type = (String) hashMap.get("apply_type");// 服务类型
				name = (String) hashMap.get("servicename");// 服务名称
			if("00".equals(type)){//查询	
				boolean flagtimes=isExit(listItem,"dataitemcode","times");//times是否存在
				boolean timesneed=isExit(timesNeed,"dataneed","可选参数");//times是否是必选参数
				if(flagtimes && timesneed ){
					ret.put("retcode", "1");
					//ret.put("retmsg", name+"检查通过！");
					retmsg=name+"检查通过！"+"\r\n"+retmsg;
					session.createDySQLQuery("ServiceInfo.updateState", hashMap).executeUpdate();//改变服务状态
				}
				else if(flagtimes && !timesneed ) {
					ret.put("retcode", "0");
					retmsg=name+"times参数不是可选参数 "+"\r\n"+retmsg;
				}
				else if(!flagtimes){
					ret.put("retcode", "0");
					retmsg=name+"缺少times参数 "+"\r\n"+retmsg;
				}
				else{
					ret.put("retcode", "0");
					retmsg=name+retmsg;
				}
				retmsg=retmsg+"";
			}
			else if("11".equals(type)){//统计	
				boolean flagtimes=isExit(listItem,"dataitemcode","times");//times是否存在
				boolean timesneed=isExit(timesNeed,"dataneed","可选参数");//times是否是必选参数
				if(flagtimes && timesneed ){
					ret.put("retcode", "1");
					//ret.put("retmsg", name+"检查通过！");
					retmsg=name+"检查通过！"+"\r\n"+retmsg;
					session.createDySQLQuery("ServiceInfo.updateState", hashMap).executeUpdate();//改变服务状态
				}
				else if(flagtimes && !timesneed ) {
					ret.put("retcode", "0");
					retmsg=name+"times参数不是可选参数 "+"\r\n"+retmsg;
				}
				else if(!flagtimes) {
					ret.put("retcode", "0");
					retmsg=name+"缺少times参数 "+"\r\n"+retmsg;
				}
				else{
					ret.put("retcode", "0");
					retmsg=name+retmsg;
				}
			}
			else{
				ret.put("retcode", "0");
				//ret.put("retmsg", "参数为空");
				retmsg=retmsg+name+"参数为空"+"\r\n";
				}
			}
			catch (Exception e) {
				ret.put("retcode", "0");
				//ret.put("retmsg", "异常接口!");
				retmsg=retmsg+name+"异常接口!"+"\r\n";
				e.printStackTrace();
			}
		}
		ret.put("retmsg",retmsg);
		return ret;
	}
	
	@WebRemote
	public Map<String, Object> IsManyCodesNullCheck(HashMap<String, Object> datas)throws Exception {
		List<HashMap<String, Object>> gridList = (List<HashMap<String, Object>>) datas.get("data");//所选服务信息
		for (int i = 0; i < gridList.size(); i++) {
			hashMap = gridList.get(i);
			List<Map<String, Object>> listItem =session.createDySQLQuery("ServiceInfo.queryItemById", hashMap).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();//查询服务参数
			List<Map<String, Object>> manyCodesNeed=session.createDySQLQuery("ServiceData.manyCodesNeed", hashMap).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();//查询参数是否必选
			try {
				type = (String) hashMap.get("apply_type");// 服务类型
				name = (String) hashMap.get("servicename");// 服务名称
			if("00".equals(type)){//查询	
				boolean flagmanyCodes=isExit(listItem,"dataitemcode","manyCodes");//manyCodes是否存在
				boolean manyCodesneed=isExit(manyCodesNeed,"dataneed","可选参数");//manyCodes是否是必选参数
				if(flagmanyCodes && manyCodesneed ){
					ret.put("retcode", "1");
					//ret.put("retmsg", name+"检查通过！");
					retmsg=name+"检查通过！"+"\r\n"+retmsg;
					session.createDySQLQuery("ServiceInfo.updateState", hashMap).executeUpdate();//改变服务状态
				}
				else if(flagmanyCodes && !manyCodesneed ) {
					ret.put("retcode", "0");
					retmsg=name+"manyCodes参数不是可选参数 "+"\r\n"+retmsg;
				}
				else if(!flagmanyCodes){
					ret.put("retcode", "0");
					retmsg=name+"缺少manyCodes参数 "+"\r\n"+retmsg;
				}
				else{
					ret.put("retcode", "0");
					retmsg=name+retmsg;
				}
				retmsg=retmsg+"";
			}
			else if("11".equals(type)){//统计	
				boolean flagmanyCodes=isExit(listItem,"dataitemcode","manyCodes");//manyCodes是否存在
				boolean manyCodesneed=isExit(manyCodesNeed,"dataneed","可选参数");//manyCodes是否是必选参数
				if(flagmanyCodes && manyCodesneed ){
					ret.put("retcode", "1");
					//ret.put("retmsg", name+"检查通过！");
					retmsg=name+"检查通过！"+"\r\n"+retmsg;
					session.createDySQLQuery("ServiceInfo.updateState", hashMap).executeUpdate();//改变服务状态
				}
				else if(flagmanyCodes && !manyCodesneed ) {
					ret.put("retcode", "0");
					retmsg=name+"manyCodes参数不是可选参数 "+"\r\n"+retmsg;
				}
				else if(!flagmanyCodes) {
					ret.put("retcode", "0");
					retmsg=name+"缺少manyCodes参数 "+"\r\n"+retmsg;
				}
				else{
					ret.put("retcode", "0");
					retmsg=name+retmsg;
				}
			}
			else{
				ret.put("retcode", "0");
				//ret.put("retmsg", "参数为空");
				retmsg=retmsg+name+"参数为空"+"\r\n";
				}
			}
			catch (Exception e) {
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
}
