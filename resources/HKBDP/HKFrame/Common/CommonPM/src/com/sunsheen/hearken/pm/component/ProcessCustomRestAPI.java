package com.sunsheen.hearken.pm.component;


import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.QueryParam;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;

import org.dom4j.Document;
import org.dom4j.DocumentHelper;
import org.dom4j.Element;
import org.hibernate.Query;
import org.hibernate.transform.Transformers;
import org.jboss.seam.annotations.Name;

import com.sunsheen.jfids.bigplus.common.utils.DocumentUtils;
import com.sunsheen.jfids.commons.lang.StringUtils;
import com.sunsheen.jfids.pm.web.rest.api.BaseAPI;
import com.sunsheen.jfids.system.base.composite.data.query.IQueryParameter;
import com.sunsheen.jfids.system.base.composite.data.query.QueryParameterImpl;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;

/**
 */
@Name("ProcessCustomRestAPI")
@Path("pm/custom/process")
public class ProcessCustomRestAPI extends BaseAPI {

	@SuppressWarnings("unchecked")
	@GET
	@Path("/library")
	@Produces(MediaType.TEXT_HTML)
	public Response library(@QueryParam("type") String comptype) throws Exception {
		DBSession session = DataBaseUtil.getHibernateSession();

		Map<String, Object> params = new HashMap<String, Object>();
		if (StringUtils.isNotEmpty(comptype)) {
			String[] cpas = comptype.split(",");
			StringBuffer sb = new StringBuffer();
			for (String cp : cpas) {
				if (sb.length() > 0)
					sb.append(",");
				sb.append("'").append(cp).append("'");
			}
			params.put("comptypes", sb.toString());
		}
		Query query = session.createDySQLQuery("ProcessLibrary.selectAlgorithmByUser", params);
		IQueryParameter qp = new QueryParameterImpl();
		query = qp.initParameter(query, params);
		query.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP);
		List<Map<String, Object>> datas = query.list();

		Map<String, Element> nodeMap = new HashMap<String, Element>();
		Document document = DocumentHelper.createDocument();
		Element compLibEle = document.addElement("complib");
		for (Map<String, Object> data : datas) {
			String belongto = (String) data.get("belongto");
			Element parentEle = null;
			if (StringUtils.isEmpty(belongto)) {
				parentEle = compLibEle;
			} else {
				parentEle = nodeMap.get(belongto);
			}
			if (parentEle == null)
				continue;

			Element cele = parentEle.addElement("li");

			Element cspanEle = cele.addElement("span");
			cspanEle.setText(data.get("text").toString());
			if (StringUtils.isNotEmpty((String) data.get("implementation")) || StringUtils.isNotEmpty((String) data.get("dialog"))) {
				Element configEle = cele.addElement("span");
				configEle.addAttribute("class", "treeNodeData");
				StringBuilder sb = new StringBuilder();
				sb.append("{classname:\"").append(data.get("implementation"));
				sb.append("\",dialog:{url:\"").append(data.get("dialog")).append("\"");
				sb.append(",width:").append(data.get("width")).append(",height:").append(data.get("height")).append("}");
				sb.append(",type:\"").append(data.get("type")).append("\"");
				if (StringUtils.isNotBlank((String) data.get("params")))
					sb.append(",params:").append(data.get("params"));
				sb.append("}");
				configEle.setText(sb.toString());
			} else {
				cele.addAttribute("drag", "false");
				Element culEle = cele.addElement("ul");
				nodeMap.put((String) data.get("id"), culEle);
			}
		}
		session.close();
		// 清除没有子节点的元素
		clearEmpty(compLibEle);
		return Response.status(200).entity(DocumentUtils.parseDocumentToString(document, true)).build();
	}

	@SuppressWarnings("unchecked")
	private void clearEmpty(Element parentNode) {
		try {
			List<Element> parEles = parentNode.elements();
			// 清除没有子节点的元素
			for (Element ele : parEles) {
				List<Element> ulEles = ele.elements("ul");
				for (Element ulEle : ulEles) {
					clearEmpty(ulEle);
				}
				for (Element ulEle : ulEles) {
					if (ulEle.elements().size() == 0) {
						ele.remove(ulEle);
					}
				}
				if (ele.elements().size() == 1) {
					parentNode.remove(ele);
				}
			}
		} catch (Exception e) {
			e.printStackTrace();
		}
	}
}
