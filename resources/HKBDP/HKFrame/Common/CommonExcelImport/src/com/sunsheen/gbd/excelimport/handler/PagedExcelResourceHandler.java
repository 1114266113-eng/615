package com.sunsheen.gbd.excelimport.handler;

import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.PushbackInputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.apache.poi.openxml4j.exceptions.InvalidFormatException;
import org.apache.poi.openxml4j.opc.OPCPackage;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.dom4j.Document;
import org.dom4j.Element;

import com.sunsheen.gbd.common.debug.Debug;
import com.sunsheen.gbd.common.resource.Resource;
import com.sunsheen.gbd.common.resource.ResourceReader;
import com.sunsheen.gbd.excelimport.configuration.Configuration;
import com.sunsheen.gbd.excelimport.configuration.Context;
import com.sunsheen.gbd.excelimport.configuration.ExcelConfiguration;
import com.sunsheen.gbd.excelimport.strategy.DataValidator;
import com.sunsheen.gbd.excelimport.strategy.PagedExcelResultCollector;
import com.sunsheen.jfids.system.config.Configs;


/**
 * Excel资源导入
 * @filename:
 * @filedescription:
 * @copyright:版权所有(C)2009-2050
 * @company:成都淞幸科技有限责任公司
 * @summary:
 * @othersummary:
 * @finisheddate:
 * @modifyrecords:
 * @version:1.0.0
 * @date:wugz/2015-2-27
 */
public final class PagedExcelResourceHandler implements ResourceHandler {
	private List<PagedStatementThread> threadList=new ArrayList<PagedStatementThread>();
	private ExcelConfiguration excelConfig=null;
	private List<Map<String, Object>> errorDataList = new ArrayList<Map<String, Object>>();
	private String filesPath;
	private String errormsg;
	private List repeatListData = new ArrayList();
	
	/**
	 * 构造函数
	 * @param configId 配置Id
	 * @param resource 资源url
	 */
	public PagedExcelResourceHandler(String configId,String resource){
		try{
			Workbook workbook=this.getWorkbook(new FileInputStream(resource));
			this.excelConfig=ExcelConfiguration.getConfiguration(configId);
			this.excelConfig.setContext(null);
			this.excelConfig.setFormulaEvaluator(workbook.getCreationHelper().createFormulaEvaluator());
			this.excelConfig.getDatasource().setExcelFile(resource);
			this.excelConfig.getDatasource().setExcelSheet(workbook.getSheetAt(this.excelConfig.getDatasource().getSheet()));
		}catch(Exception ex){
		}
	}

	/**
	 * 构造函数
	 * @param configId 配置Id
	 * @param resource 资源url
	 * @param context 上下文
	 */
	public PagedExcelResourceHandler(String configId,String resource,Context context){
		Workbook workbook=null;
			try {
				workbook=this.getWorkbook(new FileInputStream(resource));
			} catch (InvalidFormatException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			} catch (FileNotFoundException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			} catch (IOException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
			System.out.println("配置ID"+configId);
			this.excelConfig=ExcelConfiguration.getConfiguration(configId);
			if(null == this.excelConfig) {
				String configPath = Configs.get("CodePathConfig.XMLConfigs")+configId+".xml";
				Document configDoc=ResourceReader.readXml(configPath);
				List<Element> imports=configDoc.getRootElement().elements("import");
				for(Element imp:imports){
					this.excelConfig=new ExcelConfiguration(imp);
					ExcelConfiguration.getConfigurationMapping().put(configId, this.excelConfig);//添加到内存中
				}
			}
			this.excelConfig.getStrategy().setSerialID(Resource.uuid());
			this.excelConfig.setContext(context);
			this.excelConfig.setFormulaEvaluator(workbook.getCreationHelper().createFormulaEvaluator());
			this.excelConfig.getDatasource().setExcelFile(resource);
			this.excelConfig.getDatasource().setExcelSheet(workbook.getSheetAt(this.excelConfig.getDatasource().getSheet()));
			//System.out.println("ggg---------------------"+this.excelConfig.getStrategy().getValidateClass());
	}

	/**
	 * 获得Excel工作表
	 * @param stream
	 * @return
	 * @throws IOException
	 * @throws InvalidFormatException
	 */
	private Workbook getWorkbook(InputStream stream) throws IOException,InvalidFormatException{
		if(!stream.markSupported()){
			stream=new PushbackInputStream(stream,8);
		}
		// xls格式
		if(org.apache.poi.poifs.filesystem.POIFSFileSystem.hasPOIFSHeader(stream)){
			return new org.apache.poi.hssf.usermodel.HSSFWorkbook(stream);
		}
		// xlsx格式
		if(org.apache.poi.POIXMLDocument.hasOOXMLHeader(stream)){
			return new org.apache.poi.xssf.usermodel.XSSFWorkbook(OPCPackage.open(stream));
			// return new XSSFWorkbook(stream);
		}
		return null;
	}

	/**
	 * 加载资源
	 * @param mainConfigurationXml 资源配置主文件
	 */
	public static void loadResource(String mainConfigurationXml){
		ExcelConfiguration.loadConfiguration(mainConfigurationXml);
	}

	/**
	 * 线程登记缓存
	 * @param thread
	 */
	private void cached(PagedStatementThread thread){
		this.threadList.add(thread);
	}

	/**
	 * 启动子线程并等待结束
	 */
	private void await(){
		if(null!=threadList&&threadList.size()>0){
			System.out.println("将开启线程数量："+threadList.size());
			try{
				CountDownLatch latch=new CountDownLatch(threadList.size());
				ExecutorService exec=Executors.newCachedThreadPool();
				for(int t=0;t<threadList.size();t++){
					PagedStatementThread th=threadList.get(t);
					th.setCountDownLatch(latch);
					exec.execute(th);
				}
				latch.await();
				exec.shutdown();
			}catch(InterruptedException e){
				e.printStackTrace();
			}
		}
	}

	/**
	 * 开始处理
	 * @return 返回导入结果对象
	 * @throws InstantiationException
	 * @throws IllegalAccessException
	 * @throws ClassNotFoundException
	 */
	public PagedExcelResultCollector handle() throws InstantiationException,IllegalAccessException,ClassNotFoundException{
		// 行索引(index)从0开始
		String st=(null!=this.excelConfig.getContext()) ? this.excelConfig.getContext().getStartRow() : "";
		String ed=(null!=this.excelConfig.getContext()) ? this.excelConfig.getContext().getEndRow() : "";
		int startRow=(!"".equals(st)&&!"-1".equals(st)) ? Integer.parseInt(st) : this.excelConfig.getDatasource().getStartRow();
		int endRow=(!"".equals(ed)&&!"-1".equals(ed)) ? Integer.parseInt(ed) : this.excelConfig.getDatasource().getEndRow();
		int pageSize=this.excelConfig.getDatasource().getPageSize();
		Sheet excelSheet=this.excelConfig.getDatasource().getExcelSheet();
		startRow=startRow<excelSheet.getFirstRowNum() ? excelSheet.getFirstRowNum() : startRow;
		if(endRow!=-1){
			endRow=endRow<excelSheet.getLastRowNum() ? endRow : excelSheet.getLastRowNum();
		}else{
			endRow=excelSheet.getLastRowNum();
		}
		Map resultMap = handle(startRow,endRow,pageSize);
		if(pageSize!=-1){
			// 多线程导入
			pageSize=pageSize>0 ? pageSize : 1;
			this.setErrorMsg(resultMap.get("errormsg").toString());
			this.setRepeatListData((List) resultMap.get("repeatListData"));
		}else{
			// 自动设置线程数(线程数=CUP核心数*3)
			int threads=(Runtime.getRuntime().availableProcessors()*3);
			pageSize=((endRow-startRow+1)/threads>0) ? ((endRow-startRow+1)/threads) : threads;
			
			this.setErrorMsg(resultMap.get("errormsg").toString());
			this.setRepeatListData((List) resultMap.get("repeatListData"));
		}
		return this.excelConfig.getStrategy().getResultCollector();
	}

	/**
	 * 开始处理
	 * @param startRow 导入开始行
	 * @param endRow 导入结束行
	 * @param pageSize 导入分页
	 * @throws InstantiationException
	 * @throws IllegalAccessException
	 * @throws ClassNotFoundException
	 */
	@SuppressWarnings("unchecked")
	private Map handle(int startRow,int endRow,int pageSize) throws InstantiationException,IllegalAccessException,ClassNotFoundException{
		// 开始导入
		PagedExcelResultCollector collector=this.excelConfig.getStrategy().getResultCollector();
		Map<String, Object> ret = new HashMap<String, Object>();
		System.out.println("总导入数据记录数：" + (endRow-(startRow+1))+"条");
		//collector.openLog();
		//collector.addLog("[Excel resource]"+this.excelConfig.getDatasource().getExcelFile());
		//collector.addLog("[Exception rows]");
		collector.initTotalRow(0);
		collector.initSuccessRow(0);
		collector.initFailureRow(0);
		long start=System.currentTimeMillis();
		Debug.info(null,"MAIN thread start at:"+new java.sql.Timestamp(start));
		/*
		for(int row=startRow;row<=endRow;row+=pageSize){
			int row2=(row+pageSize-1)<endRow ? (row+pageSize-1) : endRow;
			PagedStatementThread thread=new PagedStatementThread(this.excelConfig,row,row2, errorDataList, fileUtile);
			this.cached(thread);
		}*/
		
		PagedStatementThread thread=new PagedStatementThread(this.excelConfig,startRow,endRow, errorDataList);
		this.cached(thread);
		this.await();
		
		/**
		 * 在这里写TXT文件，数据：this.errorDataList
		 * fileUtile.WriteErrorLog((List<Object>)this.errorDataList, "rootPath");
		 */
		List<Object> obj = new ArrayList();
		obj.addAll(this.errorDataList);
		StringBuffer sb = new StringBuffer();
		sb.append("总导入数据记录数：" + (endRow-(startRow+1))+"条\t\n错误导入数据记录数：" + this.errorDataList.size()+"条\t\n成功导入数据记录数："+((endRow-(startRow+1))-this.errorDataList.size())+"条\r\n");
		if (this.errorDataList != null && this.errorDataList.size() > 0) {
			for (int i = 0; i < this.errorDataList.size(); i++) {
				Map m = this.errorDataList.get(i);
				if(m.get("repeatData")!=null){
					Map n = new HashMap(m);
					n.remove("repeatData");
					sb.append(i+1+"、"+n.toString()+"\r\n");
					repeatListData.add(m.get("repeatData"));
				}else{
					sb.append(i+1+"、"+(this.errorDataList.get(i)).toString()+"\r\n");
				}
			}
		}
		ret.put("errormsg", sb);
		ret.put("repeatListData", repeatListData);
		//String txtFile = fileUtile.WriteErrorLog(obj, this.excelConfig.getContext().getRetconfigid());
		System.out.println("错误数据记录数：" + this.errorDataList.size());
		
		/**
		 * 在这里下载文件功能
		 */
		Debug.info(null,"Import end at:"+new java.sql.Timestamp(System.currentTimeMillis()));
		// 数据校验
		if(Configuration.system.SYS_AFTER.equals(this.excelConfig.getStrategy().getValidate())){
			String clazz=this.excelConfig.getStrategy().getValidateClass();
			
			if(null!=clazz){
				Debug.info(null,"Validation start at:"+new java.sql.Timestamp(System.currentTimeMillis()));
				((DataValidator)Class.forName(clazz).newInstance()).validateAll(this.excelConfig.getStrategy().getSerialID());
			}
		}
		long end=System.currentTimeMillis();
		Debug.info(null,"MAIN thread end at:"+new java.sql.Timestamp(end));
		// 统计导入结果
		//collector.addLog("[Total information]");
		collector.setTotalRow(endRow-startRow+1);
		collector.setFailureRow(this.errorDataList.size());
		collector.setSuccessRow();
		collector.setTimeconsuming((end-start)/1000.0);
		//collector.closeLog();
		return ret;
	}

	public String getFilesPath() {
		return filesPath;
	}

	public void setFilesPath(String filesPath) {
		this.filesPath = filesPath;
	}
	public String getErrorMsg() {
		return errormsg;
	}

	public void setErrorMsg(String errormsg) {
		this.errormsg = errormsg;
	}
	public List getRepeatListData() {
		return repeatListData;
	}

	public void setRepeatListData(List repeatListData) {
		this.repeatListData = repeatListData;
	}
	
	
	
}
