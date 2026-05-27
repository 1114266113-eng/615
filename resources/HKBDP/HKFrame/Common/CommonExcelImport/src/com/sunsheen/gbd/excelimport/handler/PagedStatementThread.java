package com.sunsheen.gbd.excelimport.handler;

import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellValue;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.jboss.seam.contexts.TestLifecycle;

import com.sunsheen.gbd.common.debug.Debug;
import com.sunsheen.gbd.common.resource.Resource;
import com.sunsheen.gbd.excelimport.configuration.Configuration;
import com.sunsheen.gbd.excelimport.configuration.Context;
import com.sunsheen.gbd.excelimport.configuration.ExcelConfiguration;
import com.sunsheen.gbd.excelimport.configuration.ExcelConfiguration.Field;
import com.sunsheen.gbd.excelimport.converter.DefaultDateFormater;
import com.sunsheen.gbd.excelimport.handler.PagedStatementResource.PagedStatementParameter;
import com.sunsheen.gbd.excelimport.strategy.DataValidator;
import com.sunsheen.hearken.common.logic.utils.CommonUtils;
import com.sunsheen.hearken.common.logic.utils.SQLUtils;
import com.sunsheen.jfids.system.base.composite.dao.IDao;
import com.sunsheen.jfids.system.config.Configs;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.system.init.SystemInit; 
import com.sunsheen.jfids.system.sysman.ISysUser;
import com.sunsheen.jfids.util.CommonUtil;


/**
 * 多线程分页导入
 * @filename:
 * @filedescription:
 * @copyright:版权所有(C)2009-2050
 * @company:成都淞幸科技有限责任公司
 * @summary:
 * @othersummary:
 * @finisheddate:
 * @modifyrecords:
 * @version:1.0.0
 * @date:wugz/2015-2-25
 */
public final class PagedStatementThread implements Runnable {
	public static final IDao dao = CommonUtil.getServiceFromScaDomain("DaoComponent",IDao.class);
	// 线程
	private CountDownLatch countDownLatch=null;
	// 数据库相关
	//private static Database database=null;
	//private Connection connect=null;
	//private PreparedStatement pstmt=null;
	private boolean validate=false;
	private DataValidator validator=null;
	// 导入目标源
	private PagedStatementResource resource=null;
	private Context context=null;
	private ExcelConfiguration excelConfig=null;
	private Sheet excelSheet=null;
	private List<Map<String, Object>> errorDataList = null;
	//private FileUtils fileUtil = null;
	private DBSession session = null;
	private ISysUser currUser = null;
	private int startRow=-1;
	private int endRow=-1;
	/*// 线程池
	static{
		try{
			// load database config & driver config
			database=ExcelConfiguration.getDatabase();
			Class.forName(database.getDriver());
		}catch(ClassNotFoundException e){
			e.printStackTrace();
		}
	}
*/
	public void setCountDownLatch(CountDownLatch countDownLatch){
		this.countDownLatch=countDownLatch;
	}

	/**
	 * 构造函数
	 * @param excelConfig
	 * @param startRow
	 * @param endRow
	 */
	public PagedStatementThread(ExcelConfiguration excelConfig,int startRow,int endRow, List<Map<String, Object>> errorDataList){
		try{
			this.errorDataList = errorDataList;
			//this.fileUtil = fileUtil;
			this.context=excelConfig.getContext();
			this.excelConfig=excelConfig;
			this.excelSheet=this.excelConfig.getDatasource().getExcelSheet();
			this.startRow=startRow;
			this.endRow=endRow;
			// create connection & prepared statement 
			this.resource=PagedStatementResource.getResource(excelConfig);
			//this.connect=DriverManager.getConnection(database.getUrl(),database.getUser(),database.getPassword());
			//this.pstmt=((IdsSession)this.excelConfig.getContext().getSession()).connection().prepareStatement(this.resource.getInsertSql());
			this.session = ((DBSession)this.excelConfig.getContext().getSession());
			this.currUser = com.sunsheen.jfids.system.security.login.Session.getCurrUser();
			this.validate=Configuration.system.SYS_IMMEDIATE.equals(excelConfig.getStrategy().getValidate()) ? true : false;
			if(this.validate&&null!=excelConfig.getStrategy().getValidateClass()){
				this.validator=(DataValidator)Class.forName(excelConfig.getStrategy().getValidateClass()).newInstance();
			}
			Debug.info(null,this.resource.getInsertSql());
		}catch(ClassNotFoundException e){
			e.printStackTrace();
		}catch(InstantiationException e){
			e.printStackTrace();
		}catch(IllegalAccessException e){
			e.printStackTrace();
		} catch(Exception e) {
			e.printStackTrace();
		}
	}
	/**
	 * 获得行数据(导入数据,row=[(index,value)])
	 * @param rowIndex 行索引(rowIndex=0,1,2,3...)
	 * @return row=[map{列定义索引,列值}]
	 */
	private Map<String,Object> getRow(int rowIndex){
		Map<String,Object> retData=new HashMap<String,Object>();
		Map<String,Object> rowData=new HashMap<String,Object>();//数据
		Map<String, Object> errorData = new HashMap<String, Object>();//存格式检查错误信息
		Row row=this.excelSheet.getRow(rowIndex);
		retData.put("rowObj", row);
		if(rowIndex != 1) {
			List<PagedStatementParameter> params=this.resource.getParamList();
			int i = 0;
			for(PagedStatementParameter param:params){
//				System.out.println("param:"+param.getField());
				if("var".equals(param.getXtype())){//Excel变量
					Cell cell=row.getCell(param.getCellIndexed());
//					System.out.println(i+"类型："+cell.getCellType()+";"+Cell.CELL_TYPE_NUMERIC);
					i++;
					if(null==cell){
						// 单元格无效
						if(param.getField().getIsnull()) {//判断该字段是否可以为空
							rowData.put(String.valueOf(param.getIndexed()),null);
						}
						else {
							errorData.put(param.getField().getName(), "不能为空。；");
							rowData.put(String.valueOf(param.getIndexed()),null);
						}
					}else if(null!=cell&&Cell.CELL_TYPE_BLANK==cell.getCellType()){
						// 空白单元格
						if(param.getField().getIsnull()) {//判断该字段是否可以为空
							rowData.put(String.valueOf(param.getIndexed()),null);
						}
						else {
							errorData.put(param.getField().getName(), "不能为空。");
							rowData.put(String.valueOf(param.getIndexed()),null);
						}
						
					}else if(null!=cell&&Cell.CELL_TYPE_BOOLEAN==cell.getCellType()){
						// 布尔单元格
						// 转换规则:true=1,false=0
						rowData.put(String.valueOf(param.getIndexed()),cell.getBooleanCellValue() ? "1" : "0");
					}else if(null!=cell&&Cell.CELL_TYPE_STRING==cell.getCellType()){
						// 文本单元格
						rowData.put(String.valueOf(param.getIndexed()),convertStringType(cell,null,param,errorData));
					}else if(null!=cell&&Cell.CELL_TYPE_NUMERIC==cell.getCellType()){
						// 数值单元格(日期数据属于数值类型)
						rowData.put(String.valueOf(param.getIndexed()),convertNumericType(cell,null,param,errorData));
					}else if(null!=cell&&Cell.CELL_TYPE_FORMULA==cell.getCellType()){
						// 公式单元格
						rowData.put(String.valueOf(param.getIndexed()),formulaCalc(cell,param,errorData));
					}else if(null!=cell&&Cell.CELL_TYPE_ERROR==cell.getCellType()){
						// 错误单元格
						rowData.put(String.valueOf(param.getIndexed()),null);
					}
				}else if("system".equals(param.getXtype())){//系统变量
					if(Configuration.system.SYS_SID.equals(param.getValue())){
						rowData.put(String.valueOf(param.getIndexed()),this.excelConfig.getStrategy().getSerialID());
					}else if(Configuration.system.SYS_UUID.equals(param.getValue())){
						rowData.put(String.valueOf(param.getIndexed()),Resource.uuid());
					}else if(Configuration.system.SYS_DATE.equals(param.getValue())){
						rowData.put(String.valueOf(param.getIndexed()),new java.sql.Timestamp(System.currentTimeMillis()));
					}else if(Configuration.system.SYS_USERID.equals(param.getValue())){
						rowData.put(String.valueOf(param.getIndexed()),(null!=this.context ? this.context.getUserId() : ""));
					}else if(Configuration.system.SYS_USERNAME.equals(param.getValue())){
						rowData.put(String.valueOf(param.getIndexed()),(null!=this.context ? this.context.getUserName() : ""));
					}else if(Configuration.system.SYS_ORGID.equals(param.getValue())){
						rowData.put(String.valueOf(param.getIndexed()),(null!=this.context ? this.context.getOrgId() : ""));
					}else if(Configuration.system.SYS_ORGNAME.equals(param.getValue())){
						rowData.put(String.valueOf(param.getIndexed()),(null!=this.context ? this.context.getOrgName() : ""));
					}else if(Configuration.system.SYS_ROLEID.equals(param.getValue())){
						rowData.put(String.valueOf(param.getIndexed()),(null!=this.context ? this.context.getRoleId() : ""));
					}else if(Configuration.system.SYS_ROLENAME.equals(param.getValue())){
						rowData.put(String.valueOf(param.getIndexed()),(null!=this.context ? this.context.getRoleName() : ""));
					}
				}else{
					rowData.put(String.valueOf(param.getIndexed()),param.getValue());
				}
			}
			System.out.println("rowData:"+rowData);
			retData.put("rowData", rowData);
			retData.put("errorData", errorData);
		}
		return retData;
	}

	/**
	 * 获得行数据(导入数据,row=[(name,value)])
	 * @param data
	 * @return
	 */
	private Map<String,Object> getRowAs(Map<String,Object> data, Map<String,Object> pKeyMap){
		List<PagedStatementParameter> params=this.resource.getParamList();
		List<Field> fields=this.excelConfig.getFields();//配置字段
		Map<String, Object> pSqlMap = new HashMap<String, Object>();
		String pTable = this.excelConfig.getPtable();//父表
		String pKey = this.excelConfig.getPkey();//联合主键
		//String pKeys[] = null;//联合主键
		
		/*if ((null!=pTable) && (pTable.length()!=0)) {
			if((null==pKey) || (pKey.length()==0)) {
				//pKeys = pKey.split(",");
			}
			else {
				
			}
		}*/
		Map<String,Object> row=new HashMap<String,Object>();
		for(Field field : fields){
			for(PagedStatementParameter param : params){
				if(param.getField().getName().equals(field.getName())){
					if(row.containsKey(field.getName())){
						StringBuffer buffer=new StringBuffer();
						buffer.append(row.get(field.getName())).append(", ");
						buffer.append(data.get(String.valueOf(param.getIndexed())));
						row.put(field.getName(),buffer.toString());
					}else{
						row.put(field.getName(),data.get(String.valueOf(param.getIndexed())));
					}
					if((pKey.indexOf(field.getName()) != -1) && pTable!=null && !"".equals(pTable)) {
						pSqlMap.put(field.getName(), data.get(String.valueOf(param.getIndexed())));
					}
				}
			}
		}
		if ((null!=pTable) && !"".equals(pTable)) {
			String dySql = "select d_record_id from "+pTable+" where 1=1 ";
			for(String key : pSqlMap.keySet()) {
				if(null==pSqlMap.get(key)) {
					dySql += " and " + key + "=''";
				}
				else {
					dySql += " and " + key + "='" + pSqlMap.get(key).toString().trim() + "'";
				}
			}
			String pId = session.createSQLQuery(dySql).uniqueResult()==null ? "":session.createSQLQuery(dySql).uniqueResult().toString();
			if(pId!=null && !"".equals(pId)){
				row.put("d_record_id", pId);
				pKeyMap.put("isPid", "1");
			}
			else {
				pKeyMap.put("isPid", "0");
			}
		}
		return row;
	}

	/**
	 * 公式单元格计算
	 * @param cell 单元格对象
	 * @param param
	 * @return
	 */
	private Object formulaCalc(Cell cell,PagedStatementParameter param, Map<String, Object> errorData){
		CellValue cv=this.excelConfig.getFormulaEvaluator().evaluate(cell);
		if(cv.getCellType()==Cell.CELL_TYPE_BOOLEAN){
			return cv.getBooleanValue() ? "1" : "0";
		}else if(cv.getCellType()==Cell.CELL_TYPE_NUMERIC){
			return convertNumericType(cell,cv.getNumberValue(),param,errorData);
		}else if(cv.getCellType()==Cell.CELL_TYPE_STRING){
			return convertStringType(cell,cv.getStringValue(),param,errorData);
		}
		// CELL_TYPE_BLANK,CELL_TYPE_FORMULA,CELL_TYPE_ERROR
		return null;
	}

	/**
	 * 处理字符型单元格取值:字符型单元格对应excel中常规和文本单元格格式
	 * @param cell
	 * @param data
	 * @param param
	 * @return
	 */
	private static Object convertStringType(Cell cell,Object data,PagedStatementParameter param, Map<String, Object> errorData){
		String type=param.getField().getVtype();
		String name=param.getField().getName();
		String format=param.getField().getFormat();
		String value=null!=data ? data.toString().trim() : (String.valueOf(cell.getStringCellValue()).trim());
		try{
			if("number".equals(type)){
				// 字符->数值(字符转数值);
				try {
					Double.parseDouble(value);
					return (null!=format&&!"".equals(format)&&format.indexOf(".")!=-1) ? Double.parseDouble(value) : Long.parseLong(value.substring(0,value.indexOf(".")));
				}catch (NumberFormatException e) {
					e.printStackTrace();
					errorData.put(name, "应该为数字");
					return value;
				}
			}else if("date".equals(type)){
				// 字符->日期(字符转日期);
				String fmt=DefaultDateFormater.getDateFormater(format);
				if(!"".equals(fmt)){
					java.text.SimpleDateFormat fmtObject=new java.text.SimpleDateFormat(fmt);
					return new java.sql.Timestamp(fmtObject.parse(value).getTime());
				}
			}
		}catch(Exception ex){
			ex.printStackTrace();
		}
		return value;
	}

	/**
	 * 处理数值型单元格取值:数值型单元格对应excel中所有数值和日期时间单元格格式
	 * @param cell
	 * @param data
	 * @param param
	 */
	private static Object convertNumericType(Cell cell,Object data,PagedStatementParameter param, Map<String, Object> errorData){
		String type=param.getField().getVtype().toLowerCase();
		String name=param.getField().getName();
		String format=param.getField().getFormat();
		System.out.println(param.getField()+";"+name+" type is :"+type);
		try{
			if("date".equals(type) || "timestamp".equals(type)){
				// 数值->日期(数值转日期);
				if(DateUtil.isCellDateFormatted(cell)){
					Date date=DateUtil.getJavaDate(cell.getNumericCellValue(),false);
					/*String fmt=DefaultDateFormater.getDateFormater(format);*/
					SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd hh:mm:ss");
					System.out.println("after change type:"+date);
					return date;
				} else {
					double value=null!=data ? Double.parseDouble(data.toString().trim()) : cell.getNumericCellValue();
					Date date=DateUtil.getJavaDate(value,false);
					errorData.put(name, "应该为日期格式串");
					return new java.sql.Timestamp(date.getTime());
				}
			} else if("number".equals(type)){
				// 数值->数值(数值转数值);
				String value=null!=data ? data.toString().trim() : String.valueOf(cell.getNumericCellValue()).trim();
				try {
					//Double.parseDouble(value);
					return Double.parseDouble(value);//(null!=format&&!"".equals(format)&&format.indexOf(".")!=-1) ? Double.parseDouble(value) : Long.parseLong(value);
				}catch (NumberFormatException e) {
					e.printStackTrace();
					errorData.put(name, "应该为数字");
					System.out.println(errorData);
					return value;
				}
			}else if("string".equals(type)){
				// 日期->字符;
				if(DateUtil.isCellDateFormatted(cell)){
					Date date=DateUtil.getJavaDate(cell.getNumericCellValue(),false);
					/*String fmt=DefaultDateFormater.getDateFormater(format);*/
					SimpleDateFormat fmt = new SimpleDateFormat(format);
					if(!"".equals(fmt)){
						//java.text.SimpleDateFormat fmtObject=new java.text.SimpleDateFormat(fmt);
						return fmt.format(date);
					}
				}
				// 数值->字符;
				else {
					cell.setCellType(1);
					String str_temp = cell.getStringCellValue().trim();//得到值
					return String.valueOf(str_temp);
				}
			}
		}catch(Exception ex){
			ex.printStackTrace();
		}
		return null!=data ? data : cell.getNumericCellValue();
	}

	/**
	 * 执行PreparedSql
	 * @param data 参数数据
	 * @param validate 是否验证数据有效性
	 * @param pKeyMap 数据中的联合主键
	 * @return
	 * @throws SQLException
	 */
	private Map<String,Object> execute(int row,Map<String,Object> data,boolean validate){
		
		Map<String,Object> retMap=new HashMap<String,Object>();
		Map<String, Object> rowData=(Map<String, Object>)data.get("rowData");
//		System.out.println("cacacacacacacaacacac:"+rowData);
		Map<String, Object> errorData=(Map<String, Object>)data.get("errorData");
		Map<String, Object> error = new HashMap<String,Object>();
		Map<String, Object> pKeyMap = new HashMap<String, Object>();//用于存放从数据库查出的联合主键
		String tablename=this.excelConfig.getTable();
		System.out.println("表名："+tablename);
		String errorsql="";
		TestLifecycle.beginTest(SystemInit.getServletContext(), new HashMap<String, Object>());
		DBSession hibernateSession = (DBSession) dao.getSession(Configs.get("DBAndPort.postgre2106"));
		
//		rowData=getRowAs(rowData, pKeyMap);//获取Map格式数据
		//if(pKeyMap.get("isPid")==null || pKeyMap.get("isPid").toString().equals("1")) {
		//if(this.validator.checkRow(this.excelConfig.getTable(), rowData, errorData).get("retcode").equals("1")&& errorData.isEmpty()) {
		Map<String, Object> validMap = this.validator.checkRow(this.excelConfig.getTable(), rowData, errorData,"导入");
//		System.out.println("格检结果："+validMap);
		//格式验证通过     
		hibernateSession.beginTransaction();
		Map<String, Object> sqlMap = SQLUtils.getSql(this.excelConfig.getTable(), this.excelConfig.getPrimaryKey(), this.excelConfig.getContext().getBatchNum(), rowData, this.currUser);
		String sql = "";
		Map<String, Object> dataMap = (Map<String, Object>)sqlMap.get("data");
		try{
			// 这里保存数据
			if ("1".equals(validMap.get("retcode"))) {
				sql = sqlMap.get("rightSql").toString();
				retMap.put("retcode","1");
				retMap.put("retmsg","数据导入成功!");
			} else {//验证不通过，保存错误数据
				sql = sqlMap.get("errorSql").toString();
				dataMap.put("description", validMap.get("retmsg").toString());
				retMap.put("retcode","0");
				retMap.put("retmsg",validMap.get("retmsg").toString());
			}
			Map<String, Object> map = CommonUtils.saveImportData(hibernateSession, sql, dataMap);
			if(!"1".equals(map.get("retcode").toString())) {  //保存数据失败，保存错误描述
				error.putAll(dataMap);
				error.put("discription", "第"+row+"行数据保存失败。错误数据为："+dataMap+"");
				System.out.println("error:"+error);
				sql="insert into "+tablename+"_error ("+tablename+"_id,description,batch_id,created_user_id,created_user_name,creation_date) values(:"+tablename+"_id,:discription,:batch_id,:created_user_id,:created_user_name,:creation_date)";
				Map<String, Object> map2 = CommonUtils.saveImportData(hibernateSession, sql, error);
				if(!"1".equals(map2.get("retcode").toString())){//错误表也保存失败
					retMap.put("retcode","0");
					retMap.put("retmsg","系统异常，请联系维护人员！");
					retMap.put("errorData",errorData);
				}
			} 
			hibernateSession.commit();
			retMap.put("errorData",errorData);
		}catch(Exception e){
			hibernateSession.rollback();
			retMap.put("retcode","0");
			retMap.put("retmsg","系统异常，请联系维护人员！");
			retMap.put("errorData",errorData);
			//retMap.put("rowData",rowData);
		}
		System.out.println("执行结果："+retMap);
		return retMap;
	}

	/**
	 * 关闭语句和连接
	 * @return
	 */
	/*private boolean close(){
		boolean ret=false;
		try{
			if(null!=this.pstmt){
				this.pstmt.close();
			}
			if(null!=this.connect){
				this.connect.close();
			}
			ret=true;
		}catch(SQLException e){
			e.printStackTrace();
			ret=false;
		}
		return ret;
	}*/

	/**
	 * 线程启动
	 */
	public void run(){
		
		try{
			for(int row=this.startRow+2, reRow=this.startRow;row<=this.endRow;row++){//开始写数据
				Map<String,Object> retMap=this.execute(row,this.getRow(row),this.validate);
				Iterator<Cell> obj = this.excelSheet.getRow(row).iterator();
				if("0".equals(retMap.get("retcode"))){
					String message=retMap.get("retmsg").toString();
					Map<String,Object> errorData=(Map<String,Object>)retMap.get("errorData");
					if(retMap.get("isRepeat")!=null&&(Boolean) retMap.get("isRepeat")){
						errorData.put("repeatData", retMap.get("rowData"));
					}
					errorData.put("message", "第" + (row+1) + "行：" + message);
					
					errorDataList.add(errorData);
					reRow++;
				}
			}
		}catch(Exception e){
			e.printStackTrace();
		}finally{
			this.countDownLatch.countDown();
		}
		Debug.info(null,Thread.currentThread().getName()+" end at:"+new java.sql.Timestamp(System.currentTimeMillis()));
	}
}
