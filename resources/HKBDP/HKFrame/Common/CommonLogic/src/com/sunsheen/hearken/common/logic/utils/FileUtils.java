package com.sunsheen.hearken.common.logic.utils;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStreamWriter;
import java.io.PushbackInputStream;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.openxml4j.exceptions.InvalidFormatException;
import org.apache.poi.openxml4j.opc.OPCPackage;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;

import com.sunsheen.jfids.system.config.Configs;
import com.sunsheen.jfids.util.Debug;

public class FileUtils {

	private Workbook workbook = null;
	private FileInputStream ins = null;
	private File retFile = null;

	public FileUtils() {

	}

	public FileUtils(String fileName) throws InvalidFormatException,
			FileNotFoundException, IOException {
		this.retFile = new File(fileName);
		this.ins = new FileInputStream(fileName);
		this.workbook = getWorkbook(ins);
	}

	/**
	 * 关闭文件流
	 * 
	 * @return
	 */
	public boolean close() {
		boolean ret = false;
		try {
			this.ins.close();
			ret = true;
		} catch (IOException e) {
			e.printStackTrace();
		}
		return ret;
	}

	/**
	 * 写Excel行数据
	 * 
	 * @param row
	 *            行号
	 * @param data
	 *            数据（其中包含列号）
	 */
	public void writeExRow(int row, Row rowObj) {
		Sheet excelSheet = workbook.getSheetAt(0);
		/*Row rowE = excelSheet.createRow(row);
		Cell cell = null;
		for (String key : data.keySet()) {
			cell = rowE.createCell(Integer.valueOf(key));
			cell.setCellValue(null != data.get(key) ? data.get(key).toString() : "");
		}*/
		Row rowN = excelSheet.createRow(row);
		for(Iterator cellIt = rowObj.cellIterator(); cellIt.hasNext();) {
			Cell tmpCell = (Cell)cellIt.next();
			Cell newCell = rowN.createCell(tmpCell.getColumnIndex());
			copyCell(tmpCell, newCell, true);
		}
	}
	/**
	 * 复制单元格
	 * @param wb
	 * @param srcCell
	 * @param distCell
	 * @param copyValueFlag
	 */
	public void copyCell(Cell srcCell, Cell distCell, boolean copyValueFlag) {  
        CellStyle newstyle=workbook.createCellStyle();  
        copyCellStyle(srcCell.getCellStyle(), newstyle);  
        //distCell.setEncoding(srcCell.getEncoding());  
        //样式  
        distCell.setCellStyle(newstyle);  
        //评论  
        if (srcCell.getCellComment() != null) {  
            distCell.setCellComment(srcCell.getCellComment());  
        }  
        // 不同数据类型处理  
        int srcCellType = srcCell.getCellType();  
        distCell.setCellType(srcCellType);  
        if (copyValueFlag) {  
            if (srcCellType == Cell.CELL_TYPE_NUMERIC) {  
                if (DateUtil.isCellDateFormatted(srcCell)) {  
                    distCell.setCellValue(srcCell.getDateCellValue());  
                } else {  
                    distCell.setCellValue(srcCell.getNumericCellValue());  
                }  
            } else if (srcCellType == Cell.CELL_TYPE_STRING) {  
                distCell.setCellValue(srcCell.getStringCellValue());  
            } else if (srcCellType == Cell.CELL_TYPE_BLANK) {  
                // nothing21  
            } else if (srcCellType == Cell.CELL_TYPE_BOOLEAN) {  
                distCell.setCellValue(srcCell.getBooleanCellValue());  
            } else if (srcCellType == Cell.CELL_TYPE_ERROR) {  
                distCell.setCellErrorValue(srcCell.getErrorCellValue());  
            } else if (srcCellType == Cell.CELL_TYPE_FORMULA) {  
                distCell.setCellFormula(srcCell.getCellFormula());  
            } else { // nothing29  
            }  
        }  
    } 
	/** 
     * 复制一个单元格样式到目的单元格样式 
     * @param fromStyle 
     * @param toStyle 
     */  
    public static void copyCellStyle(CellStyle fromStyle,  CellStyle toStyle) {
    	
        toStyle.setAlignment(fromStyle.getAlignment());
        //边框和边框颜色 
        toStyle.setBorderBottom(fromStyle.getBorderBottom());  
        toStyle.setBorderLeft(fromStyle.getBorderLeft());  
        toStyle.setBorderRight(fromStyle.getBorderRight());  
        toStyle.setBorderTop(fromStyle.getBorderTop());  
        toStyle.setTopBorderColor(fromStyle.getTopBorderColor());  
        toStyle.setBottomBorderColor(fromStyle.getBottomBorderColor());  
        toStyle.setRightBorderColor(fromStyle.getRightBorderColor());  
        toStyle.setLeftBorderColor(fromStyle.getLeftBorderColor());  
          
        //背景和前景  
        toStyle.setFillBackgroundColor(fromStyle.getFillBackgroundColor());  
        toStyle.setFillForegroundColor(fromStyle.getFillForegroundColor());  
          
        toStyle.setDataFormat(fromStyle.getDataFormat());  
        toStyle.setFillPattern(fromStyle.getFillPattern());  
//      toStyle.setFont(fromStyle.getFont(null));  
        toStyle.setHidden(fromStyle.getHidden());  
        toStyle.setIndention(fromStyle.getIndention());//首行缩进  
        toStyle.setLocked(fromStyle.getLocked());  
        toStyle.setRotation(fromStyle.getRotation());//旋转  
        toStyle.setVerticalAlignment(fromStyle.getVerticalAlignment());  
        toStyle.setWrapText(fromStyle.getWrapText());  
          
    }  
	/**
	 * 获得Excel工作表
	 * 
	 * @param stream
	 * @return
	 * @throws IOException
	 * @throws InvalidFormatException
	 */
	private Workbook getWorkbook(InputStream stream) throws IOException,
			InvalidFormatException {
		if (!stream.markSupported()) {
			stream = new PushbackInputStream(stream, 8);
		}
		// xls格式
		if (org.apache.poi.poifs.filesystem.POIFSFileSystem
				.hasPOIFSHeader(stream)) {
			return new org.apache.poi.hssf.usermodel.HSSFWorkbook(stream);
		}
		// xlsx格式
		if (org.apache.poi.POIXMLDocument.hasOOXMLHeader(stream)) {
			return new org.apache.poi.xssf.usermodel.XSSFWorkbook(
					OPCPackage.open(stream));
			// return new XSSFWorkbook(stream);
		}
		return null;
	}

	/**
	 * 创建错误数据Excel文件，用于写错误数据
	 * 
	 * @param dir
	 * @param fileName
	 * @return
	 */
	public static boolean createExcFile(String dir, String fileName) {
		File f = new File(dir);
		if (!f.exists()) {
			f.mkdirs();
		}

		// 创建Excel的工作书册 Workbook,对应到一个excel文档
		HSSFWorkbook wb = new HSSFWorkbook();

		// 创建Excel的工作sheet,对应到一个excel文档的tab
		wb.createSheet();
		FileOutputStream os;
		try {
			os = new FileOutputStream(dir + File.separator + fileName);
			try {
				wb.write(os);
			} catch (Exception e) {
				e.printStackTrace();
			} finally {
				if (os != null) {
					try {
						os.close();
					} catch (Exception e) {
						e.printStackTrace();
					}
				} 
			}
		} catch (FileNotFoundException e1) {
			e1.printStackTrace();
		} catch (IOException e) {
			e.printStackTrace();
		}

		File file = new File(dir + File.separator + fileName);
		if (!file.exists()) {
			try {
				file.createNewFile();
			} catch (IOException e) {
				e.printStackTrace();
			}
		}
		return file.exists();
	}

	/**
	 * 保存错误数据
	 * 
	 * @param dir
	 * @param fileName
	 * @return
	 */
	public boolean saveExcFile(String dir, String fileName) {
		File f = new File(dir);
		if (!f.exists()) {
			f.mkdirs();
		}

		// 创建Excel的工作书册 Workbook,对应到一个excel文档
		Workbook wb = this.workbook;

		// 创建Excel的工作sheet,对应到一个excel文档的tab
	
		FileOutputStream os;
		try {
			os = new FileOutputStream(dir + File.separator + fileName);
			try {
				wb.write(os);
			} catch (Exception e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			} finally {
				if(os != null) {
					try {
						os.close();
					} catch (Exception e) {
						// TODO Auto-generated catch block
						e.printStackTrace();
					}
				}
			}
		} catch (FileNotFoundException e1) {
			e1.printStackTrace();
		} catch (IOException e) {
			e.printStackTrace();
		}
		return false;
	}

	public static String WriteErrorLog(List<Object> list, String configID) {
		String rootPath = Configs.get(configID);
		File file = new File(rootPath);
		if (!file.exists()) {
			file.mkdirs();
		}
		System.out.println("错误文件保存路径：" + rootPath);
		Map map = new HashMap();
		String name = "errorlog"
				+ new java.text.SimpleDateFormat("yyyyMMddHHmmss")
						.format(new Date()) + ".txt";
		try {
			File filename = new File(rootPath + "\\" + name);
			Debug.info(filename);
			if (!filename.exists()) {
				filename.createNewFile();
			}
			OutputStreamWriter write = new OutputStreamWriter(
					new FileOutputStream(filename), "gbk");
			BufferedWriter writer = new BufferedWriter(write);
			try {
				writer.write("时间："
						+ new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss")
								.format(new Date()) + "\r\n");
				for (int i = 0; i < list.size(); i++) {
					writer.write((i + 1) + "、 " + list.get(i) + "\r\n");
				}
			} catch (IOException e1) {
				e1.printStackTrace();
			} finally {
				if (writer != null) {
					try {
						writer.close();
					} catch (IOException e2) {
						e2.printStackTrace();
					}
				}
			}
		} catch (Exception e) {
			e.printStackTrace();
		}
		return name;
	}

}
