package com.sunsheen.hkbp.di.manualdataacc.cfg;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.apache.poi.hssf.usermodel.HSSFCell;
import org.apache.poi.hssf.usermodel.HSSFSheet;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.hibernate.HibernateException;
import org.hibernate.transform.Transformers;
import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.remoting.WebRemote;

import com.sunsheen.hearken.common.config.ReadConfig;
import com.sunsheen.hkbp.di.common.db.DBUtils;
import com.sunsheen.hkbp.di.ditaskdispatch.man.TaskDataAcquireLog;
import com.sunsheen.jfids.system.config.Configs;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;

@Name("com.sunsheen.hkbp.di.manualdataacc.cfg.AnalyseExcel")
public class AnalyseExcel {
	@WebRemote
	public Map<String,Object> analyse(Map<String,Object> map){
		Map<String,Object> retMap=new HashMap<String, Object>();
		Map<String,Object> useMap=new HashMap<String, Object>();
		Map<String, Object> taskInfo = new HashMap<String, Object>();
		DBSession session = DataBaseUtil.getHibernateSession();
		String filePath=map.get("temp_file_address").toString();
		File ExcelFile=new File(filePath);
		String error="";
		String dataclassid=null;
		dataclassid=map.get("dataclassid").toString();
		String dataclass=(String) session.createSQLQuery("select dataclassid from com_rescatalog where comrescatalogid='"+dataclassid+"'").uniqueResult();
		SimpleDateFormat sdf=new SimpleDateFormat("yyy-MM-dd HH-mm-ss");
		SimpleDateFormat sdf1=new SimpleDateFormat("yyyMMddHHmmss");
		SimpleDateFormat sdf2=new SimpleDateFormat("yyy-MM-dd HH-mm-ss");
		Date date=new Date();
		String starttime=sdf.format(date);
		String batch=sdf1.format(date);
		int successnum=0,failnum=0;
		try {
			FileInputStream is=new FileInputStream(ExcelFile);
			HSSFWorkbook workBook=new HSSFWorkbook(is);
			HSSFSheet sheet=workBook.getSheetAt(0);
			Row firstRow=sheet.getRow(0);
			//---------JDBC
			Map<String,Object> queryInfo = new HashMap<String,Object>();
			queryInfo.put("comrescatalogid", map.get("dataclassid"));
			HashMap<String,Object> targetDBConfigInfo = (HashMap<String, Object>) session.createDySQLQuery("TaskMgr.getDBConfigByResId",queryInfo).
					setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).uniqueResult();//查询接入任务信息
			//根据连接信息获取连接
			Connection con = null;
			PreparedStatement stmt = null;
			DBUtils dbUtils = new DBUtils();
			con = dbUtils.getDBConnection(targetDBConfigInfo);
			for(int i=1;i<=sheet.getLastRowNum();i++){
				Row row=sheet.getRow(i);
				int min=row.getFirstCellNum();
				int max=row.getLastCellNum();
				for(int j=min;j<max;j++){
					Cell cell=row.getCell(j);
					 if (null != cell) {     
                         switch (cell.getCellType()) {     
                         case HSSFCell.CELL_TYPE_NUMERIC: // 数字     
                             useMap.put(firstRow.getCell(j).getStringCellValue(), cell.getNumericCellValue());
                             break;     
                         case HSSFCell.CELL_TYPE_STRING: // 字符串     
                             useMap.put(firstRow.getCell(j).getStringCellValue(), cell.getStringCellValue());
                             break;     
                         case HSSFCell.CELL_TYPE_BOOLEAN: // Boolean     
                             useMap.put(firstRow.getCell(j).getStringCellValue(), cell.getBooleanCellValue());
                             break;     
                         case HSSFCell.CELL_TYPE_FORMULA: // 公式     
                             useMap.put(firstRow.getCell(j).getStringCellValue(), cell.getCellFormula() + "   ");
                             break;     
                         case HSSFCell.CELL_TYPE_BLANK: // 空值     
                             useMap.put(firstRow.getCell(j).getStringCellValue(), "");
                             break;     
                         case HSSFCell.CELL_TYPE_ERROR: // 故障     
                             useMap.put(firstRow.getCell(j).getStringCellValue(), "");
                             break;     
                         default:     
                             System.out.print("未知类型   ");     
                             useMap.put(firstRow.getCell(j).getStringCellValue(), "");
                             break;     
                         }     
                     } else {     
                         System.out.print("-   ");     
                     }     
				}
				for(String key:useMap.keySet()){
					System.out.println(key+":"+useMap.get(key));
				}
				try {
					//在资源目录对应的表中新增一条数据
					String keys=",";
					String values=",";
					for(String key:useMap.keySet()){
						keys=keys+key+",";
						values=values+"'"+useMap.get(key)+"',";
					}
					if(keys.length()>1){
						keys=keys.substring(0,keys.length()-1);
						}else{
							keys="";
						}
					if(values.length()>1){
						values=values.substring(0,values.length()-1);
					}else{
						values="";
						}
					String id = UUID.randomUUID().toString()
							.substring(0, 32);
					try {
						String sql = "insert into "+dataclass+"("+dataclass+"_id"+keys+") values('"+id+"'"+values+")";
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
					useMap.clear();
				} catch (HibernateException e) {
					System.out.println("Excel第"+i+"条解析结果存储到数据库失败！");
					error="Excel第"+i+"条解析结果存储到数据库失败！\r\n"+error;
					e.printStackTrace();
				}
			}
			dbUtils.returnConnection();
			//----------------
			session.createSQLQuery("update in_task_config set state='25' where intaskconfigid='"+map.get("intaskconfigid").toString()+"'").executeUpdate();
			ExcelFile.delete();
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
			taskInfo.put("inway", "manexcel");
			taskInfo.put("dataclassid", map.get("dataclassid"));
			taskInfo.put("dataclassname", map.get("dataclassname"));
			int ret=TaskDataAcquireLog.doSomething(taskInfo);
			if(ret!=0){
				System.out.println("添加数据日志成功！");
			}else{
				System.out.println("添加数据日志失败！");
			}
		} catch (Exception e) {
			e.printStackTrace();
			session.createSQLQuery("update in_task_config set state='30' where intaskconfigid='"+map.get("intaskconfigid").toString()+"'").executeUpdate();
			retMap.put("retCode", "0");
			retMap.put("retMes", "执行失败！");
			ExcelFile.delete();
			return retMap;
		}
		try {
			if(error!=""){
				File filedir=new File(ReadConfig.getConfig("FielUpLoadPath.errolog"));
				if(!filedir.isDirectory()&&!filedir.exists()){
					filedir.mkdirs();
				}
				File file=new File(filedir+"/"+"errorlog.txt");
				if(file.exists()&&file.isFile()){
					file.delete();
				}else{
					file.createNewFile();
				}
				FileOutputStream os=new FileOutputStream(file);
				OutputStreamWriter osw=new OutputStreamWriter(os);
				osw.write(error);
				osw.flush();
				osw.close();
				retMap.put("ret", "1");
			}
			retMap.put("retCode", "1");
			retMap.put("retMes", "执行成功！");
			return retMap;
		} catch (Exception e) {
			e.printStackTrace();
			retMap.put("retCode", "1");
			retMap.put("retMes", "执行成功！");
			return retMap;
		}
	}
}
