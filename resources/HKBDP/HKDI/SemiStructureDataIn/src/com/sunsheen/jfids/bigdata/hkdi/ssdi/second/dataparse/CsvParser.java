package com.sunsheen.jfids.bigdata.hkdi.ssdi.second.dataparse;

import java.io.BufferedReader;
import java.io.Closeable;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;


public class CsvParser implements Parser {
	
public static void main(String[] args) throws Exception {
		
		CsvParser parser = new CsvParser();
		 List l = parser.getShema("G:/TESTcsv2.csv");
		 System.out.println(l);
	}

	@Override
	public List<Map<String, Object>> parse(String paths) {
		List<Map<String, Object>> retList = new ArrayList<>();
		Map<Integer, String> shema = new HashMap<>();
		File f = new File(paths);
		if (f.exists()) {
			try {
				CSVFormat formator = CSVFormat.DEFAULT;
				String encodeType = EncodeUtils.getEncode(paths, true);
				CSVParser parser = CSVParser.parse(f,
						Charset.forName(encodeType), formator);
				List<CSVRecord> records = parser.getRecords();
				boolean head = true;
				for (CSVRecord record : records) {
					if (head) {
						int count = 0;
						Iterator<String> it = record.iterator();
						while (it.hasNext()) {
							count++;
							shema.put(count, it.next());
						}
						System.out.println(shema.toString());
						head = false;
					} else {
						Map<String, Object> dataMap = new HashMap<>();
						int count = 0;
						Iterator<String> it = record.iterator();
						while (it.hasNext()) {
							count++;
							dataMap.put(shema.get(count), it.next());
						}
						retList.add(dataMap);
					}
				}
			} catch (Exception e) {
				// TODO 自动生成的 catch 块
				e.printStackTrace();
			}finally{
				f.delete();
			}
		}
		return retList;
	}

	/*
	 * @Override public List<Map<String, Object>> parse(String paths) {
	 * List<Map<String, Object>> retList = new ArrayList<>();
	 * Map<Integer,String> shema = new HashMap<>();
	 * 
	 * File f = new File(paths); if (f.exists()) { BufferedReader br = null; try
	 * { String encodeType = EncodeUtils.getEncode(paths, true); br = new
	 * BufferedReader(new InputStreamReader( new
	 * FileInputStream(f),encodeType)); String line = null; Map<String, Object>
	 * dataMap = null; if ((line = br.readLine()) != null) { String[] datas =
	 * line.split(","); for(int i=0;i<datas.length;i++){
	 * if(datas[i].trim().length()>0){ shema.put(i, datas[i]); } } } else {
	 * return retList; } while ((line = br.readLine()) != null) { String[] datas
	 * = line.split(","); dataMap = new HashMap<>(); for (int i = 0; i <
	 * datas.length; i++) { if(shema.containsKey(i)){ dataMap.put(shema.get(i),
	 * datas[i]); } } retList.add(dataMap); } } catch (Exception e) {
	 * e.printStackTrace(); } finally { closeIgnoreException(br); f.delete(); }
	 * 
	 * } return retList; }
	 */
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
		File f = new File(path);
		if (f.exists()) {
			try {
				CSVFormat formator = CSVFormat.DEFAULT;
				String encodeType = EncodeUtils.getEncode(path, true);
				System.out.println(encodeType);
				CSVParser parser = CSVParser.parse(new File(path),
						Charset.forName(encodeType), formator);
				List<CSVRecord> records = parser.getRecords();
				CSVRecord record = records.get(0);
				Iterator<String> it = record.iterator();
				while (it.hasNext()) {
					shema.add(it.next());
				}
			} catch (Exception e) {
				e.printStackTrace();
			}
		}
		return shema;
	}

}
