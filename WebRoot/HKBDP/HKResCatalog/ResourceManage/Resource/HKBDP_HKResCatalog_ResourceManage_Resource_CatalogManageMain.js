$import("HKBDP/HKFrame/Common/CommonPage/HKBDP_HKFrame_Common_CommonPage_CommonUtils.js");
$import("HKBDP/HKFrame/Common/CommonLog/HKBDP_HKFrame_Common_CommonLog_LogControl.js");
var HKBDP_HKResCatalog_ResourceManage_Resource_CatalogManageMain = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：admin
	//创建时间：2016-05-13 16:34:36
	//描述：
	addCatalog:function(){
		var gridData={};
		var tableSchema = this._tableSchema;
		// 合并两个JSON的值，覆盖目标对象中的属性 
		mode = JSONUTIL.apply(
			{mode:"insert",tableSchema:tableSchema},
			{type:"00"}
		);
		// 打开一个浮动的子窗口,传递JSON 
		DIALOG.show(
			{
				url:"HKBDP/HKResCatalog/ResourceManage/Resource/chooseAddCatalogType.xhtml",
				window:window,
				width:600,
				height:350,
				iconCls:"\"\"",
				title:"资料集管理",
				data:mode,
				maximizable:1,
				minimizable:1,
				callBack:function(ret1){
					// 重新加载表格的数据 
					GRID.reload(
						"Gridcatalog"
					);
				}
			}
		);

		return;
	}
,
	//作者：admin
	//创建时间：2016-05-13 16:34:36
	//描述：
	addCatalogs:function(){
		var gridData={};
		var tableSchema = this._tableSchema;
		// 合并两个JSON的值，覆盖目标对象中的属性 
		mode = JSONUTIL.apply(
			{mode:"insert",tableSchema:tableSchema},
			{type:"00"}
		);
		// 打开一个浮动的子窗口,传递JSON 
		DIALOG.show(
			{
				url:"HKBDP/HKResCatalog/ResourceManage/Resource/insertCatalogs/insertCatalogsWithPage.xhtml",
				window:window,
				width:1200,
				height:800,
				iconCls:"\"\"",
				title:"资料集管理",
				data:mode,
				maximizable:1,
				minimizable:1,
				callBack:function(ret1){
					// 重新加载表格的数据 
					GRID.reload(
						"Gridcatalog"
					);
				}
			}
		);

		return;
	}
,
	//作者：admin
	//创建时间：2016-05-13 16:34:36
	//描述：
	addCatalogsByFile:function(){
		var gridData={}; 
		var tableSchema = this._tableSchema;
		// 合并两个JSON的值，覆盖目标对象中的属性 
		mode = JSONUTIL.apply(
			{mode:"insert",tableSchema:tableSchema},
			{type:"00"}
		);
		// 打开一个浮动的子窗口,传递JSON 
		DIALOG.show(
			{
				url:"HKBDP/HKResCatalog/ResourceManage/Resource/insertCatalogsByFileUpload/insertCatalogsByFileUpload.xhtml",
				window:window,
				width:600,
				height:450,
				iconCls:"\"\"",
				title:"资料集管理",
				data:mode,
				maximizable:1,
				minimizable:1,
				callBack:function(ret1){
					// 重新加载表格的数据 
					GRID.reload(
						"Gridcatalog"
					);
				}
			}
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-09-17 15:48:34
	//描述：
	catalogClick:function(grid,rowIndex,e){
		// 得到当前行选中的数据 
		gridData = GRID.getCurrentRowData(
			"Gridcatalog"
		);
		if(gridData!=null&&gridData.state=="40"){
			$$("buttonEFwb").setVisible(true);
		}else{
			$$("buttonEFwb").setVisible(false);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-03-17 17:43:09
	//描述：
	delCatalog:function(){
		// 得到当前选中行（多行）的数据 
		data = GRID.getCurrentRowsData(
			"Gridcatalog"
		);
		if(data.length>1){
			MSG.alert("只能修改一个数据！");
			return;
		}else if(data.length==0){
			MSG.alert("请先选择一个数据！");
			return;
		}else{
			data = data[0];
		}
		if(data){
			// 调用该构件弹出确认信息提示框 
			MSG.confirm(
				"确认删除？",
				function(ret1){
					if(ret1=="yes"){
						// 新增JSON键值对 
						json = JSONUTIL.put(
							data,
							"rescataid",
							data.comrescatalogid
						);
						HKBDP_HKFrame_Common_CommonPage_CommonUtils.saveMultiBean(
							[{formData:json,beanName:'com.sunsheen.hkbp.rs.inner.common.entity.com_rescatalog_record',mode:'del'},{formData:{rescataid:json.comrescatalogid},sqlId:'ComCataTypeRelRecord.delCatalogWithType'},{formData:json,sqlId:'ComDataItem.delItemOfCatalog'},{formData:json,sqlId:'ComClassItemRel.delRelOnItemAndCatalog'}],
							[],
							{},
							function(ret){
								if(ret.get("retcode")=="1"){
									HKBDP_HKFrame_Common_CommonLog_LogControl.saveLog(
										"del",
										"资料集管理",
										"删除了一条逆向生成资料集："+json.rescatacode,
										"com_rescatalog_record",
										json.comrescatalogid,
										"成功"
									);
									// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
									MSG.tip(
										"删除成功"
									);
									// 重新加载表格的数据 
									GRID.reload(
										"Gridcatalog"
									);
								}else{
									HKBDP_HKFrame_Common_CommonLog_LogControl.saveLog(
										"del",
										"资料集管理",
										"删除了一条逆向生成资料集："+json.rescatacode,
										"com_rescatalog_record",
										json.comrescatalogid,
										"失败"
									);
									// 调用该构件弹出错误信息提示框 
									MSG.error(
										"删除失败"
									);
								}
							}
						);
					}
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择需要删除的数据行！"
			);
		}

		return;
	}
,
	//作者：51052
	//创建时间：2018-11-13 09:59:00
	//描述：
	delCatalogs:function(){
		// 得到当前选中行（多行）的数据 
		gridData = GRID.getCurrentRowsData(
			"Gridcatalog"
		);
		if(gridData.length>0){
			// 调用该构件弹出确认信息提示框 
			MSG.confirm(
				"确认删除当前选择的资料集？",
				function(isPublic){
					if(isPublic=="yes"){
						// 调用服务器组件方法 
						SERVER.call(
							{
								component:"com.sunsheen.hkbp.rs.resource.DelCatalogs",
								method:"delCatalogs",
								data:[{gridDatas:gridData}],
								callBack:function(ret){
									if(ret.get("retcode")=='200'){
										// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
										MSG.tip(
											ret.get("retmsg")
										);
									}else{
										// 调用该构件将传入的Map对象转换成Json 
										retJson = BASE.convertMapToJson(
											ret
										);
										// 打开一个浮动的子窗口,传递JSON 
										DIALOG.show(
											{
												url:"HKBDP/HKFrame/Common/CommonPage/MessagePage/messagePage.xhtml",
												window:window,
												width:800,
												height:600,
												iconCls:"\"\"",
												title:"结果信息",
												data:retJson,
												maximizable:true,
												minimizable:true,
												callBack:function(ret1){
												}
											}
										);
									}
									// 重新加载表格的数据 
									GRID.reload(
										"Gridcatalog"
									);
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
				"请选择需要发布的资源目录！"
			);
		}

		return;
	}
,
	//作者：wangx
	//创建时间：2025-07-20 21:38:41
	//描述：
	initByTask:function(){
		// 调用服务器组件方法 
		SERVER.call(
			{
				component:"com.sunsheen.hkbp.rs.resource.InsertCatalogs",
				method:"insertCatalogsAllTask",
				data:{},
				callBack:function(ret){
					// 调用该构件弹出警告信息提示框 
					MSG.alert(
						ret.get("retmsg")
					);
					// 重新加载表格的数据 
					GRID.reload(
						"Gridcatalog"
					);
				}
			}
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-08-23 10:41:28
	//描述：
	queryWithData:function(){
		// 根据传入的表单名，取得该表单所有的值 
		formCatalog = FORM.getFormDataMapping(
			"FormCatalog"
		);
		// 得到浏览器URL中的参数值 
		tableSchema = URL.getParameter(
			"tableSchema"
		);
		// 新增JSON键值对 
		formCatalog = JSONUTIL.put(
			formCatalog,
			"tabletype",
			tableSchema
		);
		formCatalog.starttime = $("#starttime").val();
		formCatalog.endtime = $("#endtime").val();
		
		//if(formCatalog.starttime!=""&&formCatalog.starttime!=null&&formCatalog.starttime!='null'){
		//	formCatalog.starttime=formCatalog.starttime.format("Y-m-d h:i:s");
		//}
		//if(formCatalog.endtime!=""&&formCatalog.endtime!=null&&formCatalog.endtime!='null'){
		//	formCatalog.endtime=formCatalog.endtime.format("Y-m-d h:i:s");
		//}
		// 重新加载表格的数据,重新指定url 
		GRID.reload(
			"Gridcatalog",
			"./data/GridData.svt?sqlid=ComRescatalogRecord.queryRescatalogRecord",
			formCatalog
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-08-21 17:32:03
	//描述：
	reload:function(){
		// 得到浏览器URL中的参数值 
		tableSchema = URL.getParameter(
			"tableSchema"
		);
		this._tableSchema = tableSchema;
		// 通过参数加载表格的数据 
		GRID.reloadWithData(
			"Gridcatalog",
			{tabletype:tableSchema}
		);

		return;
	}
,
	//作者：JANE
	//创建时间：2017-03-23 13:15:55
	//描述：
	reset:function(){
		// 重置表单 
		FORM.reset(
			"FormCatalog"
		);

		return;
	}
,
	//作者：2B
	//创建时间：2016-07-08 17:34:45
	//描述：
	rowClick:function(){
		// 得到当前行选中的数据 
		gridData = GRID.getCurrentRowData(
			"Gridcatalog"
		);
		if(gridData.paixu=="2"){
			// 设置顶部工具条的按钮是否可用 
			TOPBAR.setTopButtonDisabled(
				"buttonRDBY",
				true
			);
		}else{
			// 设置顶部工具条的按钮是否可用 
			TOPBAR.setTopButtonDisabled(
				"buttonRDBY",
				false
			);
		}
		if(gridData.statetext == "未提交"){
			// 设置顶部工具条的按钮是否可用 
			TOPBAR.setTopButtonDisabled(
				"buttonEFwb",
				true
			);
		}else{
			// 设置顶部工具条的按钮是否可用 
			TOPBAR.setTopButtonDisabled(
				"buttonEFwb",
				false
			);
		}

		return;
	}
,
	//作者：admin
	//创建时间：2016-05-11 18:01:02
	//描述：
	showComment:function(){
		// 得到当前选中行（多行）的数据 
		gridData = GRID.getCurrentRowsData(
			"Gridcatalog"
		);
		if(gridData.length!=1){
			MSG.alert("只能查看一个数据！");
			return;
		}else{
			gridData = gridData[0];
		}
		if(gridData!=null&&gridData!=""){
			// 合并两个JSON的值，覆盖目标对象中的属性 
			json = JSONUTIL.apply(
				{comment:gridData.comment},
				{}
			);
			// 打开一个浮动的子窗口,传递JSON 
			DIALOG.show(
				{
					url:"HKBDP/HKResCatalog/ResourceManage/Resource/checkComment.xhtml",
					window:window,
					width:600,
					height:250,
					iconCls:"\"\"",
					title:"审核意见",
					data:json,
					maximizable:1,
					minimizable:1
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择需要修改的数据行！"
			);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-05-04 15:37:16
	//描述：
	submitCatalog:function(){
		// 得到当前行选中的数据 
		jso = GRID.getCurrentRowData(
			"Gridcatalog"
		);
		if(jso){
			// 调用该构件弹出确认信息提示框 
			MSG.confirm(
				"确认注册当前选择的资源目录？",
				function(ret1){
					if(ret1=='yes'){
						// 合并两个JSON的值，覆盖目标对象中的属性 
						par = JSONUTIL.apply(
							{rescataid:jso.comrescatalogid},
							{comrescatalogid:jso.comrescatalogid}
						);
						HKBDP_HKFrame_Common_CommonPage_CommonUtils.saveMultiBean(
							[{formData:par, sqlId:"ComRescatalogRecord.updateStateOfCatalog"},{formData:par, sqlId:"ComDataItem.updateStateOfItem"}],
							[],
							{},
							function(ret){
								// 重新加载表格的数据 
								GRID.reload(
									"Gridcatalog"
								);
								if(ret.get("retcode")=='1'){
									HKBDP_HKFrame_Common_CommonLog_LogControl.saveLog(
										"update",
										"资源目录管理",
										"提交注册了一条逆向生成资源目录："+par.rescatacode,
										"com_rescatalog_record",
										par.comrescatalogid,
										"成功"
									);
									// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
									MSG.tip(
										"提交成功！"
									);
								}else{
									HKBDP_HKFrame_Common_CommonLog_LogControl.saveLog(
										"update",
										"资源目录管理",
										"提交注册了一条逆向生成资源目录："+par.rescatacode,
										"com_rescatalog_record",
										par.comrescatalogid,
										"失败"
									);
									// 调用该构件弹出错误信息提示框 
									MSG.error(
										"注册失败！"
									);
								}
								//节点 Name[结束] Type[End] External属性为空
							}
						);
					}
					//节点 Name[结束] Type[End] External属性为空
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择需要注册的资源目录！"
			);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-05-04 15:37:16
	//描述：
	submitCatalogs:function(){
		// 得到当前选中行（多行）的数据 
		jso = GRID.getCurrentRowsData(
			"Gridcatalog"
		);
		if(jso.length!=0){
			// 调用该构件弹出确认信息提示框 
			MSG.confirm(
				"确认注册当前选择的资源目录？",
				function(ret1){
					if(ret1=='yes'){
						// 调用服务器组件方法 
						SERVER.call(
							{
								component:"com.sunsheen.hkbp.rs.resource.SubmitCatalogs",
								method:"submitCatalogs",
								data:[{gridData:jso}],
								callBack:function(ret){
									// 重新加载表格的数据 
									GRID.reload(
										"Gridcatalog"
									);
									if(ret.get("retcode")=='200'){
										// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
										MSG.tip(
											ret.get("retmsg")
										);
									}else{
										// 调用该构件弹出错误信息提示框 
										MSG.error(
											ret.get("retmsg")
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
				"请选择需要注册的资源目录！"
			);
		}

		return;
	}
,
	//作者：admin
	//创建时间：2016-05-13 16:34:36
	//描述：
	updateCatalog:function(){
		// 得到当前选中行（多行）的数据 
		gridData = GRID.getCurrentRowsData(
			"Gridcatalog"
		);
		if(gridData.length>1){
			MSG.alert("只能修改一个数据！");
			return;
		}else if(gridData.length==0){
			MSG.alert("请先选择一个数据！");
			return;
		}else{
			gridData = gridData[0];
		}
		if(gridData!=null&&gridData!=""){
			if(gridData.state=='00'||gridData.state=='10'||gridData.state=='40'){
				// 合并两个JSON的值，覆盖目标对象中的属性 
				mode = JSONUTIL.apply(
					gridData,
					{mode:"update",tableSchema:this._tableSchema}
				);
				// 打开一个浮动的子窗口,传递JSON 
				DIALOG.show(
					{
						url:"HKBDP/HKResCatalog/ResourceManage/Resource/catalogManage.xhtml",
						window:window,
						width:1200,
						height:900,
						iconCls:"\"\"",
						title:"资源目录设置",
						data:mode,
						maximizable:1,
						minimizable:1,
						callBack:function(ret1){
							// 重新加载表格的数据 
							GRID.reload(
								"Gridcatalog"
							);
						}
					}
				);
			}else{
				// 调用该构件弹出警告信息提示框 
				MSG.alert(
					"请选择状态为未提交或退回的资料集！"
				);
			}
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择需要修改的数据行！"
			);
		}

		return;
	}
,
}
