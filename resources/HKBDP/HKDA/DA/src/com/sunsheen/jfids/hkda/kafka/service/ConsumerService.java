package com.sunsheen.jfids.hkda.kafka.service;

import java.util.Arrays;

import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecords;
 

public class ConsumerService {
	
	public static<K,V> void consume(Consumer<K,V> consumer,String... topics){
		String[] topic = topics.clone();
		consumer.subscribe(Arrays.asList(topic));
		while(true){
			ConsumerRecords<K,V> records= consumer.poll(1000);
			 
		}
	}

	
	public static void deal(String... data){
		String[] strs= data.clone();
		for(String s : strs){
			System.out.println(s);
		}
		
	}
	
	public static void main(String[] args) {
		deal("hello","demo","ik");
	}
}
