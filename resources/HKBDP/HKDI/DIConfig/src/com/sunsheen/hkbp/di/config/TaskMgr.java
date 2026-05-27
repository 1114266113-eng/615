package com.sunsheen.hkbp.di.config;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;

import org.hibernate.transform.Transformers;
import org.jboss.seam.annotations.Name;

import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;


@Name("TaskMgr")
@Path("/dh/taskmgr")
public class TaskMgr{
	@GET
	@POST
	@Path("/tasklist")
	@Produces(MediaType.APPLICATION_JSON)
	public Response taskList() {
		DBSession session = DataBaseUtil.getHibernateSession();
		List<Map<String, Object>> taskList = new ArrayList<Map<String, Object>>();
		List<Map<String, Object>> taskConfigList = new ArrayList<Map<String, Object>>();
		taskList = (List<Map<String, Object>>) session
				.createDySQLQuery("TaskMgr.taskList")
				.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP)
				.list();// 查询接任务信息
		for (Map<String, Object> map : taskList) {
			if("db".equals((String)map.get("inway"))){
				HashMap<String, Object> taskConfigMap = new HashMap<String, Object>();
				taskConfigMap = (HashMap<String, Object>) session
						.createDySQLQuery("TaskMgr.TaskDBConfigById",map)
						.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP)
						.uniqueResult();// 查询数据库接入任务配置信息
				taskConfigMap.put("inway", map.get("inway"));
				taskConfigMap.put("dataclassname", map.get("dataclassname"));
				taskConfigList.add(taskConfigMap);
			}else if ("ftp".equals((String)map.get("inway"))) {
				HashMap<String, Object> taskConfigMap = new HashMap<String, Object>();
				taskConfigMap = (HashMap<String, Object>) session
						.createDySQLQuery("TaskMgr.taskFileConfigById",map)
						.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP)
						.uniqueResult();// 查询ftp接入任务配置信息
				taskConfigMap.put("inway", map.get("inway"));
				taskConfigMap.put("dataclassname", map.get("dataclassname"));
				taskConfigList.add(taskConfigMap);
			}else if ("net".equals((String)map.get("inway"))) {
				HashMap<String, Object> taskConfigMap = new HashMap<String, Object>();
				taskConfigMap = (HashMap<String, Object>) session
						.createDySQLQuery("TaskMgr.taskFileConfigById",map)
						.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP)
						.uniqueResult();// 查询net接入任务配置信息
				taskConfigMap.put("inway", map.get("inway"));
				taskConfigMap.put("dataclassname", map.get("dataclassname"));
				taskConfigList.add(taskConfigMap);
			}
		}
		return Response.status(200).entity(taskConfigList).build();
	}
}
