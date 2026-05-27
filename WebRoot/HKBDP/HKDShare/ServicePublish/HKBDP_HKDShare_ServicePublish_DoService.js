$import("HKBDP/HKDShare/ServicePublish/HKBDP_HKDShare_ServicePublish_DoService.js");
var HKBDP_HKDShare_ServicePublish_DoService = {
	//作者：Administrator
	//创建时间：2016-12-20 09:22:10
	//描述：
	choose:function(){
		// 得到当前行选中的数据 
		gridData = GRID.getCurrentRowData(
			"GridttKx"
		);
		if(gridData&&gridData!=""){
			// 打开一个浮动的子窗口,传递JSON 
			DIALOG.show(
				{
					url:"HKBDP/HKDShare/ServiceTest/OnlyShareDo.xhtml",
					window:window,
					width:1000,
					height:600,
					iconCls:"app_application_form_edit_png",
					title:"测试",
					data:gridData,
					maximizable:true,
					minimizable:true,
					callBack:function(ret1){
					}
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请先选择一条服务！"
			);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2017-01-04 15:48:51
	//描述：
	chooseUser:function(){
		// 得到当前行选中的数据 
		gridData = GRID.getCurrentRowData(
			"GridttKx"
		);
		if(gridData){
			// 打开一个浮动的子窗口,传递JSON 
			DIALOG.show(
				{
					url:"MeteoManage/WebService/Publish/UserService.xhtml",
					window:window,
					width:1000,
					height:800,
					iconCls:"app_application_form_edit_png",
					title:"授权用户",
					data:gridData,
					maximizable:true,
					minimizable:true,
					callBack:function(ret1){
					}
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请先选择一条服务！"
			);
		}

		return;
	}
,
	//作者：goldenflash
	//创建时间：2017-06-06 15:56:15
	//描述：
	enterquery:function(){
		if(event.keyCode == JFUI.EventObject.ENTER){
			WebService_Publish_DoService.selectGrid();
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-12-20 09:29:42
	//描述：
	next:function(){
		// 得到当前行选中的数据 
		data = GRID.getCurrentRowData(
			"Grid1nEP"
		);
		if(data.code=="theonly"){
			// 打开一个浮动的子窗口,传递JSON 
			DIALOG.show(
				{
					url:"ServiceTest/ServiceTest/OnlyShareDo.xhtml",
					window:window,
					width:1000,
					height:800,
					iconCls:"app_application_form_edit_png",
					title:"单数据集",
					data:{},
					maximizable:true,
					minimizable:true,
					callBack:function(ret1){
					}
				}
			);
		}else if(data.code=="theall"){
			// 打开一个浮动的子窗口,传递JSON 
			DIALOG.show(
				{
					url:"WebService/Publish/ManaShare/ManaServiceDo.xhtml",
					window:window,
					width:1000,
					height:800,
					iconCls:"app_application_form_edit_png",
					title:"多数据集",
					data:{},
					maximizable:true,
					minimizable:true,
					callBack:function(ret1){
					}
				}
			);
		}else if(data.code=="theown"){
			// 打开一个浮动的子窗口,传递JSON 
			DIALOG.show(
				{
					url:"WebService/Publish/OnlyShare/OnlyShareDo.xhtml",
					window:window,
					width:1000,
					height:800,
					iconCls:"app_application_form_edit_png",
					title:"定制接口",
					data:{},
					maximizable:true,
					minimizable:true,
					callBack:function(ret1){
					}
				}
			);
		}else if(data.code=="thefile"){
			// 打开一个浮动的子窗口,传递JSON 
			DIALOG.show(
				{
					url:"ServiceTest/ServiceTest/DocSysTest.xhtml",
					window:window,
					width:1000,
					height:800,
					iconCls:"app_application_form_edit_png",
					title:"文件访问",
					data:{},
					maximizable:true,
					minimizable:true,
					callBack:function(ret1){
					}
				}
			);
		}

		return;
	}
,
	//作者：小小四代目
	//创建时间：2017-01-19 14:14:01
	//描述：
	publish:function(){
		// 得到当前选中行（多行）的数据 
		gridData = GRID.getCurrentRowsData(
			"GridttKx"
		);
		if(gridData&&gridData[0].state!="11"){
			// 合并两个JSON的值，覆盖目标对象中的属性 
			json = JSONUTIL.apply(
				{},
				{data:gridData}
			);
			// 调用服务器组件方法 
			SERVER.call(
				{
					component:"com.sunsheen.cn.check.ServiceCheck",
					method:"ItemCheck",
					data:json,
					callBack:function(ret){
						if(ret.get("retcode")=="1"){
							// 得到当前行选中的数据 
							gridData2 = GRID.getCurrentRowData(
								"GridttKx"
							);
							// 调用服务器组件方法 
							SERVER.call(
								{
									component:"com.sunsheen.cn.webservice.publish.Publish",
									method:"publish",
									data:gridData2,
									callBack:function(ret){
										if(ret.get("retcode")=="1"){
											// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
											MSG.tip(
												ret.get("retmsg")
											);
											// 重新加载表格的数据 
											GRID.reload(
												"GridttKx"
											);
										}else{
											// 调用该构件弹出警告信息提示框 
											MSG.alert(
												ret.get("retmsg")
											);
										}
									}
								}
							);
						}else{
							// 打开一个浮动的子窗口,传递JSON 
							DIALOG.show(
								{
									url:"MeteoManage/WebService/ServiceConfig/DownCheck.xhtml",
									window:window,
									width:800,
									height:600,
									iconCls:"app_eye_png",
									title:"查看错误信息",
									data:ret,
									maximizable:true,
									minimizable:true,
									callBack:function(ret1){
									}
								}
							);
						}
					}
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择一条未发布的服务进行发布！"
			);
		}

		return;
	}
,
	//作者：小小四代目
	//创建时间：2017-01-19 14:14:01
	//描述：
	publishNoCheak:function(){
		// 得到当前行选中的数据 
		gridData2 = GRID.getCurrentRowData(
			"GridttKx"
		);
		if(gridData2 && gridData2!=""){
			// 调用服务器组件方法 
			SERVER.call(
				{
					component:"com.sunsheen.hkbdp.hkdshare.servicepublish.Publish",
					method:"publish",
					data:gridData2,
					callBack:function(ret){
						if(ret.get("retcode")=="1"){
							// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
							MSG.tip(
								ret.get("retmsg")
							);
							// 重新加载表格的数据 
							GRID.reload(
								"GridttKx"
							);
						}else{
							// 调用该构件弹出警告信息提示框 
							MSG.alert(
								ret.get("retmsg")
							);
						}
					}
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请先选择一条服务！"
			);
		}

		return;
	}
,
	//作者：小小四代目
	//创建时间：2017-01-19 10:58:44
	//描述：
	resetSelect:function(){
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"servicecode",
			""
		);
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"servicename",
			""
		);
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"serviceway",
			""
		);

		return;
	}
,
	//作者：小小四代目
	//创建时间：2017-01-19 10:58:16
	//描述：
	selectGrid:function(){
		// 得到表单的值 
		servicecode = FORM.getFormValue(
			"servicecode"
		);
		// 得到表单的值 
		servicename = FORM.getFormValue(
			"servicename"
		);
		// 得到表单的值 
		serviceway = FORM.getFormValue(
			"serviceway"
		);
		// 通过参数加载表格的数据 
		GRID.reloadWithData(
			"GridttKx",
			{servicecode:servicecode,servicename:servicename,serviceway:serviceway}
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-12-20 09:29:42
	//描述：
	showDetail:function(){
		var url = "";

		// 得到当前行选中的数据 
		gridData = GRID.getCurrentRowData(
			"GridttKx"
		);
		if(gridData){
			if(gridData.serviceway=="theonly"){
				url="HKBDP/HKDShare/ServicePublish/ServiceDetails.xhtml";
			}
			else if(gridData.serviceway=="theall"){
				url="WebService/Publish/ManaService.xhtml";
			}
			// 打开一个浮动的子窗口,传递JSON 
			DIALOG.show(
				{
					url:url,
					window:window,
					width:1000,
					height:800,
					iconCls:"app_application_form_edit_png",
					title:"数据集",
					data:gridData,
					maximizable:true,
					minimizable:true,
					callBack:function(ret1){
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
	//作者：小小四代目
	//创建时间：2017-01-19 14:14:01
	//描述：
	stop:function(){
		// 得到当前行选中的数据 
		gridData = GRID.getCurrentRowData(
			"GridttKx"
		);
		if(gridData&&gridData.state=="11"){
			// 调用该构件弹出确认信息提示框 
			MSG.confirm(
				"是否停止？",
				function(ret1){
					if(ret1=="yes"){
						// 调用服务器组件方法 
						SERVER.call(
							{
								component:"com.sunsheen.hkbdp.hkdshare.servicepublish.Publish",
								method:"stop",
								data:gridData,
								callBack:function(ret){
									if(ret.get("retcode")=="1"){
										// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
										MSG.tip(
											ret.get("retmsg")
										);
										// 重新加载表格的数据 
										GRID.reload(
											"GridttKx"
										);
									}else{
										// 调用该构件弹出警告信息提示框 
										MSG.alert(
											ret.get("retmsg")
										);
									}
								}
							}
						);
					}
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择一条已发布的服务！"
			);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2015-04-30 09:55:55
	//描述：
	treeClick:function(node){
		var treeData = 0;

		if(node.attributes.data!=undefined){
			treeData = node.attributes.data;
			// 通过参数加载表格的数据 
			GRID.reloadWithData(
				"GridttKx",
				{code:treeData.code}
			);
		}

		return;
	}
,
}
