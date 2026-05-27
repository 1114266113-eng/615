package com.sunsheen.jfids.bigdata.hbase.common;

import java.io.IOException;
import java.util.Map;

import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.hbase.HBaseConfiguration;
import org.apache.hadoop.hbase.client.Admin;
import org.apache.hadoop.hbase.client.Connection;
import org.apache.hadoop.hbase.client.ConnectionFactory;

import com.sunsheen.jfids.bigdata.common.configuration.ConfigHelp;
import com.sunsheen.jfids.bigdata.common.configuration.hbase.HbaseConfigFileLoad;
import com.sunsheen.jfids.bigdata.common.configuration.hbase.HbasePropertyNames;

public class HBaseConnection {
	private static Configuration conf = new Configuration();

	public HBaseConnection() {
	}

	/**
	 * 
	 * @param map
	 *            hbase.zookeeper.property.clientPort:2181,
	 *            hbase.zookeeper.quorum:store01.hdp:2181,store02.hdp:2181,store03.hdp:2181,store04.hdp:2181,
	 *            zookeeper.znode.parent:/hbase-unsecure 默认值
	 * @return
	 * @throws IOException
	 */
	public Connection connect(Map map) throws IOException {
		conf = HBaseConfiguration.create();
		conf.set(HbasePropertyNames.HBASE_ZOOKEEPER_PROPERTY_CLIENTPORT.getPropertyName(),
				ConfigHelp.getRequiredStringProperty(map, HbasePropertyNames.HBASE_ZOOKEEPER_PROPERTY_CLIENTPORT));
		conf.set(HbasePropertyNames.HBASE_ZOOKEEPER_QUORUM.getPropertyName(),
				ConfigHelp.getRequiredStringProperty(map, HbasePropertyNames.HBASE_ZOOKEEPER_QUORUM.getPropertyName(),
						HbaseConfigFileLoad.getObject(HbasePropertyNames.HBASE_ZOOKEEPER_QUORUM.getPropertyName())));
		conf.set(HbasePropertyNames.HBASE_ZOOKEEPER_ZNODE_PARENT.getPropertyName(),
				ConfigHelp.getRequiredStringProperty(map, HbasePropertyNames.HBASE_ZOOKEEPER_ZNODE_PARENT));
		return ConnectionFactory.createConnection(conf);
	}

	public Admin admin(Map map) throws IOException {
		return connect(map).getAdmin();
	}
}
