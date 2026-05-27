package com.sunsheen.jfids.bigdata.ssdi.second.further;

import java.util.List;

import com.sunsheen.jfids.bigdata.hkdi.ssdi.second.dataparse.CsvParser;
import com.sunsheen.jfids.bigdata.hkdi.ssdi.second.dataparse.ExcelParser;
import com.sunsheen.jfids.bigdata.hkdi.ssdi.second.dataparse.Parser;
import com.sunsheen.jfids.bigdata.hkdi.ssdi.second.dataparse.XmlParser;

public class FileShemaParse {
	
	public static List<String> getSchema(String path,String inway){
		Parser parser = null;
		switch (inway) {
		case "1":
			parser = new ExcelParser();
			break;
		case "2":
			parser = new CsvParser();
			break;
		case "3":
			parser = new XmlParser();
			break;
		}
		return parser.getShema(path);
	}

}
