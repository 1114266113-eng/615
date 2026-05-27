package com.sunsheen.jfids.hkda.storm;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import org.apache.storm.Config;
import org.apache.storm.LocalCluster;
import org.apache.storm.StormSubmitter;
import org.apache.storm.topology.TopologyBuilder;

import com.sunsheen.jfids.hkda.storm.jar.util.JarTools;

public class TextMain2 {
	public static void main(String[] args) throws Exception {
		TopologyBuilder builder = new TopologyBuilder();
		builder.setSpout("kafka-reader", new KafkaSpout("test_bigdata_demo", "12344", "aa"), 2);
//		builder.setBolt("Count", new DataToFileBolt("/home/aaaa.txt", "aa"), 1).shuffleGrouping("kafka-reader");
//		conf.put("fileurl", "E:\\132\\test.txt");
//		LocalCluster cluster = new LocalCluster();
//		cluster.submitTopology("kafkatohdfss", conf, builder.createTopology());
		
		
		Config conf = new Config();
		/*LocalCluster cluster = new LocalCluster();
		cluster.submitTopology("kafkatohdfss", conf, builder.createTopology());*/
		List<String> list = new ArrayList<>();
		list.add("C:\\developer_tool\\hearker\\jboss-4.2.2-hearken_hkbp_base\\server\\default\\deploy\\HKBDST.war\\WEB-INF\\classes\\com\\sunsheen\\jfids\\hkda\\storm\\KafkaSpout");
//		list.add("C:\\developer_tool\\hearker\\jboss-4.2.2-hearken_hkbp_base\\server\\default\\deploy\\HKBDST.war\\WEB-INF\\classes\\com\\sunsheen\\jfids\\hkda\\storm\\DataToFileBolt");
		String jarPath = "/home/"+UUID.randomUUID().toString()+".jar";
		new JarTools().generateJar(list,jarPath);
		//Config conf = new Config();
	    conf.put(Config.NIMBUS_SEEDS,Arrays.asList("store02.hdp")); //配置nimbus连接主机地址，比如：192.168.10.1
	    conf.put(Config.NIMBUS_THRIFT_PORT,6627);//配置nimbus连接端口，默认 6627
	    conf.put(Config.STORM_ZOOKEEPER_SERVERS, Arrays.asList("store01.hdp,store02.hdp,store03.hdp,store04.hdp")); //配置zookeeper连接主机地址，可以使用集合存放多个
	    conf.put(Config.STORM_ZOOKEEPER_PORT,2181); //配置zookeeper连接端口，默认2181
	    conf.setDebug(true);
	    conf.setNumWorkers(3);
	    //System.setProperty("storm.jar","‪D:/oracle.jar");
	    try {
	    	System.setProperty("storm.jar",jarPath);
	    	//String uploadedJarLocation = StormSubmitter.submitJar(conf, "‪D:/oracle.jar");
			StormSubmitter.submitTopology("123", conf, builder.createTopology());
		} catch (Exception e) {
			e.printStackTrace();
		} 

	}
}
