package com.sunsheen.jfids.hkdts.dataout;

import java.io.File;
import java.io.FileWriter;
import java.util.HashMap;

import org.hibernate.transform.Transformers;
import org.pentaho.di.core.logging.KettleLogStore;
import org.pentaho.di.core.logging.LogLevel;
import org.pentaho.di.trans.Trans;
import org.pentaho.di.trans.TransMeta;

import com.sunsheen.hearken.common.config.VelocityUtil;
import com.sunsheen.jfids.system.config.Configs;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;

public class DataOut {
	public void doDataOut(String connId,String sqltext,String configId) throws Exception{
		//1.根据conid获取数据库连接信息 2.拼装参数
		HashMap paramsMap = getParam(getConnMap(connId),sqltext,configId);
		//3.替换模版文件
		replaseVMFile(paramsMap);
		//4.执行转换
		transBegin(this.getClass().getResource("/").getPath()+Configs.get("DataOut.filePath")+configId+".xml");
	}
	
	/**
	 * 替换模版文件，返回可执行文件的字符串
	 * @return
	 */
	public String getTransString(){
		return "";
	}
	
	/**
	 * 获取数据库连接信息
	 * @param connId
	 * @return
	 */
	public HashMap<String,Object> getConnMap(String connId){
		DBSession session = DataBaseUtil.getHibernateSession();
		HashMap arg1 = new HashMap();
		arg1.put("connect_id", connId);
		HashMap connectMap = (HashMap) session.createDySQLQuery("ConnectionMgr.getConnMsgById", arg1)
				.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();
		return connectMap;
	}
	
	/**
	 * 拼装vm模版所需参数
	 * @return
	 */
	public HashMap<String,Object> getParam(HashMap connMap,String text,String configId){
		HashMap params = (HashMap) connMap.clone();
		params.put("sqltext", text);
		params.put("configId", configId);
		return params;
	}
	
	/**
	 * 替换模版参数并生成文件
	 * @param params
	 */
	public void replaseVMFile(HashMap params) throws Exception{
		//String vmString = VelocityUtil.getVmString(params, this.getClass().getResource("/").getPath()+Configs.get("DataOut.filePath")+Configs.get("DataOut.vmName"), this.getClass().getResource("/").getPath()+Configs.get("DataOut.filePath"));
		String vmString = VelocityUtil.getVmString(params, Configs.get("DataOut.vmName"), this.getClass().getResource("/").getPath()+Configs.get("DataOut.filePath"));
		//生成文件
		File file = new File(this.getClass().getResource("/").getPath()+Configs.get("DataOut.filePath")+params.get("configId").toString()+".xml");
		// 如果文件夹不存在则创建
		if(!file.getParentFile().exists()){
		    file.getParentFile().mkdirs();//创建文件夹
		}
		file.createNewFile();

		FileWriter fw = new FileWriter(file);
		fw.write(vmString);
		fw.flush();
		fw.close();
	}
	
	/**
	 * 执行转换
	 * @throws Exception
	 */
	public void transBegin(String file) throws Exception{
		long startTime = System.currentTimeMillis();
		TransMeta transMeta = new TransMeta(file);
		Trans trans = new Trans(transMeta);
		trans.setLogLevel(LogLevel.DETAILED);
		try{
			trans.execute(null);
			trans.waitUntilFinished();
			// 抛出异常
			if(trans.getErrors() > 0) {
				String[] errMsgList = KettleLogStore.getAppender().getBuffer(trans.getLogChannelId(), false).toString().split("\n\r\n"); 
				String errMsg=errMsgList[0];
				throw new Exception(errMsg);  
			}else{
			}
			System.out.println("转换耗时："
					+ (System.currentTimeMillis() - startTime));
		}catch(Exception e){
			e.printStackTrace();
			trans.stopAll();
			throw new Exception("异常！"+e.getMessage());
		}finally{
			//删除文件 
			File files = new File(file);
			if(files.exists() && files.isFile()){//若文件存在
				if(files.delete()){
					System.out.println("删除数据文件："+file+"成功！");
				}else{
					System.out.println("删除数据文件："+file+"失败！");
				}
			}else{
				System.out.println("删除数据文件："+file+"失败！文件不存在！");
			}
		}
	}
	
}
