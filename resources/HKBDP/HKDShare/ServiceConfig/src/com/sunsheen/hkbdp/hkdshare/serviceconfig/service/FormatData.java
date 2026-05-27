package com.sunsheen.hkbdp.hkdshare.serviceconfig.service;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Date;

import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.FileStatus;
import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.io.IOUtils;

import com.sunsheen.jfids.bigplus.common.unit.SizeUnit;

public class FormatData {
	public static String formatData(Long size, int count) {
		String sizeStr;
		double dsize;
		if (size <= 0L) {
			sizeStr = size.toString();
		} else if (size < SizeUnit.KB.value()) {
			BigDecimal bd = new BigDecimal((double) size
					/ (double) SizeUnit.B.value());
			dsize = bd.setScale(count, BigDecimal.ROUND_HALF_UP).doubleValue();
			sizeStr = dsize + "B";
		} else if (size < SizeUnit.MB.value()) {
			BigDecimal bd = new BigDecimal((double) size
					/ (double) SizeUnit.KB.value());
			dsize = bd.setScale(count, BigDecimal.ROUND_HALF_UP).doubleValue();
			sizeStr = dsize + "KB";
		} else if (size < SizeUnit.GB.value()) {
			BigDecimal bd = new BigDecimal((double) size
					/ (double) SizeUnit.MB.value());
			dsize = bd.setScale(count, BigDecimal.ROUND_HALF_UP).doubleValue();
			sizeStr = dsize + "MB";
		} else if (size < SizeUnit.TB.value()) {
			BigDecimal bd = new BigDecimal((double) size
					/ (double) SizeUnit.GB.value());
			dsize = bd.setScale(count, BigDecimal.ROUND_HALF_UP).doubleValue();
			sizeStr = dsize + "GB";
		} else {
			BigDecimal bd = new BigDecimal((double) size
					/ (double) SizeUnit.TB.value());
			dsize = bd.setScale(count, BigDecimal.ROUND_HALF_UP).doubleValue();
			sizeStr = dsize + "TB";
		}
		return sizeStr;
	}
	public static String switchTime(String time){
		Long second = Long.parseLong(time);
		time = "";
		if (second > 84600){
			time = (int)(second / 84600) + "天";
			second = second % 84600;
		}
		if (second > 3600){
			time = time + (int)(second / 3600) + "小时";
			second = second % 3600;
		}
		if (second > 60){
			time = time + (int)(second / 60) + "分";
			second = second % 60;
		}
		if (second < 60){
			time = time + second + "秒";
		}
		return time;
	}
	public static String getWeek(String eWeek){
		String cWeek = "";
		if (eWeek.contains("Mon")){
			cWeek = "星期一";
		} else if (eWeek.contains("Tue")){
			cWeek = "星期二";
		} else if (eWeek.contains("Wed")){
			cWeek = "星期三";
		} else if (eWeek.contains("Thur")){
			cWeek = "星期四";
		} else if (eWeek.contains("Fri")){
			cWeek = "星期五";
		} else if (eWeek.contains("Sat")){
			cWeek = "星期六";
		} else if (eWeek.contains("Su")){
			cWeek = "星期日";
		}
		return cWeek;
	}
	public static String getMonth(String eMonth){
		String cMonth = "";
		if (eMonth.contains("Jan")){
			cMonth = "01";
		} else if (eMonth.contains("Feb")){
			cMonth = "02";
		} else if (eMonth.contains("Mar")){
			cMonth = "03";
		} else if (eMonth.contains("Apr")){
			cMonth = "04";
		} else if (eMonth.contains("May")){
			cMonth = "05";
		} else if (eMonth.contains("Jun")){
			cMonth = "06";
		} else if (eMonth.contains("Jul")){
			cMonth = "07";
		} else if (eMonth.contains("Aug")){
			cMonth = "08";
		} else if (eMonth.contains("Sept")){
			cMonth = "09";
		} else if (eMonth.contains("Oct")){
			cMonth = "10";
		} else if (eMonth.contains("Nov")){
			cMonth = "11";
		} else if (eMonth.contains("Dec")){
			cMonth = "12";
		}
		return cMonth;
	}
	public static String percentage(long dividend, long divisor) {
		double percent = 0;
		if (divisor == 0) {
			System.out.println("除数为0！");
		} else {
			BigDecimal bd = new BigDecimal((double) dividend / (double) divisor);
			percent = bd.setScale(4, BigDecimal.ROUND_HALF_UP).doubleValue();
		}
		return percent * 100 + "%";
	}

	public static String formatdate(String date) {
		SimpleDateFormat df = new SimpleDateFormat("yyyy/MM/dd HH:mm:ss");// 设置日期格式
		date = df.format(date);// new Date()为获取当前系统时间
		return date;
	}
	public static void main(String[] args) {
		Date data = new Date();
		String resultMedium = DateFormat.getDateInstance(DateFormat.MEDIUM).format(data);
		System.out.println(resultMedium);
	}
	public static String formatdate(Long date) {
		SimpleDateFormat df = new SimpleDateFormat("yyyy/MM/dd HH:mm:ss");// 设置日期格式
		String sdate = df.format(date);// new Date()为获取当前系统时间
		return sdate;
	}

	public static String getFileName(String pathName) {
		String filename;
		int len = pathName.length();
		int count = 0;
		for (int i = 0; i < len; i++) {
			if (pathName.substring(i, i + 1).equals("/")) {
				count = i;
			}
		}
		filename = pathName.substring(count + 1, len);
		return filename;
	}
	public static String getFilePath(String pathName){
		String filePath;
		int len = pathName.length();
		int count = 0;
		int i;
		for(i = 0; i < len; i ++){
			if (pathName.substring(i, i + 1).equals("/")) {
				count++;
				if(count == 3){
					break;
				}
			}
		}
		filePath = pathName.substring(i + 1, pathName.length());
		return filePath;
	}
	public static void uploadFile(String src, String dst) throws IOException {
		Configuration conf = new Configuration();
		FileSystem fs = FileSystem.get(conf);
		Path srcPath = new Path(src); // 原路径
		Path dstPath = new Path(dst); // 目标路径
		// 调用文件系统的文件复制函数,前面参数是指是否删除原文件，true为删除，默认为false
		fs.copyFromLocalFile(false, srcPath, dstPath);

		// 打印文件路径
		System.out.println("Upload to " + conf.get("fs.default.name"));
		System.out.println("------------list files------------" + "\n");
		FileStatus[] fileStatus = fs.listStatus(dstPath);
		for (FileStatus file : fileStatus) {
			System.out.println(file.getPath());
		}
		fs.close();
	}

	public static void readFile(String filePath) throws IOException {
		Configuration conf = new Configuration();
		FileSystem fs = FileSystem.get(conf);
		Path srcPath = new Path(filePath);
		InputStream in = null;
		try {
			in = fs.open(srcPath);
			IOUtils.copyBytes(in, System.out, 4096, false); // 复制到标准输出流
		} finally {
			IOUtils.closeStream(in);
		}
	}
}
