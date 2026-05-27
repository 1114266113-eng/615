package com.sunsheen.hkbp.di.manualdataacc.cfg;

import java.io.File;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.dom4j.Document;
import org.dom4j.Element;
import org.dom4j.io.SAXReader;
import org.hibernate.transform.Transformers;
import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.remoting.WebRemote;
import com.sunsheen.hkbp.di.common.db.DBUtils;
import com.sunsheen.hkbp.di.ditaskdispatch.man.TaskDataAcquireLog;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;

@Name("com.sunsheen.hkbp.di.manualdataacc.cfg.AlalyseXML")
public class AlalyseXML {
	/**
	 * 
	 * 
	 * 
	 */
	private List<Map<String,Object>> listmap=new ArrayList<Map<String,Object>>();
	private Map<String,Object> map=new HashMap<String,Object>();

	@WebRemote
	public Map<String, Object> manAlayseXML(Map<String, Object> map) {
		Map<String, Object> retMap = new HashMap<String, Object>();
		Map<String, Object> taskInfo = new HashMap<String, Object>();
		DBSession session = DataBaseUtil.getHibernateSession();
		List<Map<String, Object>> list = session
				.createDySQLQuery("QuerySomething.query_insdaconfig", map)
				.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
		for (Map<String, Object> m : list) {
			//System.out.println(m.get("sourfield")+"="+m.get("field").toString());
			this.map.put(m.get("source_field").toString(), m.get("target_field"));
		}
		String filePath = map.get("temp_file_address").toString();
		File XMLFile = new File(filePath);
		String dataclassid=null;
		dataclassid = map.get("dataclassid").toString();
		String dataclass=(String) session.createSQLQuery("select dataclassid from com_rescatalog where comrescatalogid='"+dataclassid+"'").uniqueResult();
		SimpleDateFormat sdf=new SimpleDateFormat("yyy-MM-dd HH-mm-ss");
		SimpleDateFormat sdf1=new SimpleDateFormat("yyyMMddHHmmss");
		SimpleDateFormat sdf2=new SimpleDateFormat("yyy-MM-dd HH-mm-ss");
		Date date=new Date();
		String starttime=sdf.format(date);
		String batch=sdf1.format(date);
		int successnum=0,failnum=0;
		try {
			SAXReader reader = new SAXReader();
			Document doc = null;
			doc = reader.read(XMLFile);
			Element root = doc.getRootElement();
			// System.out.println("!!!!!!!!!!!!!!!!root.getName()"+root.getName());
			this.getAllValue(root);
			// 在资源目录对应的表中新增一条数据
			//--------用JDBC的方式
			Map<String,Object> queryInfo = new HashMap<String,Object>();
			queryInfo.put("comrescatalogid", map.get("dataclassid"));
			HashMap<String,Object> targetDBConfigInfo = (HashMap<String, Object>) session.createDySQLQuery("TaskMgr.getDBConfigByResId",queryInfo).
					setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();//查询接入任务信息
			//根据连接信息获取连接
			Connection con = null;
			PreparedStatement stmt = null;
			DBUtils dbUtils = new DBUtils();
			con = dbUtils.getDBConnection(targetDBConfigInfo);
			for (Map<String, Object> map2 : listmap) {
				String keys = ",";
				String values = ",";
				for (String key : map2.keySet()) {
					keys = keys + key + ",";
					values = values + "'" + map2.get(key) + "',";
				}
				if (keys.length() > 1) {
					keys = keys.substring(0, keys.length() - 1);
				} else {
					keys = "";
				}
				if (values.length() > 1) {
					values = values.substring(0, values.length() - 1);
				} else {
					values = "";
				}
				String id = UUID.randomUUID().toString().substring(0, 32);
				try {
					String sql = "insert into " + dataclass + "(" + dataclass
							+ "_id" + keys + ") values('"
							+ id + "'"+values + ")";
					stmt = con.prepareStatement(sql);
					stmt.executeUpdate();//执行
					successnum++;
				} catch (Exception e) {
					failnum++;
					e.printStackTrace();
				}finally{
					if(stmt!=null){
						try {
							stmt.close();
						} catch (SQLException e) {
							// TODO 自动生成的 catch 块
							e.printStackTrace();
						}
					}
				}
			}
			dbUtils.returnConnection();
			//------------
			//添加日志
			taskInfo.put("taskid", map.get("intaskconfigid"));
			taskInfo.put("task_name", map.get("taskconfigname"));
			taskInfo.put("successnum", successnum);
			taskInfo.put("failnum", failnum);
			taskInfo.put("batch", batch);
			taskInfo.put("starttime", starttime);
			Date date2=new Date();
			String endtime=sdf2.format(date2);
			taskInfo.put("endtime", endtime);
			taskInfo.put("inway", "manxml");
			taskInfo.put("dataclassid", map.get("dataclassid"));
			taskInfo.put("dataclassname", map.get("dataclassname"));
			int ret=TaskDataAcquireLog.doSomething(taskInfo);
			if(ret!=0){
				System.out.println("添加数据日志成功！");
			}else{
				System.out.println("添加数据日志失败！");
			}
		} catch (Exception e) {
			session.createSQLQuery(
					"update in_task_config set state='30' where intaskconfigid='"
							+ map.get("intaskconfigid").toString() + "'")
					.executeUpdate();
			XMLFile.delete();
			e.printStackTrace();
			retMap.put("retCode", "0");
			retMap.put("retMes", "执行失败！");
			return retMap;
		}
		XMLFile.delete();
		// 修改执行状态
		session.createSQLQuery(
				"update in_task_config set state='25' where intaskconfigid='"
						+ map.get("intaskconfigid").toString() + "'")
				.executeUpdate();
		retMap.put("retCode", "1");
		retMap.put("retMes", "执行成功！");
		return retMap;
	}
	public void getAllValue(Element els){
		List<Element> children = els.elements();
		Map<String,Object> m=null;
		for (Element child : children) {
		    if(child.elements().size()>0){
		    	this.getAllValue(child);
		    	continue;
		    }
			for(String key:map.keySet()){
			    if(map.get(key).equals(child.getName())){
			    	if(child.elements().size()==0){
			    		m=new HashMap<String,Object>();
			    		m.put(key, child.getText());
			    	}
			    }
			}
			if(m!=null&&m.size()>0){
				listmap.add(m);
			}
		}
	}
}
