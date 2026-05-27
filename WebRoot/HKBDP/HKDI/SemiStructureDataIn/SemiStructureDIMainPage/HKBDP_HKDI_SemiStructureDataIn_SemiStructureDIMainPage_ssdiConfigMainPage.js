var HKBDP_HKDI_SemiStructureDataIn_SemiStructureDIMainPage_ssdiConfigMainPage = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：51052
	//创建时间：2018-04-26 11:20:12
	//描述：
	addSSDIConfig:function(){
		// 打开一个浮动的子窗口,传递JSON 
		DIALOG.show(
			{
				url:"HKBDP/HKDI/SemiStructureDataIn/SemiStructureDIConfigPage/ssdiConfigPage.xhtml?oprateType=add",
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
						"ssdiConfigList"
					);
				}
			}
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-05-23 19:03:26
	//描述：
	delSSDIConfig:function(){
		// 得到当前行选中的数据 
		gridData = GRID.getCurrentRowData(
			"ssdiConfigList"
		);
		if(gridData){
			// 调用该构件弹出确认信息提示框 
			MSG.confirm(
				"确认删除该数据？",
				function(flag){
					if(flag=="yes"){
						// 调用服务器组件方法 
						SERVER.call(
							{
								component:"com.sunsheen.jfids.bigdata.hkdi.ssdi.SSDIConfigMgr",
								method:"delSSDIConfig",
								data:gridData,
								callBack:function(ret1){
									if(ret1.get("retcode")=="200"){
										// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
										MSG.tip(
											ret1.get("retmsg")
										);
										// 重新加载表格的数据 
										GRID.reload(
											"ssdiConfigList"
										);
									}else{
										// 调用该构件弹出警告信息提示框 
										MSG.alert(
											ret1.get("retmsg")
										);
									}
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
				"请先选择一条数据！"
			);
		}

		return;
	}
,
	//作者：51052
	//创建时间：2018-04-28 11:34:18
	//描述：
	execute:function(){
		// 得到当前行选中的数据 
		ssdiConfigList = GRID.getCurrentRowData(
			"ssdiConfigList"
		);
		// 调用服务器组件方法 
		SERVER.call(
			{
				component:"com.sunsheen.jfids.bigdata.hkdi.ssdi.QueryState",
				method:"getState",
				data:ssdiConfigList,
				callBack:function(ret){
					if(ret.get("state0")=="0"){
						// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
						MSG.tip(
							"开始采集！"
						);
						$.ajax({
						    type: "POST",
						    url: "./data/ExecuteServlet.svt",
						    data:{"configid":ssdiConfigList.configid},
						    dataType: "json",
						    async:true
						});
					}else{
						// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
						MSG.tip(
							"该数据正在采集，请稍后再试!"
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
	selectSSDIConfig:function(){
		// 根据传入的表单名，取得该表单所有的值 
		fromdata = FORM.getFormDataMapping(
			"formjWCz"
		);
		// 重新加载表格的数据,重新指定url 
		GRID.reload(
			"ssdiConfigList",
			"./data/GridData.svt?sqlid=SSDIConfigMgrSql.ssdiConfigList",
			fromdata
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-04-27 17:16:46
	//描述：
	updateSSDIConfig:function(){
		// 得到当前行选中的数据 
		gridData = GRID.getCurrentRowData(
			"ssdiConfigList"
		);
		if(gridData){
			// 打开一个浮动的子窗口,传递JSON 
			DIALOG.show(
				{
					url:"HKBDP/HKDI/SemiStructureDataIn/SemiStructureDIConfigPage/ssdiConfigPage.xhtml?oprateType=update",
					window:window,
					width:1200,
					height:600,
					iconCls:"ctrl_add_png",
					title:"采集任务配置",
					data:{configid:gridData.configid},
					maximizable:true,
					minimizable:true,
					callBack:function(ret1){
						// 重新加载表格的数据 
						GRID.reload(
							"ssdiConfigList"
						);
					}
				}
			);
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
