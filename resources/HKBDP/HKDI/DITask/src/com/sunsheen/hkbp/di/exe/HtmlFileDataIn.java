package com.sunsheen.hkbp.di.exe;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.hibernate.transform.Transformers;

import com.sunsheen.hkbdp.hkdi.common.filecommon.HtmlFileVariable;
import com.sunsheen.jfids.bigdata.common.message.ReturnT;
import com.sunsheen.jfids.bigdata.hbase.client.HBaseUtil;
import com.sunsheen.jfids.system.config.Configs;
import com.sunsheen.jfids.system.database.DBSession;

public class HtmlFileDataIn extends XmlFileDataIn {
	private static final SimpleDateFormat sdf = new SimpleDateFormat("yyy-MM-dd HH-mm-ss");
	
	@SuppressWarnings({"unchecked" })
	public void doDataIn(Map<String,Object> config,DBSession session) throws Exception {
		
		// 获得html文件路径
		Path htmlPath = getFilePath(config);
		
		// 获得域映射关系
		List<Map<String, Object>> fileMappingList = session.createDySQLQuery("SSDIConfigMgrSql.getSSDIMappingById", config)
				.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP)
				.list();
		
		List<Map<String, Object>> intoData = new HtmlFileVariable(htmlPath).parse(fileMappingList);
		
		System.err.println(intoData);
	
		writeToHBase(intoData, config, session);
	}
	
	private void writeToHBase(List<Map<String, Object>> intoData, Map<String, Object> config, DBSession session) throws Exception {
		String starttime = sdf.format(new Date());
		
		HBaseUtil hbaseUtil = null;
		try {
			hbaseUtil = new HBaseUtil();
			ReturnT<String> returnMsg = hbaseUtil.tableInsert(config.get("intable").toString(), getHbaseObject(intoData));
			String endtime = sdf.format(new Date());
			if(returnMsg.getCode() == ReturnT.FAIL_CODE){//操作失败
				BatchIn bi = new BatchIn();
				bi.insertBatch(config.get("configid").toString(), "0", intoData.size()+"", UUID.randomUUID().toString().replaceAll("-", "").substring(0, 32), starttime, endtime, config.get("inway").toString(), session);
				throw new Exception(returnMsg.getMsg());
			}else{
				BatchIn bi = new BatchIn();
				bi.insertBatch(config.get("configid").toString(), intoData.size()+"", "0", UUID.randomUUID().toString().replaceAll("-", "").substring(0, 32), starttime, endtime, config.get("inway").toString(), session);
			}
		} finally {
//			if (hbaseUtil != null) {
//				hbaseUtil.close();
//			}
		}
		
	}
	
	private Path getFilePath(Map<String, Object> config) {
		String fileName = config.get("temp_file_address").toString().split("\\|")[1];
		String fileDir = Configs.get("DataInConfigs.ssInFileUploadPath");
		return Paths.get(fileDir,fileName);
	}

}
