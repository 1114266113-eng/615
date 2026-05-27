package com.sunsheen.jfids.bigdata.dhcomp.fielddeal;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import org.apache.phoenix.schema.IllegalDataException;

import com.sunsheen.jfids.bigdata.dhcomp.dataclean.AbstractDataComponent;
import com.sunsheen.jfids.bigdata.dhcomponentdata.FormattedData;
import com.sunsheen.jfids.bigdata.dhcomponentdata.FormattedEntity;

public class DistinctDataComponent extends AbstractDataComponent{
	@Override
	protected FormattedData dataDeal() {
		return distinct(streamData, gridFields);
	}
	
	// 去重
	public FormattedData distinct(FormattedData data,List<Map<String, Object>> gridFields) {
		FormattedData ret = new FormattedData();
		Iterator<Map<String, FormattedEntity>> it = data.iterator();
		List<String> fields = new ArrayList<>();
		for (Map<String, Object> row : gridFields) {
			String fieldName = getString(row.get("name_item"));
			if (fieldName != null)
				fields.add(fieldName);
		}
		DataCheck check = new DataCheck(fields);
		while (it.hasNext()) {
			Map<String, FormattedEntity> map = it.next();
			if (!check.contains(map))
				ret.add(map);
		}
		return ret;
	}
	
	class DataCheck {
		final String[] fields;
		final List<String> valid;
		
		DataCheck(List<String> fields) {
			this.fields = new String[fields.size()];
			int count = -1;
			for(String s : fields) 
				this.fields[++count] = s; 
			valid = new ArrayList<>();
		}
		
		public String convert(Map<String, FormattedEntity> datas) {
			 StringBuilder sb = new StringBuilder();
			 for(String s : fields) {
				 FormattedEntity entity = datas.get(s);
				 if (entity == null)
					 continue;
				 else
					 sb.append(s+":"+entity.getValue());
			 }
			 return sb.toString();
		}	
		
		public boolean contains(Map<String, FormattedEntity> datas) {
			String convert = convert(datas);
			if (valid.contains(convert)) 
				return true;
			else
				valid.add(convert);
			return false;
		}
	}

}
