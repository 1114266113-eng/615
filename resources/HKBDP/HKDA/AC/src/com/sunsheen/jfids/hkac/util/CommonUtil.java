package com.sunsheen.jfids.hkac.util;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

public class CommonUtil {
	/**
	 * 生成平台表格所需的数据
	 * @param content 数据，一般为List<Map>形式
	 * @param fieldSet 字段列表
	 * @return
	 */
	public static Map<String, Object> generateGridData(List content, Set<String> fieldSet){
        Map<String, Object> metaData = new HashMap<>();
        metaData.put("root", "data");
        metaData.put("totalProperty", "count");
        List<Map<String, String>> fields = new LinkedList<>();
        fieldSet.forEach(new Consumer<String>() {
            @Override
            public void accept(String s) {
                Map<String, String> field = new HashMap<>();
                field.put("name", s);
                fields.add(field);
            }
        });
        metaData.put("fields", fields);

        Map<String, Object> data = new HashMap<>();
        data.put("count", content.size());
        data.put("data", content);
        data.put("metaData", metaData);
        return data;
    }
}
