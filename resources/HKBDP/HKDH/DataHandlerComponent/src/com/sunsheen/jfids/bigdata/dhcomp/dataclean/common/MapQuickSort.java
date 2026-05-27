package com.sunsheen.jfids.bigdata.dhcomp.dataclean.common;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import com.sunsheen.jfids.bigdata.dhcomponentdata.FormattedEntity;


public class MapQuickSort extends QuickSort<Map<String, FormattedEntity>>{
	
	private final String field;
	
	public MapQuickSort(List<Map<String, FormattedEntity>> list, String field) {
		super(Map.class,list);
		this.field = field;
	}

	@Override
	protected boolean compare(Map<String, FormattedEntity> target, Map<String, FormattedEntity> pivot) {
		FormattedEntity targetEntity = target.get(field);
		if (targetEntity == null || targetEntity.getValue() == null)
			return false;
		FormattedEntity pivotEntity = pivot.get(field);
		if (pivotEntity == null || pivotEntity.getValue() == null)
			return true;
		return targetEntity.getValue().compareToIgnoreCase(pivotEntity.getValue()) > 0 ? true  : false;
	}
	
	public String toString() {
		StringBuilder sb = new StringBuilder();
		sb.append(field +"排序: " );
		int count = 0 ;
		for(Map<String, FormattedEntity> map : list) {
			FormattedEntity entity = map.get(field);
			if (entity == null)
				sb.append("null");
			else
				sb.append(entity.getValue());
			if (count++ < list.length)
				sb.append(",");
		}
		return sb.toString();
	}
	
	public static void main(String[] args) {
		List<Map<String, FormattedEntity>> list = new ArrayList<>();	
		for(int i=0; i<100; i++) {
			Map<String, FormattedEntity> map = new HashMap<>();
			FormattedEntity entity = new FormattedEntity("String",new Random().nextInt(150)+"");
			map.put("key", entity);
			if (i%10==0)
				map.put("key", null);
			list.add(map);
		}
		MapQuickSort sort = new MapQuickSort(list, "key");
		sort.ascending();
		System.out.println(sort.toString());
		
	}
	
}
