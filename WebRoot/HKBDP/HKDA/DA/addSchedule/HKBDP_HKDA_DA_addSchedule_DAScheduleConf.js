var HKBDP_HKDA_DA_addSchedule_DAScheduleConf = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：40366
	//创建时间：2018-07-13 11:19:31
	//描述：
	onload:function(){
		var rowData = "";

		// 在子窗口中获取父窗口传入的参数 
		rowData = DIALOG.getParameter();
		setVisible('jobCron',false);
		if(rowData.status=='初始化'){
			var gridData={}
			gridData.jobInfoId=STRINGUTIL.uuid(32)
			gridData.executorParam=rowData.id
			gridData.jobDesc=rowData.name
			gridData.executorRouteStrategy="LEAST_RECENTLY_USED"
			gridData.glueType="BEAN"
			gridData.executorBlockStrategy="DISCARD_LATER"
			gridData.executorFailStrategy="FAIL_ALARM"
			gridData.type="insert"
			if(gridData.jobCron!=''&&gridData.jobCron!=null){
			var cron = cronstrue.toString(gridData.jobCron, { locale:"zh_CN"})
			gridData.jobCron1=cron
			}
			// 设置表单中所有表单项的值 
			FORM.setFormValues(
				"DA_form_scheduleInfo",
				gridData
			);
		}else if(rowData.status=='启用中'||rowData.status=='暂停中'){
			var gridData={}
			gridData.jobInfoId=rowData.jobid
			gridData.jobDesc=rowData.job_desc
			gridData.executorParam=rowData.executor_param
			gridData.jobGroup=rowData.job_group
			gridData.executorRouteStrategy=rowData.executor_route_strategy
			gridData.jobCron=rowData.job_cron
			gridData.glueType=rowData.glue_type
			gridData.executorHandler=rowData.executor_handler
			gridData.childJobKey=rowData.child_jobkey
			gridData.executorBlockStrategy=rowData.executor_block_strategy
			gridData.executorFailStrategy=rowData.executor_fail_strategy
			gridData.alarmEmail=rowData.alarm_email
			gridData.type="update"
			var cron = cronstrue.toString(gridData.jobCron, { locale:"zh_CN"})
			gridData.jobCron1=cron
			// 设置表单中所有表单项的值 
			FORM.setFormValues(
				"DA_form_scheduleInfo",
				gridData
			);
		}

		return;
	}
,
	//作者：40366
	//创建时间：2018-07-13 14:06:17
	//描述：
	save:function(){
		var formData = "";
		var boo = "";
		var retJson = "";

		// 验证id为formId的表单的输入是否合法 
		boo = FORM.valid(
			"DA_form_scheduleInfo"
		);
		if(boo){
			// 根据传入的表单名，取得该表单所有的值 
			formData = FORM.getFormDataMapping(
				"DA_form_scheduleInfo"
			);
			// 调用服务器组件方法 
			SERVER.call(
				{
					component:"com.sunsheen.jfids.hkda.schedule.SaveScheduelInfo",
					method:"insertOrUpdateScheduleInfo",
					data:formData,
					callBack:function(ret){
						// 调用该构件将传入的Map对象转换成Json 
						retJson = BASE.convertMapToJson(
							ret
						);
						if(retJson.code=='200'){
							// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
							MSG.tip(
								"配置调度任务成功！"
							);
						}else{
							// 调用该构件弹出警告信息提示框 
							MSG.alert(
								"配置调度任务失败！"
							);
						}
						// 关闭对话框 
						DIALOG.close();
					}
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"表单红色必填选项未填，请检查！"
			);
		}

		return;
	}
,
}
