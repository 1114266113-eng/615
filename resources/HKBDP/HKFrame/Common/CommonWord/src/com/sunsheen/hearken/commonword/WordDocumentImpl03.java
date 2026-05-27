package com.sunsheen.hearken.commonword;

import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.List;
import java.util.Map;
import org.apache.poi.hwpf.HWPFDocument;
import org.apache.poi.hwpf.usermodel.Range;

public class WordDocumentImpl03 implements IWordDocument {
	private HWPFDocument doc = null;
	private InputStream is = null;
	private OutputStream os = null;
	@Override
	public void start(String filePath) {
		try {
			is = new FileInputStream(filePath);
			doc = new HWPFDocument(is);
		} catch (Exception e) {
			e.printStackTrace();
		}
	}

	@Override
	public void replaceAll(Map<String, Object> params) {
		Range range = doc.getRange();
		for (String key : params.keySet()) {
			String replaceKey = "${"+key+"}";
			range.replaceText(replaceKey, params.get(key).toString());
		}
	}


	@Override
	public void writeTable(int tableIndex, List<String[]> params) {
		// TODO 自动生成的方法存根
		
	}

	@Override
	public void finish(String filePath) {
		try {
			os = new FileOutputStream(filePath);
			doc.write(os);
		} catch (Exception e) {
			e.printStackTrace();
		}
		this.closeStream(os);
		this.closeStream(is);
	}
	/**
	 * 关闭输入流
	 * @param is
	 */
	private void closeStream(InputStream is) {
		if (is != null) {
			try {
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
