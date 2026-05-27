package com.sunsheen.jfids.bigdata.rs.common;

import com.sunsheen.hkbp.di.exe.DBTaskExecute;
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

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.QueryParam;
import javax.ws.rs.core.MediaType;


@Name("TraceabilityAPI")
@Path("/traceabilityAPI")
public class TraceabilityAPI extends BaseAPI {

	@Path("/queryTraceabilityById")
	@GET
	@Produces(MediaType.APPLICATION_JSON)
	@SuppressWarnings("unchecked")
	public Map<String,Object> queryTraceabilityById(@QueryParam("dataId")String dataId) {
		Map<String, Object> ret= new HashMap();
		DBSession session = DataBaseUtil.getHibernateSession();
		Map<String, String> param = new HashMap();
		param.put("dataId", dataId);
		List<Map<String, Object>> dataList = session.createDySQLQuery("ComCatalog.queryTraceabilityById", param )
				.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP)
				.list();
		List<Map<String,Object>> nodeData = new ArrayList();
		List<Map<String,Object>> linkDatas = new ArrayList();
		int seqTimes = 0 ;//序号出现次数
		Set<String> seqSet = new HashSet();//记录出现过的序号
		for(Map<String, Object> temp :dataList){
			Map<String,Object> node = new HashMap();
			node.put("id",temp.get("target"));
			node.put("name",temp.get("name"));
			//当前节点使用特殊颜色展示
			if(dataId.equals(temp.get("target")+"")){
				 Map<String, String> color = new HashMap<>();
				 color.put("color", "#FF0000");
				 node.put("itemStyle",color);
			}
			String sq = temp.get("sequence")+"";
			//为了不重合，根据出现次数增加y坐标
			if(seqSet.contains(sq)){
				seqTimes++;
			}else{
				seqSet.add(sq);
			}
			Integer.valueOf(sq);
			//计算节点x坐标
			node.put("x",300+150*(Integer.valueOf(sq)-1));
			node.put("y",300+100*(seqTimes));
			nodeData.add(node);
			if(temp.get("source")!=null){
				linkDatas.add(temp);
			}
		}
		ret.put("nodeDatas", nodeData);
		ret.put("linkDatas", linkDatas);
		return ret;
	}
	
	
}
