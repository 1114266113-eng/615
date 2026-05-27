package com.sunsheen.jfids.bigdata.dhcomp.dataconnection;

import java.util.HashMap;
import java.util.List;
import java.util.Map;



import com.sunsheen.jfids.bigdata.dhcomponentdata.FormattedData;
import com.sunsheen.jfids.pm.component.Component;
import com.sunsheen.jfids.pm.component.Result;
import com.sunsheen.jfids.pm.core.entity.Job;
import com.sunsheen.jfids.pm.core.service.Execution;
import com.sunsheen.jfids.pm.web.bean.PagingBean;


public class DataJoinComponent implements Component{

	@Override
	public Result run(Execution execution) {
		
	
		// TODO 自动生成的方法存根
		String stepName = execution.getJob().getJobName();
		String taskID = execution.getProcessDefinition().getId();
		System.out.println("[taskID-["+taskID+"]]步骤-["+stepName+"]-开始执行");
		Result result = new Result();
		String leftStepKey = "";
		String rightStepKey = "";
		String leftField = "";
		String rightField = "";
		FormattedData leftData = null;
		FormattedData rightData = null;
		try{
			//首先获取该页面上的参数信息
			List<Map<String, Object>> params = execution.getJob().getModel()
					.getConfig().getParams();
			
			for (Map<String, Object> map : params) {
				if ("leftStepKey".equals(map.get("name"))) {
					leftStepKey = (String) map.get("value");
				}else if("rightStepKey".equals(map.get("name"))){
					rightStepKey = (String) map.get("value");
				}else if("leftField".equals(map.get("name"))){
					leftField = (String) map.get("value");
				}else if("rightField".equals(map.get("name"))){
					rightField = (String) map.get("value");
				}
			}
			
			//根据key获取输出数据
			List<Job> jobs = execution.getJobs();
			
			System.out.println("=====-===="+execution.getSrcJob());
			for (Job job : jobs) {
				if(job.getJobKey().equals(leftStepKey)){
					System.out.println("job.getResult()="+job.getResult());
					
				}else if(job.getJobKey().equals(rightStepKey)){
					System.out.println("job.getResult()="+job.getResult());
				}
			}
			result.setStatus(Boolean.valueOf(true));
			// 存放执行结果传递给下一个节点构件
			Map<Object, Object> retMap = new HashMap();
			retMap.put("retmsg", "已经将执行结果保存！");
			//retMap.put("data", getFormattedData(createSqlText(parentParams,params)));
			//retMap.put("in", params);
			result.getValues().putAll(retMap);
		}catch(Exception e){
			e.printStackTrace();
			throw new RuntimeException("DataCorrelationComponent(数据关联)步骤异常！",e);
		}finally{
			
		}
		return result;
	}
}
