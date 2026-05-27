var HKBDP_HKDH_DataHandler_dataHandleProcessManage = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：Administrator
	//创建时间：2016-05-27 14:39:08
	//描述：
	RefreshWin:function(){
		// 刷新当前框架 
		TOPBAR.refresh();

		return;
	}
,
	//作者：Administrator
	//创建时间：2017-11-30 15:07:56
	//描述：
	delTask:function(){
		// 得到当前行选中的数据 
		json = GRID.getCurrentRowData(
			"GridZcxy"
		);
		if(json){
			// 调用该构件弹出确认信息提示框 
			MSG.confirm(
				"确认移除调度任务？",
				function(flag){
					if(flag){
						// 调用服务器组件方法 
						SERVER.call(
							{
								component:"com.sunsheen.jfids.bigdata.datahandler.exe.TaskExeMgr",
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
											"GridZcxy"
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
					//节点 Name[结束] Type[End] External属性为空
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
	//创建时间：2017-11-30 16:02:56
	//描述：
	pauseTask:function(){
		// 得到当前行选中的数据 
		json = GRID.getCurrentRowData(
			"GridZcxy"
		);
		if(json){
			// 调用服务器组件方法 
			SERVER.call(
				{
					component:"com.sunsheen.jfids.bigdata.datahandler.exe.TaskExeMgr",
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
								"GridZcxy"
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
	//作者：commy
	//创建时间：2016-01-28 21:05:48
	//描述：
	processNodeChange:function(d,i,e){
		var nodeVal = "";

		if (d.attributes) {

    var data = d.attributes.data;
	var data1=DIALOG.getParameter();
	data1=data1.map0.data[0];
	console.info(data1);
console.info(data);
    if (data.uniquekey) {
    	data.processType = "access_datahandle_"+DataHandle.dataHandleType
        data.compLibType = "access_datahandle_" + DataHandle.dataHandleType; // 数据处理流程标志
        data.saveCallback = function() {
            TREE.reload("ProcessDefinitionGridTree");
        }
        $$("processDefinePanel").data = data;
        $$("processDefinePanel").href("./api/rest/pm/definition/editor?dataclassid='"+data1.dataclassid+"'&dataclassname="+data1.dataclassname+"&taskid="+data1.intaskconfigid+"&taskname="+data1.taskconfigname+"&u_keys="+data1.u_keys);
    }
}

		return;
	}
,
	//作者：commy
	//创建时间：2016-05-23 12:54:51
	//描述：
	queryProcess:function(){
		var queryData = "";

		// 根据传入的表单名，取得该表单所有的值 
		queryData = FORM.getFormDataMapping(
			"processQueryForm"
		);
		// 重新指定数据源并加载树 
		TREE.reload(
			"ProcessDefinitionGridTree",
			"./data/TreeData.svt?component=DHProcessListService&processName="+queryData.processName + "&processKey="+queryData.processKey + "&type=access_datahandle_" + DataHandle.dataHandleType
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
			"GridZcxy"
		);
		if(json){
			// 调用服务器组件方法 
			SERVER.call(
				{
					component:"com.sunsheen.jfids.bigdata.datahandler.exe.TaskExeMgr",
					method:"resumeschedule",
					data:json,
					callBack:function(ret1){
						if(ret1.get("code")==200){
							// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
							MSG.tip(
								"成功恢复任务"
							);
							// 重新加载表格的数据 
							GRID.reload(
								"GridZcxy"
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
	//创建时间：2017-11-30 16:02:56
	//描述：
	runTask:function(){
		// 得到当前行选中的数据 
		json = GRID.getCurrentRowData(
			"GridZcxy"
		);
		if(json){
			// 调用服务器组件方法 
			SERVER.call(
				{
					component:"com.sunsheen.jfids.bigdata.datahandler.exe.TaskExeMgr",
					method:"triggerJob",
					data:json,
					callBack:function(ret1,ret2,ret3,ret4,ret5){
						if(ret1.get("code")==200){
							// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
							MSG.tip(
								"任务触发成功"
							);
							// 重新加载表格的数据 
							GRID.reload(
								"GridZcxy"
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
				"请选择执行的任务"
			);
		}

		return;
	}
,
}
