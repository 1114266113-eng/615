package com.sunsheen.hkbdp.hkdshare.servicetest.webservice;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;








import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import net.sf.json.JSONArray;
import net.sf.json.JSONObject;


//返回相应格式的内容
public class RtContent {
	private String content;
	//获取表头字段的顺序
	ArrayList tempList;
	//构造函数识别返回内容的格式
	public RtContent(){
	
	}
	//获取内容为html格式的返回值
	public String getHtml(Map map){
		tempList=new ArrayList();
		StringBuffer sb=new StringBuffer();
		List<Map> dslist=(List) map.get("DS");
		if(dslist!=null&&dslist.size()>0){
			sb.append("<table border='1'><thead><tr>");
			Map dsMap=(Map) dslist.get(0);
			for(Object key:dsMap.keySet()){
				//System.out.println("key=="+key);
				 sb.append("<td>"+key+"</td>");
				 tempList.add(key);
			}
			sb.append("</tr></thead><tbody>");
			for(Map map1:dslist){
						sb.append("<tr>");
						for(int i=0;i<tempList.size();i++){
							sb.append("<td>"+map1.get(tempList.get(i))+"</td>");
						}
						sb.append("</tr>");
			}
			sb.append("</table></body></html>");
		}
		content=sb.toString();
		return content;
	}
	//获取内容为txt格式的返回值
	public String getTxt(Map map){
		tempList=new ArrayList();
		StringBuffer sb=new StringBuffer();
		List<Map> dslist=(List) map.get("DS");
		Map dsMap=(Map) dslist.get(0);
		map.remove("DS");
		sb.append(map.toString().substring(map.toString().indexOf("{")+1,map.toString().indexOf("}"))+"\t");
		for(Object key:dsMap.keySet()){
			 tempList.add(key);
		}
		sb.append("key='"+tempList.toString().substring(tempList.toString().indexOf("[")+1,tempList.toString().indexOf("]"))+"'<br>");
		for(Map map1:dslist){
				for(int i=0;i<tempList.size();i++){
					sb.append("\t"+map1.get(tempList.get(i))+"\t");
				}
		}
		content=sb.toString();
		return content;
	}
	//获取内容为txt文本格式的返回值
		public String getTxtfile(Map map){
			tempList=new ArrayList();
			StringBuffer sb=new StringBuffer();
			List<Map> dslist=(List) map.get("DS");
			Map dsMap=(Map) dslist.get(0);
			map.remove("DS");
			sb.append(map.toString().substring(map.toString().indexOf("{")+1,map.toString().indexOf("}"))+"\t");
			for(Object key:dsMap.keySet()){
				 tempList.add(key);
			}
			String temp = "key="+tempList.toString().substring(tempList.toString().indexOf("[")+1,tempList.toString().indexOf("]"))+"\r\n";//windows \r\n,linux \n
			sb.append(temp.replaceAll(",", " "));
			for(Map map1:dslist){
					for(int i=0;i<tempList.size();i++){
						sb.append(map1.get(tempList.get(i))+" ");
					}
					sb.append("\r\n");//windows \r\n,linux \n
			}
			content=sb.toString();
			return content;
		}
	//获取内容为json格式的返回值
	public String getJson(Map map){
		List<Map<String,String>> list = new ArrayList<Map<String,String>>();
		list = (List<Map<String, String>>) map.get("DS");
//			for(Object key:map.keySet()){
//				map.put(key, map.get(key).toString());
//			}
			StringBuffer sb=new StringBuffer();
			JSONObject ja=JSONObject.fromObject(map);
			String[] str=ja.toString().split("\"DS\"");
			if(list.size()>1000){
				String[] jsonStr = new String[10]; 
				ExecutorService cachedThreadPool = Executors.newCachedThreadPool();  
				for (int i = 0; i < 10; i++) {
				int min = i*(list.size()/10);
				int max = (i+1)*(list.size()/10);
				if(list.size() % 10 != 0 && i==9){//除不尽时取最后
					max = list.size();
				}
				final List<Map<String,String>> list2=list.subList(min, max);
				final int index = i;  
					cachedThreadPool.execute(new Runnable() {  
						public void run() { 
							jsonStr[index] = JSONArray.fromObject(list2).toString();
							for(int m = 0 ; m < jsonStr.length ; m++){
								if(jsonStr[m]==null || "".equals(jsonStr[m])){
									break;
								}
								else if(m==jsonStr.length-1){
									for(int k = 0 ; k < jsonStr.length ; k++){
										sb.append(jsonStr[k].substring(1,jsonStr[k].length()-1)+",");
									}
								}
							}
						}  
					});
				}
				//判断全部线程结束
				cachedThreadPool.shutdown();
		        while(true){
		           if(cachedThreadPool.isTerminated()){ 
		                break;  
		            }  
		        }
				content=str[0]+"\"DS\":["+sb+"]}";
			}
			else{
				try{
			        String jsonStr = JSONArray.fromObject(list).toString();
			        JSONArray jaa = JSONArray.fromObject(jsonStr);
					sb.append(str[0]+"\"DS\":"+jaa+"}");
					content=sb.toString();
				}catch(Exception e){
					e.printStackTrace();
				}	
			}
			return content;
	}
	//获取内容为xml格式的返回值
	public String getXml(Map map){
		StringBuffer sb=new StringBuffer();
		List<Map> dslist=(List) map.get("DS");
		if(dslist!=null&&dslist.size()>0){
			sb.append("<?xml version='1.0' encoding='UTF-8'?>\n");
			Map dsMap=(Map) dslist.get(0);
			map.remove("DS");
			sb.append("<DS" );
			for(Object key:map.keySet()){
				sb.append("\t"+key+"=\""+map.get(key)+"\"");
			}
			sb.append(">\n");
			for(int i=0;i<dslist.size();i++){
				sb.append("<R");
				for(Object key:dsMap.keySet()){
					sb.append("\t"+key+"=\""+dslist.get(i).get(key)+"\"");
				}
				sb.append("/>\n");
			}
			sb.append("</DS>");
		}
		content=sb.toString();
		return content;
	}
	//获取内容为jsonp格式的返回值
	public String getJsonp(Map map){
		List<Map<String,String>> list = new ArrayList<Map<String,String>>();
		list = (List<Map<String, String>>) map.get("DS");
		for(Object key:map.keySet()){
			map.put(key, map.get(key).toString());
		}
		StringBuffer sb=new StringBuffer();
		JSONObject ja=JSONObject.fromObject(map);
		String[] str=ja.toString().split("\"DS\"");
//		String temp=str[1].replaceAll(":\"", "").replaceAll("null", "").replaceAll("\"}", "").replaceAll("=", "=\"").replaceAll(",", "\",").replaceAll("}\",", "},").replaceAll("}", "\"}");
		try{
	        String jsonStr = JSONArray.fromObject(list).toString();
	        JSONArray jaa = JSONArray.fromObject(jsonStr);
//			JSONArray jaa=JSONArray.fromObject(temp);
			sb.append("callbackName("+str[0]+"\"DS\":\""+jaa+"\"})");
			content=sb.toString();
		}catch(Exception e){
			e.printStackTrace();
		}
		
		return content;
	}
	//获取内容为array格式的返回值
	public String getArray(Map map){
		if(!map.get("DS").equals("")&&map.get("DS")!=null){
//			for(Object key:map.keySet()){
//				map.put(key, map.get(key).toString());
//			}
			content=JSONArray.fromObject(map.get("DS")).toString();
		}
		return content;
	}
}
