package com.sunsheen.jfids.hkda.kafka.commonTools;

import java.util.Properties;

import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.Producer;

public class CommonKafkaConsumer<K,V> {
	
	private static  Properties props = new Properties();
	private Consumer<K, V> consumer;
	
	static{
        props.put("bootstrap.servers", "172.18.130.100:6667,172.18.130.101:6667");
        props.put("acks", "all");
        props.put("retries", 0);
        props.put("batch.size", 16384);
        props.put("linger.ms", 1);
        props.put("buffer.memory", 33554432);
        props.put("key.serializer", "org.apache.kafka.common.serialization.StringSerializer");
        props.put("value.serializer", "org.apache.kafka.common.serialization.StringSerializer");
	}
	
	public CommonKafkaConsumer(){
		this.consumer = new KafkaConsumer<>(props);
	}
	
	public Consumer<K,V> getConsumer(){
		return consumer;
	}

}
