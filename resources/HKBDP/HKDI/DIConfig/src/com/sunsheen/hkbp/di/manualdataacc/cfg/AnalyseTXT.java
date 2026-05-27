package com.sunsheen.hkbp.di.manualdataacc.cfg;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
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
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.hibernate.transform.Transformers;
import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.remoting.WebRemote;

import com.sunsheen.hkbp.di.common.db.DBUtils;
import com.sunsheen.hkbp.di.ditaskdispatch.man.TaskDataAcquireLog;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;

@Name("com.sunsheen.hkbp.di.manualdataacc.cfg.AnalyseTXT")
public class AnalyseTXT {
	@WebRemote
	public Map<String, Object> manAlayseTXT(Map<String, Object> map) {
		System.out.println("进入manAlayseTXT");
		Map<String, Object> useMap = new HashMap<String, Object>();
		Map<String, Object> retMap = new HashMap<String, Object>();
		Map<String, Object> taskInfo = new HashMap<String, Object>();
		DBSession session = DataBaseUtil.getHibernateSession();
		List<Map<String, Object>> list = session
				.createDySQLQuery("QuerySomething.query_text_mapping", map)
				.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
		String filePath = map.get("temp_file_address").toString();
		File file = new File(filePath);
		String dataclassid=null;
		int mode=Integer.valueOf(map.get("mode").toString());
		//System.out.println("mode:"+mode);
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
			String encoding = "gbk";
			if (file.isFile() && file.exists()) {
				InputStreamReader read = new InputStreamReader(
						new FileInputStream(file), encoding);
				BufferedReader bufferedReader = new BufferedReader(read);
				String lineTXT = null;
				//--------JDBC
				Map<String,Object> queryInfo = new HashMap<String,Object>();
				queryInfo.put("comrescatalogid", map.get("dataclassid"));
				HashMap<String,Object> targetDBConfigInfo = (HashMap<String, Object>) session.createDySQLQuery("TaskMgr.getDBConfigByResId",queryInfo).
						setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();//查询接入任务信息
				//根据连接信息获取连接
				Connection con = null;
				PreparedStatement stmt = null;
				DBUtils dbUtils = new DBUtils();
				con = dbUtils.getDBConnection(targetDBConfigInfo);
				while ((lineTXT = bufferedReader.readLine()) != null) {
					// System.out.println(lineTXT);
					for (Map<String, Object> m : list) {
						// 这里要判断截取方式
						if (mode==0) {
							try {
								int delimiter=Integer.valueOf(map.get("delimiter").toString());
								int location=(int)m.get("location");
								//System.out.println("!!!"+delimiter+"&&&"+location);
								String[] strs=null;
								switch (delimiter) {
								case 0:strs=lineTXT.split(" ");
									break;
								case 1:strs=lineTXT.split(",");
									break;
								case 2:strs=lineTXT.split(";");
									break;
								default:			
									retMap.put("retCode", "0");
									retMap.put("retMes", "执行失败！");
									return retMap;
								}
								useMap.put(
										m.get("source_field").toString(),
										strs[location]);
							} catch (IndexOutOfBoundsException e) {
								useMap.put(m.get("source_field").toString(), "");
							}
						} else if (mode==1) {
							int location=(int)m.get("location");
							Pattern pattern = Pattern.compile(m.get(
									"expression").toString());
							Matcher matcher = pattern.matcher(lineTXT);
							List<String> li=new ArrayList<String>();
							try {
								while(matcher.find()) {
									li.add(matcher.group());
									//String str = matcher.group(location);
								}
								useMap.put(m.get("source_field").toString(),
										li.get(location));
							} catch (IllegalStateException e) {
								useMap.put(m.get("source_field").toString(), "");
							}
						} else {
						}
					}
					// 在资源目录对应的表中新增一条数据
					String keys = ",";
					String values = ",";
					for (String key : useMap.keySet()) {
						keys = keys + key + ",";
						values = values + "'" + useMap.get(key) + "',";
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
					String id = UUID.randomUUID().toString()
							.substring(0, 32);
					try {
						String sql = "insert into " + dataclass + "("
								+ dataclass + "_id"
								+ keys + ") values('" + id + "'"
								+ values + ")";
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
				taskInfo.put("taskid", map.get("intaskconfigid"));
				taskInfo.put("task_name", map.get("taskconfigname"));
				taskInfo.put("successnum", successnum);
				taskInfo.put("failnum", failnum);
				taskInfo.put("batch", batch);
				taskInfo.put("starttime", starttime);
				Date date2=new Date();
				String endtime=sdf2.format(date2);
				taskInfo.put("endtime", endtime);
				taskInfo.put("inway", "mantxt");
				taskInfo.put("dataclassid", map.get("dataclassid"));
				taskInfo.put("dataclassname", map.get("dataclassname"));
				int ret=TaskDataAcquireLog.doSomething(taskInfo);
				if(ret!=0){
					System.out.println("添加数据日志成功！");
				}else{
					System.out.println("添加数据日志失败！");
				}
			}
		} catch (Exception e) {
			e.printStackTrace();
			file.delete();
			retMap.put("retCode", "0");
			retMap.put("retMes", "执行失败！");
			session.createSQLQuery(
					"update in_task_config set state='30' where intaskconfigid='"
							+ map.get("intaskconfigid").toString() + "'")
					.executeUpdate();
			return retMap;
		}
		file.delete();
		// 修改执行状态
		session.createSQLQuery(
				"update in_task_config set state='25' where intaskconfigid='"
						+ map.get("intaskconfigid").toString() + "'")
				.executeUpdate();
		retMap.put("retCode", "1");
		retMap.put("retMes", "执行成功！");
		return retMap;
	}

	public int saveToGP(Map<String, Object> map) {
		return 0;
	}
}
