$import("HKBDP/HKFrame/Common/CommonPage/HKBDP_HKFrame_Common_CommonPage_CommonUtils.js");
var HKBDP_HKResCatalog_ResourceManage_ResourceCheck_CatalogCheck = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：admin
	//创建时间：2016-05-08 17:31:56
	//描述：
	back:function(){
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
		if(gridData!=null&&gridData!=""){
			// 打开一个浮动的子窗口,传递JSON 
			DIALOG.show(
				{
					url:"HKBDP/HKResCatalog/ResourceManage/ResourceCheck/reback.xhtml",
					window:window,
					width:800,
					height:300,
					iconCls:"\"\"",
					title:"退回意见",
					data:gridData,
					maximizable:1,
					minimizable:1,
					callBack:function(ret){
						if(ret=='11'){
							// 得到表单的值 
							depid = FORM.getFormValue(
								"depart"
							);
							// 通过参数加载表格的数据 
							GRID.reloadWithData(
								"catalog",
								{depid:depid}
							);
						}
						//节点 Name[结束] Type[End] External属性为空
					}
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择需要退回的资源目录数据！"
			);
		}

		return;
	}
,
	//作者：admin
	//创建时间：2016-05-13 16:34:36
	//描述：
	detail:function(){
		// 得到当前选中行（多行）的数据 
		gridData = GRID.getCurrentRowsData(
			"catalog"
		);
		if(gridData.length>1){
			MSG.alert("只能查看一个数据！");
			return;
		}else if(gridData.length==0){
			MSG.alert("请先选择一个数据！");
			return;
		}else{
			gridData = gridData[0];
		}
		if(gridData!=null&&gridData!=""){
			// 打开一个浮动的子窗口,传递JSON 
			DIALOG.show(
				{
					url:"HKBDP/HKResCatalog/ResourceManage/ResourceCheck/catalogDataDetail.xhtml",
					window:window,
					width:1200,
					height:900,
					iconCls:"\"\"",
					title:"资源目录信息",
					data:gridData,
					maximizable:1,
					minimizable:1
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择需要查看的资源目录！"
			);
		}

		return;
	}
,
	//作者：admin
	//创建时间：2016-05-04 08:51:50
	//描述：
	pass:function(){
		// 得到当前行选中的数据 
		gridData = GRID.getCurrentRowData(
			"catalog"
		);
		if(gridData!=null&&gridData!=""){
			// 调用该构件弹出确认信息提示框 
			MSG.confirm(
				"确认通过当前选择的资源目录？",
				function(isPass){
					if(isPass=="yes"){
						dy = HKBDP_HKFrame_Common_CommonPage_CommonUtils.assembleDynamicPara(
							"0",
							"com.sunsheen.hkbp.rs.catalog.check.Check.pass",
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
									// 得到表单的值 
									depid = FORM.getFormValue(
										"depart"
									);
									// 通过参数加载表格的数据 
									GRID.reloadWithData(
										"catalog",
										{depid:depid}
									);
									// 重置表单 
									FORM.reset(
										"catalogform"
									);
									// 删除表格所有行 
									GRID.removeAllRow(
										"item"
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
				"请选择需要审核通过的资源目录数据！"
			);
		}

		return;
	}
,
	//作者：admin
	//创建时间：2016-05-04 08:51:50
	//描述：
	passCatalogs:function(){
		// 得到当前选中行（多行）的数据 
		gridDatas = GRID.getCurrentRowsData(
			"catalog"
		);
		if(gridDatas.length!=0){
			// 调用该构件弹出确认信息提示框 
			MSG.confirm(
				"确认通过当前选择的资源目录？",
				function(isPass){
					if(isPass=="yes"){
						// 调用服务器组件方法 
						SERVER.call(
							{
								component:"com.sunsheen.hkbp.rs.catalog.check.Check",
								method:"passCatalogs",
								data:[{gridData:gridDatas}],
								callBack:function(ret){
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
									// 重新加载表格的数据 
									GRID.reload(
										"catalog"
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
				"请选择需要审核通过的资源目录数据！"
			);
		}

		return;
	}
,
	//作者：51052
	//创建时间：2018-08-22 17:05:16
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
			"catalogInfo"
		);

		return;
	}
,
	//作者：admin
	//创建时间：2016-06-27 17:42:56
	//描述：
	search:function(){
		// 根据传入的表单名，取得该表单所有的值 
		json = FORM.getFormDataMapping(
			"catalogInfo"
		);
		// 得到浏览器URL中的参数值 
		tableSchema = URL.getParameter(
			"tableSchema"
		);
		// 新增JSON键值对 
		json = JSONUTIL.put(
			json,
			"tabletype",
			tableSchema
		);
		json.starttime = $("#starttime").val();
		json.endtime = $("#endtime").val();
		
		//if(formCatalog.starttime!=""&&formCatalog.starttime!=null&&formCatalog.starttime!='null'){
		//	formCatalog.starttime=formCatalog.starttime.format("Y-m-d h:i:s");
		//}
		//if(formCatalog.endtime!=""&&formCatalog.endtime!=null&&formCatalog.endtime!='null'){
		//	formCatalog.endtime=formCatalog.endtime.format("Y-m-d h:i:s");
		//}
		// 重新加载表格的数据,重新指定url 
		GRID.reload(
			"catalog",
			"./data/GridData.svt?sqlid=ComRescatalogRecord.queryRescatalogDetailByState",
			json
		);

		return;
	}
,
}
