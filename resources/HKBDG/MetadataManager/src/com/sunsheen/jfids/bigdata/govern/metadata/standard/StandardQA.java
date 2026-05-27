package com.sunsheen.jfids.bigdata.govern.metadata.standard;

import java.util.List;
import java.util.Map;

import com.sunsheen.jfids.bigdata.common.message.ReturnT;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;

/**
 * 规范检验入库接口
 * 
 * @author wb
 *
 */
public class StandardQA {
	
	
	private static boolean flag = true;

	/**
	 * 多线程处理list
	 *
	 * @param data
	 *            数据list
	 * @param threadNum
	 *            线程数
	 * @param map
	 *            一个元数据信息
	 *            key:name,code,tablename,dataType,length,defaultValue,
	 *            comment,metadata_audit_id,batch_id,field_source_library_type
	 */
	public synchronized void handleList(List<Map> data, int threadNum, Map map) {
		int length = data.size();
		int tl = length % threadNum == 0 ? length / threadNum : (length
				/ threadNum + 1);
		if(length ==0){
			HandleThread thread = new HandleThread("线程[1]",data,1, 1, map);
			thread.start();
		}else{
		for (int i = 0; i < threadNum; i++) {
			int end = (i + 1) * tl;
			if ((i * tl) > (end > length ? length : end)) {
				continue;
			}
			HandleThread thread = new HandleThread("线程[" + (i + 1) + "] ",
					data, i * tl, end > length ? length : end, map);
			thread.start();
		}}
	}

	class HandleThread extends Thread {
		private String threadName;
		private List<Map> data;
		private int start;
		private int end;
		private Map map;

		public HandleThread(String threadName, List<Map> data, int start,
				int end, Map map) {
			this.threadName = threadName;
			this.data = data;
			this.start = start;
			this.end = end;
			this.map = map;
		}

		public void run() {
			DBSession dbSession = DataBaseUtil.getStatelessHibernateSession();
			dbSession.beginTransaction();
			if(data.size()!=0){
				List<Map> subList = data.subList(start, end)/* .add("^&*") */;
				dbSession.createDySQLQuery(
						"MetadataQAError.metadataQaErrorDelete", map)
						.executeUpdate();
				dbSession.commit();
				for (Map string : subList) {
					System.out.println(map);
					try {
						ReturnT<String> msg = MetadataStandardFactory
								.getInstance()
								.loadNewInstance(
										(String) string.get("standard_source"), map);
						if (msg.getCode() != 200) {
							MetadataStorage.QAErrorStorage(dbSession, msg, map);
							flag = false;
						}
					} catch (Exception e) {
						e.printStackTrace();
						dbSession.rollback();
					}
					
				}
			}
			MetadataStorage.metaStorage(dbSession, map, flag);
			dbSession.commit();
			dbSession.close();
		}

	}

}
