var HKBDP_HKDI_SemiStructureDataIn_SchConfig_TaskExeMgr = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：Administrator
	//创建时间：2017-11-29 20:51:05
	//描述：
	addTimingTaskConfig:function(){
		// 得到当前行选中的数据 
		taskData = GRID.getCurrentRowData(
			"jobInfoList"
		);
		if(taskData){
			// 打开一个浮动的子窗口,传递JSON 
			DIALOG.show(
				{
					url:"HKBDP/HKDI/DITask/addJobInfo.xhtml?type=access",
					window:window,
					width:850,
					height:400,
					iconCls:"ctrl_add_png",
					title:"接入任务调度参数配置",
					data:taskData,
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
			//显示带有一段消息和一个确认按钮的警告框
			window.alert(
				"请选中一条数据"
			);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2017-11-30 15:07:56
	//描述：
	delTask:function(){
		// 得到当前行选中的数据 
		json = GRID.getCurrentRowData(
			"grid"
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
						component:"com.sunsheen.jfids.bigdata.hkdi.ssdi.ScheTaskConfig",
						method:"delSSSchedule",
						data:json,
						callBack:function(ret1){
							if(ret1.get("code")==200){
								// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
								MSG.tip(
									"调度任务删除成功"
								);
								// 重新加载表格的数据 
								GRID.reload(
									"grid"
								);
							}else{
								// 调用该构件弹出警告信息提示框 
								MSG.alert(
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
				"请选择删除的任务"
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
			"grid"
		);
		if(json){
			if(json.in_sch!='0'){
				// 调用服务器组件方法 
				SERVER.call(
					{
						component:"com.sunsheen.jfids.bigdata.hkdi.ssdi.ScheTaskConfig",
						method:"pauseSSSchedule",
						data:json,
						callBack:function(ret1,ret2,ret3,ret4,ret5){
							if(ret1.get("code")==200){
								// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
								MSG.tip(
									"任务暂停成功"
								);
								// 重新加载表格的数据 
								GRID.reload(
									"grid"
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
					"还未绑定定时任务！不能做该操作！"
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
	//创建时间：2016-05-05 10:11:31
	//描述：
	refresh:function(){
		// 刷新当前框架 
		TOPBAR.refresh();

		return;
	}
,
	//作者：Administrator
	//创建时间：2017-11-30 16:05:00
	//描述：
	resumeTask:function(){
		// 得到当前行选中的数据 
		json = GRID.getCurrentRowData(
			"grid"
		);
		if(json){
			if(json.in_sch!='0'){
				// 调用服务器组件方法 
				SERVER.call(
					{
						component:"com.sunsheen.jfids.bigdata.hkdi.ssdi.ScheTaskConfig",
						method:"resumeSSSchedule",
						data:json,
						callBack:function(ret1,ret2,ret3,ret4,ret5){
							if(ret1.get("code")==200){
								// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
								MSG.tip(
									"成功恢复任务"
								);
								// 重新加载表格的数据 
								GRID.reload(
									"grid"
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
					"还未绑定定时任务！不能做该操作！"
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
	//作者：51052
	//创建时间：2018-06-15 10:08:08
	//描述：
	rowClick:function(grid,rowIndex,e){
		// 得到当前选中行的单元格的数据 
		schState = GRID.getCurrentRowCellData(
			"jobInfoList",
			"tstate"
		);
		if(schState=="00"||schState==""){
			$$("runTaskSch").setVisible(false);//立即执行按钮
			$$("pauseTaskSch").setVisible(false);//暂停定时任务
			$$("resumeTaskSch").setVisible(false);//恢复定时任务
			$$("removeTaskSch").setVisible(false);//移除定时任务
		}else if(schState=="01"){
			$$("runTaskSch").setVisible(true);//立即执行按钮
			$$("pauseTaskSch").setVisible(true);//暂停定时任务
			$$("resumeTaskSch").setVisible(false);//恢复定时任务
			$$("removeTaskSch").setVisible(true);//移除定时任务
		}else if(schState=="02"){
			$$("runTaskSch").setVisible(true);//立即执行按钮
			$$("pauseTaskSch").setVisible(false);//暂停定时任务
			$$("resumeTaskSch").setVisible(true);//恢复定时任务
			$$("removeTaskSch").setVisible(true);//移除定时任务
		}else{
			$$("runTaskSch").setVisible(false);//立即执行按钮
			$$("pauseTaskSch").setVisible(false);//暂停定时任务
			$$("resumeTaskSch").setVisible(false);//恢复定时任务
			$$("removeTaskSch").setVisible(false);//移除定时任务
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
			"grid"
		);
		if(json){
			if(json.in_sch!='0'){
				// 调用服务器组件方法 
				SERVER.call(
					{
						component:"com.sunsheen.jfids.bigdata.hkdi.ssdi.ScheTaskConfig",
						method:"triggerSSSchedule",
						data:json,
						callBack:function(ret1){
							if(ret1.get("code")==200){
								// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
								MSG.tip(
									"任务调度成功"
								);
								//解决xxl_job表在触发执行时会多一条数据的问题
								setTimeout(reloadGrid,"200");
								function reloadGrid(){
									GRID.reload("grid");
								}
							}else{
								// 调用该构件弹出警告信息提示框 
								MSG.alert(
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
					"还未绑定定时任务！不能做该操作！"
				);
			}
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择需要执行的任务"
			);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2017-11-29 21:31:20
	//描述：
	selectTask:function(){
		// 根据传入的表单名，取得该表单所有的值 
		fromdata = FORM.getFormDataMapping(
			"formYzfQ"
		);
		fromdata.starttime = $("#starttime").val();
		fromdata.endtime = $("#endtime").val();
		// 重新加载表格的数据,重新指定url 
		GRID.reload(
			"jobInfoList",
			"./data/GridData.svt?sqlid=TaskExeMgr.taskList",
			fromdata
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-06-15 09:51:55
	//描述：
	setDITaskTime:function(){
		// 得到当前行选中的数据 
		taskData = GRID.getCurrentRowData(
			"grid"
		);
		if(taskData&&(taskData.state0=="CHUSHIHUA")){
			// 打开一个浮动的子窗口,传递JSON 
			DIALOG.show(
				{
					url:"HKBDP/HKDI/SemiStructureDataIn/SchConfig/addSSJobInfo.xhtml?type=access",
					window:window,
					width:850,
					height:400,
					iconCls:"app_application_key_png",
					title:"数据采集调度任务",
					data:taskData,
					maximizable:true,
					minimizable:true,
					callBack:function(ret1){
						// 重新加载表格的数据 
						GRID.reload(
							"grid"
						);
					}
				}
			);
		}else if(taskData&&(taskData.state0=="PAUSED"||taskData.state0=="WAITING"||taskData.state0=="ACQUIRED")){
			// 打开一个浮动的子窗口,传递JSON 
			DIALOG.show(
				{
					url:"HKBDP/HKDI/SemiStructureDataIn/SchConfig/updateSSJobInfo.xhtml?type=access",
					window:window,
					width:850,
					height:400,
					iconCls:"app_application_key_png",
					title:"数据采集调度任务配置",
					data:taskData,
					maximizable:true,
					minimizable:true,
					callBack:function(ret1){
						// 重新加载表格的数据 
						GRID.reload(
							"grid"
						);
					}
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请先选择任务！"
			);
		}

		return;
	}
,
	//作者：51052
	//创建时间：2018-12-03 11:01:55
	//描述：
	updateTaskInBatch:function(){
		// 打开一个浮动的子窗口,传递JSON 
		DIALOG.show(
			{
				url:"HKBDP/HKDI/DITask/updateInBatch/updateInBatch.xhtml",
				window:window,
				width:800,
				height:600,
				iconCls:"\"\"",
				title:"批量更新定时任务",
				data:{},
				maximizable:true,
				minimizable:true,
				callBack:function(ret1){
					// 刷新当前框架 
					TOPBAR.refresh();
				}
			}
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2017-11-29 20:51:05
	//描述：
	updateTimingTaskConfig:function(){
		// 得到当前行选中的数据 
		taskData = GRID.getCurrentRowData(
			"jobInfoList"
		);
		if(taskData){
			// 打开一个浮动的子窗口,传递JSON 
			DIALOG.show(
				{
					url:"HKBDP/HKDI/DITask/updateJobInfo.xhtml?type=access",
					window:window,
					width:850,
					height:400,
					iconCls:"ctrl_add_png",
					title:"接入任务调度参数配置",
					data:taskData,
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
				"请选中一条已配置调度任务的数据"
			);
		}

		return;
	}
,
}
