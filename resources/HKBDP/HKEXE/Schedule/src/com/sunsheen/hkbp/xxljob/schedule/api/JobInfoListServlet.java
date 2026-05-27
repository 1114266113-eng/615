package com.sunsheen.hkbp.xxljob.schedule.api;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.hibernate.transform.Transformers;

import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.system.servlet.Servlet;
import com.sunsheen.jfids.util.DataBaseUtil;

import net.sf.json.JSONObject;

@Servlet(value = "/JobInfoListServlet.svt", anonymous = true)
public class JobInfoListServlet extends HttpServlet {
	protected void doGet(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		doPost(req, resp);
	}

	protected void doPost(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		System.out.println("limit:" + req.getParameter("limit"));
		System.out.println("stat:" + req.getParameter("stat"));
		resp.setCharacterEncoding("UTF-8");
		resp.setHeader("content-type", "text/html;charset=UTF-8");
		PrintWriter pw = resp.getWriter();
		DBSession session = DataBaseUtil.getHibernateSession();
		// List lists = session.createDySQLQuery("JobInfo.pageList").
		// setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
		Map<String, Object> mapjobinfo = new JobInfoAPI().pageList(
				req.getParameter("start"), req.getParameter("limit"));
		// int limit = Integer.parseInt(req.getParameter("limit"));
		// int start = 0;
		// if (req.getParameter("start") != null) {
		// start = Integer.parseInt(req.getParameter("start"));
		// }
		Map<String, Object> sum = (Map<String, Object>) session
				.createDySQLQuery("JobInfo.pageListCount")
				.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP)
				.uniqueResult();
		Map<String, Object> map = new HashMap<String, Object>();
		map.put("count", sum.get("sum"));
		Map<String, Object> metaData = new HashMap<String, Object>();
		String[] fields = { "alarmEmail", "executorParam",
				"executorBlockStrategy", "author", "executorRouteStrategy",
				"jobCron", "childJobKey", "jobGroup", "jobDesc", "glueSource",
				"update_time", "executorFailStrategy", "glueType",
				"executorHandler", "glue_updatetime", "id", "add_time" ,"trigger_state"};
		List fieldsmap = new ArrayList<>();
		for (int i = 0; i < fields.length; i++) {
			Map field = new HashMap();
			field.put("name", fields[i]);
			fieldsmap.add(field);
		}
		metaData.put("fields", fieldsmap);
		metaData.put("totalProperty", "count");
		metaData.put("root", "data");
		map.put("metaData", metaData);
		List datas = new ArrayList<>();
		List lists = (List) mapjobinfo.get("data");
		for (int i = 0; i < lists.size(); i++) {
			Map<String, Object> data = new HashMap<String, Object>();
			data.put("alarmEmail", ((Map) lists.get(i)).get("alarmEmail"));
			data.put("executorParam", ((Map) lists.get(i)).get("executorParam"));
			data.put("executorBlockStrategy",
					((Map) lists.get(i)).get("executorBlockStrategy"));
			data.put("author", ((Map) lists.get(i)).get("author"));
			data.put("executorRouteStrategy",
					((Map) lists.get(i)).get("executorRouteStrategy"));
			data.put("jobCron", ((Map) lists.get(i)).get("jobCron"));
			data.put("childJobKey", ((Map) lists.get(i)).get("childJobKey"));
			data.put("jobGroup", ((Map) lists.get(i)).get("jobGroup"));
			data.put("jobDesc", ((Map) lists.get(i)).get("jobDesc"));
			data.put("glueSource", ((Map) lists.get(i)).get("glueSource"));
			data.put("update_time", ((Map) lists.get(i)).get("update_time"));
			data.put("executorFailStrategy",
					((Map) lists.get(i)).get("executorFailStrategy"));
			data.put("glueType", ((Map) lists.get(i)).get("glueType"));
			data.put("executorHandler",
					((Map) lists.get(i)).get("executorHandler"));
			data.put("glue_updatetime",
					((Map) lists.get(i)).get("glue_updatetime"));
			data.put("id", ((Map) lists.get(i)).get("id"));
			data.put("add_time", ((Map) lists.get(i)).get("add_time"));
			data.put("trigger_state", ((Map) lists.get(i)).get("jobStatus"));
			
			datas.add(data);
		}
		map.put("data", datas);
		pw.print(JSONObject.fromObject(map));
		pw.flush();
		pw.close();
	}
}
