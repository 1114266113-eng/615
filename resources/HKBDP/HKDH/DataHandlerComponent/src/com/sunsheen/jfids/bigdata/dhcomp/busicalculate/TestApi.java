package com.sunsheen.jfids.bigdata.dhcomp.busicalculate;

import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;

import com.sunsheen.jfids.pm.core.ServiceContexts;
import com.sunsheen.jfids.pm.web.rest.api.BaseAPI;

@Path("/test/test")
public class TestApi extends BaseAPI{
	
	@GET
	@POST
	@Path("/test")
	@Produces(MediaType.APPLICATION_JSON)
	public Object test() {
		
		System.out.println("123");
//		ServiceContexts.getEngine().startProcessById("e89ece7f661645c0b9fca475e9187ca3");
		ServiceContexts.getEngine().startProcessById("ea727b82a2af4c2da9d0afa2df784113");//测试两个节点数据流转
		
//		ProcessScheduler.executeAnsync("流程ID", params);
		
		return "ok";
	}

}
