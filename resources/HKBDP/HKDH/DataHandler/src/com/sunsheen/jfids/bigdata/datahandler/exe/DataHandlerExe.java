package com.sunsheen.jfids.bigdata.datahandler.exe;

import java.util.HashMap;
import java.util.Map;

import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.remoting.WebRemote;

import com.sunsheen.hearken.common.var.ReturnMsg;
import com.sunsheen.jfids.pm.core.ServiceContexts;

@Name("com.sunsheen.jfids.bigdata.datahandler.exe.DataHandlerExe")
public class DataHandlerExe {
	
	@WebRemote
	public Map<String, Object> runDH(HashMap<String, Object> jobInfo){
		Map<String, Object> retMsg = new HashMap<String, Object>();
		retMsg.put("retcode", ReturnMsg.SUCCESS_CODE);
		retMsg.put("retmsg", "发起处理任务成功！");
		try{
			if(!ServiceContexts.getEngine().isStarted()){
				ServiceContexts.getEngine().startProcessById(jobInfo.get("id").toString());
			}else{
				retMsg.put("retcode", ReturnMsg.FAIL_CODE);
				retMsg.put("retmsg", "发起处理任务失败！该任务正在运行！");
			}
		}catch(Exception e){
			retMsg.put("retcode", ReturnMsg.FAIL_CODE);
			retMsg.put("retmsg", "！"+e.getMessage());
		}
		
		return retMsg;
	}
}
