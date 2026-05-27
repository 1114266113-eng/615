package com.sunsheen.hearken.commonword;

import java.io.FileInputStream;
import java.io.InputStream;
import java.util.List;
import java.util.Map;
public class WordUtil {

	private IWordDocument doc = null;
	
	public WordUtil(String templatePath) {
		String suffix = templatePath.substring(templatePath.lastIndexOf("."));
		System.out.println(suffix);
		try {
			if (".doc".equals(suffix)) {
				System.out.println("03");
				doc = new WordDocumentImpl03();
				doc.start(templatePath);
			} else if (".docx".equals(suffix)) {
				System.out.println("07");
				InputStream is = new FileInputStream(templatePath);
				doc = new WordDocumentImpl07();
				doc.start(templatePath);
			} else {
				System.out.println("模板文件不是标准的word文件！");
			}
		} catch (Exception e) {
			e.printStackTrace();
		}
	}
	
	public void replaceAll(Map<String, Object> params) {
		doc.replaceAll(params);
	}
	public void writeTable(int tableIndex, List<String[]> params) {
		doc.writeTable(tableIndex, params);
	}
	public void finish(String filePath) {
		doc.finish(filePath);
	}
}
