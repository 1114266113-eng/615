package com.sunsheen.jfids.bigdata.dhcomp.fielddeal;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import com.sunsheen.jfids.bigdata.dhcomp.dataclean.AbstractDataComponent;
import com.sunsheen.jfids.bigdata.dhcomp.dataclean.common.MapQuickSort;
import com.sunsheen.jfids.bigdata.dhcomponentdata.FormattedData;
import com.sunsheen.jfids.bigdata.dhcomponentdata.FormattedEntity;

public class SortFieldComponent extends AbstractDataComponent{
	@Override
	protected FormattedData dataDeal() {
		FormattedData ret=  new  FormattedData();
		ret.addAll( (Collection<? extends Map<String, FormattedEntity>>)sort(streamData, gridFields));
		return ret;
	}
	
	// 字段排序
	public Collection<?> sort(FormattedData data,List<Map<String, Object>> gridFields) {
		String field = null, strategy = null;
		for (Map<String, Object> row : gridFields) {
			String tmpName = getString(row.get("name_item"));
			String tmpSort = getString(row.get("sort"));
			if (tmpName == null || tmpSort == null)
				continue;
			else {
				field = tmpName;
				strategy = tmpSort;
				break;
			}
		}
		if (field == null || strategy == null)
			return data;
		MapQuickSort sort = new MapQuickSort(data, field);
		if (strategy.equals("升序"))  
			sort.ascending();
		else if (strategy.equals("降序")) 
			sort.descending();
		else	
			return data;
		return  sort.toList();	 
	}
}
