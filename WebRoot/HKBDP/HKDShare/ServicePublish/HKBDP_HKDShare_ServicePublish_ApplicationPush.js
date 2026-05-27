$import("HKBDP/HKDShare/ServicePublish/HKBDP_HKDShare_ServicePublish_ApplicationPush.js");
$import("HKBDP/HKFrame/Common/CommonPage/HKBDP_HKFrame_Common_CommonPage_CommonUtils.js");
var HKBDP_HKDShare_ServicePublish_ApplicationPush = {
	//作者：小小四代目
	//创建时间：2017-04-12 09:09:47
	//描述：
	downLoadJars:function(){
		var address=window.location.href;
		var hostport=document.location.origin;
		var num = 0;
		if(hostport=="http://localhost:8888"){
		num = 1;
		}
		else if(hostport=="http://172.18.130.102:8888"){
		num = 2;
		}
		else {
		num = 3;
		}
		if(num=="1"){
			// 下载服务器硬盘上的文件，如果是同时下载多个文件，则打包下载 
			FILE.fileDownload(
				{
					pathConfig:"TemplateConfigs.jarsPath",
					serverFileName:"jars1.zip",
					localFileName:"jars.zip",
					zipClientName:"jars.zip"
				}
			);
		}else if(num=="2"){
			// 下载服务器硬盘上的文件，如果是同时下载多个文件，则打包下载 
			FILE.fileDownload(
				{
					pathConfig:"TemplateConfigs.jarsPath",
					serverFileName:"jars2.zip",
					localFileName:"jars.zip",
					zipClientName:"jars.zip"
				}
			);
		}else if(num=="3"){
			// 下载服务器硬盘上的文件，如果是同时下载多个文件，则打包下载 
			FILE.fileDownload(
				{
					pathConfig:"TemplateConfigs.jarsPath",
					serverFileName:"jars3.zip",
					localFileName:"jars.zip",
					zipClientName:"jars.zip"
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"下载有误，请联系管理员！"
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
			WebService_Publish_ApplicationPush.enterquery();
		}

		return;
	}
,
	//作者：admin
	//创建时间：2016-05-04 08:52:01
	//描述：
	justOk:function(){
		// 在子窗口中获取父窗口传入的参数 
		gridData = DIALOG.getParameter();
		// 根据传入的表单名，取得该表单所有的值 
		formData = FORM.getFormDataMapping(
			"formqden"
		);
		// 合并两个JSON的值，覆盖目标对象中的属性 
		gridData = JSONUTIL.apply(
			gridData,
			{check_opinion:formData.check_opinion,check_userid:formData.check_userid,check_username:formData.check_username}
		);
		if(gridData.mode=="pass"){
			// 调用该构件弹出确认信息提示框 
			MSG.confirm(
				"确认通过当前选择的申请？",
				function(isPass){
					if(isPass=="yes"){
						dy = Common_CommonPage_CommonUtils.assembleDynamicPara(
							"0",
							"com.sunsheen.cn.webservice.publish.Check.pass",
							"java",
							gridData
						);
						Common_CommonPage_CommonUtils.dynamicInvokedSimple(
							{},
							dy,
							function(ret){
								if(ret.get("retcode")=="1"){
									// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
									MSG.tip(
										"操作成功！"
									);
									// 关闭对话框，并且在返回父窗口时通过参数retData传递给父窗口参数 
									DIALOG.close(
										"11"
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
				}
			);
		}else{
			// 调用该构件弹出确认信息提示框 
			MSG.confirm(
				"确认退回当前选择的申请？",
				function(isPass){
					if(isPass=="yes"){
						dy = Common_CommonPage_CommonUtils.assembleDynamicPara(
							"0",
							"com.sunsheen.cn.webservice.publish.Check.reback",
							"java",
							gridData
						);
						Common_CommonPage_CommonUtils.dynamicInvokedSimple(
							{},
							dy,
							function(ret){
								if(ret.get("retcode")=="1"){
									// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
									MSG.tip(
										"操作成功！"
									);
									// 关闭对话框，并且在返回父窗口时通过参数retData传递给父窗口参数 
									DIALOG.close(
										"11"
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
				}
			);
		}

		return;
	}
,
	//作者：小小四代目
	//创建时间：2017-03-06 15:59:56
	//描述：
	reset:function(){
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"username",
			""
		);
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"servicename",
			""
		);

		return;
	}
,
	//作者：小小四代目
	//创建时间：2017-03-06 15:58:17
	//描述：
	search:function(){
		// 得到表单的值 
		username = FORM.getFormValue(
			"username"
		);
		// 得到表单的值 
		servicename = FORM.getFormValue(
			"servicename"
		);
		// 通过参数加载表格的数据 
		GRID.reloadWithData(
			"Grid0sfx",
			{username:username,servicename:servicename}
		);

		return;
	}
,
	//作者：admin
	//创建时间：2016-05-08 17:31:56
	//描述：
	show:function(){
		// 得到当前行选中的数据 
		gridData = GRID.getCurrentRowData(
			"Grid0sfx"
		);
		if(gridData!=null&&gridData!=""){
			// 新增JSON键值对 
			gridData = JSONUTIL.put(
				gridData,
				"mode",
				"pass"
			);
			// 打开一个浮动的子窗口,传递JSON 
			DIALOG.show(
				{
					url:"MeteoManage/WebService/Publish/comments.xhtml",
					window:window,
					width:800,
					height:300,
					iconCls:"\"\"",
					title:"审核意见",
					data:gridData,
					maximizable:1,
					minimizable:1,
					callBack:function(ret){
						if(ret=='11'){
							// 重新加载表格的数据 
							GRID.reload(
								"Grid0sfx"
							);
						}
					}
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择数据！"
			);
		}

		return;
	}
,
	//作者：admin
	//创建时间：2016-05-08 17:31:56
	//描述：
	showBack:function(){
		// 得到当前行选中的数据 
		gridData = GRID.getCurrentRowData(
			"Grid0sfx"
		);
		if(gridData!=null&&gridData!=""){
			// 新增JSON键值对 
			gridData = JSONUTIL.put(
				gridData,
				"mode",
				"back"
			);
			// 打开一个浮动的子窗口,传递JSON 
			DIALOG.show(
				{
					url:"MeteoManage/WebService/Publish/comments.xhtml",
					window:window,
					width:800,
					height:300,
					iconCls:"\"\"",
					title:"审核意见",
					data:gridData,
					maximizable:1,
					minimizable:1,
					callBack:function(ret){
						if(ret=='11'){
							// 重新加载表格的数据 
							GRID.reload(
								"Grid0sfx"
							);
						}
					}
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择数据！"
			);
		}

		return;
	}
,
	//作者：小小四代目
	//创建时间：2017-03-06 17:18:00
	//描述：
	showDetail:function(){
		// 得到当前行选中的数据 
		gridData = GRID.getCurrentRowData(
			"Grid0sfx"
		);
		if(gridData&&gridData!=""){
			// 打开一个浮动的子窗口,传递JSON 
			DIALOG.show(
				{
					url:"MeteoManage/WebService/Publish/ApplicationDetail.xhtml",
					window:window,
					width:800,
					height:600,
					iconCls:"app_application_form_magnify_png",
					title:"查看详情",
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
				"请先选择数据！"
			);
		}

		return;
	}
,
	//作者：小小四代目
	//创建时间：2017-03-06 17:18:00
	//描述：
	showPush:function(){
		// 得到当前行选中的数据 
		gridData = GRID.getCurrentRowData(
			"Grid0sfx"
		);
		if(gridData&&gridData!=""){
			if(gridData.serviceway=="theall"){
				// 调用该构件弹出警告信息提示框 
				MSG.alert(
					"多数据集申请请进行默认审核！"
				);
			}else{
				// 打开一个浮动的子窗口,传递JSON 
				DIALOG.show(
					{
						url:"MeteoManage/WebService/Publish/ApplicationDetailPush.xhtml",
						window:window,
						width:800,
						height:600,
						iconCls:"app_application_form_magnify_png",
						title:"查看详情",
						data:gridData,
						maximizable:true,
						minimizable:true,
						callBack:function(ret1){
							// 重新加载表格的数据 
							GRID.reload(
								"Grid0sfx"
							);
						}
					}
				);
			}
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请先选择数据！"
			);
		}

		return;
	}
,
}
