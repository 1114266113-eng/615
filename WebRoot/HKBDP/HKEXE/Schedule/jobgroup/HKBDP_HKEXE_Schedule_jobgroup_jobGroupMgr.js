var HKBDP_HKEXE_Schedule_jobgroup_jobGroupMgr = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：Administrator
	//创建时间：2017-11-24 14:35:15
	//描述：
	addGroupShow:function(){
		// 打开一个浮动的子窗口 
		DIALOG.show(
			{
				url:"HKBDP/HKEXE/Schedule/jobgroup/jobGroupConfig.xhtml?handle=add",
				window:"window",
				width:400,
				height:400,
				title:"新增执行器",
				callBack:function(ret1){
					// 重新加载表格的数据 
					GRID.reload(
						"groupList"
					);
				}
			}
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2017-03-21 10:49:20
	//描述：
	delGroup:function(){
		// 得到当前行选中的数据 
		groupConfigData = GRID.getCurrentRowData(
			"groupList"
		);
		//console.info(groupConfigData);
		// 调用服务器组件方法 
		SERVER.call(
			{
				component:"com.sunsheen.hkbp.xxljob.schedule.api.JobGroupMgr",
				method:"delGroup",
				data:[groupConfigData],
				callBack:function(ret1,ret2,ret3,ret4,ret5){
					if(ret1.get("retcode")=="200"){
						// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
						MSG.tip(
							"执行器删除成功"
						);
						// 重新加载表格的数据 
						GRID.reload(
							"groupList"
						);
					}else{
						// 调用该构件弹出警告信息提示框 
						MSG.alert(
							ret1.get("retmsg")
						);
					}
					//节点 Name[结束] Type[End] External属性为空
				}
			}
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2017-11-24 19:16:24
	//描述：
	jobGroupConfigLoad:function(){
		// 得到浏览器URL中的参数值 
		handle = URL.getParameter(
			"handle"
		);
		//console.info(handle);
		if(handle=="update"){
			// 在子窗口中获取父窗口传入的参数 
			jobConfigData = DIALOG.getParameter();
			//console.info(jobConfigData);
			// 设置表单中所有表单项的值 
			FORM.setFormValues(
				"groupConfig",
				jobConfigData
			);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2017-03-21 10:49:20
	//描述：
	saveGroup:function(){
		// 根据传入的表单名，取得该表单所有的值 
		groupConfigData = FORM.getFormDataMapping(
			"groupConfig"
		);
		// 得到浏览器URL中的参数值 
		handle = URL.getParameter(
			"handle"
		);
		if(handle == "update"){
			// 调用服务器组件方法 
			SERVER.call(
				{
					component:"com.sunsheen.hkbp.xxljob.schedule.api.JobGroupMgr",
					method:"updateGroup",
					data:[groupConfigData],
					callBack:function(ret1,ret2,ret3,ret4,ret5){
						if(ret1.get("retcode")=="200"){
							// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
							MSG.tip(
								"执行器修改成功"
							);
							// 关闭对话框 
							DIALOG.close();
						}else{
							// 调用该构件弹出警告信息提示框 
							MSG.alert(
								ret1.get("retmsg")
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
					component:"com.sunsheen.hkbp.xxljob.schedule.api.JobGroupMgr",
					method:"addGroup",
					data:[groupConfigData],
					callBack:function(ret1,ret2,ret3,ret4,ret5){
						if(ret1.get("retcode")=="200"){
							// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
							MSG.tip(
								"执行器添加成功"
							);
							// 关闭对话框 
							DIALOG.close();
						}else{
							// 调用该构件弹出警告信息提示框 
							MSG.alert(
								ret1.get("retmsg")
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
	//创建时间：2017-03-21 10:49:20
	//描述：
	updateGroup:function(){
		// 根据传入的表单名，取得该表单所有的值 
		groupConfigData = FORM.getFormDataMapping(
			"groupConfig"
		);
		//console.info(groupConfigData);
		// 调用服务器组件方法 
		SERVER.call(
			{
				component:"com.sunsheen.hkbp.xxljob.schedule.api.JobGroupMgr",
				method:"updateGroup",
				data:[groupConfigData],
				callBack:function(ret1,ret2,ret3,ret4,ret5){
					if(ret1.get("retcode")=="200"){
						// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
						MSG.tip(
							"执行器修改成功"
						);
						// 关闭对话框 
						DIALOG.close();
					}else{
						// 调用该构件弹出警告信息提示框 
						MSG.alert(
							ret1.get("retmsg")
						);
					}
					//节点 Name[结束] Type[End] External属性为空
				}
			}
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2017-11-24 14:35:15
	//描述：
	updateGroupShow:function(){
		// 得到当前行选中的数据 
		groupConfigData = GRID.getCurrentRowData(
			"groupList"
		);
		// 打开一个浮动的子窗口,传递JSON 
		DIALOG.show(
			{
				url:"HKBDP/HKEXE/Schedule/jobgroup/jobGroupConfig.xhtml?handle=update",
				window:window,
				width:400,
				height:400,
				iconCls:"app_application_key_png",
				title:"修改执行器",
				data:groupConfigData,
				maximizable:true,
				minimizable:true,
				callBack:function(ret1){
					// 重新加载表格的数据 
					GRID.reload(
						"groupList"
					);
				}
			}
		);

		return;
	}
,
}
