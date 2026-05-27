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

import com.sunsheen.hkbdp.hkdi.common.filecommon.FileVariable;
import com.sunsheen.jfids.bigdata.common.message.ReturnT;
import com.sunsheen.jfids.bigdata.hbase.client.HBaseUtil;
import com.sunsheen.jfids.bigdata.hbase.client.entity.HBaseCol;
import com.sunsheen.jfids.system.config.Configs;
import com.sunsheen.jfids.system.database.DBSession;

public class XmlFileDataIn {
	public void doDataIn(Map<String,Object> config,DBSession session) throws Exception{
		SimpleDateFormat sdf=new SimpleDateFormat("yyy-MM-dd HH-mm-ss");
		SimpleDateFormat sdf1=new SimpleDateFormat("yyyMMddHHmmss");
		Date date=new Date();
		String starttime=sdf.format(date);
		String batch=sdf1.format(date);
		
		//首先获取文件对象
		String fileName = config.get("temp_file_address").toString().split("\\|")[1];
		String filePath = Configs.get("DataInConfigs.ssInFileUploadPath");
		File file = new File(filePath+File.separatorChar+fileName);
		
		//获取字段映射，准备数据
		List fileMappingList = (ArrayList)session.createDySQLQuery("SSDIConfigMgrSql.getSSDIMappingById", config).setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
		
		FileVariable fv = new FileVariable();
		List intoData = fv.parsingXmlFile(file, fileMappingList);
		
		//向HBase写入数据
		HBaseUtil hbaseUtil = new HBaseUtil();
		ReturnT<String> returnMsg = hbaseUtil.tableInsert(config.get("intable").toString(), getHbaseObject(intoData));
		//List fileMappingList = session.createDySQLQuery("SDIConfigMgrSql.ishassch",config).
				//setResultTransformer.uniqueResult();//查询是否绑定了定时任务
		Date date1=new Date();
		String endtime=sdf.format(date1);
		if(returnMsg.getCode()==ReturnT.FAIL_CODE){//操作失败
			BatchIn bi = new BatchIn();
			bi.insertBatch(config.get("configid").toString(), "0", intoData.size()+"", UUID.randomUUID().toString().replaceAll("-", "").substring(0, 32), starttime, endtime, config.get("inway").toString(), session);
			throw new Exception(returnMsg.getMsg());
		}else{
			BatchIn bi = new BatchIn();
			bi.insertBatch(config.get("configid").toString(), intoData.size()+"", "0", UUID.randomUUID().toString().replaceAll("-", "").substring(0, 32), starttime, endtime, config.get("inway").toString(), session);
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
}
