package com.sunsheen.jfids.common.commonexcel.tools;

import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import org.apache.poi.xssf.usermodel.XSSFCell;
import org.apache.poi.xssf.usermodel.XSSFRow;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import com.sunsheen.jfids.common.commonexcel.beens.ExcelParamBean;

public class ExcelTools {
	private XSSFWorkbook work = null;
	
	public void getOSByExcelModel(InputStream is,OutputStream os,Map params) throws Exception{
		replaceParams(getMParams(is),params,os);
	}
	
	
	/**
	 * ��ȡģ���ļ������еĲ����б�
	 * @param is
	 * @return
	 * @throws Exception
	 */
	public List<ExcelParamBean> getMParams(InputStream is) throws Exception{
		work = new XSSFWorkbook(is);  
		// �õ�excel�ĵ�0�ű�  
		XSSFSheet sheet = work.getSheetAt(0); 

		Iterator rows = sheet.rowIterator();  
		//����ѭ�������б����õ�
		List<ExcelParamBean> params = new ArrayList<ExcelParamBean>();
		while(rows.hasNext()){  
        	XSSFRow row = (XSSFRow) rows.next();  
        	if(row!=null){  
            	int num = row.getLastCellNum();  
            	for(int i=0;i<num;i++){  
            		XSSFCell cell=  row.getCell(i);  
                	if(cell!=null){  
                		cell.setCellType(XSSFCell.CELL_TYPE_STRING);  
                	}  
                	if(cell==null || cell.getStringCellValue()==null){  
                    	continue;  
                	}  
                	String value= cell.getStringCellValue();
                	if(!"".equals(value)){  
                		if(value.contains("$$m")||value.contains("$$l")){
                			String[] paString = value.split(",");
                			int rowNum = 0;
                			int cellNum = 0;
                			String style = paString[0].substring(2, 3);
                			String paramName = paString[1];
                			if(paString.length>2){
                				rowNum = Integer.parseInt(paString[2]);
                				cellNum = Integer.parseInt(paString[3]);
                			}
                			ExcelParamBean epb = new ExcelParamBean(paramName,row.getRowNum(),rowNum,cell.getColumnIndex(),cellNum,style);
                			params.add(epb);
                		}
                
                	} 

            	}  
        	}  
        }
		return params;
	}
	
	public void replaceParams(List<ExcelParamBean> params,Map param,OutputStream os) throws Exception{
		XSSFSheet sheet = work.getSheetAt(0); 
		for (ExcelParamBean excelParamBean : params) {
        	int row = excelParamBean.getRow();
        	int cell = excelParamBean.getCell();
        	String paramName = excelParamBean.getParamName();
        	String style = excelParamBean.getStyle();
        	//���ж�����
        	if(style.equals("l")){
        		//˫��ѭ����ֵ
        		int rowNum = excelParamBean.getRowNum();
        		
        		int cellNum = excelParamBean.getCellNum();
        		if(rowNum == 0){
        			List dataList = (List)param.get(paramName);
        			if(dataList == null){
        				continue;
        			}
					for (int j = 0; j < dataList.size(); j++) {
						int k = 0;
						for (int i = cell; i <cell+cellNum; i++) {
							XSSFRow row1 = sheet.getRow(row+j);
							if(row1 == null){
								row1 = sheet.createRow(row+j);
			        		}
			        		XSSFCell cell1 = row1.getCell(cell+k);
			        		if(cell1==null){
			        			cell1 = row1.createCell(cell+k);
			        		}
			        		List rowData = (List)(dataList.get(j));
			        		//---2018-12-23  判断是否为空
			        		if(rowData == null || rowData.get(k)==null){
			        			cell1.setCellValue("");
			        		}else{
			        			cell1.setCellValue(rowData.get(k).toString());
			        		}
			        		k++;
						}
					}
        		}
        	}else if(style.equals("m")){
        		//��ȡ����
        		XSSFRow row1 = sheet.getRow(row);
        		XSSFCell cell1 = row1.getCell(cell);
        		if (param.get(paramName) == null) {
					continue;
				}
        		cell1.setCellValue(param.get(paramName).toString());
        	}else{
        		throw new Exception("Excel模版参数有误！");
        	}
			
		}
		//OutputStream oo = new FileOutputStream("D://acx.xlsx");
		//work.write(oo);
		work.write(os);
	}
}
