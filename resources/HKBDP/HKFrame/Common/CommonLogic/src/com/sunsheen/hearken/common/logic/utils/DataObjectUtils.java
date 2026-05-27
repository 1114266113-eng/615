package com.sunsheen.hearken.common.logic.utils;

import java.beans.BeanInfo;
import java.beans.Introspector;
import java.beans.PropertyDescriptor;
import java.io.Serializable;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.apache.commons.net.ntp.TimeStamp;
import org.hibernate.SQLQuery;








import com.sunsheen.jfids.common.t_handle;
import com.sunsheen.jfids.commons.beanutils.BeanUtils;
import com.sunsheen.jfids.commons.beanutils.ConvertUtils;
import com.sunsheen.jfids.commons.beanutils.Converter;
import com.sunsheen.jfids.commons.beanutils.PropertyUtils;
import com.sunsheen.jfids.system.base.composite.dao.IDao;
import com.sunsheen.jfids.system.base.composite.data.query.QueryParameterImpl;
import com.sunsheen.jfids.system.config.Configs;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.system.security.login.Session;
import com.sunsheen.jfids.util.CommonUtil;
import com.sunsheen.jfids.util.ConvertUtil;
import com.sunsheen.jfids.util.DataBaseUtil;
import com.sunsheen.jfids.util.Debug;


public class DataObjectUtils {
	public static final IDao dao = CommonUtil.getServiceFromScaDomain("DaoComponent",IDao.class);
	public static final String MODE_INSERT = "insert";
	public static final String MODE_ADD = "add";
	public static final String MODE_MOD = "update";
	public static final String MODE_DEL = "del";
	public static final String MODE_AUTO = "auto";

	public static String logConfig = Configs.get("SSFRAMECommonConfig.logConfig");
	public static String dyLogConfig = Configs.get("SSFRAMECommonConfig.dyLogConfig");

	protected static HashMap DynamicInvoked(
			ArrayList<HashMap<String, Object>> insertLists,
			ArrayList<HashMap<String, Object>> updateLists,
			ArrayList<HashMap<String, Object>> deleteLists,
			HashMap<String, Object> dynamicInvoke, String invokedType)
			throws Exception {
		HashMap ret = new HashMap();
		if (dynamicInvoke != null && dynamicInvoke.size() > 0) {
			String isBefore = (String) dynamicInvoke
					.get(CommonUtils.DYNAMIC_ISBEFORE);
			String logicPath = (String) dynamicInvoke
					.get(CommonUtils.DYNAMIC_LOGICPATH);
			String logicType = (String) dynamicInvoke
					.get(CommonUtils.DYNAMIC_LOGICTYPE);
			HashMap paramsMap = (HashMap) dynamicInvoke
					.get(CommonUtils.DYNAMIC_PARAMJSON);

			if (isBefore == null || "".equals(isBefore)) {
				throw new Exception("isBefore不能为空!");
			}

			if (!invokedType.contains(isBefore)) {
				ret.put(CommonUtils.RETCODE, CommonUtils.SUCCESS);
				return ret;
			}

			if (logicPath == null || "".equals(logicPath)) {
				throw new Exception("logicPath不能为空!");
			}

			if (logicType == null || "".equals(logicType)) {
				throw new Exception("logicType不能为空!");
			}

			if ("java".equalsIgnoreCase(logicType)) {
				String classPath = logicPath.substring(0,
						logicPath.lastIndexOf("."));
				String methodName = logicPath.substring(logicPath
						.lastIndexOf(".") + 1);
				Object c;
				try {
					c = Class.forName(classPath).newInstance();
				} catch (Exception e) {
					throw new Exception("创建" + classPath + "实例失败!");
				}

				Object[] paramObjs = new Object[4];
				paramObjs[0] = insertLists;
				paramObjs[1] = updateLists;
				paramObjs[2] = deleteLists;
				paramObjs[3] = paramsMap;

				try {
					ret = (HashMap) (c.getClass().getMethod(
							methodName,
							new Class[] { ArrayList.class, ArrayList.class,
									ArrayList.class, HashMap.class }).invoke(c,
							paramObjs));
					return ret;
				} catch (Exception e) {
					e.printStackTrace();
					throw new Exception("执行" + methodName + "失败!");
				}
			}
		}
		ret.put(CommonUtils.RETCODE, CommonUtils.SUCCESS);
		return ret;
	}

	protected static HashMap DynamicInvokedSimple(
			HashMap<String, Object> datas, HashMap<String, Object> dynamicInvoke)
			throws Exception {
		HashMap ret = new HashMap();

		if (dynamicInvoke != null && dynamicInvoke.size() > 0) {
			String logicPath = (String) dynamicInvoke
					.get(CommonUtils.DYNAMIC_LOGICPATH);
			String logicType = (String) dynamicInvoke
					.get(CommonUtils.DYNAMIC_LOGICTYPE);
			HashMap paramsMap = (HashMap) dynamicInvoke
					.get(CommonUtils.DYNAMIC_PARAMJSON);

			if (logicPath == null || "".equals(logicPath)) {
				throw new Exception("logicPath不能为空!");
			}

			if (logicType == null || "".equals(logicType)) {
				throw new Exception("logicType不能为空!");
			}

			String classPath = logicPath.substring(0,
					logicPath.lastIndexOf("."));
			String methodName = logicPath
					.substring(logicPath.lastIndexOf(".") + 1);
			Object c;
			try {
				c = Class.forName(classPath).newInstance();
			} catch (Exception e) {
				throw new Exception("创建" + classPath + "实例失败!");
			}

			Object[] paramObjs = new Object[2];
			paramObjs[0] = datas;
			paramObjs[1] = paramsMap;

			try {
				ret = (HashMap) (c.getClass().getMethod(methodName,
						new Class[] { HashMap.class, HashMap.class }).invoke(c,
						paramObjs));
				return ret;
			} catch (Exception e) {
				e.printStackTrace();
				throw new Exception("执行" + methodName + "失败!");
			}
		}
		ret.put(CommonUtils.RETCODE, CommonUtils.SUCCESS);
		return ret;
	}

	public static Object ConvertMapToBean(String beanName, HashMap map)
			throws Exception {

		Class classType = DataObjectUtils.GetClassFromBeanName(beanName);
		Object obj = classType.newInstance();
		ConvertUtils.register(new Converter(){//注册自定义转换器；
			public Object convert(Class type, Object value) {
				if (value instanceof Date || value instanceof TimeStamp){
					return value;
				}else if(value instanceof String && !"".equals(value)){
					   String str=(String)value;
					     SimpleDateFormat df=new SimpleDateFormat("yy-MM-dd");//设置日期格式
						 try {
							 return  df.parse(str);  //将字符串转为Date对象；
						} catch (ParseException e) {
						    throw new RuntimeException(e);
						}
				}
				return value;
			}}, java.util.Date.class);
		BeanUtils.populate(obj, map);
		return obj;

	}

	protected static HashMap DynamicInvoked(HashMap<String, Object> o, HashMap<String, Object> dynamicInvoke, String invokedType) throws Exception {
		HashMap ret = new HashMap();
		if (dynamicInvoke != null && dynamicInvoke.size() > 0) {
			String isBefore = (String) dynamicInvoke.get(CommonUtils.DYNAMIC_ISBEFORE);
			String logicPath = (String) dynamicInvoke.get(CommonUtils.DYNAMIC_LOGICPATH);
			String logicType = (String) dynamicInvoke.get(CommonUtils.DYNAMIC_LOGICTYPE);
			HashMap paramsMap = (HashMap) dynamicInvoke.get(CommonUtils.DYNAMIC_PARAMJSON);
			if (isBefore == null || "".equals(isBefore)) {
				throw new Exception("isBefore不能为空!");
			}
			if (!invokedType.contains(isBefore)) {
				ret.put(CommonUtils.RETCODE, CommonUtils.SUCCESS);
				return ret;
			}
			if (logicPath == null || "".equals(logicPath)) {
				throw new Exception("logicPath不能为空!");
			}
			if (logicType == null || "".equals(logicType)) {
				throw new Exception("logicType不能为空!");
			}
			if ("java".equalsIgnoreCase(logicType)) {
				String classPath = logicPath.substring(0, logicPath.lastIndexOf("."));
				String methodName = logicPath.substring(logicPath.lastIndexOf(".") + 1);
				Object c;
				try {
					c = Class.forName(classPath).newInstance();
				} catch (Exception e) {
					throw new Exception("创建" + classPath + "实例失败!");
				}
				Object[] paramObjs = new Object[2];
				paramObjs[0] = o;
				System.out.println(o.getClass());
				paramObjs[1] = paramsMap;
				try {
					ret = (HashMap) (c.getClass().getMethod(methodName, new Class[] { HashMap.class, HashMap.class }).invoke(c, paramObjs));
					return ret;
				} catch (Exception e) {
					e.printStackTrace();
					throw new Exception("执行" + methodName + "失败!");
				}
			}
		}
		ret.put(CommonUtils.RETCODE, CommonUtils.SUCCESS);
		return ret;
	}

	protected static HashMap DynamicInvoked(List<Map<String, Object>> formDatas, List<Map<String, Object>> modifiedDatas, HashMap<String, Object> dynamicInvoke, String invokedType) throws Exception {
		HashMap ret = new HashMap();
		if (dynamicInvoke != null && dynamicInvoke.size() > 0) {
			String isBefore = (String) dynamicInvoke.get(CommonUtils.DYNAMIC_ISBEFORE);
			String logicPath = (String) dynamicInvoke.get(CommonUtils.DYNAMIC_LOGICPATH);
			String logicType = (String) dynamicInvoke.get(CommonUtils.DYNAMIC_LOGICTYPE);
			HashMap paramsMap = (HashMap) dynamicInvoke.get(CommonUtils.DYNAMIC_PARAMJSON);
			if (isBefore == null || "".equals(isBefore)) {
				throw new Exception("isBefore不能为空!");
			}
			if (!invokedType.contains(isBefore)) {
				ret.put(CommonUtils.RETCODE, CommonUtils.SUCCESS);
				return ret;
			}
			if (logicPath == null || "".equals(logicPath)) {
				throw new Exception("logicPath不能为空!");
			}
			if (logicType == null || "".equals(logicType)) {
				throw new Exception("logicType不能为空!");
			}
			if ("java".equalsIgnoreCase(logicType)) {
				String classPath = logicPath.substring(0, logicPath.lastIndexOf("."));
				String methodName = logicPath.substring(logicPath.lastIndexOf(".") + 1);
				Object c;
				try {
					c = Class.forName(classPath).newInstance();
				} catch (Exception e) {
					throw new Exception("创建" + classPath + "实例失败!");
				}
				Object[] paramObjs = new Object[3];
				paramObjs[0] = formDatas;
				paramObjs[1] = modifiedDatas;
				paramObjs[2] = paramsMap;
				try {
					ret = (HashMap) (c.getClass().getMethod(methodName, new Class[] { List.class, List.class, HashMap.class }).invoke(c, paramObjs));
					return ret;
				} catch (Exception e) {
					e.printStackTrace();
					throw new Exception("执行" + methodName + "失败!");
				}
			}
		}
		ret.put(CommonUtils.RETCODE, CommonUtils.SUCCESS);
		return ret;
	}

	public static void updateWithMap(Object data, HashMap dataMaps)
			throws Exception {
		try {
			DBSession hibernateSession = (DBSession) dao.getSession();
			System.out.println("dataMaps:"+dataMaps);
			Map persistent = ConvertUtil.beanToMap(data);
			Set inf = dataMaps.keySet();

			Serializable id = null;
			String idField = "";
			Method[] m = data.getClass().getMethods();
			ok: for (int j = 0; j < m.length; j++) {
				if (m[j].isAnnotationPresent(javax.persistence.Id.class)) {
					id = (Serializable) m[j].invoke(data);
					idField = m[j].getName().substring(3).toLowerCase();
					break ok;
				}
			}

			if (!inf.contains(idField)) {
				Debug.info(idField);
				//inf.add(idField);
			}

			for (Object v : inf) {
				persistent.remove(v);
			}

			String[] igf = new String[persistent.size()];
			int len = 0;
			for (Object key : persistent.keySet()) {
				igf[len++] = (String) key;
			}
			Object data1 = hibernateSession.get(data.getClass().getName(), id);
			org.springframework.beans.BeanUtils.copyProperties(data, data1, igf);
			UpdateDataInfo(data1);
			hibernateSession.update(data1);
			hibernateSession.flush();
		} catch (Exception e) {
			e.printStackTrace();
			throw new Exception("更新数据失败!");
		}

	}
	public static void updateWithMapWithSession(Object data, HashMap dataMaps,DBSession hibernateSession)
			throws Exception {
		try {
			System.out.println("dataMaps:"+dataMaps);
			Map persistent = ConvertUtil.beanToMap(data);
			Set inf = dataMaps.keySet();

			Serializable id = null;
			String idField = "";
			Method[] m = data.getClass().getMethods();
			ok: for (int j = 0; j < m.length; j++) {
				if (m[j].isAnnotationPresent(javax.persistence.Id.class)) {
					id = (Serializable) m[j].invoke(data);
					idField = m[j].getName().substring(3).toLowerCase();
					break ok;
				}
			}

			if (!inf.contains(idField)) {
				Debug.info(idField);
				//inf.add(idField);
			}

			for (Object v : inf) {
				persistent.remove(v);
			}

			String[] igf = new String[persistent.size()];
			int len = 0;
			for (Object key : persistent.keySet()) {
				igf[len++] = (String) key;
			}
			Object data1 = hibernateSession.get(data.getClass().getName(), id);
			BeanUtils.copyProperties(data1, data);
			UpdateDataInfo(data1);
			hibernateSession.update(data1);
			hibernateSession.flush();
		} catch (Exception e) {
			e.printStackTrace();
			throw new Exception("更新数据失败!");
		}

	}
	public static void deleteDataObject(Object data) throws Exception {
		try {
			DBSession hibernateSession = (DBSession) dao.getSession();
			hibernateSession.delete(hibernateSession.merge(data));
		} catch (Exception e) {
			throw new Exception("删除数据失败!");
		}

	}

	public static void insertDataObject(Object data) throws Exception {
		try {
			InsertDataInfo(data);
			UpdateDataInfo(data);
			DBSession hibernateSession = (DBSession) dao.getSession();
			hibernateSession.save(data);
			hibernateSession.flush();
			hibernateSession.clear();
		} catch (Exception e) {
			e.printStackTrace();
			throw new Exception("新增数据失败!");
		}

	}

	public static void updateDataObject(Object data) throws Exception {
		try {
			UpdateDataInfo(data);
			DBSession hibernateSession = (DBSession) dao.getSession();
			hibernateSession.update(data);
			hibernateSession.flush();
		} catch (Exception e) {
			throw new Exception("更新数据失败!");
		}

	}
	public static void deleteDataObjectWithSession(Object data,DBSession hibernateSession) throws Exception {
		try {
			hibernateSession.delete(hibernateSession.merge(data));
		} catch (Exception e) {
			throw new Exception("删除数据失败!");
		}

	}

	public static void insertDataObjectWithSession(Object data ,DBSession hibernateSession) throws Exception {
		try {
			InsertDataInfo(data);
			UpdateDataInfo(data);
			hibernateSession.save(data);
			hibernateSession.flush();
			hibernateSession.clear();
		} catch (Exception e) {
			e.printStackTrace();
			throw new Exception("新增数据失败!");
		}

	}

	public static void updateDataObjectWithSession(Object data,DBSession hibernateSession) throws Exception {
		try {
			UpdateDataInfo(data);
			hibernateSession.update(data);
			hibernateSession.flush();
		} catch (Exception e) {
			throw new Exception("更新数据失败!");
		}

	}

	/**
	 * 
	 * @author Len
	 * @since 2014-3-25 下午9:25:20
	 * @param object
	 * @return
	 */
	protected static Map BeanToMap(Object object) {
		Map map = null;
		try {
			map = PropertyUtils.describe(object);
		} catch (IllegalAccessException e) {
			e.printStackTrace();
		} catch (InvocationTargetException e) {
			e.printStackTrace();
		} catch (NoSuchMethodException e) {
			e.printStackTrace();
		}
		return map;
	}

	protected static Object ConvertMap2Bean(Class type,
			HashMap<String, String> map) throws Exception {
		try {
			BeanInfo beanInfo = Introspector.getBeanInfo(type); // 获取类属性
			Object obj = type.newInstance(); // 创建 JavaBean 对象

			// 给 JavaBean 对象的属性赋值
			PropertyDescriptor[] propertyDescriptors = beanInfo
					.getPropertyDescriptors();
			for (int i = 0; i < propertyDescriptors.length; i++) {
				PropertyDescriptor descriptor = propertyDescriptors[i];
				String propertyName = descriptor.getName();

				if (map.containsKey(propertyName)) {
					// 下面一句可以 try 起来，这样当一个属性赋值失败的时候就不会影响其他属性赋值。
					Object value = map.get(propertyName);
					Object[] args = new Object[1];
					args[0] = value;
					descriptor.getWriteMethod().invoke(obj, args);
				}
			}
			return obj;
		} catch (Exception e) {
			throw new Exception(type.getName() + "转换失败!");
		}

	}

	protected static Class GetClassFromBeanName(String beanName)
			throws Exception {
		Class classType = null;

		if (beanName == null || "".equalsIgnoreCase(beanName)) {
			throw new Exception("beanName不能为空!");
		}

		try {
			System.out.println("静:"+beanName);
			classType = Class.forName(beanName);
		} catch (ClassNotFoundException e) {
			throw new Exception("获取" + beanName + "失败!");
		}

		return classType;
	}

	private static Object InsertDataInfo(Object o) throws Exception {
		String userid = Session.getCurrUser().getId();
		String username = Session.getCurrUser().getUsername();
		Date nowDate = new Date();
		Method muserid;
		Method musername;
		Method mnowDate;
		try {
			Method[] getMethod = o.getClass().getMethods();
			for (int i = 0; i < getMethod.length; i++) {
				String methodName = getMethod[i].getName();
				if (methodName == "setCreated_user_id") {
					muserid = o.getClass().getDeclaredMethod(
							"setCreated_user_id", String.class);
					muserid.invoke(o, userid);
				} else if (methodName == "setCreated_user_name") {
					musername = o.getClass().getDeclaredMethod(
							"setCreated_user_name", String.class);
					musername.invoke(o, username);
				} else if (methodName == "setCreation_date") {
					mnowDate = o.getClass().getDeclaredMethod(
							"setCreation_date", Date.class);
					mnowDate.invoke(o, nowDate);
				}
			}

		} catch (Exception e) {
			e.printStackTrace();
			throw new Exception("数据操作信息新增失败");
		}

		return o;
	}

	private static Object UpdateDataInfo(Object o) throws Exception {
		String userid = Session.getCurrUser().getId();
		String username = Session.getCurrUser().getUsername();
		Date nowDate = new Date();
		Method muserid;
		Method musername;
		Method mnowDate;
		try {
			Method[] getMethod = o.getClass().getMethods();
			for (int i = 0; i < getMethod.length; i++) {
				String methodName = getMethod[i].getName();
				if (methodName == "setLast_updated_user_id") {
					muserid = o.getClass().getDeclaredMethod(
							"setLast_updated_user_id", String.class);
					muserid.invoke(o, userid);
				} else if (methodName == "setLast_updated_user_name") {
					musername = o.getClass().getDeclaredMethod(
							"setLast_updated_user_name", String.class);
					musername.invoke(o, username);
				} else if (methodName == "setLast_updated_date") {
					mnowDate = o.getClass().getDeclaredMethod(
							"setLast_updated_date", Date.class);
					mnowDate.invoke(o, nowDate);
				}
			}

		} catch (Exception e) {
			throw new Exception("数据操作信息更新失败");
		}

		return o;
	}
	/**
	 * 保存数据至数据库
	 * @param sqlId 数据sqlID
	 * @param dbData 数据
	 * @return 执行结果（执行操作后，数据库受影响的行数,1:执行成功，0：执行失败)
	 * @throws Exception 可能的异常
	 */
	public static int saveData(DBSession session, String sql) throws org.hibernate.exception.ConstraintViolationException,org.hibernate.exception.SQLGrammarException,Exception {
		int result = 1;
		try {
			result=session.createSQLQuery(sql).executeUpdate();
		} catch(org.hibernate.exception.ConstraintViolationException e1){
			result = 0;
			e1.printStackTrace();
			throw e1;
		} catch (Exception e) {
			result = 0;
			e.printStackTrace();
			throw new Exception("数据保存失败，请检查！");
		}
		return result;
	}
	public static int saveDataBySqlMap(DBSession session, String sqlID, Map<String, Object> data) throws org.hibernate.exception.ConstraintViolationException,org.hibernate.exception.SQLGrammarException,Exception {
		int result = 1;
		try {
			result=session.createDySQLQuery(sqlID, data).executeUpdate();
		} catch(org.hibernate.exception.ConstraintViolationException e1){
			result = 0;
			e1.printStackTrace();
			throw e1;
		} catch (Exception e) {
			result = 0;
			e.printStackTrace();
			throw new Exception("数据保存失败，请检查！");
		}
		return result;
	}
	public static int saveDataBySql(DBSession session, String sql, Map<String, Object> data) throws org.hibernate.exception.ConstraintViolationException,org.hibernate.exception.SQLGrammarException,Exception {
		int result = 1;
		System.out.println(data);
		try {
			SQLQuery query=session.createSQLQuery(sql);
			QueryParameterImpl qp=new QueryParameterImpl();
			qp.initParameter(query,data);
			result = query.executeUpdate();
		} catch(org.hibernate.exception.ConstraintViolationException e1){
			result = 0;
			e1.printStackTrace();
			throw e1;
		} catch (Exception e) {
			result = 0;
			e.printStackTrace();
			throw new Exception("数据保存失败，请检查！");
		}
		return result;
	}
	
	
	private static t_handle getHandleData(String beanName, String mode, HashMap<String, Object> formDatas) {
		t_handle handle = null;
		Map<String, Object> filedMaps = BaseUtils.getDataBaseTableFiledMemos(); //数据库表字段及备注信息
		if (filedMaps == null) {
			System.out.println("当前数据库不支持日志功能");
			return null;
		}
		//System.out.println("数据字典信息："+filedMaps);
		//System.out.println("表单信息: "+formDatas);
		if(formDatas != null) {
			handle = new t_handle();
			handle.setHandle_id(UUID.randomUUID().toString().replaceAll("-", ""));
			handle.setHandler_id(Session.getCurrUser().getId());
			handle.setHandler_name(Session.getCurrUser().getUsername());
			if (beanName != null) {
				int index = beanName.lastIndexOf(".");
				String tableName = beanName.substring(index+1, beanName.length());
				handle.setHandle_target(tableName);
				Map<String, Object> filedMap = (Map<String, Object>) filedMaps.get(tableName);  //获取要业务表的字段信息，如果结果为null，表名该业务表未纳入日志记录的范围
				
				//System.out.println("======"+filedMap.get("logtest_text"));
				
				if (filedMap != null) {  //
					Map<String, Object> describeMap = new HashMap<String, Object>();
					for (String key : filedMap.keySet()) {
						//System.out.println(key + "--"+ formDatas.get(key.toLowerCase()));
						if (formDatas.get(key.toLowerCase()) != null && !"".equals(formDatas.get(key.toLowerCase()).toString())) {
							describeMap.put(filedMap.get(key).toString(), formDatas.get(key.toLowerCase()));
						}
					}

					String describes = describeMap.toString();
					
					handle.setDescribes(describes);
				} else {  //为纳入日志记录范围，不需记录日志
					return null;
				}
			} else {
				if (dyLogConfig != null && "true".equals(dyLogConfig)) {
					String describes = formDatas.toString();
					handle.setDescribes(describes);
				} else {
					return null;
				}
			}
			handle.setHandle_time(new Date());
			if ("insert".equalsIgnoreCase(mode)) {
				handle.setHandle_type("0");
				handle.setHandle_name("新增");
			} else if ("update".equalsIgnoreCase(mode)) {
				handle.setHandle_type("1");
				handle.setHandle_name("修改");
			} else if ("del".equalsIgnoreCase(mode)) {
				handle.setHandle_type("2");
				handle.setHandle_name("删除");
			} else if ("dy".equalsIgnoreCase(mode)) {
				handle.setHandle_type("3");
				handle.setHandle_name("动态调用");
			} else {
				handle.setHandle_type("-1");
				handle.setHandle_name("操作错误");
			}
		}
		return handle;
	}
	
	public static void saveLogs(boolean isExecuteSuccess, List<Map<String, Object>> formDatas, List<Map<String, Object>> modifiedDatas) {
		System.out.println("是否保存日志："+logConfig);
		if (logConfig != null && "true".equals(logConfig)) {
			if (BaseUtils.isLogAble) {
				DBSession logSession = DataBaseUtil.getStatelessHibernateSession();
				logSession.beginTransaction();
				try {
					//表单数据日志保存，可保存多个表单的日志
					for (int i = 0; formDatas != null && i < formDatas.size(); i++) {
						HashMap<String, Object> map = (HashMap<String, Object>) formDatas.get(i);  //一个表单的数据
						if (map.get("javaBeanName") != null) {
							HashMap<String, Object> formData = (HashMap<String, Object>) map.get("formData");
							String beanName = map.get("javaBeanName").toString();							
							String mode = (String) map.get("mode");
							t_handle obj = DataObjectUtils.getHandleData(beanName, mode,formData);  //产生的操作记录
							if (obj != null) {
								if (isExecuteSuccess) {
									obj.setStatus("成功");
								} else {
									obj.setStatus("失败");
								}
								System.out.println("即将保存表单日志");
								logSession.save(obj);
							}
						}
					}
					//可编辑表格的日志保存，可保存多个可编辑表格，每个可编辑表格可多行数据
					for (int k = 0; modifiedDatas !=null && k < modifiedDatas.size(); k++) {
						HashMap<String, HashMap<String, Object>> modifiedData 
							= (HashMap<String, HashMap<String, Object>>) modifiedDatas.get(k).get("modifiedData"); //一个表格的数据
						String beanName = (String) modifiedDatas.get(k).get("javaBeanName");
						for (String key : modifiedData.keySet()) {   //一个表格的多行数据
							HashMap<String, Object> data = modifiedData.get(key);
							String mode = (String) data.get(CommonUtils.MODIFIED_MODE);
							t_handle obj = DataObjectUtils.getHandleData(beanName, mode, data);  //产生的操作记录
							if (obj != null) {
								if (isExecuteSuccess) {
									obj.setStatus("成功");
								} else {
									obj.setStatus("失败");
								}
								
								logSession.save(obj);
							}
						}
					}
					logSession.flush();
					logSession.commit();
				} catch (Exception e) {
					logSession.rollback();
					e.printStackTrace();
				}
			} else {
				System.out.println("当前数据库不支持日志功能");
			}
		}
	}
}
