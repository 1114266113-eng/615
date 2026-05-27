package com.sunsheen.jfids.bigdata.govern.audit.rule.acquisition;

import java.lang.reflect.InvocationTargetException;

import org.apache.spark.sql.SparkSession;

import scala.Option;

public class SparkSessionManager {
	private static volatile SparkSession instance;

	public static SparkSession getInstance() {
		// 检查活跃会话（正确处理Option类型）
		Option<SparkSession> activeOption = SparkSession.getActiveSession();
		if (activeOption.isDefined()) {
			SparkSession activeSession = activeOption.get();
			if (!activeSession.sparkContext().isStopped()) {
				return activeSession;
			}
		}
		try{
			synchronized (SparkSessionManager.class) {
				// 双重检查实例状态
				if (instance == null || instance.sparkContext().isStopped()) {
					instance = SparkSession.builder()
							.appName("SharedSparkSession")
							.master("local[*]")  // 使用所有CPU核心
							.config("spark.driver.memory", "1g")
							.config("spark.driver.allowMultipleContexts", "false")
							.config("spark.executor.instances", "1")
							.getOrCreate();

					// 显式设置活跃会话
					SparkSession.setActiveSession(instance);
				}
			}
		}catch (Exception e) {
			// TODO: handle exception
			Throwable rootCause = e.getCause() instanceof InvocationTargetException ? 
					((InvocationTargetException)e).getTargetException() : e;
					System.err.println("Spark初始化失败: " + rootCause.getMessage());
					throw new IllegalStateException("Spark会话创建失败", rootCause);
		}
		return instance;
	}


	public static void close() {
		if (instance != null) {
			instance.close();
			instance = null;
		}
	}
}
