package com.sunsheen.jfids.hkda.storm;

import org.apache.storm.Config;
import org.apache.storm.LocalCluster;
import org.apache.storm.topology.TopologyBuilder;

public class OracleMain {
	public static void main(String[] args) throws Exception {
		TopologyBuilder builder = new TopologyBuilder();
		builder.setSpout("oracle-reader", new OracleSpout("select * from LINUX_LOGIN_LOG2", "bigdata", "123456", "172.18.130.101", "1521", "orcl", "aa"), 2);
		builder.setBolt("insert", new OracleBolt("INSERT INTO LINUX_LOGIN_LOG2_C(ID, NAME, LOGIN_IP, TIME, STATE, VERYLENGTH) VALUES (?,?,?,?,?,?)", "bigdata", "123456", "172.18.130.101", "1521", "orcl", "aa"), 1).shuffleGrouping("oracle-reader");
		Config conf = new Config();
		LocalCluster cluster = new LocalCluster();
		cluster.submitTopology("kafkatohdfss", conf, builder.createTopology());
	}
}
