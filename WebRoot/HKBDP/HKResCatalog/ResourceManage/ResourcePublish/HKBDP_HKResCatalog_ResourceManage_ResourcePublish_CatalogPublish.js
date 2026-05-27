$import("HKBDP/HKFrame/Common/CommonPage/HKBDP_HKFrame_Common_CommonPage_CommonUtils.js");
var HKBDP_HKResCatalog_ResourceManage_ResourcePublish_CatalogPublish = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：51052
	//创建时间：2018-06-19 10:44:18
	//描述：
	backToRegis:function(){
		// 得到当前选中行（多行）的数据 
		gridData = GRID.getCurrentRowsData(
			"catalog"
		);
		if(gridData.length>1){
			MSG.alert("只能退回一个数据！");
			return;
		}else if(gridData.length==0){
			MSG.alert("请先选择一个数据！");
			return;
		}else{
			gridData = gridData[0];
		}
		if(gridData!=""&&gridData!=null){
			// 调用该构件弹出确认信息提示框 
			MSG.confirm(
				"确认将该资料集退回到注册阶段？",
				function(flag){
					if(flag=="yes"){
						dy = HKBDP_HKFrame_Common_CommonPage_CommonUtils.assembleDynamicPara(
							"0",
							"com.sunsheen.hkbp.rs.catalog.publish.factorys.BackToRegis.backToRe",
							"java",
							gridData
						);
						HKBDP_HKFrame_Common_CommonPage_CommonUtils.dynamicInvokedSimple(
							{},
							dy,
							function(ret){
								if(ret.get("retcode")=="1"){
									// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
									MSG.tip(
										"操作成功！"
									);
									// 通过参数加载表格的数据 
									GRID.reloadWithData(
										"catalog",
										{}
									);
								}else{
									// 调用该构件弹出错误信息提示框 
									MSG.error(
										"操作失败！"
									);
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
	//创建时间：2018-06-19 10:44:18
	//描述：
	backToRegisBatch:function(){
		// 得到当前选中行（多行）的数据 
		gridData = GRID.getCurrentRowsData(
			"catalog"
		);
		/*
		if(gridData.length>1){
			MSG.alert("只能退回一个数据！");
			return;
		}else if(gridData.length==0){
			MSG.alert("请先选择一个数据！");
			return;
		}else{
			gridData = gridData[0];
		}
		
		*/
		var gridDatas = new Map();
		gridDatas.data = gridData;
		if(gridData!=""&&gridData!=null){
			// 调用该构件弹出确认信息提示框 
			MSG.confirm(
				"确认将该资料集退回到注册阶段？",
				function(flag){
					if(flag=="yes"){
						dy = HKBDP_HKFrame_Common_CommonPage_CommonUtils.assembleDynamicPara(
							"0",
							"com.sunsheen.hkbp.rs.catalog.publish.factorys.BackToRegis.backToReBatch",
							"java",
							gridDatas
						);
						HKBDP_HKFrame_Common_CommonPage_CommonUtils.dynamicInvokedSimple(
							{},
							dy,
							function(ret){
								if(ret.get("retcode")=="1"){
									// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
									MSG.tip(
										"操作成功！"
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
											title:"\"结果信息\"",
											data:retJson,
											maximizable:true,
											minimizable:true,
											callBack:function(ret1){
											}
										}
									);
								}
								// 通过参数加载表格的数据 
								GRID.reloadWithData(
									"catalog",
									{}
								);
							}
						);
					}
					//节点 Name[结束] Type[End] External属性为空
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请先选择需要退回的数据！"
			);
		}

		return;
	}
,
	//作者：admin
	//创建时间：2016-05-04 08:51:50
	//描述：
	publishCatalogAndCreateTable:function(){
		// 得到当前选中行（多行）的数据 
		gridData = GRID.getCurrentRowsData(
			"catalog"
		);
		if(gridData.length>0){
			// 调用该构件弹出确认信息提示框 
			MSG.confirm(
				"确认发布当前选择的资源目录？",
				function(isPublic){
					if(isPublic=="yes"){
						// 调用sql语句返回Map 
						SERVER.getList(
							{
								sqlid:"InDbConfigConnect.getDefaultConn",
								data:{},
								callBack:function(list){
									//节点 Name[自定义] Type[Custom] External属性为空
									// 调用服务器组件方法 
									SERVER.call(
										{
											component:"com.sunsheen.hkbg.rs.catalog.publish.Publish",
											method:"publishCatalogs",
											data:[{gridDatas:gridData},list],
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
															title:"\"结果信息\"",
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
													"catalog"
												);
												//节点 Name[结束] Type[End] External属性为空
											}
										}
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
	//作者：51052
	//创建时间：2018-08-22 17:13:53
	//描述：
	reload:function(){
		// 得到浏览器URL中的参数值 
		tableSchema = URL.getParameter(
			"tableSchema"
		);
		this._tableSchema = tableSchema;
		// 通过参数加载表格的数据 
		GRID.reloadWithData(
			"catalog",
			{tabletype:tableSchema}
		);

		return;
	}
,
	//作者：admin
	//创建时间：2016-06-28 09:53:12
	//描述：
	reset:function(){
		// 重置表单 
		FORM.reset(
			"FormCatalog"
		);

		return;
	}
,
	//作者：admin
	//创建时间：2016-06-27 17:42:56
	//描述：
	search:function(){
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
			"catalog",
			"./data/GridData.svt?sqlid=ComRescatalogRecord.queryRescatalogDetailByStatePublish",
			formCatalog
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-07-05 17:35:07
	//描述：
	showCatalogsPublish:function(){
		// 打开一个浮动的子窗口,传递JSON 
		DIALOG.show(
			{
				url:"HKBDP/HKResCatalog/ResourceManage/ResourcePublish/catalogsPublish.xhtml",
				window:window,
				width:800,
				height:600,
				iconCls:"\"\"",
				title:"资源分类选择",
				data:{},
				maximizable:1,
				minimizable:1
			}
		);

		return;
	}
,
}
