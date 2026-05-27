package com.sunsheen.jfids.bigdata.govern.audit.rule;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.QueryParam;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;

import org.jboss.seam.annotations.Name;

import com.sunsheen.jfids.gson.Gson;
import com.sunsheen.jfids.pm.web.rest.api.BaseAPI;
import com.sunsheen.jfids.system.config.Configs;

@Name("RuleListLoadAPI")
@Path("rule/config")
public class RuleListLoadAPI extends BaseAPI {
	@GET
	@Path("/ruleList/acquisition")
	@Produces(MediaType.APPLICATION_JSON)
	public Response ruleList(@QueryParam("type") String comptype){
		String str = Configs.get("RuleList.AcquisitionList");
		List<Map> list = new Gson().fromJson(str, List.class);
		List<Map> results = new ArrayList<Map>();
		for (Map map : list) {
			if(((String)map.get("code")).toLowerCase().indexOf(comptype)>0){
				results.add(map);
			}
		}
		return Response.status(200).entity(results).build();
		
	}
	
	@GET
	@Path("/ruleList/audit")
	@Produces(MediaType.APPLICATION_JSON)
	public Response auditList(@QueryParam("type") String comptype){
		String str = Configs.get("RuleList.AuditList");
		List<Map> list = new Gson().fromJson(str, List.class);
		List<Map> results = new ArrayList<Map>();
		for (Map map : list) {
			if(((String)map.get("code")).toLowerCase().indexOf(comptype)>0){
				results.add(map);
			}
		}
		return Response.status(200).entity(results).build();
		
	}
	
	@GET
	@Path("/ruleList/db/audit")
	@Produces(MediaType.APPLICATION_JSON)
	public Response dbAuditList(@QueryParam("type") String type) {
		String jsonStr = Configs.get("RuleList.DBAuditList");
		List<Map<String, Object>> list = new Gson().fromJson(jsonStr, List.class);
		list = list.stream().filter(new Predicate<Map<String, Object>>() {
			public boolean test(Map<String, Object> t) {
				return t.get("type").equals(type.trim());
			}
		}).collect(Collectors.toList());
		return Response.status(200).entity(list).build();
	}
	
	public static void main(String[] args) {
		String str = Configs.get("RuleList.AcquisitionList");
		List list = new Gson().fromJson(str, List.class);
		System.out.println(list);
	}
}
