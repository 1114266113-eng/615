$import("HKBDP/HKFrame/Common/CommonPage/HKBDP_HKFrame_Common_CommonPage_TreeUtils.js");
var HKBDP_HKDI_UnStructureDataAccess_UnStructureDIMainPage_unsdiConfigMainPage = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：Administrator
	//创建时间：2016-05-05 17:11:11
	//描述：
	delUnSDIConfig:function(){
		// 得到当前行选中的数据 
		gridData = GRID.getCurrentRowData(
			"unsdiConfigList"
		);
		if(gridData){
			// 调用该构件弹出确认信息提示框 
			MSG.confirm(
				"确定要删除选择的配置吗？",
				function(ret){
					if(ret=='yes'){
						// 调用服务器组件方法 
						SERVER.call(
							{
								component:"com.sunsheen.hkbdp.hkdi.unsdi.UnSDIConfigMgr",
								method:"delUnSDIConfig",
								data:gridData,
								callBack:function(ret1){
									if(ret1.get("retcode")=="200"){
										// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
										MSG.tip(
											ret1.get("retmsg")
										);
										// 重新加载表格的数据 
										GRID.reload(
											"unsdiConfigList"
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
					}
					//节点 Name[结束] Type[End] External属性为空
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择要删除的数据!"
			);
		}

		return;
	}
,
	//作者：51052
	//创建时间：2018-04-25 10:11:21
	//描述：
	downloadConfig:function(){
		// 得到当前行选中的数据 
		gridData = GRID.getCurrentRowData(
			"unsdiConfigList"
		);
		if(gridData.inway=="flume"){
			// 下载服务器硬盘上的文件，如果是同时下载多个文件，则打包下载 
			FILE.fileDownload(
				{
					pathConfig:"DataInConfigs.flumeInConfigPathD",
					serverFileName:"flume_"+gridData.in_config_id+".conf",
					localFileName:"flume_"+gridData.in_config_id+".conf",
					zipClientName:"flumeConfig"
				}
			);
		}

		return;
	}
,
	//作者：51052
	//创建时间：2018-04-24 20:38:57
	//描述：
	mainInit:function(){
		$$("button3fEn").setVisible(false)
		HKBDP_HKFrame_Common_CommonPage_TreeUtils.searchDataOntree(
			"tree",
			"rescatanames"
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-04-24 20:22:52
	//描述：
	onClick:function(grid,rowIndex,e){
		// 得到当前行选中的数据 
		gridData = GRID.getCurrentRowData(
			"unsdiConfigList"
		);
		if(gridData.inway=="ftp"){
			$$("button3fEn").setVisible(false);
		}else if(gridData.inway=="flume"){
			$$("button3fEn").setVisible(true);
		}else{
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
	selectUnSDIConfig:function(){
		// 根据传入的表单名，取得该表单所有的值 
		fromdata = FORM.getFormDataMapping(
			"formjWCz"
		);
		fromdata.starttime = $("#starttime").val();
		fromdata.endtime = $("#endtime").val();
		fromdata.filepath=null;
		// 通过参数加载表格的数据 
		GRID.reloadWithData(
			"unsdiConfigList",
			fromdata
		);

		return;
	}
,
	//作者：杨波
	//创建时间：2018-08-15 15:09:57
	//描述：
	showHdfsSystem:function(){
		// 打开一个浮动的子窗口,传递JSON 
		DIALOG.show(
			{
				url:"HKBDP/HKDI/UnStructureDataAccess/Hdfs/fileInfoTree.xhtml",
				window:window,
				width:800,
				height:600,
				iconCls:"app_fatcow_046_png",
				title:"文件管理",
				data:{},
				maximizable:true,
				minimizable:true
			}
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2017-06-06 16:00:36
	//描述：
	showUnSDIConfig:function(){
		// 打开一个浮动的子窗口,传递JSON 
		DIALOG.show(
			{
				url:"HKBDP/HKDI/UnStructureDataAccess/UnStructureDIConfigPage/unsdiConfigPage.xhtml?oprateType=add",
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
						"unsdiConfigList"
					);
				}
			}
		);

		return;
	}
,
	//作者：10604
	//创建时间：2018-09-10 16:31:54
	//描述：
	sourceTreeClick:function(node,e){
		if(node!=null){
			var data = node.attributes.data;
			var dept = data.depth;
			var text= "/"+data.text;
			while(dept>1){
				node = node.parentNode;
				text = "/"+node.attributes.data.text+text;
				dept--;
			}
			GRID.reloadWithData("unsdiConfigList",{filepath:text});
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-05-05 14:03:10
	//描述：
	updateUnSDIConfig:function(){
		// 得到当前行选中的数据 
		gridData = GRID.getCurrentRowData(
			"unsdiConfigList"
		);
		if(gridData){
			// 打开一个浮动的子窗口,传递JSON 
			DIALOG.show(
				{
					url:"HKBDP/HKDI/UnStructureDataAccess/UnStructureDIConfigPage/unsdiConfigPage.xhtml?oprateType=update",
					window:window,
					width:1200,
					height:600,
					iconCls:"ctrl_add_png",
					title:"采集任务配置",
					data:{in_file_config_id:gridData.in_config_id,inway:gridData.inway},
					maximizable:true,
					minimizable:true,
					callBack:function(ret1){
						// 重新加载表格的数据 
						GRID.reload(
							"unsdiConfigList"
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
