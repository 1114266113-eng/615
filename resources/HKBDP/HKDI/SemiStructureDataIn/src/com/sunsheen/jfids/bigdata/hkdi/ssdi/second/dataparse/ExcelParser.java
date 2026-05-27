package com.sunsheen.jfids.bigdata.hkdi.ssdi.second.dataparse;

import java.io.Closeable;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.poi.hssf.usermodel.HSSFCell;
import org.apache.poi.hssf.usermodel.HSSFDateUtil;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

public class ExcelParser implements Parser {
	
	 private SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss"); 


	public List<Map<String, Object>> parse(String source) {
		List<Map<String, Object>> retList = new ArrayList<>();
		Map<Integer, String> shema = new HashMap<>();
		File excel = new File(source);
		Workbook wb = null;
		FileInputStream fis = null;
		try {
			if (excel.isFile() && excel.exists()) { // 判断文件是否存在
				String[] split = excel.getName().split("\\."); // .是特殊字符，需要转义！！！！！
				// 根据文件后缀（xls/xlsx）进行判断
				if ("xls".equals(split[1])) {
					fis = new FileInputStream(excel); // 文件流对象
					wb = new HSSFWorkbook(fis);
				} else if ("xlsx".equals(split[1])) {
					wb = new XSSFWorkbook(excel);
				} else {
					System.out.println("文件类型错误!");
					return retList;
				}
				// 开始解析
				Sheet sheet = wb.getSheetAt(0); // 读取sheet 0
				int firstRowIndex = sheet.getFirstRowNum();
				int lastRowIndex = sheet.getLastRowNum();
				Map<String, Object> dataMap;
				boolean ischema = true;
				for (int rIndex = firstRowIndex; rIndex <= lastRowIndex; rIndex++) { // 遍历行
					Row row = sheet.getRow(rIndex);
					dataMap = new HashMap<>();
					if (row != null) {
						if (!ischema) {
							int firstCellIndex = row.getFirstCellNum();
							int lastCellIndex = row.getLastCellNum();
							for (int cIndex = firstCellIndex; cIndex < lastCellIndex; cIndex++) { // 遍历列
								Cell cell = row.getCell(cIndex);
								if (shema.containsKey(cIndex) && cell != null) {
									Object value;
									switch (cell.getCellType()) {
									  case HSSFCell.CELL_TYPE_NUMERIC: // 数字
								          //如果为时间格式的内容
								          if (HSSFDateUtil.isCellDateFormatted(cell)) {      
								             //注：format格式 yyyy-MM-dd hh:mm:ss 中小时为12小时制，若要24小时制，则把小h变为H即可，yyyy-MM-dd HH:mm:ss
								             value=sdf.format(HSSFDateUtil.getJavaDate(cell.
								             getNumericCellValue())).toString();                                 
								               break;
								           } else {
								               value = new DecimalFormat("0").format(cell.getNumericCellValue());
								           }
								          break;
								      case HSSFCell.CELL_TYPE_STRING: // 字符串
								          value = cell.getStringCellValue();
								          break;
								      case HSSFCell.CELL_TYPE_BOOLEAN: // Boolean
								          value = cell.getBooleanCellValue() + "";
								          break;
								      case HSSFCell.CELL_TYPE_FORMULA: // 公式
								          value = cell.getCellFormula() + "";
								          break;
								      case HSSFCell.CELL_TYPE_BLANK: // 空值
								          value = "";
								          break;
								      case HSSFCell.CELL_TYPE_ERROR: // 故障
								          value = "非法字符";
								          break;
								      default:
								          value = "未知类型";
								          break;
									}
									dataMap.put(shema.get(cIndex),
											value);
								}
							}
							retList.add(dataMap);
						} else {
							int firstCellIndex = row.getFirstCellNum();
							int lastCellIndex = row.getLastCellNum();
							for (int cIndex = firstCellIndex; cIndex < lastCellIndex; cIndex++) { // 遍历列
								Cell cell = row.getCell(cIndex);
								if (cell != null) {
									shema.put(cIndex, cell.toString());
								}
							}
							ischema = false;
						}

					}
				}

			} else {
				System.out.println("找不到指定的文件");
				return retList;
			}

		} catch (Exception e) {
			e.printStackTrace();
		} finally {
			closeIgnoreException(fis);
			closeIgnoreException(wb);
			excel.delete();
		}
		return retList;
	}

	private void closeIgnoreException(Closeable c) {
		if (c != null) {
			try {
				c.close();
			} catch (IOException e) {
				e.printStackTrace();
			}
		}
	}

	@Override
	public List<String> getShema(String path) {
		List<String> shema = new ArrayList<>();
		File excel = new File(path);
		Workbook wb = null;
		FileInputStream fis = null;
		try {
			if (excel.isFile() && excel.exists()) { // 判断文件是否存在
				String[] split = excel.getName().split("\\."); // .是特殊字符，需要转义！！！！！
				// 根据文件后缀（xls/xlsx）进行判断
				if ("xls".equals(split[1])) {
					fis = new FileInputStream(excel); // 文件流对象
					wb = new HSSFWorkbook(fis);
				} else if ("xlsx".equals(split[1])) {
					wb = new XSSFWorkbook(excel);
				} else {
					System.out.println("文件类型错误!");
					return null;
				}
				// 开始解析
				Sheet sheet = wb.getSheetAt(0); // 读取sheet 0
				int firstRowIndex = sheet.getFirstRowNum();
				Map<String, Object> dataMap;
				for (int rIndex = firstRowIndex; rIndex < firstRowIndex + 1; rIndex++) { // 遍历行
					Row row = sheet.getRow(rIndex);
					dataMap = new HashMap<>();
					if (row != null) {
						int firstCellIndex = row.getFirstCellNum();
						int lastCellIndex = row.getLastCellNum();
						for (int cIndex = firstCellIndex; cIndex < lastCellIndex; cIndex++) { // 遍历列
							Cell cell = row.getCell(cIndex);
							if (cell != null) {
								shema.add(cell.toString().toUpperCase());
							}
						}
					}
				}
			} else {
				System.out.println("找不到指定的文件");
				return null;
			}

		} catch (Exception e) {
			e.printStackTrace();
		} finally {
			closeIgnoreException(fis);
			closeIgnoreException(wb);
		}
		return shema;
	}
}
