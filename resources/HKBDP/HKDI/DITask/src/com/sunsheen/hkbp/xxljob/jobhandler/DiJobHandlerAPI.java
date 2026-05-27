package com.sunsheen.hkbp.xxljob.jobhandler;

import com.sunsheen.hkbp.di.exe.DBTaskExecute;
import com.sunsheen.hkbp.di.exe.DBTaskExecute4KBDB;
import com.sunsheen.hkbp.di.exe.FTPTaskExecute;
import com.sunsheen.jfids.pm.web.rest.api.BaseAPI;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;
import com.xxl.job.core.biz.model.ReturnT;
import com.xxl.job.core.handler.IJobHandler;
import com.xxl.job.core.handler.annotation.JobHander;

import org.hibernate.transform.Transformers;
import org.jboss.seam.annotations.Name;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.RequestBody;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.HashMap;
import java.util.Map;

import javax.ws.rs.Consumes;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.QueryParam;
import javax.ws.rs.core.MediaType;


@Name("diJobHandler")
@Path("diJobHandlerAPI")
public class DiJobHandlerAPI extends BaseAPI {

	@Path("/doPost")
	@POST
	@Produces(MediaType.APPLICATION_JSON)
	@Consumes(MediaType.APPLICATION_JSON)
	@SuppressWarnings("unchecked")
	public ReturnT<String> execute(@RequestBody String configId) throws Exception {
		//根据配置id获取任务类型
		DBSession session = DataBaseUtil.getHibernateSession();
		Map<String,Object> taskInfo = new HashMap<String,Object>();
		taskInfo.put("inconfigid", configId);
		HashMap<String,Object> taskInfoMes = (HashMap<String, Object>) session.createDySQLQuery("DataAccessTaskSelect.selectTaskWay",taskInfo).
					setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();
		//根据采集方式查询不同的数据
		if(taskInfoMes ==null){
			return new ReturnT(ReturnT.FAIL_CODE, "没有找到对应的任务配置类型信息！");
		}
		
		HashMap<String,Object> taskConfigInfo = null;
		try{
			if("db".equals(taskInfoMes.get("inway").toString())){//若是数据库采集
				DBTaskExecute4KBDB dbTaskExecute = new DBTaskExecute4KBDB();
				taskConfigInfo = (HashMap<String, Object>) session.createDySQLQuery("DataAccessTaskSelect.selectDBConfigInfo",taskInfo).
						setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();
				dbTaskExecute.execute(taskConfigInfo);
			}else if("ftp".equals(taskInfoMes.get("inway").toString())){//若是ftp采集
				FTPTaskExecute ftpTaskExecute = new FTPTaskExecute();
				taskConfigInfo = (HashMap<String, Object>) session.createDySQLQuery("DataAccessTaskSelect.selectFTPConfigInfo",taskInfo).
						setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();
				ftpTaskExecute.execute(taskConfigInfo);
			}
		}catch(Exception e){
			e.printStackTrace();
			return new ReturnT(ReturnT.FAIL_CODE, getErrorMsg(e));
		}finally{
			session.clear();
		}
		return ReturnT.SUCCESS;
	}
	
	public String getErrorMsg(Exception e){
		StringWriter sw = new StringWriter();
        e.printStackTrace(new PrintWriter(sw, true));
        String str = sw.toString();
        return str;
	}
}
