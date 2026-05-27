package com.sunsheen.jfids.bigdata.govern.audit.rule.acquisition;

import java.util.HashMap;
import java.util.Map;

import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.QueryParam;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;

import org.hibernate.transform.Transformers;
import org.jboss.seam.annotations.Name;

import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;

@Name("RescatalogInfoAPI")
@Path("rescatalog")
public class RescatalogInfoAPI {
	
	@SuppressWarnings("unchecked")
	@GET
	@Path("/dbconfig")
	@Produces(MediaType.APPLICATION_JSON)
	public Response fetchDBConfigByRescatId(@QueryParam("rescatalogId") String rescatalogId) {
		Map<String, Object> param = new HashMap<>();
		param.put("rescatalog_id", rescatalogId);
		DBSession session = DataBaseUtil.getHibernateSession();
		param = (Map<String, Object>) session.createDySQLQuery("Db_Config_Connect.dbConfigFromRescataname", param)
				.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP)
				.uniqueResult();
		if (param == null) {
			return Response.status(400).build();
		}
		return Response.ok(param).build();
	}

}
