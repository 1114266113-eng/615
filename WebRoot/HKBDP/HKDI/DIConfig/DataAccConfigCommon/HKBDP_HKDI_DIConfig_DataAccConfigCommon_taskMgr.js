var HKBDP_HKDI_DIConfig_DataAccConfigCommon_taskMgr = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：Administrator
	//创建时间：2016-05-05 17:11:11
	//描述：
	delDITask:function(){
		// 得到当前行选中的数据 
		gridData = GRID.getCurrentRowData(
			"DITaskList"
		);
		if(gridData){
			// 调用该构件弹出确认信息提示框 
			MSG.confirm(
				"确定要删除选择的接入任务吗？",
				function(ret){
					if(ret=='yes'){
						if(gridData.inway=="db"){
							// 调用服务器组件方法 
							SERVER.call(
								{
									component:"com.sunsheen.hkbp.di.config.DBConfigMgr",
									method:"deldb",
									data:[gridData],
									callBack:function(ret1){
										if(ret1.get("retcode")=="200"){
											// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
											MSG.tip(
												ret1.get("retmsg")
											);
											// 重新加载表格的数据 
											GRID.reload(
												"DITaskList"
											);
										}else{
											//显示带有一段消息和一个确认按钮的警告框
											window.alert(
												ret1.get("retmsg")
											);
										}
										//节点 Name[结束] Type[End] External属性为空
									}
								}
							);
						}else if(gridData.inway=="ftp"){
							// 调用服务器组件方法 
							SERVER.call(
								{
									component:"com.sunsheen.hkbp.di.config.FTPConfigMgr",
									method:"delftp",
									data:[gridData],
									callBack:function(ret1){
										if(ret1.get("retcode")=="200"){
											// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
											MSG.tip(
												ret1.get("retmsg")
											);
											// 重新加载表格的数据 
											GRID.reload(
												"DITaskList"
											);
										}else{
											//显示带有一段消息和一个确认按钮的警告框
											window.alert(
												ret1.get("retmsg")
											);
										}
										//节点 Name[结束] Type[End] External属性为空
									}
								}
							);
						}else if(gridData.inway=="net"){
							// 调用服务器组件方法 
							SERVER.call(
								{
									component:"com.sunsheen.hkbp.di.config.NetConfigMgr",
									method:"delnet",
									data:[gridData],
									callBack:function(ret1){
										if(ret1.get("retcode")=="200"){
											// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
											MSG.tip(
												ret1.get("retmsg")
											);
											// 重新加载表格的数据 
											GRID.reload(
												"DITaskList"
											);
										}else{
											//显示带有一段消息和一个确认按钮的警告框
											window.alert(
												ret1.get("retmsg")
											);
										}
										//节点 Name[结束] Type[End] External属性为空
									}
								}
							);
						}else{
							//显示带有一段消息和一个确认按钮的警告框
							window.alert(
								"接入类型不存在"
							);
						}
					}
					//节点 Name[结束] Type[End] External属性为空
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择要删除的接入任务!"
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
	//创建时间：2017-11-30 10:05:16
	//描述：
	selectDITask:function(){
		// 根据传入的表单名，取得该表单所有的值 
		fromdata = FORM.getFormDataMapping(
			"formjWCz"
		);
		// 重新加载表格的数据,重新指定url 
		GRID.reload(
			"DITaskList",
			"./data/GridData.svt?sqlid=TaskMgr.taskList",
			fromdata
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2017-06-06 16:00:36
	//描述：
	showDITaskConfig:function(){
		// 打开一个浮动的子窗口,传递JSON 
		DIALOG.show(
			{
				url:"HKBDP/HKDI/DIConfig/DataAccConfigCommon/addTask.xhtml",
				window:window,
				width:1200,
				height:600,
				iconCls:"ctrl_add_png",
				title:"采集任务配置",
				data:{},
				maximizable:true,
				minimizable:true,
				callBack:function(ret1){
					// 重新加载表格的数据 
					GRID.reload(
						"DITaskList"
					);
				}
			}
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-05-05 14:03:10
	//描述：
	updateDITaskConfig:function(){
		// 得到当前行选中的数据 
		gridData = GRID.getCurrentRowData(
			"DITaskList"
		);
		if(gridData){
			var url = "",title ="";
			var width = 850,height = 500;
			if(gridData.inway =="db" ){
				url="HKBDP/HKDI/DIConfig/DBDataAccConfig/updatedb.xhtml";
				title = "数据库采集配置修改";
			}else if(gridData.inway =="ftp"){
				url="HKBDP/HKDI/DIConfig/FTPDataAccConfig/updateFTP.xhtml";
				title = "FTP采集配置修改";
			}else if(gridData.inway =="net"){
				url="HKBDP/HKDI/DIConfig/NFSDataAccConfig/updateNet.xhtml";
				title = "网络共享采集配置修改";
			}
			DIALOG.show({
					url:url,
					width:width,
					height:height,
					iconCls:"",
					title:title,
					data:gridData,
					maximizable:true,
					minimizable:true,
					callBack:function(retData){
						GRID.reload("DITaskList");
					}
			})
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请先选择一条数据！"
			);
		}

		return;
	}
,
}
