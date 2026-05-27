package com.sunsheen.hkbdp.hkdshare.servicetest.webservice.call;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern; 

import org.jboss.seam.contexts.TestLifecycle;

import com.sunsheen.jfids.system.init.SystemInit;

import net.sf.json.JSONArray;
public class FSLTest {

	public static void main(String[] args) {
		// TODO 自动生成的方法存根
		TestLifecycle.beginTest(SystemInit.getServletContext(),new HashMap());
		String x = "[{A:11,12},{B:(10,12];B2:11},{C:100,200}]";
		Map<String,Object> map1 = new LinkedHashMap<String,Object>();
		map1.put("dd", "dd");
		map1.put("dd2", "dd2");
		map1.put("dd3", "dd3");
//		System.out.println(replaceStringP(x,"aa", ""));
//		String[] temp =x.split("}");
//		for(int i = 0 ; i < temp.length ; i++){
//			if(i != temp.length-1){
//				System.out.println(temp[i].substring(2));
//			}
//		}
		System.out.println("===="+map1);
	}
	public static String replaceStringP(String source, String oldstring,   
			   String newstring){   
			Matcher m = Pattern.compile(oldstring, Pattern.CASE_INSENSITIVE).matcher(source);   
			String result=m.replaceAll(newstring); 
			return result; 
			}   
	public void exec3(Connection conn){   
		  try {   
		   conn.setAutoCommit(false);   
		   Long beginTime = System.currentTimeMillis();   
		   //构造预处理statement  
		   PreparedStatement pst = conn.prepareStatement("insert into t1(id) values (?)");   
		   //1万次循环  
		   for(int i=1;i<=100000;i++){      
		    pst.setInt(1, i);   
		    pst.addBatch();   
		    //每1000次提交一次  
		    if(i%1000==0 || i==10000){//可以设置不同的大小；如50，100，500，1000等等   
		     pst.executeBatch();   
		     conn.commit();   
		     pst.clearBatch();   
		    }   
		   }  
		   Long endTime = System.currentTimeMillis();   
		   System.out.println("pst+batch："+(endTime-beginTime)/1000+"秒");   
		   pst.close();   
		   conn.close();   
		  } catch (SQLException e) {   
		   e.printStackTrace();   
		  }   
		}   
}
