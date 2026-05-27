package com.sunsheen.jfids.bigdata.govern.audit.rule.diff;

import java.math.BigInteger;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import javax.ws.rs.DELETE;
import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.QueryParam;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;

import org.apache.hadoop.hive.ql.parse.HiveParser_IdentifiersParser.nullCondition_return;
import org.hibernate.transform.Transformers;
import org.jboss.seam.annotations.Name;

import com.sunsheen.jfids.pm.web.rest.api.BaseAPI;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;

@Name("AuditInfoDiffAPI")
@Path("audit/info")
public class AuditInfoDiffAPI extends BaseAPI {
	
	@GET
	@Path("/change")
	@Produces(MediaType.APPLICATION_JSON)
	public Response deleteAuditInfo(@QueryParam("auditInfoId") String auditInfoId) {
		Map<String, Object> param = new HashMap<>();
		param.put("audit_info_id", auditInfoId);
		DBSession session = DataBaseUtil.getHibernateSession();
		int i = session.createDySQLQuery("Audit_Info.auditInfoDelete", param).executeUpdate();
		if (i == 1) {
			return Response.status(204).build();
		}
		return Response.status(400).build();
	}
	
	@SuppressWarnings("unchecked")
	@GET
	@Path("/diff")
	@Produces(MediaType.APPLICATION_JSON)
	public Response diffList(@QueryParam("auditInfoId") String auditInfoId, @QueryParam("start") int start, @QueryParam("limit") int limit, @QueryParam("draw") int draw) {
		DBSession session = DataBaseUtil.getHibernateSession();
		Map<String, Object> param = new HashMap<String, Object>();
		param.put("start", start);
		param.put("length", limit);
		param.put("audit_info_id", auditInfoId);
		List<Map<String, Object>> pagedList = session.createDySQLQuery("Difference.diffSelect", param)
				.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP)
				.list();
		
		int total = ((BigInteger) session.createDySQLQuery("Difference.diffTotal",param).uniqueResult()).intValue();
		List<Map<String, Object>> data = pagedList.parallelStream().map(new Function<Map<String, Object>, Map<String, Object>>() {
			public Map<String, Object> apply(Map<String, Object> item) {
				String[] title = ((String) item.get("diff_title")).split(",");
				String[] content = ((String) item.get("diff_content")).split(",");
				Map<String, Object> d = new HashMap<>();
				for (int i = 0; i < content.length; i++) {
					d.put(title[i], content[i]);
				}
				return d;
			}
		}).collect(Collectors.toList());
		
		Map<String, Object> result = new HashMap<>();
		result.put("total", total);
		result.put("draw", draw);
		result.put("data", data);
		
		return Response.ok(result).build();
	}
	
	@SuppressWarnings("unchecked")
	@GET
	@Path("/diff/columns")
	@Produces(MediaType.APPLICATION_JSON)
	public Response diffColumns(@QueryParam("auditInfoId") String auditInfoId) {
		DBSession session = DataBaseUtil.getHibernateSession();
		Map<String, Object> param = new HashMap<String, Object>();
		param.put("start", 0);
		param.put("length", 1);
		param.put("audit_info_id", auditInfoId);
		Map<String, Object> data0 = (Map<String, Object>) session.createDySQLQuery("Difference.diffSelect", param)
				.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP)
				.uniqueResult();
		Map<String, Object> result = new HashMap<>();
		result.put("columns", data0 == null ? null : data0.get("diff_title")); 
		return Response.ok(result).build();
	}

}
