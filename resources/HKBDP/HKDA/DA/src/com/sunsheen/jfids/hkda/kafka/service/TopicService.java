package com.sunsheen.jfids.hkda.kafka.service;

import java.util.List;
import java.util.Properties;

import kafka.admin.AdminUtils;
import kafka.admin.RackAwareMode;
import kafka.utils.ZkUtils;

import org.apache.log4j.Logger;

import scala.collection.JavaConversions;

import com.sunsheen.jfids.hkda.kafka.commonTools.CommonZKUtils;
import com.sunsheen.jfids.hkda.kafka.exception.TopicOperationException;

public class TopicService {

	private org.apache.log4j.Logger logger = Logger
			.getLogger(TopicService.class);

	private static final int partitions = 2;
	private static final int replications = 1;
	private static final Properties default_Properties = new Properties();

	/**
	 * 创建 Topics
	 * @param zk
	 * @param topicNames
	 */
	public static void createTopic(ZkUtils zk, String topicNames) {
		if (topicExists(zk, topicNames)) {
			throw new TopicOperationException("新增时异常，topic 已经存在 ： "
					+ topicNames, null);
		}
		AdminUtils.createTopic(zk, topicNames, partitions, replications,
				default_Properties, RackAwareMode.Enforced$.MODULE$);
	}

	/**
	 * 列表 topics
	 * @param zk
	 * @return
	 */
	public static List<String> listTopics(ZkUtils zk) {
		return JavaConversions.seqAsJavaList(zk.getAllTopics());
	}

	/**
	 * 删除 topics
	 * @param zk
	 * @param topics
	 */
	public static void delTopics(ZkUtils zk, String topics) {
		if (!topicExists(zk, topics)) {
			throw new TopicOperationException("删除时异常，topic 不存在 ： " + topics,
					null);
		}
		AdminUtils.deleteTopic(zk, topics);
	}

	/**
	 * 验证 topics 是否存在
	 * @param zk
	 * @param topics
	 * @return
	 */
	public static boolean topicExists(ZkUtils zk, String topics) {
		return AdminUtils.topicExists(zk, topics);
	}
	
}