var HKBDP_HKDA_DA_addSchedule_addSchedule = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：40366
	//创建时间：2018-07-11 11:05:06
	//描述：
	addSchedule:function(){
		var rowData = "";

		// 得到当前行选中的数据 
		rowData = GRID.getCurrentRowData(
			"processDefinitionGrid"
		);
		if(rowData==''||rowData==null){
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择一个任务"
			);
		}else{
			// 打开一个浮动的子窗口,传递JSON 
			DIALOG.show(
				{
					url:"HKBDP/HKDA/DA/addSchedule/DAjobInfo.xhtml",
					window:window,
					width:850,
					height:400,
					iconCls:"app_application_key_png",
					title:"数据分析调度任务配置",
					data:rowData,
					maximizable:true,
					minimizable:true,
					callBack:function(ret1){
						// 重新加载表格的数据 
						GRID.reload(
							"processDefinitionGrid"
						);
					}
				}
			);
		}

		return;
	}
,
	//作者：40366
	//创建时间：2018-07-16 09:20:47
	//描述：
	changeScheduelStatus:function(){
		var rowData = "";
		var retJson = "";

		// 得到当前行选中的数据 
		rowData = GRID.getCurrentRowData(
			"processDefinitionGrid"
		);
		if(rowData==''||rowData==null){
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请先选择一个任务"
			);
		}else{
			if(rowData.status=="初始化"){
				// 调用该构件弹出警告信息提示框 
				MSG.alert(
					"该任务尚未配置调度信息！"
				);
			}else{
				// 调用服务器组件方法 
				SERVER.call(
					{
						component:"com.sunsheen.jfids.hkda.schedule.SaveScheduelInfo",
						method:"changeScheduelSatus",
						data:[{jobInfoId:rowData.jobid,status:rowData.status}],
						callBack:function(ret){
							// 调用该构件将传入的Map对象转换成Json 
							retJson = BASE.convertMapToJson(
								ret
							);
							if(retJson.code=='200'){
								// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
								MSG.tip(
									"调度状态更改成功！"
								);
							}else{
								// 调用该构件弹出警告信息提示框 
								MSG.alert(
									"调度状态更改失败！"
								);
							}
							// 重新加载表格的数据 
							GRID.reload(
								"processDefinitionGrid"
							);
						}
					}
				);
			}
		}

		return;
	}
,
	//作者：40366
	//创建时间：2018-07-13 16:15:26
	//描述：
	commence:function(){
		var rowData = "";

		// 得到当前行选中的数据 
		rowData = GRID.getCurrentRowData(
			"processDefinitionGrid"
		);
		// 调用服务器组件方法 
		SERVER.call(
			{
				component:"com.sunsheen.jfids.hkda.schedule.Commence",
				method:"commence",
				data:[rowData.jobid],
				callBack:function(ret1,ret2,ret3,ret4,ret5){
				}
			}
		);

		return;
	}
,
	//作者：40366
	//创建时间：2018-07-16 10:20:45
	//描述：
	delAll:function(){
		var rowData = "";
		var boo = "";
		var retJson = "";

		//显示带有一段消息以及确认按钮和取消按钮的对话框
		boo = window.confirm(
			"确定要删除吗？"
		);
		if(boo){
			// 得到当前行选中的数据 
			rowData = GRID.getCurrentRowData(
				"processDefinitionGrid"
			);
			if(rowData.status=='初始化'){
				PM.delPD(rowData.id)
			}else{
				// 调用服务器组件方法 
				SERVER.call(
					{
						component:"com.sunsheen.jfids.hkda.schedule.SaveScheduelInfo",
						method:"delScheduelInfo",
						data:[{jobInfoId:rowData.jobid}],
						callBack:function(ret){
							// 调用该构件将传入的Map对象转换成Json 
							retJson = BASE.convertMapToJson(
								ret
							);
							if(retJson.code=='200'){
								PM.delPD(rowData.id)
							}else{
								// 调用该构件弹出警告信息提示框 
								MSG.alert(
									"删除失败！"
								);
							}
							// 重新加载表格的数据 
							GRID.reload(
								"processDefinitionGrid"
							);
						}
					}
				);
			}
		}

		return;
	}
,
	//作者：40366
	//创建时间：2018-07-16 18:19:58
	//描述：
	detailOnread:function(){
		var rowData = "";

		// 在子窗口中获取父窗口传入的参数 
		rowData = DIALOG.getParameter();
		// 通过参数加载表格的数据 
		GRID.reloadWithData(
			"gridDetail",
			{id:rowData.xxl_job_qrtz_trigger_info_id}
		);

		return;
	}
,
	//作者：40366
	//创建时间：2018-07-16 18:09:46
	//描述：
	doubleClick:function(grid,rowIndex,e){
		var rowData = "";

		// 得到当前行选中的数据 
		rowData = GRID.getCurrentRowData(
			"gridSummary"
		);
		// 打开一个浮动的子窗口,传递JSON 
		DIALOG.show(
			{
				url:"HKBDP/HKDA/DA/addSchedule/showDetail.xhtml",
				window:window,
				width:700,
				height:600,
				iconCls:"app_application_key_png",
				title:"调度任务执行详情",
				data:rowData,
				maximizable:true,
				minimizable:true
			}
		);

		return;
	}
,
	//作者：40366
	//创建时间：2018-08-10 10:19:28
	//描述：
	showSparkUI:function(){
		var curWwwPath = window.document.location.href;
		var pathname= window.document.location.pathname;
		var pos = curWwwPath.indexOf(pathname);
		var localhostPath = curWwwPath .substring(0,pos);
		var serverIp=localhostPath.split(":")
		var sparkUI="http:"+serverIp[1]+":18081"
		window.open(sparkUI)

		return;
	}
,
	//作者：40366
	//创建时间：2018-07-16 17:36:32
	//描述：
	showSummary:function(){
		// 打开一个浮动的子窗口,传递JSON 
		DIALOG.show(
			{
				url:"HKBDP/HKDA/DA/addSchedule/showScheduleLog.xhtml",
				window:window,
				width:600,
				height:600,
				iconCls:"app_application_key_png",
				title:"调度任务执行情况",
				data:{},
				maximizable:true,
				minimizable:true
			}
		);

		return;
	}
,
}
