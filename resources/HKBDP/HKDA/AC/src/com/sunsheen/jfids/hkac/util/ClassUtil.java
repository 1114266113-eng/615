package com.sunsheen.jfids.hkac.util;

import java.lang.reflect.Field;
import java.util.LinkedHashMap;
import java.util.Map;

public class ClassUtil {
	/**
	 * 获取一个类的所有属性
	 * @param clazz
	 * @return
	 */
	public static Map<String, Field> getProperties(Class clazz){
        Map<String, Field> resutlMap = new LinkedHashMap<String, Field>();
        for (; clazz != Object.class; clazz = clazz.getSuperclass()) {
            Field[] fields = clazz.getDeclaredFields();
            for (Field field : fields) {
                resutlMap.put(field.getName(), field);
            }
        }
        return resutlMap;
    }
}
