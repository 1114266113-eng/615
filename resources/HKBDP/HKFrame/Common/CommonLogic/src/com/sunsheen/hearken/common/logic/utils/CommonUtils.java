package com.sunsheen.hearken.common.logic.utils;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.hibernate.Query;
import org.hibernate.SQLQuery;
import org.hibernate.transform.Transformers;
import org.jboss.seam.ScopeType;
import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.Scope;
import org.jboss.seam.annotations.remoting.WebRemote;

import com.sunsheen.gbd.excelimport.imp.CommonDataValidator;
import com.sunsheen.gbd.excelimport.strategy.DataValidator;
import com.sunsheen.jfids.commons.beanutils.BeanUtils;
import com.sunsheen.jfids.system.base.composite.data.query.QueryParameterImpl;
import com.sunsheen.jfids.system.base.dysql.map.DynamicSqlMap;
import com.sunsheen.jfids.system.config.Configs;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.system.init.SystemInit;
import com.sunsheen.jfids.system.security.login.Session;
import com.sunsheen.jfids.system.sysman.ISysUser;
import com.sunsheen.jfids.util.DataBaseUtil;


/**
 * 統一调用后台入口控制类
 * 
 * @author Len
 * @date 2014-4-10上午9:57:39
 */
@Name("com.sunsheen.hearken.common.logic.utils.CommonUtils")
//@Scope(ScopeType.SESSION)
@Scope(ScopeType.CONVERSATION)
public class CommonUtils {
	
	public final static String DYNAMIC_ISBEFORE = "isBefore";
	public final static String DYNAMIC_LOGICPATH = "logicPath";
	public final static String DYNAMIC_LOGICTYPE = "logicType";
	public final static String DYNAMIC_PARAMJSON = "paramJson";
	public final static String MODIFIED_MODE = "$MODE";

	// 返回参数中Key
	public final static String RETCODE = "retcode";
	public final static String RETMSG = "retmsg";

	// 成功、失败标志
	public final static String SUCCESS = "1";
	public final static String FAILURE = "0";

	private boolean validate=false;
	private DataValidator validator=null;

	private ISysUser currUser = null;
	
	/**
	 * 直接动态调用方式
	 * 
	 * @author 淞幸科技
	 * @since 2015-9-2 
	 * @param datas 业务参数说明
	 * @param dynamicInvoke 动态调用参数说明
	 * @return HashMap retcode:1/y/yes(操作成功); retmsg:说明; 注意：retcode 必须返回</b>
	 */
	@WebRemote
	public HashMap dynamicInvokedSimple(HashMap<String, Object> datas,
			HashMap<String, Object> dynamicInvoke) {
		boolean isExecuteSuccess = true;
		HashMap ret = new HashMap();
		DBSession hibernateSession = DataBaseUtil.getHibernateSession();
		hibernateSession.beginTransaction();
		try {
			ret = DataObjectUtils.DynamicInvokedSimple(datas, dynamicInvoke);  //执行动态调用，发生异常则转到catch执行
			if (!BaseUtils.isSuccess(ret.get(RETCODE))) { //执行失败，回滚事务
				isExecuteSuccess = false;
				//ret.put(RETMSG, "操作失败!");
				hibernateSession.rollback();
			} else {  //执行成功，提交事务
				//ret.put(RETMSG, "操作成功!");
				hibernateSession.commit();
			}
		} catch (Exception e) {
			e.printStackTrace();
			isExecuteSuccess = false;
			hibernateSession.rollback();
			ret.put(RETCODE, FAILURE);
			ret.put(RETMSG, e.getMessage());
		}
		//+++++++ 保存日志信息
		List<Map<String, Object>> logDatas = new ArrayList<Map<String, Object>>();
		Map<String, Object> map = new HashMap<String, Object>();
		map.put("mode", "dy");
		map.put("formData", datas);
		logDatas.add(map);
//		DataObjectUtils.saveLogs(isExecuteSuccess, logDatas, null); 
		hibernateSession.close();
		return ret;
	}

	/**
	 * 通过Form方式提交后台，可具备前置或后置事件
	 * 
	 * @author 淞幸科技
	 * @since 2015-9-1 
	 * @param formDatas 业务参数
	 * @param beanName 需要进行转换的实体对象的全路径
	 * @param mode 业务数据(主体操作)的类型
	 * @param dynamicInvoke 动态调用方式,可进行前置、后置; isBefore：是否前置(1,y,yes); logicPath： 逻辑处理地址</li> <li>logicType： 逻辑类型(java,bix); paramsStr： 参数
	 * @return HashMap retcode:1/y/yes(操作成功); retmsg:说明; 注意：retcode 必须返回
	 */
	@WebRemote
	public HashMap saveForm(HashMap<String, Object> formDatas, String beanName,
			String mode, HashMap<String, Object> dynamicInvoke) {
		boolean isExecuteSuccess = true;
		System.err.println(1111);
		System.out.println(mode+"=================="+formDatas);
		HashMap ret = new HashMap();
		DBSession hibernateSession = DataBaseUtil.getHibernateSession();
		hibernateSession.beginTransaction();
		try {
			ret = DataObjectUtils.DynamicInvoked(formDatas, dynamicInvoke, "1/y/yes");  //如果前置事件为空，将返回成功标识
			if (!BaseUtils.isSuccess(ret.get(RETCODE))) {   //执行失败,将回滚，跳过else到结束
				isExecuteSuccess = false;
				ret.put(RETMSG, "操作失败!");
				hibernateSession.rollback();
			} else {   //+++++++   //说明成功了
				/*处理核心业务，如果此过程发生异常，则转去catch执行*/
				Object o = DataObjectUtils.ConvertMapToBean(beanName, formDatas);
				if (DataObjectUtils.MODE_INSERT.equalsIgnoreCase(mode)) {
					DataObjectUtils.insertDataObject(o);
				} else if (DataObjectUtils.MODE_MOD.equalsIgnoreCase(mode)) {
					DataObjectUtils.updateWithMap(o, formDatas);
				} else if (DataObjectUtils.MODE_DEL.equalsIgnoreCase(mode)) {
					DataObjectUtils.deleteDataObject(o);
				} else if (DataObjectUtils.MODE_AUTO.equalsIgnoreCase(mode)) {
					String id = getBeanIdValue(o);
					if (id == null || id.equals("")) {
						DataObjectUtils.insertDataObject(o);
					} else {
						DataObjectUtils.updateWithMap(o, formDatas);
					}
				}
				HashMap map1 = (HashMap) DataObjectUtils.BeanToMap(o);// 防止后置在处理后置逻辑时，o对象中多余的数据被过滤掉
				formDatas.putAll(map1);
				ret.putAll(DataObjectUtils.DynamicInvoked(formDatas, dynamicInvoke,"0/n/no"));// 有些时候需要从前置逻辑中传回数据，故不能直接用=
				//如果dynamicInvoke为null，ret将返回成功标识
				if (!BaseUtils.isSuccess(ret.get(RETCODE))) { //执行失败，回滚事务
					isExecuteSuccess = false;
					ret.put(RETMSG, "操作失败!");
					hibernateSession.rollback(); 
				} else {  //没有后置事件或后置事件执行成功，提交事务
					ret.put(RETMSG, "操作成功!");
					hibernateSession.commit();  
				}
			}
		} catch (Exception e) {
			isExecuteSuccess = false;
			e.printStackTrace();
			hibernateSession.rollback();
			ret.put(RETCODE, FAILURE);
			ret.put(RETMSG, e.getMessage());
		}
		//+++++++ 保存日志信息
		List<Map<String, Object>> logDatas = new ArrayList<Map<String, Object>>();
		Map<String, Object> map = new HashMap<String, Object>();
		map.put("javaBeanName", beanName);
		map.put("mode", mode);
		map.put("formData", formDatas);
		logDatas.add(map);
		//DataObjectUtils.saveLogs(isExecuteSuccess, logDatas, null); 
		hibernateSession.close();
		return ret;
	}

	/**
	 * 通过Form方式提交后台,同时具备前置逻辑和后置逻辑
	 * 
	 * @author 淞幸科技
	 * @since 2015-9-2
	 * @param formDatas 业务参数
	 * @param beanName 需要进行转换的实体对象的全路径
	 * @param mode 业务数据(主体操作)的类型
	 * @param beforeDynamicInvoke 动态调用方式,可进行前置、后置;isBefore：是否前置(1,y,yes);logicPath： 逻辑处理地址;logicType： 逻辑类型(java,bix);paramsStr： 参数
	 * @param afterDynamicInvoke 动态调用方式,可进行前置、后置;isBefore：是否前置(1,y,yes);logicPath： 逻辑处理地址;logicType： 逻辑类型(java,bix);paramsStr： 参数
	 * @return HashMap retcode:1/y/yes(操作成功);retmsg:说明;注意：retcode 必须返回
	 */
	@WebRemote
	public HashMap saveForm4BefAndAft(HashMap<String, Object> formDatas, String beanName, String mode,
			HashMap<String, Object> beforeDynamicInvoke, HashMap<String, Object> afterDynamicInvoke) {
		boolean isExecuteSuccess = true;
		HashMap ret = new HashMap();
		DBSession hibernateSession = DataBaseUtil.getHibernateSession();
		hibernateSession.beginTransaction();
		try {
			ret = DataObjectUtils.DynamicInvoked(formDatas, beforeDynamicInvoke, "1/y/yes");  //执行前置事件，如没有，则返回成功标识
			if (!BaseUtils.isSuccess(ret.get(RETCODE))) {  //表示前置事件执行失败，将回滚事务，跳过else
				isExecuteSuccess = false;
				ret.put(RETMSG, "操作失败!");
				hibernateSession.rollback();
			} else {  //前置执行成功，继续
				/*处理核心业务，如果此过程发生异常，则转去catch执行*/
				Object o = DataObjectUtils.ConvertMapToBean(beanName, formDatas);
				if (DataObjectUtils.MODE_INSERT.equalsIgnoreCase(mode)) {
					DataObjectUtils.insertDataObject(o);
				} else if (DataObjectUtils.MODE_MOD.equalsIgnoreCase(mode)) {
					DataObjectUtils.updateWithMap(o, formDatas);
				} else if (DataObjectUtils.MODE_DEL.equalsIgnoreCase(mode)) {
					DataObjectUtils.deleteDataObject(o);
				}
				// 防止后置在处理后置逻辑时，o对象中多余的数据被过滤掉
				HashMap map1 = (HashMap) DataObjectUtils.BeanToMap(o);
				formDatas.putAll(map1);
				ret = DataObjectUtils.DynamicInvoked(formDatas, afterDynamicInvoke, "0/n/no"); //执行后置事件，如没有，则返回成功标识				
				if (!BaseUtils.isSuccess(ret.get(RETCODE))) {  //表示后置事件执行失败，将回滚事务，
					isExecuteSuccess = false;
					ret.put(RETMSG, "操作失败!");
					hibernateSession.rollback();
				} else {               //没有后置事件或后置事件执行成功，提交事务      
					ret.put(RETMSG, "操作成功!");            
					hibernateSession.commit();
				}
			}
		} catch (Exception e) {
			isExecuteSuccess = false;
			e.printStackTrace();
			hibernateSession.rollback();
			ret.put(RETCODE, FAILURE);
			ret.put(RETMSG, e.getMessage());
		}
		//+++++++ 保存日志信息
		List<Map<String, Object>> logDatas = new ArrayList<Map<String, Object>>();
		Map<String, Object> map = new HashMap<String, Object>();
		map.put("javaBeanName", beanName);
		map.put("mode", mode);
		map.put("formData", formDatas);
		logDatas.add(map);
		//	DataObjectUtils.saveLogs(isExecuteSuccess, logDatas, null); 
		return ret;

	}

	/**
	 * 通过EditorGrid方式提交后台
	 * 
	 * @author 淞幸科技
	 * @since 2015-9-6
	 * @param modifiedDatas  EditorGrid中获得的modifiedDatas对象
	 * @param beanName 需要进行转换的实体对象的全路径
	 * @param dynamicInvoke 动态调用方式,可进行前置、后置;isBefore：是否前置(1,y,yes);logicPath： 逻辑处理地址;logicType： 逻辑类型(java,bix);paramsStr： 参数
	 * @return HashMap retcode:1/y/yes(操作成功);retmsg:说明;注意：retcode 必须返回
	 */
	@WebRemote
	public HashMap saveEditorGrid(HashMap<String, HashMap<String, Object>> modifiedDatas, String beanName, HashMap<String, Object> dynamicInvoke) {
		boolean isExecuteSuccess = true;
		HashMap ret = new HashMap();

		ArrayList<HashMap<String, Object>> insertLists = new ArrayList<HashMap<String, Object>>();
		ArrayList<HashMap<String, Object>> updateLists = new ArrayList<HashMap<String, Object>>();
		ArrayList<HashMap<String, Object>> deleteLists = new ArrayList<HashMap<String, Object>>();

		ArrayList<HashMap<String, Object>> afterInsertLists = new ArrayList<HashMap<String, Object>>();
		ArrayList<HashMap<String, Object>> afterUpdateLists = new ArrayList<HashMap<String, Object>>();
		for (String key : modifiedDatas.keySet()) {
			HashMap<String, Object> modifiedData = modifiedDatas.get(key);
			String mode = (String) modifiedData.get(MODIFIED_MODE);
			if (DataObjectUtils.MODE_INSERT.equalsIgnoreCase(mode)) {
				insertLists.add(modifiedData);
			} else if (DataObjectUtils.MODE_MOD.equalsIgnoreCase(mode)) {
				updateLists.add(modifiedData);
			} else if (DataObjectUtils.MODE_DEL.equalsIgnoreCase(mode)) {
				deleteLists.add(modifiedData);
			}
		}
		DBSession hibernateSession = DataBaseUtil.getHibernateSession();
		hibernateSession.beginTransaction();
		try {
			//前置事件
			ret = DataObjectUtils.DynamicInvoked(insertLists, updateLists, deleteLists, dynamicInvoke, "1/y/yes");
			if (!BaseUtils.isSuccess(ret.get(RETCODE))) {
				isExecuteSuccess = false;
				ret.put(RETMSG, "操作失败!");
				hibernateSession.rollback();
				//return ret;
			} else {
				for (int i = 0; i < insertLists.size(); i++) {  //新增的数据
					Object o = DataObjectUtils.ConvertMapToBean(beanName, insertLists.get(i));
					DataObjectUtils.insertDataObject(o);
					// 防止后置在处理后置逻辑时，o对象中多余的数据被过滤掉
					HashMap initMap = insertLists.get(i);
					HashMap map1 = (HashMap) DataObjectUtils.BeanToMap(o);
					initMap.putAll(map1);
					afterInsertLists.add(initMap);
				}
				for (int i = 0; i < updateLists.size(); i++) {   //修改的数据
					Object o = DataObjectUtils.ConvertMapToBean(beanName, updateLists.get(i));
					DataObjectUtils.updateWithMap(o, updateLists.get(i));
					// 防止后置在处理后置逻辑时，o对象中多余的数据被过滤掉
					HashMap initMap = updateLists.get(i);
					HashMap map1 = (HashMap) DataObjectUtils.BeanToMap(o);
					initMap.putAll(map1);
					afterUpdateLists.add(initMap);
				}
				for (int i = 0; i < deleteLists.size(); i++) {   //删除的数据
					Object o = DataObjectUtils.ConvertMapToBean(beanName, deleteLists.get(i));
					DataObjectUtils.deleteDataObject(o);
				}
				//执行后置事件
				ret = DataObjectUtils.DynamicInvoked(afterInsertLists, afterUpdateLists, deleteLists, dynamicInvoke, "0/n/no");
	
				if (!BaseUtils.isSuccess(ret.get(RETCODE))) {
					isExecuteSuccess = false;
					ret.put(RETMSG, "操作失败!");
					hibernateSession.rollback();
					//return ret;
				} else {
					ret.put(RETMSG, "操作成功!");
					hibernateSession.commit();
				}
			}
		} catch (Exception e) {
			isExecuteSuccess = false;
			e.printStackTrace();
			ret.put(RETCODE, FAILURE);
			ret.put(RETMSG, e.getMessage());
			hibernateSession.rollback();
			//return ret;
		}
		//+++++++ 保存日志信息
		List<Map<String, Object>> logDatas = new ArrayList<Map<String, Object>>();
		Map<String, Object> map = new HashMap<String, Object>();
		map.put("javaBeanName", beanName);
		map.put("modifiedData", modifiedDatas);
		logDatas.add(map);
		//DataObjectUtils.saveLogs(isExecuteSuccess, null, logDatas); 
		hibernateSession.close();
		return ret;
	}

	/**
	 * 处理主表与明细表一起提交
	 * 
	 * @author 淞幸科技
	 * @since 2015-9-6
	 * @param 业务参数
	 * @param beanName 需要进行转换的实体对象的全路径
	 * @param mode 业务数据(主体操作)的类型
	 * @param modifiedDatas EditorGrid中获得的modifiedDatas对象
	 * @param dynamicInvoke 动态调用方式,可进行前置、后置;isBefore：是否前置(1,y,yes);logicPath： 逻辑处理地址;logicType： 逻辑类型(java,bix);paramsStr： 参数.
	 * @param foreignKey 指定外键
	 * @return HashMap retcode:1/y/yes(操作成功);retmsg:说明;注意：retcode 必须返回.
	 */
	@WebRemote
	public HashMap saveFormDataAndEditorGrid(HashMap<String, Object> formDatas, String fromBeanName, String mode, HashMap<String, HashMap<String, Object>> modifiedDatas,
			String gridBeanName, HashMap<String, Object> dynamicInvoke, String foreignKey) {
		boolean isExecuteSuccess = true;
		HashMap ret = new HashMap();
		DBSession hibernateSession = DataBaseUtil.getHibernateSession();
		hibernateSession.beginTransaction();
		try {
			ret.putAll(DataObjectUtils.DynamicInvoked(formDatas, dynamicInvoke, "1/y/yes"));
			if (!BaseUtils.isSuccess(ret.get(RETCODE))) {
				isExecuteSuccess = false;
				hibernateSession.rollback();
				//return ret;
			} else { 
				Object o = DataObjectUtils .ConvertMapToBean(fromBeanName, formDatas);
				if (DataObjectUtils.MODE_INSERT.equalsIgnoreCase(mode)) {
					DataObjectUtils.insertDataObject(o);
				} else if (DataObjectUtils.MODE_MOD.equalsIgnoreCase(mode)) {
					DataObjectUtils.updateWithMap(o, formDatas);
				} else if (DataObjectUtils.MODE_DEL.equalsIgnoreCase(mode)) {
					DataObjectUtils.deleteDataObject(o);
				} else if (DataObjectUtils.MODE_AUTO.equalsIgnoreCase(mode)) {
					String id = getBeanIdValue(o);
					if (id == null || "".equals(id.trim())) {
						DataObjectUtils.insertDataObject(o);
					} else {
						DataObjectUtils.updateWithMap(o, formDatas);
					}
				}
	
				String fromBeanPKId = getBeanIdValue(o);
				ArrayList<HashMap<String, Object>> insertLists = new ArrayList<HashMap<String, Object>>();
				ArrayList<HashMap<String, Object>> updateLists = new ArrayList<HashMap<String, Object>>();
				ArrayList<HashMap<String, Object>> deleteLists = new ArrayList<HashMap<String, Object>>();
				for (String key : modifiedDatas.keySet()) {
					HashMap<String, Object> modifiedData = modifiedDatas.get(key);
					String mode1 = modifiedData.get(MODIFIED_MODE).toString();
					if (DataObjectUtils.MODE_INSERT.equalsIgnoreCase(mode1)) {
						modifiedData.put(foreignKey, fromBeanPKId);
						insertLists.add(modifiedData);
					} else if (DataObjectUtils.MODE_MOD.equalsIgnoreCase(mode1)) {
						updateLists.add(modifiedData);
					} else if (DataObjectUtils.MODE_DEL.equalsIgnoreCase(mode1)) {
						deleteLists.add(modifiedData);
					}
				}
	
				for (int i = 0; i < insertLists.size(); i++) {
					Object o1 = DataObjectUtils.ConvertMapToBean(gridBeanName, insertLists.get(i));
					DataObjectUtils.insertDataObject(o1);
				}
				for (int i = 0; i < updateLists.size(); i++) {
					Object o1 = DataObjectUtils.ConvertMapToBean(gridBeanName, updateLists.get(i));
					DataObjectUtils.updateWithMap(o1, updateLists.get(i));
				}
				for (int i = 0; i < deleteLists.size(); i++) {
					Object o1 = DataObjectUtils.ConvertMapToBean(gridBeanName, deleteLists.get(i));
					DataObjectUtils.deleteDataObject(o1);
				}
				//执行到此，表示未发生异常，执行成功
				ret.put(RETCODE, SUCCESS);
				ret.put(RETMSG, "操作成功!");
				ret.putAll(DataObjectUtils.DynamicInvoked(formDatas, dynamicInvoke, "0/n/no"));

				if (!BaseUtils.isSuccess(ret.get(RETCODE))) {
					isExecuteSuccess = false;
					hibernateSession.rollback();
					//return ret;
				} else {
					hibernateSession.commit();
				}
			}
		} catch (Exception e) {
			isExecuteSuccess = false;
			e.printStackTrace();
			hibernateSession.rollback();
			ret.put(RETCODE, FAILURE);
			ret.put(RETMSG, e.getMessage());
			//return ret;
		}
		//+++++++ 保存日志信息
		List<Map<String, Object>> formLogDatas = new ArrayList<Map<String, Object>>();
		Map<String, Object> formMap = new HashMap<String, Object>();
		formMap.put("javaBeanName", fromBeanName);
		formMap.put("formData", formDatas);
		formLogDatas.add(formMap);
		
		List<Map<String, Object>> gridLogDatas = new ArrayList<Map<String, Object>>();
		Map<String, Object> gridMap = new HashMap<String, Object>();
		gridMap.put("javaBeanName", gridBeanName);
		gridMap.put("modifiedData", modifiedDatas);
		gridLogDatas.add(gridMap);
		hibernateSession.close();
		//	DataObjectUtils.saveLogs(isExecuteSuccess, formLogDatas, gridLogDatas); 
		return ret;
	}

	/**
	 * 获取指定Bean中ID的值
	 * 
	 * @author Len
	 * @since 2014-4-11 下午3:50:20
	 * @param o 指定的Bean对象
	 * @return 主键的值
	 * @throws Exception 获取失败
	 */
	protected static String getBeanIdValue(Object o) throws Exception {
		String idField = "";
		Method[] m = o.getClass().getMethods();
		ok: for (int k = 0; k < m.length; k++) {
			if (m[k].isAnnotationPresent(javax.persistence.Id.class)) {
				idField = m[k].getName().substring(3).toLowerCase();
				break ok;
			}
		}
		try {
			return BeanUtils.getProperty(o, idField);
		} catch (Exception e) {
			e.printStackTrace();
			throw new Exception("获取主键值失败");
		}
	}

	/**
	 * 通过sql语句获得结果集
	 * 
	 * @author Len
	 * @since 2014-8-2 下午12:25:20
	 * @param sql
	 * @return List null</b>:sql语句为空</li> <li><b>list.size=0</b>:查询结果为空或未查询到数据 
	 * @throws Exception
	 */
	public static List<Map<String, Object>> getListBySql(String sql) throws Exception {
		if (sql == null || "".equals(sql)) {
			return null;
		}
		DBSession hibernateSession = DataBaseUtil.getHibernateSession();
		SQLQuery query = hibernateSession.createSQLQuery(sql);
		query.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP);
		List<Map<String, Object>> ls = query.list();

		if (ls == null) {
			return new ArrayList<Map<String, Object>>();
		}

		return ls;
	}
	
	public static List<Map<String, Object>> getListBySqlMap(String sqlId, Map<String, Object> paraMap) throws Exception {
		if (sqlId == null || "".equals(sqlId)) {
			return null;
		}
		DBSession hibernateSession = DataBaseUtil.getHibernateSession();
		SQLQuery query = hibernateSession.createDySQLQuery(sqlId, paraMap);
		query.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP);
		List<Map<String, Object>> ls = query.list();

		if (ls == null) {
			return new ArrayList<Map<String, Object>>();
		}

		return ls;
	}

	/**
	 * 通过sql语句执行
	 * 
	 * @author Len
	 * @since 2014-8-2 下午12:32:12
	 * @param sql  执行的sql语句
	 * @param paraMap  参数
	 * @return 执行后影响的行数，<b>-1</b>：sql语句为空
	 * @throws Exception
	 */
	public static int executeBySql(String sql, Map<String, Object> paraMap) throws Exception {
		if (sql == null || "".equals(sql)) {
			return -1;
		}
		DBSession hibernateSession = DataBaseUtil.getHibernateSession();
		DBSession hibernateSession2 = DataBaseUtil.getHibernateSession();
		DynamicSqlMap dynamicSqlMap = SystemInit.dynamicSQLMapping.getSql(sql, new HashMap());
		String realSql =dynamicSqlMap.getSql().toString();
		String firstLetter=realSql.trim().substring(0, 2);
	    String[] array = realSql.trim().replaceAll(" +"," ").split(" ");
	    String table = array[2].trim();	
	    Map<String, Object> paraData = new HashMap<String, Object>();
	    String handle_id = UUID.randomUUID().toString().replaceAll("-", "");
	    paraData.put("handle_id", handle_id);
		if(firstLetter.equalsIgnoreCase("in")){//新增sql
			paraData.put("handle_type", "0");
			paraData.put("handle_name", "新增");
		}else if(firstLetter.equalsIgnoreCase("up")){//修改sql
			paraData.put("handle_type", "1");
			paraData.put("handle_name", "修改");
		}else if(firstLetter.equalsIgnoreCase("de")){//删除sql
			//删除逻辑：将类似 delte from in_config where 
			paraData.put("handle_type", "2");
			paraData.put("handle_name", "删除");
		}
		paraData.put("handler_id", Session.getCurrUser().getId());
		paraData.put("handler_name", Session.getCurrUser().getUsername());
		paraData.put("handle_target", table);	
		System.out.println("paraData:"+paraData);
		SQLQuery querytrad = hibernateSession.createDySQLQuery(sql, paraMap);
		Query querysequence = new QueryParameterImpl().initParameter(querytrad, paraMap);
		int executResult = querysequence.executeUpdate();
		
		
		
		if(executResult>0){
			paraData.put("status", "成功");
		}else{
			paraData.put("status", "失败");
			
		}
		//hibernateSession2.createDySQLQuery("Handle.insertHandle", paraData).executeUpdate();
		
		return executResult;

	}
	public static int executeBySqlWithSession(String sql, Map<String, Object> paraMap,DBSession hibernateSession) throws Exception {
		if (sql == null || "".equals(sql)) {
			return -1;
		}
		DynamicSqlMap dynamicSqlMap = SystemInit.dynamicSQLMapping.getSql(sql, new HashMap());
		String realSql =dynamicSqlMap.getSql().toString();
		String firstLetter=realSql.trim().substring(0, 2);
	    String[] array = realSql.trim().replaceAll(" +"," ").split(" ");
	    String table = array[2].trim();	
	    Map<String, Object> paraData = new HashMap<String, Object>();
	    String handle_id = UUID.randomUUID().toString().replaceAll("-", "");
	    paraData.put("handle_id", handle_id);
		if(firstLetter.equalsIgnoreCase("in")){//新增sql
			paraData.put("handle_type", "0");
			paraData.put("handle_name", "新增");
		}else if(firstLetter.equalsIgnoreCase("up")){//修改sql
			paraData.put("handle_type", "1");
			paraData.put("handle_name", "修改");
		}else if(firstLetter.equalsIgnoreCase("de")){//删除sql
			//删除逻辑：将类似 delte from in_config where 
			paraData.put("handle_type", "2");
			paraData.put("handle_name", "删除");
		}
		paraData.put("handler_id", Session.getCurrUser().getId());
		paraData.put("handler_name", Session.getCurrUser().getUsername());
		paraData.put("handle_target", table);	
		
		System.out.println("===sql=="+sql);

		SQLQuery querytrad = hibernateSession.createDySQLQuery(sql, paraMap);
		Query querysequence = new QueryParameterImpl().initParameter(querytrad, paraMap);
		int executResult = querysequence.executeUpdate();
		
		
		
		if(executResult>0){
			paraData.put("status", "成功");
		}else{
			paraData.put("status", "失败");
			
		}
		//hibernateSession2.createDySQLQuery("Handle.insertHandle", paraData).executeUpdate();
		
		return executResult;

	}

	/**
	 * 操作多bean
	 * 
	 * @author 淞幸科技
	 * @since 2015-9-6
	 * @param formDatas 多个表单数据
	 * @param modifiedDatas 多个表格数据
	 * @param dynamicInvoke 动态调用数据
	 * @return 执行结果
	 */
	@WebRemote
	public HashMap saveMultiBean(List<Map<String, Object>> formDatas, List<Map<String, Object>> modifiedDatas, HashMap<String, Object> dynamicInvoke) {
		
		boolean isExecuteSuccess = true;
		HashMap ret = new HashMap();
		DBSession hibernateSession = DataBaseUtil.getHibernateSession();
		hibernateSession.beginTransaction();
		try {
			//前置调用执行
			ret = DataObjectUtils.DynamicInvoked(formDatas, modifiedDatas, dynamicInvoke,"1/y/yes");
			if (!BaseUtils.isSuccess(ret.get(RETCODE))) { //前置失败
				isExecuteSuccess = false;
				if( ret.get(RETMSG)== null || "".equals(ret.get(RETMSG))){
					ret.put(RETMSG, "操作失败!");
				}
				hibernateSession.rollback();
			} else {
				//处理多个表单数据
				for (int i = 0; formDatas != null && i < formDatas.size(); i++) {
					HashMap<String, Object> map = (HashMap<String, Object>) formDatas.get(i);
					HashMap<String, Object> formData = (HashMap<String, Object>) map.get("formData");
					Object beanName = map.get("javaBeanName");
					Object sqlId = map.get("sqlIdValue");
					if (beanName != null) { //基于实体（bean）
						String mode = (String) map.get("mode");
						Object o = DataObjectUtils.ConvertMapToBean(beanName.toString(), formData);  //根据beanName,完成Map转成Bean
						if (DataObjectUtils.MODE_INSERT.equalsIgnoreCase(mode)) {
							DataObjectUtils.insertDataObject(o); //新增
						} else if (DataObjectUtils.MODE_MOD.equalsIgnoreCase(mode)) {
							DataObjectUtils.updateWithMap(o, formData); //修改
						} else if (DataObjectUtils.MODE_DEL.equalsIgnoreCase(mode)) {
							DataObjectUtils.deleteDataObject(o); //删除
						} else if (DataObjectUtils.MODE_AUTO.equalsIgnoreCase(mode)) {  //未指定mode
							String id = getBeanIdValue(o);
							if (id == null || id.equals("")) {
								DataObjectUtils.insertDataObject(o);
							} else {
								DataObjectUtils.updateWithMap(o, formData);
							}
						}
					}
					if (sqlId != null) {  //基于Sql
						executeBySql(sqlId.toString(), formData);
					}
				}
				//处理多个表格数据
				//System.out.println("表格数据大小："+modifiedDatas.size()+";"+modifiedDatas);
				for (int k = 0; modifiedDatas !=null && k < modifiedDatas.size(); k++) {
					HashMap<String, HashMap<String, Object>> modifiedData 
						= (HashMap<String, HashMap<String, Object>>) modifiedDatas.get(k).get("modifiedData"); //一个表格的数据
					String beanName = (String) modifiedDatas.get(k).get("javaBeanName");
					
					ArrayList<HashMap<String, Object>> insertLists = new ArrayList<HashMap<String, Object>>(); //新增的行
					ArrayList<HashMap<String, Object>> updateLists = new ArrayList<HashMap<String, Object>>(); //修改的行
					ArrayList<HashMap<String, Object>> deleteLists = new ArrayList<HashMap<String, Object>>(); //删除的行
					//循环处理mode，将不同mode的数据加入到不同的List中
					for (String key : modifiedData.keySet()) { 
						HashMap<String, Object> data = modifiedData.get(key);
						String mode = (String) data.get(MODIFIED_MODE);
						if (DataObjectUtils.MODE_INSERT.equalsIgnoreCase(mode)) {
							insertLists.add(data);  //新增的数据
						} else if (DataObjectUtils.MODE_MOD.equalsIgnoreCase(mode)) {
							updateLists.add(data);  //修改的数据
						} else if (DataObjectUtils.MODE_DEL.equalsIgnoreCase(mode)) {
							deleteLists.add(data);  //删除的数据
						}
					}
					//新增数据
					for (int i = 0; i < insertLists.size(); i++) {
						Object o = DataObjectUtils.ConvertMapToBean(beanName,insertLists.get(i));
						DataObjectUtils.insertDataObject(o);
					}
					//修改数据
					for (int i = 0; i < updateLists.size(); i++) {
						Object o = DataObjectUtils.ConvertMapToBean(beanName,updateLists.get(i));
						DataObjectUtils.updateWithMap(o, updateLists.get(i));
					}
					//删除数据
					for (int i = 0; i < deleteLists.size(); i++) {
						Object o = DataObjectUtils.ConvertMapToBean(beanName,deleteLists.get(i));
						DataObjectUtils.deleteDataObject(o);
					}
	
				}
				// 有些时候需要从前置逻辑中传回数据，故不能直接用=
				ret.putAll(DataObjectUtils.DynamicInvoked(formDatas, modifiedDatas, dynamicInvoke, "0/n/no"));
				if (!BaseUtils.isSuccess(ret.get(RETCODE))) {
					isExecuteSuccess = false;
					ret.put(RETMSG, "操作失败!");
					hibernateSession.rollback();
					//return ret;
				} else {
					ret.put(RETMSG, "操作成功!");
					hibernateSession.commit();
				}
			}
		} catch (Exception e) {
			isExecuteSuccess = false;
			e.printStackTrace();
			hibernateSession.rollback();
			ret = new HashMap();
			ret.put(RETCODE, FAILURE);
			ret.put(RETMSG, e.getMessage());
		}
		hibernateSession.close();
		//+++++++ 保存日志信息
		//	DataObjectUtils.saveLogs(isExecuteSuccess, formDatas, modifiedDatas); 
		return ret;
	}
	/**
	 * 
	 * @param formDatas
	 * @param modifiedDatas
	 * @param dynamicInvoke
	 * @param sessionCfg   数据库连接
	 * @return
	 */
	@WebRemote
	public HashMap saveMultiBeanOnSession(List<Map<String, Object>> formDatas, List<Map<String, Object>> modifiedDatas, HashMap<String, Object> dynamicInvoke,String sessionCfg) {
		boolean isExecuteSuccess = true;
		HashMap ret = new HashMap();
		System.out.println("++++++++++++++++++++"+Configs.get(sessionCfg));
		DBSession hibernateSession = DataBaseUtil.getHibernateSession(Configs.get(sessionCfg));
		hibernateSession.beginTransaction();
		try {
			//前置调用执行
			ret = DataObjectUtils.DynamicInvoked(formDatas, modifiedDatas, dynamicInvoke,"1/y/yes");
			if (!BaseUtils.isSuccess(ret.get(RETCODE))) { //前置失败
				isExecuteSuccess = false;
				ret.put(RETMSG, "操作失败!");
				hibernateSession.rollback();
			} else {
				//处理多个表单数据
				for (int i = 0; formDatas != null && i < formDatas.size(); i++) {
					HashMap<String, Object> map = (HashMap<String, Object>) formDatas.get(i);
					HashMap<String, Object> formData = (HashMap<String, Object>) map.get("formData");
					Object beanName = map.get("javaBeanName");
					Object sqlId = map.get("sqlIdValue");
					if (beanName != null) { //基于实体（bean）
						String mode = (String) map.get("mode");
						Object o = DataObjectUtils.ConvertMapToBean(beanName.toString(), formData);  //根据beanName,完成Map转成Bean
						if (DataObjectUtils.MODE_INSERT.equalsIgnoreCase(mode)) {
							DataObjectUtils.insertDataObjectWithSession(o,hibernateSession); //新增
						} else if (DataObjectUtils.MODE_MOD.equalsIgnoreCase(mode)) {
							DataObjectUtils.updateWithMapWithSession(o, formData,hibernateSession); //修改
						} else if (DataObjectUtils.MODE_DEL.equalsIgnoreCase(mode)) {
							DataObjectUtils.deleteDataObjectWithSession(o,hibernateSession); //删除
						} else if (DataObjectUtils.MODE_AUTO.equalsIgnoreCase(mode)) {  //未指定mode
							String id = getBeanIdValue(o);
							if (id == null || id.equals("")) {
								DataObjectUtils.insertDataObjectWithSession(o,hibernateSession);
							} else {
								DataObjectUtils.updateWithMapWithSession(o, formData,hibernateSession);
							}
						}
					}
					if (sqlId != null) {  //基于Sql
						executeBySqlWithSession(sqlId.toString(), formData,hibernateSession);
					}
				}
				//处理多个表格数据
				//System.out.println("表格数据大小："+modifiedDatas.size()+";"+modifiedDatas);
				for (int k = 0; modifiedDatas !=null && k < modifiedDatas.size(); k++) {
					HashMap<String, HashMap<String, Object>> modifiedData 
						= (HashMap<String, HashMap<String, Object>>) modifiedDatas.get(k).get("modifiedData"); //一个表格的数据
					String beanName = (String) modifiedDatas.get(k).get("javaBeanName");
					
					ArrayList<HashMap<String, Object>> insertLists = new ArrayList<HashMap<String, Object>>(); //新增的行
					ArrayList<HashMap<String, Object>> updateLists = new ArrayList<HashMap<String, Object>>(); //修改的行
					ArrayList<HashMap<String, Object>> deleteLists = new ArrayList<HashMap<String, Object>>(); //删除的行
					//循环处理mode，将不同mode的数据加入到不同的List中
					for (String key : modifiedData.keySet()) { 
						HashMap<String, Object> data = modifiedData.get(key);
						String mode = (String) data.get(MODIFIED_MODE);
						if (DataObjectUtils.MODE_INSERT.equalsIgnoreCase(mode)) {
							insertLists.add(data);  //新增的数据
						} else if (DataObjectUtils.MODE_MOD.equalsIgnoreCase(mode)) {
							updateLists.add(data);  //修改的数据
						} else if (DataObjectUtils.MODE_DEL.equalsIgnoreCase(mode)) {
							deleteLists.add(data);  //删除的数据
						}
					}
					//新增数据
					for (int i = 0; i < insertLists.size(); i++) {
						Object o = DataObjectUtils.ConvertMapToBean(beanName,insertLists.get(i));
						DataObjectUtils.insertDataObjectWithSession(o,hibernateSession);
					}
					//修改数据
					for (int i = 0; i < updateLists.size(); i++) {
						Object o = DataObjectUtils.ConvertMapToBean(beanName,updateLists.get(i));
						DataObjectUtils.updateWithMapWithSession(o, updateLists.get(i),hibernateSession);
					}
					//删除数据
					for (int i = 0; i < deleteLists.size(); i++) {
						Object o = DataObjectUtils.ConvertMapToBean(beanName,deleteLists.get(i));
						DataObjectUtils.deleteDataObjectWithSession(o,hibernateSession);
					}
	
				}
				// 有些时候需要从前置逻辑中传回数据，故不能直接用=
				ret.putAll(DataObjectUtils.DynamicInvoked(formDatas, modifiedDatas, dynamicInvoke, "0/n/no"));
				if (!BaseUtils.isSuccess(ret.get(RETCODE))) {
					isExecuteSuccess = false;
					ret.put(RETMSG, "操作失败!");
				//	hibernateSession.commit();
					hibernateSession.rollback();
					//return ret;
				} else {
					ret.put(RETMSG, "操作成功!");
					hibernateSession.commit();
				}
			}
		} catch (Exception e) {
			isExecuteSuccess = false;
			e.printStackTrace();
			hibernateSession.rollback();
			ret = new HashMap();
			ret.put(RETCODE, FAILURE);
			ret.put(RETMSG, e.getMessage());
		}
		hibernateSession.close();
		//+++++++ 保存日志信息
		//DataObjectUtils.saveLogs(isExecuteSuccess, formDatas, modifiedDatas); 
		return ret;
	}
	/**
	 * 保存导入的数据到数据库(包含业务数据，状态数据和日志数据，其中业务数据与状态数据在同一事务中，日志数据在另一事务中)
	 * @param session session
	 * @param tableName 表名
	 * @param primaryKey 主键
	 * @param dataStatu 数据状态
	 * @param patchNum 数据批次号
	 * @param data 数据
	 * @return 执行操作好数据库受影响的行数
	 * @throws Exception 可能的异常
	 */
	public static int saveImportData(DBSession session, ISysUser currUser, String tableName, String primaryKey, 
			Map<String, Object> validMap, String patchNum, Map<String, Object> data) throws Exception {
		int result = 1;
		System.out.println("数据批次号ID："+patchNum);
		try {
			Map<String, Object> sqlMap = SQLUtils.getSql(tableName, primaryKey, patchNum, data, currUser);
			result = DataObjectUtils.saveData(session, sqlMap.get("rightSql").toString());  //业务数据
		}catch(org.hibernate.exception.ConstraintViolationException e1){
			result = 0;
			e1.printStackTrace();
			throw e1;
		}catch (Exception e) {
			result = 0;
			e.printStackTrace();
			throw new Exception("保存数据至数据库失败!");
		}
		//+++++++ 保存日志信息
		//LogUtils.saveLogs(currUser, result, tableName.toUpperCase(), primaryKey, data);
		return result;
	}

	public static Map<String, Object> saveImportData(DBSession session, String sql, Map<String, Object> paramMap) {
		Map<String, Object> retMap = new HashMap<String, Object>();
		try {
			DataObjectUtils.saveDataBySql(session, sql, paramMap);
			retMap.put("retcode","1");
		}catch(org.hibernate.exception.ConstraintViolationException e1) {
			System.out.println("打印异常code========"+e1.getErrorCode());
			if(e1.getErrorCode()==1||e1.getErrorCode()==1062){
				retMap.put("retcode","-1");
				retMap.put("retmsg","数据出现重复记录，请检查");
			} else if (e1.getErrorCode()==1400){
				retMap.put("retcode","-1");
				retMap.put("retmsg","有不允许为空的字段未输入，请检查");
			} else if (e1.getErrorCode()==2291){
				retMap.put("retcode","-1");
				retMap.put("retmsg","未找到外键关联的数据，请检查");
			} else {
				retMap.put("retcode","-1");
				retMap.put("retmsg","数据保存失败，请检查！");
			}
			//throw new Exception("数据保存失败，请检查！");
		} catch (Exception e) {
			System.out.println("me");
			retMap.put("retcode","0");
			retMap.put("retmsg","数据保存失败，请检查！");
			//throw new Exception("数据保存失败，请检查！");
		}
		return retMap;
	}
	public static int saveDataBySqlMap(String sqlID, Map<String, Object> dataMap) {
		int result = 1;
		DBSession session = DataBaseUtil.getHibernateSession();
		session.beginTransaction();
		try {
			result = DataObjectUtils.saveDataBySqlMap(session, sqlID, dataMap);
			session.commit();
		} catch (Exception e) {
			result = 0;
			session.rollback();
			e.printStackTrace();
		}
		return result;
	}
	/**
	 * 保存导录入的数据到数据库
	 * @param datas 数据
	 * @param tableName 表名
	 * @return ret
	 * @throws Exception 可能的异常
	 */
	@WebRemote
	public HashMap saveInputEditorGrid(List<HashMap<String, Object>> datas,String tableName){
		System.err.println(111);
		DBSession hibernateSession = DataBaseUtil.getHibernateSession(Configs.get("DBAndPort.postgre2104"));
		DBSession Session = DataBaseUtil.getHibernateSession();
		this.currUser = com.sunsheen.jfids.system.security.login.Session.getCurrUser();
		BatchUtil batch = new BatchUtil();
		HashMap batchmap = (HashMap) batch.getBatch();
		HashMap ret = new HashMap();
		HashMap retMap = new HashMap();
		HashMap rowData = new HashMap();
		HashMap errorData = new HashMap();
		HashMap sqlMap = new HashMap();
		SQLUtils sqlmap = new SQLUtils();
		String primaryKey = tableName+"_id";
		String sql = "";
		int success = 0;
		int faild = 0;
//		System.out.println("操作的表为："+datas);
		hibernateSession.beginTransaction();
		Session.beginTransaction();
		try {
		for (int i = 0; i < datas.size(); i++) {  //新增的数据
			rowData = (HashMap) datas.get(i);
			System.out.println("行数据："+rowData);
			validator = new CommonDataValidator();
			Map<String, Object> validMap = this.validator.checkRow(tableName, rowData, null,"录入");
//			System.out.println("格检结果："+validMap);
			sqlMap = (HashMap) sqlmap.getSql(tableName, primaryKey,batchmap.get("inbatid").toString(), rowData, currUser);
			System.out.println("sql:"+sqlMap);
			Map<String, Object> dataMap = (Map<String, Object>)sqlMap.get("data");
			if ("1".equals(validMap.get("retcode"))) {//验证通过
				sql = sqlMap.get("rightSql").toString();
				success++;
			} else {//验证不通过，往错误表写数据
				sql = sqlMap.get("errorSql").toString();
				dataMap.put("description", "第" + (faild+1) + "行："+validMap.get("retmsg").toString());
				retMap.put("retcode","0");
				retMap.put("message", "第" + (faild+1) + "行：" + validMap.get("retmsg").toString());
				faild++;
			}
//			System.out.println("正确："+success+"；错误："+faild);
//			System.out.println("行数据："+rowData);
			Map<String,Object> ma = new HashMap<String,Object>();
			for (Map.Entry<String, Object> entry : dataMap.entrySet()) {//遍历map将为空的字段移除
				System.out.println("key= " + entry.getKey() + " and value= " + entry.getValue());
				if (entry.getValue() != null && !"".equals(entry.getValue()) && !"null".equals(entry.getValue())) {
					System.out.println(entry.getKey());
//					dataMap.remove(entry.getKey());
					ma.put(entry.getKey(),entry.getValue());
				}
			}
			dataMap.clear();
			dataMap.putAll(ma);
			int result = DataObjectUtils.saveDataBySql(hibernateSession, sql, dataMap);
			if(result==1){//保存成功
				ret.put("retcode", result);
				ret.put("retmsg", "保存录入数据成功!");	
			}else{//保存错误数据失败
//				hibernateSession.rollback();
				sql="insert into "+tableName+"_error ("+tableName+"_id,description,batch_id,created_user_id,created_user_name,creation_date) values(:"+tableName+"_id,:discription,:batch_id,:created_user_id,:created_user_name,:creation_date)";
				dataMap.clear();
				dataMap.put(""+tableName+"_id", UUID.randomUUID().toString().replaceAll("-", ""));
				dataMap.put("batch_id",batchmap.get("inbatid"));
				dataMap.put("description","第"+(i+1)+"行数据插入失败。错误数据为："+rowData+"");
				int retnum = DataObjectUtils.saveDataBySql(hibernateSession, sql, dataMap);
				if(retnum==0){
					ret.put("retcode", '0');
					ret.put("retmsg", dataMap.get("description"));	
				}
			}	
		}
		batch.packBatchData(batchmap, tableName, success, faild, "手动上报（结构化数据）", "insert",currUser);
		System.out.println(batchmap);
		Session.createDySQLQuery("Batch.insert", batchmap).executeUpdate();
		hibernateSession.commit();
		Session.commit();
		com.sunsheen.hearken.common.log.DataLogUtils.saveLog("JRK",tableName,tableName,"batch_id="+"'"+batchmap.get("inbatid")+"'",tableName+"_id","数据接入","数据填报数据接入","成功",(String) batchmap.get("created_user_name"));
		} catch (Exception e) {
			com.sunsheen.hearken.common.log.DataLogUtils.saveLog("JRK",tableName,tableName,"batch_id="+"'"+batchmap.get("inbatid")+"'",tableName+"_id","数据接入","数据填报数据接入","失败",(String) batchmap.get("created_user_name"));
			hibernateSession.rollback();
			Session.rollback();
			ret.put("retcode", '0');
			ret.put("retmsg", "保存录入数据失败!");
			e.printStackTrace();
		}	
		ret.put("errormsg", retMap);
		ret.put("faild", faild);
		ret.put("success", success);
		return ret;	
	}
	
}
