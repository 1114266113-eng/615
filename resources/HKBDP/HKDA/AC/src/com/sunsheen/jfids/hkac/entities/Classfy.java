package com.sunsheen.jfids.hkac.entities;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

import org.codehaus.jackson.map.annotate.JsonSerialize;
import org.codehaus.jackson.map.annotate.JsonSerialize.Inclusion;

@JsonSerialize(include = Inclusion.NON_NULL)
public class Classfy {
	private List<Item> data;
	
	private int count;
	
	private Map<String, Object> metaData;
	
	public Classfy() {
		metaData = new HashMap<String, Object>();
		metaData.put("root", "data");
		metaData.put("totalProperty", "count");
		
		List<Map<String, String>> fields = new LinkedList<>();
		Map<String, String> field = new HashMap<>();
		field.put("name", "classfy");
		fields.add(field);
		field = new HashMap<>();
		field.put("name", "memo");
		fields.add(field);
		metaData.put("fields", fields);
		
		data = new LinkedList<>();
	}
	
	@Override
	public String toString() {
		return "Classfy [data=" + data + ", count=" + count + ", metaData="
				+ metaData + "]";
	}



	public List<Item> getData() {
		return data;
	}



	public void setData(List<Item> data) {
		this.data = data;
	}



	public int getCount() {
		return count;
	}



	public void setCount(int count) {
		this.count = count;
	}



	public Map<String, Object> getMetaData() {
		return metaData;
	}



	public void setMetaData(Map<String, Object> metaData) {
		this.metaData = metaData;
	}

	public Classfy add(Item item){
		this.data.add(item);
		this.count = this.data.size();
		return this;
	}

	public static class Item{
		private String classfy;
		private String memo;
		
		public Item() {
		}
		public Item(String classfy, String memo) {
			this.classfy = classfy;
			this.memo = memo;
		}
		
		public String getClassfy() {
			return classfy;
		}
		public void setClassfy(String classfy) {
			this.classfy = classfy;
		}
		public String getMemo() {
			return memo;
		}
		public void setMemo(String memo) {
			this.memo = memo;
		}
		@Override
		public String toString() {
			return "Item [impl=" + classfy + ", memo=" + memo + "]";
		}
		
		
	}
	
	
}
