package com.sunsheen.jfids.control.service.impl;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

import org.apache.commons.lang.StringUtils;
import org.apache.commons.lang.time.DateUtils;
import org.apache.commons.lang.time.FastDateFormat;

import com.sunsheen.jfids.control.tool.IndicatorTool;
import com.sunsheen.jfids.common.commonexcel.util.ExcelToolsUtil;
import com.sunsheen.jfids.control.service.IndicatorService;
import com.sunsheen.jfids.system.config.Configs;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;

import java.util.*;

import org.apache.commons.collections.CollectionUtils;
import org.hibernate.transform.Transformers;
import org.quartz.TriggerUtils;
import org.quartz.impl.triggers.CronTriggerImpl;

public class IndicatorServiceImpl implements IndicatorService {

	@Override
	public Map<String, Object> triggerStates(Map<String, String> map)
			throws Exception {
		// TODO 自动生成的方法存根
		SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd");// 设置日期格式
		String begindate = map.get("start");// new Date()为获取当前系统时间
		String enddate = map.get("end");// new Date()为获取当前系统时间
		List<String> triggerDayList = new ArrayList<String>();
		List<Integer> triggerDayCountSucList = new ArrayList<Integer>();
		List<Integer> triggerDayCountFailList = new ArrayList<Integer>();
		DBSession session = DataBaseUtil.getHibernateSession();
		Map<String, Object> paramsMap = new HashMap<String, Object>();
		paramsMap.put("begindate", begindate);
		paramsMap.put("enddate", enddate);
		
		Date start = df.parse(begindate);
		Date end = df.parse(enddate);

		int dateBetweens = (int) Math.floor((end.getTime() - start.getTime())
				/ (24 * 3600 * 1000)) + 1;

		// 获取本月所有日期的数组集合
		List<String> dates = new ArrayList<String>();

		for (int j = 0; j < dateBetweens; j++) {
			dates.add(df.format(DateUtils.addDays(start, j)));
		}

//		System.out.println(dates.toString());
		
		// 获取指定时间段内所有信息
		List<Map<String, Object>> triggerCountMapAll = session
				.createDySQLQuery("DataFormWH.getTriggerStates", paramsMap)
				.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
		// 获取指定时间段内成功的信息
		paramsMap.put("code", "200");
		List<Map<String, Object>> triggerCountMapSuc = session
				.createDySQLQuery("DataFormWH.getTriggerStates", paramsMap)
				.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
		if (CollectionUtils.isNotEmpty(triggerCountMapAll)) {
			for (Map<String, Object> item : triggerCountMapAll) {
				String day = String.valueOf(item.get("triggerDay"));
				int dayAllCount = Integer.valueOf(String.valueOf(item
						.get("triggerCount")));
				int daySucCount = 0;
				int dayFailCount = dayAllCount - daySucCount;

				if (CollectionUtils.isNotEmpty(triggerCountMapSuc)) {
					for (Map<String, Object> sucItem : triggerCountMapSuc) {
						String daySuc = String.valueOf(sucItem
								.get("triggerDay"));
						if (day.equals(daySuc)) {
							daySucCount = Integer.valueOf(String
									.valueOf(sucItem.get("triggerCount")));
							dayFailCount = dayAllCount - daySucCount;
						}
					}
				}
				triggerDayList.add(day);
				triggerDayCountSucList.add(daySucCount);
				triggerDayCountFailList.add(dayFailCount);
			}
		}
		
		for(int i=0;i < dates.size();i++) {
			if (i>=triggerDayList.size() || !dates.get(i).equals(triggerDayList.get(i))) {
				triggerDayList.add(i,dates.get(i));
				triggerDayCountSucList.add(i,0);
				triggerDayCountFailList.add(i,0);
			}
		}

		Map<String, Object> result = new HashMap<String, Object>();
		result.put("triggerDayList", triggerDayList);
		result.put("triggerDayCountSucList", triggerDayCountSucList);
		result.put("triggerDayCountFailList", triggerDayCountFailList);
		return result;
	}

	@Override
	public Map<String, Object> datasNumByMonth(Map<String, String> map)
			throws Exception {
		// TODO 自动生成的方法存根
		// TODO 自动生成的方法存根
		SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd");// 设置日期格式
		String begindate = map.get("start");//
		String enddate = map.get("end");//
		Date start = df.parse(begindate);
		Date end = df.parse(enddate);

		int dateBetweens = (int) Math.floor((end.getTime() - start.getTime())
				/ (24 * 3600 * 1000)) + 1;

		// 获取本月所有日期的数组集合
		List<String> dates = new ArrayList<String>();

		for (int j = 0; j < dateBetweens; j++) {
			dates.add(df.format(DateUtils.addDays(start, j)));
		}

		List<String> datasDayList = new ArrayList<String>();
		List<Integer> datasDayCountALLList = new ArrayList<Integer>();
		List<Integer> datasDayCountZLList = new ArrayList<Integer>();
		DBSession session = DataBaseUtil.getHibernateSession();
		Map<String, Object> paramsMap = new HashMap<String, Object>();
		paramsMap.put("begindate", begindate);
		paramsMap.put("enddate", enddate);
		paramsMap.put("incFlag", "N");
		// 获取指定时间段内全量采集的信息
		List<Map<String, Object>> datasCountListALL = session
				.createDySQLQuery("DataFormWH.getDatasNumByMonth", paramsMap)
				.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
		// 获取指定时间段内增量采集的信息
		paramsMap.put("incFlag", "Y");
		List<Map<String, Object>> datasCountListZL = session
				.createDySQLQuery("DataFormWH.getDatasNumByMonth", paramsMap)
				.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();

		// 根据dates集合
		// 循环将其转换成Map
		Map datasCountMapALL = new HashMap();
		if (CollectionUtils.isNotEmpty(datasCountListALL)) {
			for (Map<String, Object> item : datasCountListALL) {
				datasCountMapALL.put(item.get("batchDay").toString(),
						item.get("dataCount").toString());
			}
		}
		Map datasCountMapZL = new HashMap();
		if (CollectionUtils.isNotEmpty(datasCountListZL)) {
			for (Map<String, Object> item : datasCountListZL) {
				datasCountMapZL.put(item.get("batchDay").toString(),
						item.get("dataCount").toString());
			}
		}

		for (String dateString : dates) {
			datasDayList.add(dateString);
			String datasCountMapALLNum = "0";
			if (datasCountMapALL.get(dateString) != null) {
				datasCountMapALLNum = datasCountMapALL.get(dateString)
						.toString();
			}
			String datasCountMapZLNum = "0";
			if (datasCountMapZL.get(dateString) != null) {
				datasCountMapZLNum = datasCountMapZL.get(dateString).toString();
			}
			datasDayCountALLList.add(Integer.parseInt(datasCountMapALLNum));
			datasDayCountZLList.add(Integer.parseInt(datasCountMapZLNum));
		}

		Map<String, Object> result = new HashMap<String, Object>();
		result.put("datasDayList", datasDayList);
		result.put("datasDayCountALLList", datasDayCountALLList);
		result.put("datasDayCountZLList", datasDayCountZLList);
		return result;
	}

	@Override
	public Map<String, Object> cronNumByDay(Map<String, String> map)
			throws Exception {
		// TODO 自动生成的方法存根
		List cronNumByDay = new ArrayList();
		DBSession session = DataBaseUtil.getHibernateSession();
		// 从数据库中取出所有cron表达式分组后的数据
		List<Map<String, Object>> crons = session
				.createDySQLQuery("DataFormWH.getCronNumByDay", new HashMap())
				.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();

		if (crons != null && crons.size() != 0) {
			cronNumByDay = formatCronTimes(crons);
		}
		Map<String, Object> result = new HashMap<String, Object>();
		result.put("cronNumByDay", cronNumByDay);
		return result;
	}

	public List formatCronTimes(List<Map<String, Object>> crons) {
		List cronNumByDay = new ArrayList();
		try {
			SimpleDateFormat dateFormat = new SimpleDateFormat(
					"yyyy-MM-dd HH:mm:ss");
			SimpleDateFormat dateFormat2 = new SimpleDateFormat("yyyy-MM-dd");
			CronTriggerImpl cronTriggerImpl = new CronTriggerImpl();
			Calendar calendar = Calendar.getInstance();
			Date now = dateFormat.parse(dateFormat2.format(calendar.getTime())
					+ " 00:00:00");
			Date last = dateFormat.parse(dateFormat2.format(calendar.getTime())
					+ " 23:59:59");

			Map<String, Integer> timesMap = new HashMap<String, Integer>();
			for (Map<String, Object> map : crons) {
				String cronsString = map.get("cron").toString();
				String cronNum = map.get("cnum").toString();
				List<String> times = getTimesFromCron(cronsString,
						cronTriggerImpl, now, last, dateFormat);
				for (String timsString : times) {
					timesMap.put(
							timsString,
							(timesMap.get(timsString) == null) ? Integer
									.parseInt(cronNum) : (Integer
									.parseInt(cronNum) + Integer
									.parseInt(timesMap.get(timsString)
											.toString())));
				}
			}
			for (String key : timesMap.keySet()) {
				List cronNumByDayEvery = new ArrayList();
				// cronNumByDayEvery.add("new Date('"+key+"')");
				cronNumByDayEvery.add(dateFormat.parse(key));
				cronNumByDayEvery.add(timesMap.get(key));
				cronNumByDayEvery.add(2);
				cronNumByDay.add(cronNumByDayEvery);
			}
			// 排序操作
			IndicatorTool it = new IndicatorTool();
			cronNumByDay = it.sortByDate(cronNumByDay);
		} catch (Exception e) {
			e.printStackTrace();
		}
		return cronNumByDay;
	}

	public List getTimesFromCron(String cron, CronTriggerImpl cronTriggerImpl,
			Date nowDate, Date lastDate, SimpleDateFormat dateFormat)
			throws Exception {
		cronTriggerImpl.setCronExpression(cron);
		List dateList = new ArrayList();
		List<Date> dates = TriggerUtils.computeFireTimesBetween(
				cronTriggerImpl, null, nowDate, lastDate);

		for (Date date : dates) {
			dateList.add(dateFormat.format(date));
		}
		return dateList;
	}

	@Override
	public void fileDownload(OutputStream os) throws Exception {
		// TODO 自动生成的方法存根

		ExcelToolsUtil etu = new ExcelToolsUtil();
		String templateFilePath = this.getClass().getResource("/").getPath()
				+ Configs.get("IndicatorConfig.templateFilePath");
		InputStream in = new FileInputStream(new File(templateFilePath));
		etu.getExcepOSByModel(in, os, getFileDownloadParams());
	}

	public Map getFileDownloadParams() {
		System.out
				.println("[IndicatorServiceImpl]-getFileDownloadParams()-begin");
		Map param = new HashMap();
		// 1.资源目录名称、该资源目录下已发布的资料集数
		DBSession session = DataBaseUtil.getHibernateSession();
		// 从数据库中取出所有cron表达式分组后的数据
		List<Map<String, Object>> catalogsNumList = session
				.createDySQLQuery("IndicatorFileQuery.getCatalogsNum1",
						new HashMap())
				.setResultTransformer(Transformers.TO_LIST).list();
		param.put("catalogsNumList", catalogsNumList);
		// 2.数据采集异常信息
		List<Map<String, Object>> taskErrorMsgList = session
				.createDySQLQuery("IndicatorFileQuery.getTaskErrorMsg",
						new HashMap())
				.setResultTransformer(Transformers.TO_LIST).list();
		param.put("taskErrorMsgList", taskErrorMsgList);
		// 3.已配置接入定时任务总量
		List<Map<String, Object>> taskNumList = session
				.createDySQLQuery("IndicatorFileQuery.getAllTaskNum",
						new HashMap())
				.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
		for (Map<String, Object> map : taskNumList) {
			if (map.get("incremental").equals("N")) {
				param.put("taskNNum", map.get("num"));
			} else {
				param.put("taskYNum", map.get("num"));
			}
		}
		// 4。当日接入数据总量
		List<Map<String, Object>> dataNumDayList = session
				.createDySQLQuery("IndicatorFileQuery.getDataNumDay",
						new HashMap())
				.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
		for (Map<String, Object> map : dataNumDayList) {
			if (map.get("incremental").equals("N")) {
				param.put("dataNNum", map.get("num"));
			} else {
				param.put("dataYNum", map.get("num"));
			}
		}
		if(param.get("dataNNum") == null ){
			param.put("dataNNum", 0);
		}
		if(param.get("dataYNum") == null ){
			param.put("dataYNum", 0);
		}
		// 5.定时任务调度情况
		List<Map<String, Object>> taskStateNumList = session
				.createDySQLQuery("IndicatorFileQuery.getTaskStateNum",
						new HashMap())
				.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
		for (Map<String, Object> map : taskStateNumList) {
			if (map.get("taskstate").equals("A")) {
				param.put("taskANum", map.get("num"));
			} else if (map.get("taskstate").equals("B")) {
				param.put("taskBNum", map.get("num"));
			} else {
				param.put("taskCNum", map.get("num"));
			}
		}
		
		// 6.当前数据库中各模式占用空间大小
		
		DBSession sessionJRK = DataBaseUtil.getHibernateSession("JRK");
		List<Map<String, Object>> schemaSizeList = sessionJRK
				.createDySQLQuery("IndicatorFileQueryForJRK.getSchemaSize",
						new HashMap())
				.setResultTransformer(Transformers.TO_LIST).list();
		param.put("schemaSizeList", schemaSizeList);
		
		System.out
				.println("[IndicatorServiceImpl]-getFileDownloadParams()-end");
		return param;
	}

	/**
	 * 获取本月采集数据量分布（单数据集）
	 */
	@Override
	public Map<String, Object> datasNumByMonthOneCatalog(Map<String, String> map)
			throws Exception {
		// TODO 自动生成的方法存根
		Map<String, Object> result = new HashMap<String, Object>();
		SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd");// 设置日期格式
		String begindate = map.get("start");//
		String enddate = map.get("end");//
		String dataclassid = map.get("rescatalogId");
		//String rescatalogId = map.get("rescatalogId");
		DBSession session = DataBaseUtil.getHibernateSession();
		
		Date start = df.parse(begindate);
		Date end = df.parse(enddate);

		int dateBetweens = (int) Math.floor((end.getTime() - start.getTime())
				/ (24 * 3600 * 1000)) + 1;

		// 获取本月所有日期的数组集合
		List<String> dates = new ArrayList<String>();

		for (int j = 0; j < dateBetweens; j++) {
			dates.add(df.format(DateUtils.addDays(start, j)));
		}

		List<String> datasDayList = new ArrayList<String>();
		List<Integer> datasDayCountList = new ArrayList<Integer>();
		
		Map<String, Object> paramsMap = new HashMap<String, Object>();
		paramsMap.put("begindate", begindate);
		paramsMap.put("enddate", enddate);
		paramsMap.put("dataclassid", dataclassid);
		// 获取指定时间段内采集的信息
		List<Map<String, Object>> datasCountList = session
				.createDySQLQuery("OneCatalogQuerys.datasNumByMonthOneCatalog", paramsMap)
				.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
		
		// 根据dates集合
		// 循环将其转换成Map
		Map datasCountMap = new HashMap();
		if (CollectionUtils.isNotEmpty(datasCountList)) {
			for (Map<String, Object> item : datasCountList) {
				datasCountMap.put(item.get("batchDay").toString(),
						item.get("dataCount").toString());
			}
		}
		Map datasCountMapZL = new HashMap();

		for (String dateString : dates) {
			datasDayList.add(dateString);
			String datasCountMapNum = "0";
			if (datasCountMap.get(dateString) != null) {
				datasCountMapNum = datasCountMap.get(dateString)
						.toString();
			}
			datasDayCountList.add(Integer.parseInt(datasCountMapNum));
		}

		
		result.put("datasDayList", datasDayList);
		result.put("datasDayCountList", datasDayCountList);
		return result;
	}

	/**
	 * 
	 */
	@Override
	public Map<String, Object> getspeedOneCatalog(Map<String, String> map)
			throws Exception {
		Map<String, Object> result = new HashMap<String, Object>();
		SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd");// 设置日期格式
		String begindate = map.get("start");//
		String enddate = map.get("end");//
		String dataclassid = map.get("rescatalogId");
		//String rescatalogId = map.get("rescatalogId");
		DBSession session = DataBaseUtil.getHibernateSession();
		


		List<String> datasTimeList = new ArrayList<String>();
		List<String> datasUseTimeList = new ArrayList<String>();
		List<String> datasUseTimeCnList = new ArrayList<String>();
		List<Integer> datasSpeedList = new ArrayList<Integer>();
		
		Map<String, Object> paramsMap = new HashMap<String, Object>();
		paramsMap.put("begindate", begindate);
		paramsMap.put("enddate", enddate);
		paramsMap.put("dataclassid", dataclassid);
		// 获取指定时间段内采集的信息
		List<Map<String, Object>> datasList = session
				.createDySQLQuery("OneCatalogQuerys.speedOneCatalog", paramsMap)
				.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
		
		// 根据dates集合
		if (CollectionUtils.isNotEmpty(datasList)) {
			for (Map<String, Object> item : datasList) {
				datasTimeList.add(item.get("creation_date").toString());
				datasUseTimeList.add(item.get("times").toString());
				datasUseTimeCnList.add(item.get("timescn").toString());
				datasSpeedList.add(Integer.parseInt(item.get("speed").toString()));
			}
		}else{
			result.put("warnCode", "0");//表示没有任务
		}
		

		
		result.put("datasTimeList", datasTimeList);
		result.put("datasUseTimeList", datasUseTimeList);
		result.put("datasUseTimeCnList", datasUseTimeCnList);
		result.put("datasSpeedList", datasSpeedList);
		return result;
	}

	/**
	 * 获取采集定时情况
	 */
	@Override
	public Map<String, Object> taskCron(Map<String, String> map)
			throws Exception {
		List sdCronNumByDay = new ArrayList();//结构化
		List ssdCronNumByDay = new ArrayList();//半结构化
		List usdCronNumByDay = new ArrayList();//非结构化
		DBSession session = DataBaseUtil.getHibernateSession();
		// 从数据库中取出所有cron表达式分组后的数据
		List<Map<String, Object>> crons = session
				.createDySQLQuery("IndicatorsMonitoring.taskCron", new HashMap())
				.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
		for(Map<String,Object> mapCron : crons){
			if(mapCron.get("way")==null||mapCron.get("way").equals("")){
				
			}else{
				if(mapCron.get("way").equals("db")){
					sdCronNumByDay.add(mapCron);
				}else if(mapCron.get("way").equals("ftp")){
					usdCronNumByDay.add(mapCron);
				}else if(mapCron.get("way").equals("ss")){
					ssdCronNumByDay.add(mapCron);
				}
			}
		}
		
//		if (crons != null && crons.size() != 0) {
//			cronNumByDay = formatCronTimes(crons);
//		}
		Map<String, Object> result = new HashMap<String, Object>();
		result.put("sdCronNumByDay", formatCronTimes(sdCronNumByDay));
		result.put("ssdCronNumByDay", formatCronTimes(ssdCronNumByDay));
		result.put("usdCronNumByDay", formatCronTimes(usdCronNumByDay));
		return result;
	}

	/**
	 * 数据采集情况（业务系统）
	 */
	@Override
	public Map<String, Object> disituation(Map<String, String> map)
			throws Exception {
		
		String param = map.get("system");
		if(param == null||param.equals("")){
			param = "0";
		}
		
		//根据类型不同选择不同的查询语句
		String sqlString = "IndicatorsMonitoring.disituation";
		if(param.equals("1")){
			sqlString = "IndicatorsMonitoring.disituationByConn";
		}
		
		DBSession session = DataBaseUtil.getHibernateSession();
		List<Map<String, Object>> situations = session
				.createDySQLQuery(sqlString, new HashMap())
				.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
		// TODO 自动生成的方法存根
		List systemNameArray = new ArrayList();//系统名称
		List systemIdArray = new ArrayList();//系统id
		List countArray = new ArrayList();//表数量
		for(Map<String, Object> situationMap : situations){
			systemNameArray.add(situationMap.get("text"));
			systemIdArray.add(situationMap.get("codeid"));
			countArray.add(situationMap.get("tcount"));
		}
		Map<String, Object> result = new HashMap<String, Object>();
		result.put("systemNameArray", systemNameArray);
		result.put("systemIdArray", systemIdArray);
		result.put("countArray", countArray);
		return result;
	}

	/**
	 * 日采集情况（方式、表数量）
	 */
	@Override
	public Map<String, Object> diDaySituation(Map<String, String> map)
			throws Exception {
		// TODO 自动生成的方法存根
		DBSession session = DataBaseUtil.getHibernateSession();
		SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd");// 设置日期格式
		Date date = new Date();
		
		String begindate = map.get("start");
		String enddate = map.get("end");
		//若没有设置日期区间，则默认查询7天
		if(begindate==null||begindate.equals("")){
			begindate = df.format(new Date(date.getTime()-(1000*60*60*24*7)));
			
		}
		if(enddate==null||enddate.equals("")){
			enddate = df.format(date);
		}
		
		Date start = df.parse(begindate);
		Date end = df.parse(enddate);
		int dateBetweens = (int) Math.floor((end.getTime() - start.getTime())
				/ (24 * 3600 * 1000)) + 1;

		// 获取本月所有日期的数组集合
		List<String> dates = new ArrayList<String>();

		for (int j = 0; j < dateBetweens; j++) {
			dates.add(df.format(DateUtils.addDays(start, j)));
		}
		
		
		Map paramMaps = new HashMap();
		paramMaps.put("begindate", begindate);
		paramMaps.put("enddate", enddate);
		//查询增量的
		paramMaps.put("incremental", "Y");
		List<Map<String, Object>> situationsY = session
				.createDySQLQuery("IndicatorsMonitoring.didaysituation",paramMaps)
				.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
		//查询全量的
		paramMaps.put("incremental", "N");
		List<Map<String, Object>> situationsN = session
				.createDySQLQuery("IndicatorsMonitoring.didaysituation",paramMaps)
				.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
		// 根据dates集合
		List<String> datasDayList = new ArrayList<String>();
		List<Integer> datasDayCountNList = new ArrayList<Integer>();
		List<Integer> datasDayCountYList = new ArrayList<Integer>();
		// 循环将其转换成Map
		Map datasCountMapY = new HashMap();
		if (CollectionUtils.isNotEmpty(situationsY)) {
			for (Map<String, Object> item : situationsY) {
				datasCountMapY.put(item.get("batchday").toString(),
						item.get("tcount").toString());
			}
		}
		Map datasCountMapN = new HashMap();
		if (CollectionUtils.isNotEmpty(situationsN)) {
			for (Map<String, Object> item : situationsN) {
				datasCountMapN.put(item.get("batchday").toString(),
						item.get("tcount").toString());
			}
		}

		for (String dateString : dates) {
			datasDayList.add(dateString);
			String datasCountMapNNum = "0";
			if (datasCountMapN.get(dateString) != null) {
				datasCountMapNNum = datasCountMapN.get(dateString)
						.toString();
			}
			String datasCountMapYNum = "0";
			if (datasCountMapY.get(dateString) != null) {
				datasCountMapYNum = datasCountMapY.get(dateString).toString();
			}
			datasDayCountNList.add(Integer.parseInt(datasCountMapNNum));
			datasDayCountYList.add(Integer.parseInt(datasCountMapYNum));
		}
		//循环设置总数
		List<Integer> datasDayCountALLList = new ArrayList<Integer>();
		for(int i=0;i<datasDayCountNList.size();i++){
			datasDayCountALLList.add(datasDayCountNList.get(i)+datasDayCountYList.get(i));
		}

		Map<String, Object> result = new HashMap<String, Object>();
		result.put("datasDayList", datasDayList);
		result.put("datasDayCountNList", datasDayCountNList);
		result.put("datasDayCountYList", datasDayCountYList);
		result.put("datasDayCountALLList", datasDayCountALLList);
		
		return result;
	}

	@Override
	public Map<String, Object> diTask(Map<String, String> map) throws Exception {
		// TODO 自动生成的方法存根
		SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd");// 设置日期格式
		Date date = new Date();
		
		String begindate = map.get("start");
		String enddate = map.get("end");
		//若没有设置日期区间，则默认查询7天
		if(begindate==null||begindate.equals("")){
			begindate = df.format(new Date(date.getTime()-(1000*60*60*24*7)));
			
		}
		if(enddate==null||enddate.equals("")){
			enddate = df.format(date);
		}
		map.put("start", begindate);
		map.put("end", enddate);
		return triggerStates(map);
	}

	/**
	 * 采集执行情况
	 */
	@Override
	public Map<String, Object> diRunTop(Map<String, String> map)
			throws Exception {
		// TODO 自动生成的方法存根
		DBSession session = DataBaseUtil.getHibernateSession();
		String limitNumS = map.get("limit");
		if(limitNumS==null||limitNumS.equals("")){
			limitNumS = "10";
		}
		Map<String, Object> params = new HashMap<String, Object>();
		params.put("limit", limitNumS);
		
		List<Map<String, Object>> runtop = session
				.createDySQLQuery("IndicatorsMonitoring.diruntop10",params)
				.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
		
		List runInfosList = new ArrayList();
		List<String> rescatacodeList = new ArrayList<String>();
		List<String> rescatanameList = new ArrayList<String>();
		
		int index = 0;
		for(Map<String, Object> runtopMap :runtop){
			
			rescatacodeList.add(runtopMap.get("rescatacode").toString());
			rescatanameList.add(runtopMap.get("rescataname").toString());
			
			List runInfo = new ArrayList();
			runInfo.add(runtopMap.get("timec").toString());
			runInfo.add(index);
			index++;
			runInfo.add(runtopMap.get("successnum").toString());
			runInfosList.add(runInfo);
		}
		
		Map<String, Object> result = new HashMap<String, Object>();
		//[分钟,index,行]
		result.put("runInfosList", runInfosList);
		result.put("rescatacodeList", rescatacodeList);
		result.put("rescatanameList", rescatanameList);
		return result;
	}

	@Override
	public Map<String, Object> getTotalDatas(Map<String, String> map)
			throws Exception {
		// TODO 自动生成的方法存根
		DBSession session = DataBaseUtil.getHibernateSession("JRK");
		List<Map<String, Object>> disizeList = session
				.createDySQLQuery("IndicatorsMontoringForJRK.disize",new HashMap())
				.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
		
		List<Map<String, Object>> ditablesList = session
				.createDySQLQuery("IndicatorsMontoringForJRK.ditables",new HashMap())
				.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
		
		List<Map<String, Object>> dirowsList = session
				.createDySQLQuery("IndicatorsMontoringForJRK.dirows",new HashMap())
				.setResultTransformer(Transformers.ALIAS_TO_ENTITY_MAP).list();
		
		Map<String, Object> result = new HashMap<String, Object>();
		result.put("disize", disizeList.get(0).get("disize"));
		result.put("ditables", ditablesList.get(0).get("ditables"));
		result.put("dirows", dirowsList.get(0).get("dirows"));
		return result;
	}
	
	
}
