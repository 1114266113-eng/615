package com.sunsheen.hkbp.di.manualdataacc.cfg;



import java.io.File;
import java.io.FileOutputStream;
import java.util.HashMap;
import java.util.Map;

import org.apache.poi.hssf.usermodel.HSSFCell;
import org.apache.poi.hssf.usermodel.HSSFCellStyle;
import org.apache.poi.hssf.usermodel.HSSFDataFormat;
import org.apache.poi.hssf.usermodel.HSSFDataFormatter;
import org.apache.poi.hssf.usermodel.HSSFFont;
import org.apache.poi.hssf.usermodel.HSSFSheet;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.hssf.util.HSSFColor;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.remoting.WebRemote;

import com.sunsheen.hearken.common.config.ReadConfig;

/**
 * 创建excel模版文件
 * @author Administrator
 *
 */


@Name("com.sunsheen.hkbp.di.manualdataacc.cfg.CreateExcel")
public class CreateExcel {
	@WebRemote
	public Map<String,Object> create(Map<String,Object> map){
		Map<String,Object> retMap=new HashMap<String, Object>();
		System.out.println("进入create");
		try {
			//String path=Configs.get("FielUpLoadPath.manload");---修改获取配置文件参数的方式
			String path= ReadConfig.getConfig("FielUpLoadPath.manload");
			String dir=path.substring(0,path.lastIndexOf("/"));
			String fileName=path.substring(path.lastIndexOf("/")+1);
			File filedir=new File(dir);
			if(!filedir.exists()&&!filedir.isDirectory()){
				filedir.mkdirs();
			}
			File file=new File(dir+"/"+fileName);
			if(file.exists()&&file.isFile()){
				file.delete();
			}else{
				file.createNewFile();
			}
			FileOutputStream out=new FileOutputStream(file);
			HSSFWorkbook workBook=new HSSFWorkbook();
			HSSFCellStyle style = workBook.createCellStyle(); 
			//设置excel样式
	        style.setFillForegroundColor(HSSFColor.SKY_BLUE.index);  
	        style.setFillPattern(HSSFCellStyle.SOLID_FOREGROUND);  
	        style.setBorderBottom(HSSFCellStyle.BORDER_THIN);  
	        style.setBorderLeft(HSSFCellStyle.BORDER_THIN);  
	        style.setBorderRight(HSSFCellStyle.BORDER_THIN);  
	        style.setBorderTop(HSSFCellStyle.BORDER_THIN);  
	        style.setAlignment(HSSFCellStyle.ALIGN_CENTER);
			HSSFSheet sheet=workBook.createSheet("sheet0");
	        HSSFFont font = workBook.createFont();  
	        font.setColor(HSSFColor.VIOLET.index);  
	        font.setFontHeightInPoints((short) 12);  
	        font.setBoldweight(HSSFFont.BOLDWEIGHT_BOLD);  
	        // 把字体应用到当前的样式  
	        style.setFont(font); 
			Row row=sheet.createRow(0);
			int i=0;
			for(String key:map.keySet()){
				Cell cell=row.createCell(i);
				
				HSSFDataFormat format = workBook.createDataFormat();
				HSSFCellStyle style2 = workBook.createCellStyle(); 
				style2.setDataFormat(format.getFormat("@"));
				sheet.setDefaultColumnStyle(i, style2);
				cell.setCellType(HSSFCell.CELL_TYPE_STRING);
				
				cell.setCellStyle(style);
				cell.setCellValue(map.get(key).toString());
				i++;
			}
			workBook.write(out);
			out.close();
		} catch (Exception e) {
			retMap.put("retCode", 0);
			e.printStackTrace();
			return retMap;
		}
		retMap.put("retCode", 1);
		return retMap;
	}
	@WebRemote
	public void delFile(){
		//File file=new File(Configs.get("FielUpLoadPath.manload"));---修改获取配置文件参数的方式
		File file=new File(ReadConfig.getConfig("FielUpLoadPath.manload"));
		if(file.exists()){
			//file.delete();
		}
	}
}
