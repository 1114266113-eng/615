package com.sunsheen.jfids.bigdata.govern.metadata.standard;

import groovy.lang.GroovyClassLoader;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.sunsheen.jfids.bigdata.common.message.ReturnT;
/**
 * 元数据规范工厂
 * @author wb
 *
 */
public class MetadataStandardFactory {
	private static Logger logger = LoggerFactory.getLogger(MetadataStandardFactory.class);

	/**
	 * groovy class loader
	 */
	private GroovyClassLoader groovyClassLoader = new GroovyClassLoader();

	// ----------------------------- spring support -----------------------------
	private static MetadataStandardFactory glueFactory = new MetadataStandardFactory();

	public static MetadataStandardFactory getInstance() {
		return glueFactory;
	}

	// ----------------------------- load instance -----------------------------
	// load new instance, prototype
	public ReturnT<String> loadNewInstance(String codeSource,Object params) throws Exception {
		if (codeSource != null && codeSource.trim().length() > 0) {
			Class<?> clazz = groovyClassLoader.parseClass(codeSource);
			if (clazz != null) {
				Object instance = clazz.newInstance();
				if (instance != null) {
					if (instance instanceof IMetadataStandardHandler) {
						return this.injectService(instance,params);
					} else {
						throw new IllegalArgumentException(">>>>>>>>>>> MetadataStandard-glue, loadNewInstance error, "
								+ "cannot convert from instance[" + instance.getClass() + "] to IMetadataStandard");
					}
				}
			}
		}
		throw new IllegalArgumentException(
				">>>>>>>>>>> MetadataStandard-glue, loadNewInstance error, instance is null");
	}

	private ReturnT<String> injectService(Object instance, Object params) throws NoSuchMethodException, SecurityException, IllegalAccessException, IllegalArgumentException, InvocationTargetException {
		if (instance == null) {
			return new ReturnT<String>(ReturnT.FAIL_CODE, "instance 为空");
		}
		 Method method = instance.getClass().getMethod("execute", new Class[]{Map.class});
	        //invoke 方法的第一个参数是被调用的对象,这里是静态方法故为null,第二个参数为给将被调用的方法传入的参数
		 return (ReturnT<String>) method.invoke(instance, new Object[]{params});
	}
}
