package com.sunsheen.jfids.hkda.storm;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.apache.storm.Config;
import org.apache.storm.StormSubmitter;
import org.apache.storm.topology.IRichBolt;
import org.apache.storm.topology.IRichSpout;
import org.apache.storm.topology.TopologyBuilder;

import com.sunsheen.jfids.pm.component.Component;
import com.sunsheen.jfids.pm.component.Result;
import com.sunsheen.jfids.pm.core.service.Execution;

public class StormRun implements Component{

	@Override
	public Result run(Execution arg0) {
		List<Map> spolts = (List<Map>) arg0.getResult().getValues().get("spout");
		List<Map> bolts = (List<Map>) arg0.getResult().getValues().get("bolt");
		
		List<Map<String, Object>> params = (List<Map<String, Object>>)arg0.getJob().getModel()
				.getConfig().getParams();
		Number spoutNum = null;
		Number boltNum = null;
		String keyName = null;
		for (int i = 0; i < params.size(); i++) {
			Map<String, Object> string = params.get(i);
			if("spoutNum".equals(string.get("key"))){
				spoutNum = Integer.parseInt((String) string.get("value"));
			}
			if("boltNum".equals(string.get("key"))){
				boltNum = Integer.parseInt((String) string.get("value"));
			}
			if("keyName".equals(string.get("key"))){
				keyName = (String) string.get("value");
			}
		}

		TopologyBuilder builder = new TopologyBuilder();
		if(spolts!=null&&spolts.size()>0){
			for (Map map:spolts) {
				builder.setSpout((String)map.get("name"), (IRichSpout)map.get("object"), spoutNum);	
			}
		}
		if(bolts!=null&&bolts.size()>0){
			for (Map map : bolts) {
				builder.setBolt((String)map.get("name"),(IRichBolt)map.get("object"), boltNum).	shuffleGrouping((String)map.get("previousName"));
			}
		}
		Config conf = new Config();
		/*LocalCluster cluster = new LocalCluster();
		cluster.submitTopology("kafkatohdfss", conf, builder.createTopology());*/
		
		//Config conf = new Config();
	    conf.put(Config.NIMBUS_SEEDS,Arrays.asList("store01.hdp")); //配置nimbus连接主机地址，比如：192.168.10.1
	    conf.put(Config.NIMBUS_THRIFT_PORT,6627);//配置nimbus连接端口，默认 6627
	    conf.put(Config.STORM_ZOOKEEPER_SERVERS, Arrays.asList("store01.hdp,store02.hdp,store03.hdp,store04.hdp")); //配置zookeeper连接主机地址，可以使用集合存放多个
	    conf.put(Config.STORM_ZOOKEEPER_PORT,2181); //配置zookeeper连接端口，默认2181
	    conf.setDebug(true);
	    conf.setNumWorkers(3);
	    //System.setProperty("storm.jar","‪D:/oracle.jar");
	    try {
	    	System.setProperty("storm.jar",this.getClass().getResource("/").toString().replace("file:/", "").replace("/classes/", "/lib/"+"aaa-0.0.1-SNAPSHOT-jar-with-dependencies.jar"));
	    	//String uploadedJarLocation = StormSubmitter.submitJar(conf, "‪D:/oracle.jar");
			StormSubmitter.submitTopology(keyName, conf, builder.createTopology());
		} catch (Exception e) {
			e.printStackTrace();
		} 
		Result result = new Result();
		result.setStatus(Boolean.valueOf(true));
		return result;
	}

}
