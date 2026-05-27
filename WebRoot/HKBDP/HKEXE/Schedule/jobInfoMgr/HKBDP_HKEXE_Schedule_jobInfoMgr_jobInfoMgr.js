var HKBDP_HKEXE_Schedule_jobInfoMgr_jobInfoMgr = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：Administrator
	//创建时间：2017-08-16 14:13:12
	//描述：
	addTask:function(){
		var data = "";

		// 打开一个浮动的子窗口,传递JSON 
		DIALOG.show(
			{
				url:encodeURI(encodeURI("HKBDP/HKEXE/Schedule/jobInfoMgr/addJobInfo.xhtml?type=")),
				window:window,
				width:800,
				height:300,
				iconCls:"app_application_key_png",
				title:"定时器设置",
				data:data,
				maximizable:true,
				minimizable:true,
				callBack:function(ret1){
					// 重新加载表格的数据 
					GRID.reload(
						"jobInfoList"
					);
				}
			}
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2017-11-30 15:07:56
	//描述：
	delTask:function(){
		// 得到当前行选中的数据 
		json = GRID.getCurrentRowData(
			"jobInfoList"
		);
		if(json){
			//显示带有一段消息以及确认按钮和取消按钮的对话框
			flag = window.confirm(
				"确认删除调度任务？"
			);
			if(flag){
				// 调用服务器组件方法 
				SERVER.call(
					{
						component:"com.sunsheen.hkbp.xxljob.schedule.api.JobInfoMgr",
						method:"delschedule",
						data:json,
						callBack:function(ret1){
							if(ret1.get("code")==200){
								// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
								MSG.tip(
									"调度任务删除成功"
								);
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
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择修改的任务"
			);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2017-11-30 16:02:56
	//描述：
	pauseTask:function(){
		// 得到当前行选中的数据 
		json = GRID.getCurrentRowData(
			"jobInfoList"
		);
		if(json){
			// 调用服务器组件方法 
			SERVER.call(
				{
					component:"com.sunsheen.hkbp.xxljob.schedule.api.JobInfoMgr",
					method:"pauseschedule",
					data:json,
					callBack:function(ret1,ret2,ret3,ret4,ret5){
						if(ret1.get("code")==200){
							// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
							MSG.tip(
								"任务暂停成功"
							);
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
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择修改的任务"
			);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2017-08-16 14:21:50
	//描述：
	refresh:function(){
		// 刷新当前框架 
		TOPBAR.refresh();

		return;
	}
,
	//作者：51052
	//创建时间：2019-01-15 09:17:19
	//描述：
	resetForm:function(){
		// 重置表单 
		FORM.reset(
			"jobInfoForm"
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2017-11-30 16:05:00
	//描述：
	resumeTask:function(){
		// 得到当前行选中的数据 
		json = GRID.getCurrentRowData(
			"jobInfoList"
		);
		if(json){
			// 调用服务器组件方法 
			SERVER.call(
				{
					component:"com.sunsheen.hkbp.xxljob.schedule.api.JobInfoMgr",
					method:"resumeschedule",
					data:json,
					callBack:function(ret1,ret2,ret3,ret4,ret5){
						if(ret1.get("code")==200){
							// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
							MSG.tip(
								"成功恢复任务"
							);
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
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择修改的任务"
			);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2017-11-29 21:17:50
	//描述：
	runTask:function(){
		// 得到当前行选中的数据 
		json = GRID.getCurrentRowData(
			"jobInfoList"
		);
		if(json){
			// 调用服务器组件方法 
			SERVER.call(
				{
					component:"com.sunsheen.hkbp.xxljob.schedule.api.JobInfoMgr",
					method:"triggerJob",
					data:json,
					callBack:function(ret1,ret2,ret3,ret4,ret5){
						if(ret1.get("code")==200){
							// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
							MSG.tip(
								"任务调度成功"
							);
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
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择修改的任务"
			);
		}

		return;
	}
,
	//作者：51052
	//创建时间：2019-01-14 17:45:34
	//描述：
	selectJob:function(){
		// 根据传入的表单名，取得该表单所有的值 
		formData = FORM.getFormDataMapping(
			"jobInfoForm"
		);
		// 通过参数加载表格的数据 
		GRID.reloadWithData(
			"jobInfoList",
			formData
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2017-08-16 14:13:20
	//描述：
	updateTask:function(){
		// 得到当前行选中的数据 
		json = GRID.getCurrentRowData(
			"jobInfoList"
		);
		if(json){
			// 打开一个浮动的子窗口,传递JSON 
			DIALOG.show(
				{
					url:encodeURI(encodeURI("HKBDP/HKEXE/Schedule/jobInfoMgr/updateJobInfo.xhtml")),
					window:window,
					width:800,
					height:300,
					iconCls:"app_application_key_png",
					title:"定时器设置",
					data:json,
					maximizable:true,
					minimizable:true,
					callBack:function(ret1){
						// 重新加载表格的数据 
						GRID.reload(
							"jobInfoList"
						);
					}
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择修改的任务"
			);
		}

		return;
	}
,
}
