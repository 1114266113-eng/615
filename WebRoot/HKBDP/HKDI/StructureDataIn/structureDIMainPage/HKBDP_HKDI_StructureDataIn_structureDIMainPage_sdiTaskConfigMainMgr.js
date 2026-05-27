$import("HKBDP/HKFrame/Common/CommonPage/HKBDP_HKFrame_Common_CommonPage_TreeUtils.js");
var HKBDP_HKDI_StructureDataIn_structureDIMainPage_sdiTaskConfigMainMgr = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：51052
	//创建时间：2018-09-03 14:35:03
	//描述：
	catalogListClick:function(grid,rowIndex,e){
		// 得到当前行选中的数据 
		cData = GRID.getCurrentRowData(
			"GridkJwO"
		);
		// 重新加载表格的数据,重新指定url 
		GRID.reload(
			"DITaskList",
			"./data/GridData.svt?sqlid=SDITaskConfigMgrSql.selectSDITaskList",
			{comrescatalogid:cData.comrescatalogid}
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-09-03 11:26:30
	//描述：
	catalogTreeClick:function(node,e){
		var treeData;
		if(node.attributes.data!=undefined){
			treeData = node.attributes.data;
			// 重新加载表格的数据,重新指定url 
			GRID.reload(
				"GridkJwO",
				"./data/GridData.svt?sqlid=SDITaskConfigMgrSql.selectCatalogsByType",
				{rescatatypeid:treeData.id}
			);
			// 重新加载表格的数据,重新指定url 
			GRID.reload(
				"DITaskList",
				"./data/GridData.svt?sqlid=SDITaskConfigMgrSql.selectSDITaskList",
				{rescatatypeid:treeData.id}
			);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-05-05 17:11:11
	//描述：
	delSDIConfig:function(){
		// 得到当前行选中的数据 
		gridData = GRID.getCurrentRowData(
			"DITaskList"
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
								component:"com.sunsheen.hkbdp.hkdi.sdi.SDIConfigMgr",
								method:"delSDIConfig",
								data:gridData,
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
	//创建时间：2018-09-03 10:23:43
	//描述：
	onready:function(){
		HKBDP_HKFrame_Common_CommonPage_TreeUtils.searchDataOntree(
			"treeAQMe",
			"rescatanames"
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
	//作者：51052
	//创建时间：2018-09-03 16:57:43
	//描述：
	resetForm:function(){
		// 重置表单 
		FORM.reset(
			"form3avv"
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2017-11-30 10:05:16
	//描述：
	selectSDIConfig:function(){
		// 根据传入的表单名，取得该表单所有的值 
		fromdata = FORM.getFormDataMapping(
			"form3avv"
		);
		fromdata.starttime = $("#starttime").val();
		fromdata.endtime = $("#endtime").val();
		// 重新加载表格的数据,重新指定url 
		GRID.reload(
			"DITaskList",
			"./data/GridData.svt?sqlid=SDITaskConfigMgrSql.selectSDITaskList",
			fromdata
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-09-04 15:23:09
	//描述：
	showBatchMsg:function(){
		// 打开一个浮动的子窗口,传递JSON 
		DIALOG.show(
			{
				url:"HKBDP/Control/DAControl/dataAccessbatchs.xhtml",
				window:window,
				width:1000,
				height:800,
				iconCls:"\"\"",
				title:"采集批次监控",
				data:{inway:'db'},
				maximizable:true,
				minimizable:true
			}
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-08-30 19:33:19
	//描述：
	showConfigDetail:function(){
		// 得到当前行选中的数据 
		gridData = GRID.getCurrentRowData(
			"DITaskList"
		);
		if(gridData!=""&&gridData!=null){
			var pageUrl = "";
			if(gridData.di_type==null||gridData.di_type==""){
				pageUrl = "HKBDP/HKDI/StructureDataIn/structureDIConfigPage/sdiConfigPageDetail.xhtml";
			}else if(gridData.di_type == "querysql"){
				pageUrl = "HKBDP/HKDI/StructureDataIn/structureDIConfigPage/querySqlConfig/querySqlConfigPageDetail.xhtml";
			}else if(gridData.di_type == "view"){
				pageUrl = "HKBDP/HKDI/StructureDataIn/structureDIConfigPage/viewsConfig/viewConfigPageDetail.xhtml";
			}
			// 打开一个浮动的子窗口,传递JSON 
			DIALOG.show(
				{
					url:pageUrl,
					window:window,
					width:1200,
					height:900,
					iconCls:"“”",
					title:"数据采集配置详情",
					data:gridData,
					maximizable:true,
					minimizable:true
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择一条数据"
			);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2017-06-06 16:00:36
	//描述：
	showSDIConfig:function(){
		// 打开一个浮动的子窗口,传递JSON 
		DIALOG.show(
			{
				url:"HKBDP/HKDI/StructureDataIn/structureDIMainPage/chooseTaskType.xhtml",
				window:window,
				width:260,
				height:350,
				iconCls:"ctrl_add_png",
				title:"采集类型选择",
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
	//创建时间：2017-06-06 16:00:36
	//描述：
	showSDIViewConfig:function(){
		// 打开一个浮动的子窗口,传递JSON 
		DIALOG.show(
			{
				url:"HKBDP/HKDI/StructureDataIn/structureDIConfigPage/querySqlConfig/querySqlConfigPage.xhtml?oprateType=add",
				window:window,
				width:1600,
				height:900,
				iconCls:"ctrl_add_png",
				title:"视图采集任务配置",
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
	updateSDIConfig:function(){
		// 得到当前行选中的数据 
		gridData = GRID.getCurrentRowData(
			"DITaskList"
		);
		if(gridData){
			var pageUrl = "";
			if(gridData.di_type==null||gridData.di_type==""){
				pageUrl = "HKBDP/HKDI/StructureDataIn/structureDIConfigPage/sdiConfigPage.xhtml?oprateType=update";
			}else if(gridData.di_type == "querysql"){
				pageUrl = "HKBDP/HKDI/StructureDataIn/structureDIConfigPage/querySqlConfig/querySqlConfigPage.xhtml?oprateType=update";
			}else if(gridData.di_type == "view"){
				pageUrl = "HKBDP/HKDI/StructureDataIn/structureDIConfigPage/viewsConfig/viewConfigPage.xhtml?oprateType=update";
			}
			// 打开一个浮动的子窗口,传递JSON 
			DIALOG.show(
				{
					url:pageUrl,
					window:window,
					width:1200,
					height:900,
					iconCls:"ctrl_add_png",
					title:"采集任务配置",
					data:{in_config_id:gridData.in_config_id},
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
