package com.sunsheen.hearken.commonword;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.commons.lang.StringUtils;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableCell;
import org.apache.poi.xwpf.usermodel.XWPFTableRow;

public class WordDocumentImpl07 implements IWordDocument {
	private XWPFDocument doc = null;
	private InputStream is = null;
	private OutputStream os = null;
	@Override
	public void start(String filePath) {
		try {
			is = new FileInputStream(filePath);
			doc = new XWPFDocument(is);
		} catch (Exception e) {
			e.printStackTrace();
		}
	}

	@Override
	public void replaceAll(Map<String, Object> params) {
		/*替换段落内容*/
		Iterator<XWPFParagraph> iterator = doc.getParagraphsIterator();  
	    XWPFParagraph para;  
	    while (iterator.hasNext()) {
	    	para = iterator.next();
	    	this.replaceInPara(para, params);  
	    }
	    /*替换表格内容*/
	    Iterator<XWPFTable> iteratorTable = doc.getTablesIterator();
		XWPFTable table;
		List<XWPFTableRow> rows;
		List<XWPFTableCell> cells;
		List<XWPFParagraph> paras;
		while (iteratorTable.hasNext()) {
			table = iteratorTable.next();
			rows = table.getRows();
			for (XWPFTableRow row : rows) {
				cells = row.getTableCells();
				for (XWPFTableCell cell : cells) {
					paras = cell.getParagraphs();
					for (XWPFParagraph cellPara : paras) {
						this.replaceInPara(cellPara, params);
					}
				}
			}
		}
	}

	private void replaceInPara(XWPFParagraph para, Map<String, Object> params) {
		int length = para.getRuns().size();
		if (length > 0) {
			String text = StringUtils.join(para.getRuns().toArray());
			for (String key : params.keySet()) {
				String replaceKey = "${"+key+"}";//$是正则表达式中的特殊符号
				//System.out.println(text+","+replaceKey+","+text.contains(replaceKey));
				if (!text.contains(replaceKey)) {
					continue;
				} else {
					String value = params.get(key).toString();
					String escaped = Pattern.quote(replaceKey);//处理特殊字符，如$，replaceAll使用了正则表达式进行替换，故需对正则表达式元符进行处理
					text=text.replaceAll(escaped, value);
					for (int i = (length -1); i >= 0; i--) {
						para.removeRun(i);
					}
					XWPFRun newRun = para.insertNewRun(0);
					newRun.setText(text);
				} 
			}
		}
		/* 此种方法，容易出现将待替换文件，划分成好几个XWPFRun
		 * List<XWPFRun> runs;
		Matcher matcher;
		if (this.matcher(para.getParagraphText()).find()) {
			runs = para.getRuns();
			for (int i = 0; i < runs.size(); i++) {
				XWPFRun run = runs.get(i);
				String runText = run.toString();
				System.out.println(runText);
				matcher = this.matcher(runText);
				if (matcher.find()) {
					String key = runText.substring(2, runText.length()-1);
					runText = params.get(key).toString();
					para.removeRun(i);
					para.insertNewRun(i).setText(runText);
				}
			}
		}*/
	}

	@Override
	public void writeTable(int tableIndex, List<String[]> params) {
		List<XWPFTable> tableList = doc.getTables();
		XWPFTable table = tableList.get(tableIndex);
		
        for (int i = 0; i < params.size(); i++) {
        	String[] param = params.get(i);
        	XWPFTableRow crtRow = table.createRow();
            List<XWPFTableCell> cells = crtRow.getTableCells();
            for (int j = 0; j < cells.size(); j++) {
            	cells.get(j).removeParagraph(0);
                cells.get(j).setText(param[j]);
            }
        }
	}

	@Override
	public void finish(String filePath) {
		String path = filePath.substring(0, filePath.lastIndexOf(File.separator));
		System.out.println("存储路径："+path);
		try {
			File file = new File(path);
			if (!file.exists()) {
				file.mkdirs();
			}
			os = new FileOutputStream(filePath);
			doc.write(os);
		} catch (Exception e) {
			e.printStackTrace();
		}
		this.closeStream(is);
		this.closeStream(os);
	}

	/**
	 * 正则匹配字符串
	 * @param str
	 * @return
	 */
	private Matcher matcher(String str) {
		Pattern pattern = Pattern.compile("\\$\\{(.+?)\\}", Pattern.CASE_INSENSITIVE);
		Matcher matcher = pattern.matcher(str);
		return matcher;
	}
	/**
	 * 关闭输入流
	 * @param is
	 */
	private void closeStream(InputStream is) {
		if (is != null) {
			try {
				System.out.println("关了输入流");
				is.close();
			} catch (IOException e) {
				e.printStackTrace();
			}
		}
	}

	/**
	 * 关闭输出流
	 * @param os
	 */
	private void closeStream(OutputStream os) {
		if (os != null) {
			try {
				os.close();
			} catch (IOException e) {
				e.printStackTrace();
			}
		}
	}
}
