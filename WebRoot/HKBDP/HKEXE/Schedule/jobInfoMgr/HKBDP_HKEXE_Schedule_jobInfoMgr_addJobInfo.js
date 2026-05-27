$import("ui/jfui/ext/uuid.js");
var HKBDP_HKEXE_Schedule_jobInfoMgr_addJobInfo = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：Administrator
	//创建时间：2017-08-16 14:48:56
	//描述：
	loading:function(){
		// 得到浏览器URL中的参数值 
		type = URL.getParameter(
			"type"
		);
		// 在子窗口中获取父窗口传入的参数 
		json = DIALOG.getParameter();
		// 随机生成指定长度的随机字符串（16进制） 
		jobInfoId = STRINGUTIL.uuid(
			"36",
			"16"
		);
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"jobInfoId",
			jobInfoId
		);
		if(type=="access"){
			// 设置表单的值（带有表单验证） 
			FORM.setFormValue(
				"jobDesc",
				json.dataclassname+"_接入调度任务"
			);
			// 设置表单的值（带有表单验证） 
			FORM.setFormValue(
				"executorParam",
				json.in_config_id
			);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2017-11-30 15:28:58
	//描述：
	saveJobInfo:function(){
		// 根据传入的表单名，取得该表单所有的值 
		json = FORM.getFormDataMapping(
			"formSq09"
		);
		// 得到浏览器URL中的参数值 
		type = URL.getParameter(
			"type"
		);
		// 在子窗口中获取父窗口传入的参数 
		taskdata = DIALOG.getParameter();
		if(type=="access"){
			// 调用服务器组件方法 
			SERVER.call(
				{
					component:"com.sunsheen.hkbp.di.exe.TaskExeMgr",
					method:"addschedule",
					data:[json,taskdata],
					callBack:function(ret1,ret2,ret3,ret4,ret5){
						if(ret1.get("code")==200){
							// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
							MSG.tip(
								"调度任务添加成功"
							);
							// 关闭对话框 
							DIALOG.close();
							// 重新加载表格的数据 
							GRID.reload(
								"jobInfoList"
							);
						}else{
							//显示带有一段消息和一个确认按钮的警告框
							window.alert(
								ret1.get("msg")
							);
						}
						//节点 Name[结束] Type[End] External属性为空
					}
				}
			);
		}else{
			// 调用服务器组件方法 
			SERVER.call(
				{
					component:"com.sunsheen.hkbp.xxljob.schedule.api.JobInfoMgr",
					method:"addschedule",
					data:json,
					callBack:function(ret1,ret2,ret3,ret4,ret5){
						if(ret1.get("code")==200){
							// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
							MSG.tip(
								"调度任务添加成功"
							);
							// 关闭对话框 
							DIALOG.close();
							// 重新加载表格的数据 
							GRID.reload(
								"jobInfoList"
							);
						}else{
							//显示带有一段消息和一个确认按钮的警告框
							window.alert(
								ret1.get("msg")
							);
						}
						//节点 Name[结束] Type[End] External属性为空
					}
				}
			);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2017-08-17 15:36:43
	//描述：
	showCron:function(){
		// 打开一个浮动的子窗口 
		DIALOG.show(
			{
				url:"cron/getCron.htm",
				window:"window",
				width:900,
				height:600,
				title:"Cron配置",
				callBack:function(ret1){
					// 设置表单的值（带有表单验证） 
					FORM.setFormValue(
						"jobCron",
						ret1[0].value
					);
					
					var cron = cronstrue.toString(ret1[0].value, { locale:"zh_CN"});
					FORM.setFormValue("jobCron1",cron);
				}
			}
		);

		return;
	}
,
}
