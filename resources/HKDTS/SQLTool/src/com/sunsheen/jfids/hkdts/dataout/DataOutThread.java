package com.sunsheen.jfids.hkdts.dataout;

import java.io.File;
import java.util.ArrayList;

import com.sunsheen.jfids.system.config.Configs;

/**
 * 定时删除文件
 * @author 51052
 *
 */
public class DataOutThread extends Thread{
	public void run() {
		while (true) {
			try {
				Thread.sleep(Long.parseLong(Configs.get("DataOut.deleteChickTimes").toString()));
				deleteFile(getFileList());
			} catch (InterruptedException e) {
				e.printStackTrace();
			}  
		}
	}
	
	/**
	 * 删除文件
	 * @param fileList
	 */
	public void deleteFile(ArrayList<String> fileList){
		if(fileList==null){
			System.out.println("[DataOut-数据导出] 没有需要删除的临时文件！");
			return;
		}
		if(fileList.size()==0){
			System.out.println("[DataOut-数据导出] 没有需要删除的临时文件！");
			return;
		}
		//循环删除文件
		for (String fileName : fileList) {
			File file = new File(fileName);
			if(file.exists() && file.isFile()){//若文件存在
				if(file.delete()){
					System.out.println("[DataOut-数据导出] 删除数据文件："+fileName+"成功！");
				}else{
					System.out.println("[DataOut-数据导出] 删除数据文件："+fileName+"失败！");
				}
			}else{
				System.out.println("[DataOut-数据导出] 删除数据文件："+fileName+"失败！文件不存在！");
			}
		}
	}
	
	public ArrayList<String> getFileList(){
		ArrayList<String> files = new ArrayList<String>();
		File file = new File(Configs.get("DataOut.csvPath"));
	    File[] tempList = file.listFiles();
	    if(tempList == null){//文件路径不存在
	    	System.out.println("[DataOut-数据导出] 文件路径："+Configs.get("DataOut.csvPath")+"不存在！请检查！");
	    	return null;
	    }
	    //获取当前系统时间
	    
	    for (int i = 0; i < tempList.length; i++) {
	        if (tempList[i].isFile()&&tempList[i].toString().length()>20) {
	        	//比较文件时间
	        	//获取文件时间
	        	//两个long值相减，取绝对值
	        	long times = Math.abs(System.currentTimeMillis()-tempList[i].lastModified());
	        	if(times>=Long.parseLong(Configs.get("DataOut.deleteFlagTime").toString())){//时间相差数大于阀值，应删除！
	        		files.add(tempList[i].toString());
	        	}
	        }
	    }
	    return files;
	}
}
