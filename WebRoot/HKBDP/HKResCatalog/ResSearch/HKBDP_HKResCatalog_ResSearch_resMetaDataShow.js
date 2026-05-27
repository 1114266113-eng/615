$import("HKBDP/HKFrame/Common/CommonPage/HKBDP_HKFrame_Common_CommonPage_TreeUtils.js");
var HKBDP_HKResCatalog_ResSearch_resMetaDataShow = {
	//作者：51052
	//创建时间：2018-10-27 14:46:12
	//描述：
	deleteCatalog:function(){
		// 得到表单的值 
		comrescatalogid = FORM.getFormValue(
			"comrescatalogid"
		);
		if(comrescatalogid!=null&&comrescatalogid!=""){
			// 调用该构件弹出确认信息提示框 
			MSG.confirm(
				"是否确认删除该资料集？",
				function(ret1){
					if(ret1=="yes"){
						function doDelete(crid){
							$.ajax({
							    type: "POST",
							    url: "./resCatalogServlet.svt",
							    data: {
							        "reqType": "deleteCatalog",
							        "comrescatalogid":crid
							    },
							    dataType: "text",
							    success: function(data, textStatus, jqXHR) {
							        var obj = JSON.parse(data);
							        if(obj.retCode=="500"){
							        	
							        	MSG.alert(obj.retMsg);
							        	return;
							        }else{
							        	MSG.tip("删除该资料集成功！");
							        	TOPBAR.refresh();
							        }
							    }
							});
						}
						//首先判断该资料集有没有被其他地方所用
						//var myMask = new JFUI.LoadMask(JFUI.getBody(), {
						//	msg    : "正在检查该资料集是否正被使用,请等待...",//你要写成Loading...也可以
						//	msgCls : 'z-index:10000;'
						//});
						//myMask.show();
						
						$.ajax({
						    type: "POST",
						    url: "./resCatalogServlet.svt",
						    data: {
						        "reqType": "checkRCIsUsed",
						        "comrescatalogid":comrescatalogid
						    },
						    dataType: "text",
						    success: function(data, textStatus, jqXHR) {
						        var obj = JSON.parse(data);
						        if(obj.retCode=="500"){
						        	MSG.alert(obj.retMsg);
						        	return;
						        }else if(obj.retCode=="201"){
						        	//已被使用
						        	MSG.confirm(
										"该资料集正被使用，确认删除？",
										function(ret1){
											if(ret1=="yes"){
												doDelete(comrescatalogid);
											}else{
												return;
											}
										}
									);
						        }else{
						        	doDelete(comrescatalogid);
						        }
						    }
						});
					}
					//节点 Name[结束] Type[End] External属性为空
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请先选择一个资料集！"
			);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-05-03 15:23:52
	//描述：
	onready:function(){
		// 设置表单中所有表单项都启用或禁用 
		FORM.setDisabled(
			"catalogform",
			true
		);
		HKBDP_HKFrame_Common_CommonPage_TreeUtils.searchDataOntree(
			"treeAQMe",
			"rescatanames"
		);

		return;
	}
,
	//作者：admin
	//创建时间：2016-05-16 15:08:22
	//描述：
	showType:function(){
		// 得到表单的值 
		comrescatalogid = FORM.getFormValue(
			"comrescatalogid"
		);
		if(comrescatalogid){
			// 打开一个浮动的子窗口,传递JSON 
			DIALOG.show(
				{
					url:"HKBDP/HKResCatalog/ResSearch/restype.xhtml",
					window:window,
					width:420,
					height:400,
					iconCls:"\"\"",
					title:"资源类别",
					data:{id:comrescatalogid},
					maximizable:1,
					minimizable:1
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择需要查看的目录！"
			);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-01-29 16:35:17
	//描述：
	treeClick:function(node){
		var treeData = 0;

		if(node.attributes.data!=undefined){
			treeData = node.attributes.data;
			// 调用sql语句返回Map 
			SERVER.getMap(
				{
					sqlid:"ComRescatalog.selectTel",
					data:{id:treeData.id},
					callBack:function(ret1){
						// 调用该构件将传入的Map对象转换成Json 
						json = BASE.convertMapToJson(
							ret1
						);
						if(json!=null&&json!=""){
							// 设置表单中所有表单项的值 
							FORM.setFormValues(
								"catalogform",
								json
							);
						}else{
							// 重置表单 
							FORM.reset(
								"catalogform"
							);
						}
					}
				}
			);
			// 删除表格所有行 
			GRID.removeAllRow(
				"Griddata"
			);
			// 重新加载表格的数据,重新指定url 
			GRID.reload(
				"Griddata",
				"./data/GridData.svt?sqlid=ComDataItemOwn.showData",
				{id:treeData.id}
			);
		}

		return;
	}
,
}
