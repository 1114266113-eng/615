package com.sunsheen.jfids.pm.biz.interceptor;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.PrintStream;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.io.IOUtils;

import com.sunsheen.jfids.bigdata.datahandler.DataHandlerMgr;
import com.sunsheen.jfids.pm.annotation.Bean;
import com.sunsheen.jfids.pm.core.entity.ProcessDefinition;
import com.sunsheen.jfids.pm.core.service.Execution;
import com.sunsheen.jfids.pm.exception.ProcessExecuteException;
import com.sunsheen.jfids.pm.interceptor.ProcessDefinitionInterceptor;
import com.sunsheen.jfids.pm.model.Line;
import com.sunsheen.jfids.pm.model.Node;
import com.sunsheen.jfids.pm.model.ProcessModel;
import com.sunsheen.jfids.system.config.Configs;


/**
 * 流程定义拦截器，对流程定义的增删改查进行拦截。
 * @author xh
 * @since 1.0
 */
@Bean("com.sunsheen.jfids.pm.biz.interceptor.BDPostProcessDefinitionInterceptor")
public class  BDPostProcessDefinitionInterceptor implements ProcessDefinitionInterceptor{
	

	

	@Override
	public void intercept(Execution execution,int method) {
		ProcessDefinition pd=execution.getProcessDefinition();
		ProcessModel pm=pd.getModel();
		Node startNode=pm.getStartNode();
		List<Node> nodes = new ArrayList<>(); 
		listNode(nodes,startNode,pm);
		String key=pm.getUniquekey();
		//add 2018-05-21 dataHandle
		String tcode = pd.getCode();
		
		if((!"".equals(tcode))&&""!=tcode&&tcode!=null){
				//System.out.println("-----------------------method:"+method);
				if(tcode.indexOf(",")>0){
					String flowType = tcode.split(",")[0];
					String flowTypeId = tcode.split(",")[1];
					pd.setCode("dataHandler");
					if(flowType=="dataHandler"||"dataHandler".equals(flowType)){
						if(method == 4){//若是修改，则不做下面的操作
							return;
						}else{
							try{
							DataHandlerMgr dhm = new DataHandlerMgr();
							dhm.insertDHConfig(pd.getId(), flowTypeId,pd.getName(),pd.getVersion().toString());
							}catch(Exception e){
								new ProcessExecuteException("新建数据处理流程异常!"); 
							}
						return;
						}
					}
				}
			
		}
		try {
			String content=generateXmlContent(nodes,key);
//			saveXml(content,"D:\\",key);
//			saveXmlToHdfs(content,Configs.get("DAConf.XMLPath"),key);
		} catch (Exception e) {
			new ProcessExecuteException("流程参数文件写入异常!");
		}
		
	}
    
	private String generateXmlContent(List<Node> nodes , String name) throws URISyntaxException, IOException{
		
		StringBuffer content=new StringBuffer();
		content.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
		content.append("<properties appName=\""+name+"\">\n");
		for(int i=1;i<nodes.size()-1;++i){
			
			content.append("	<node>\n");
			Map<String, Object> params= nodes.get(i).getParams();
			params.forEach(new BiConsumer<String,Object>(){
				@Override
				public void accept(String key, Object value) {
					content.append("		<key>"+"<![CDATA["+key+"]]>"+"</key>\n");
					content.append("		<value>"+"<![CDATA["+value+"]]>"+"</value>\n");
				}
			});
			content.append("	</node>\n");
		}
		content.append("</properties>\n");
		return content.toString();
	}
	
	private void saveXml(String content,String path,String name) throws IOException{
		File file = new File(path+name+".xml");
		if(!file.exists()){
			file.createNewFile();
		}
		PrintStream ps = new PrintStream(new FileOutputStream(file));
		ps.print(content);
		ps.close();
	}
	
	private void saveXmlToHdfs(String content,String path,String name){
		 try {
			FileSystem fs =FileSystem.get(URI.create(Configs.get("DAConf.hdfsPutPort")),new Configuration(),"hdfs");
			InputStream is=new ByteArrayInputStream(content.getBytes());
			OutputStream os=fs.create(new Path(path+"/"+name+".xml"));
			IOUtils.copyBytes(is,os,4096,true);
		 } catch (IOException e) {
			e.printStackTrace();
		} catch (InterruptedException e) {
			e.printStackTrace();
		}
		 
		
	}
	private void listNode(List<Node> nodes,Node StartNode,ProcessModel pm){
		try{
		nodes.add(StartNode);
		Set<Line> lines = pm.getOutLine(StartNode.getKey());
		if(lines!=null && !lines.isEmpty()){
			lines.forEach(new Consumer<Line>(){
				@Override
				public void accept(Line line) {
					Node node = line.getTargetNode();
					listNode(nodes,node,pm);
				}
			});
		}
		}catch(Exception e){ 
			e.printStackTrace();
		}
	} 
	
	@Override
	public int method() {
		return  BDPostProcessDefinitionInterceptor.METHOD_PUT | BDPostProcessDefinitionInterceptor.METHOD_POST;
	}
	
	
	
	
	public  void test(){
		System.out.println(BDPostProcessDefinitionInterceptor.METHOD_POST);//1
		System.out.println(BDPostProcessDefinitionInterceptor.METHOD_DELETE);//2
		System.out.println(BDPostProcessDefinitionInterceptor.METHOD_PUT);//4
		System.out.println(BDPostProcessDefinitionInterceptor.METHOD_POST | BDPostProcessDefinitionInterceptor.METHOD_DELETE);//3
		System.out.println(BDPostProcessDefinitionInterceptor.METHOD_POST | BDPostProcessDefinitionInterceptor.METHOD_PUT);//5
		System.out.println(BDPostProcessDefinitionInterceptor.METHOD_DELETE| BDPostProcessDefinitionInterceptor.METHOD_PUT);//6
		System.out.println(BDPostProcessDefinitionInterceptor.METHOD_POST | BDPostProcessDefinitionInterceptor.METHOD_DELETE| BDPostProcessDefinitionInterceptor.METHOD_PUT);//7
		
		//System.out.println(1 == PostProcessDefinitionInterceptor.METHOD_POST);
		//1、3、5 有post
	}
}
