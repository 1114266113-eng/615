package com.sunsheen.hkbp.di.exe;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.hibernate.transform.Transformers;

import com.sunsheen.hearken.common.commondb.MongoDBUtils;
import com.sunsheen.hkbdp.hkdi.common.filecommon.FileVariable;
import com.sunsheen.jfids.bigdata.common.message.ReturnT;
import com.sunsheen.jfids.bigdata.hbase.client.HBaseUtil;
import com.sunsheen.jfids.bigdata.hbase.client.entity.HBaseCol;
import com.sunsheen.jfids.system.config.Configs;
import com.sunsheen.jfids.system.database.DBSession;

public class MongoDBDataIn {
	public void doDataIn(Map<String,Object> config,Map<String,Object> dbConfig,DBSession session) throws Exception{
		System.setProperty("zookeeper.sasl.client", "false"); 
		SimpleDateFormat sdf=new SimpleDateFormat("yyy-MM-dd HH-mm-ss");
		SimpleDateFormat sdf1=new SimpleDateFormat("yyyMMddHHmmss");
		Date date=new Date();
		String starttime=sdf.format(date);
		String batch=sdf1.format(date);
		//获取字段映射，准备数据
		List fieldMappingList = (ArrayList)session.createDySQLQuery("SSDIConfigMgrSql.getSSDIMappingById", config).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
		
		List insertDatas = getDatasByMapping(fieldMappingList,config,dbConfig);
		
		//向HBase写入数据
		HBaseUtil hbaseUtil = new HBaseUtil();
		ReturnT<String> returnMsg = hbaseUtil.tableInsert(config.get("intable").toString(), getHbaseObject(insertDatas));
		//List fileMappingList = session.createDySQLQuery("SDIConfigMgrSql.ishassch",config).
				//setResultTransformer.uniqueResult();//查询是否绑定了定时任务
		Date date1=new Date();
		String endtime=sdf.format(date1);
		if(returnMsg.getCode()==ReturnT.FAIL_CODE){//操作失败
			BatchIn bi = new BatchIn();
			bi.insertBatch(config.get("configid").toString(), "0", insertDatas.size()+"", UUID.randomUUID().toString().replaceAll("-", "").substring(0, 32), starttime, endtime, config.get("inway").toString(), session);
			throw new Exception(returnMsg.getMsg());
		}else{
			BatchIn bi = new BatchIn();
			bi.insertBatch(config.get("configid").toString(), insertDatas.size()+"", "0", UUID.randomUUID().toString().replaceAll("-", "").substring(0, 32), starttime, endtime, config.get("inway").toString(), session);
		}
	}
	
	public List<HBaseCol> getHbaseObject(List datas){
		List<HBaseCol> hbaseList = new ArrayList<HBaseCol>();
		for (Object map : datas) {
			HBaseCol hbaseCol = new HBaseCol();
			hbaseCol.setRowKey(((Map)(map)).get("rowKey").toString());
			hbaseCol.setFamilyName(((Map)(map)).get("familyName").toString());
			hbaseCol.setQualifier(((Map)(map)).get("qualifier").toString());
			hbaseCol.setValue(((Map)(map)).get("value").toString());
			hbaseList.add(hbaseCol);
		}
		
		return hbaseList;
	}
	
	public List getDatasByMapping(List fieldMappingList,Map<String,Object> config,Map<String,Object> dbConfig)throws Exception{
		//组装源数据需要过滤的数据
		List sourceFields = new ArrayList();
		for(int i = 0;i<fieldMappingList.size();i++){
			sourceFields.add(((Map)fieldMappingList.get(i)).get("source_field"));
		}
		
		MongoDBUtils mongoDBUtils = new MongoDBUtils();
		List sourceDatas = new ArrayList();
		sourceDatas = mongoDBUtils.getDatasByFields(dbConfig, config.get("intablename").toString(), sourceFields);
		List insertDatas = new ArrayList();
		
		//重新组装数据
		for(int j=0;j<sourceDatas.size();j++){
			String uuid = UUID.randomUUID().toString().replaceAll("-", "").substring(0, 32);
			Map tempMap = null;
			for(int k=0;k<fieldMappingList.size();k++){
				tempMap = new HashMap();
				tempMap.put("rowKey", uuid);
				tempMap.put("familyName", ((Map)fieldMappingList.get(k)).get("target_field_type"));
				tempMap.put("qualifier", ((Map)fieldMappingList.get(k)).get("target_field"));
				tempMap.put("value", ((Map)sourceDatas.get(j)).get(((Map)fieldMappingList.get(k)).get("source_field")));
				insertDatas.add(tempMap);
			}
			
		}
		
		
		//组装条件语句
		
		return insertDatas;
	}
}
