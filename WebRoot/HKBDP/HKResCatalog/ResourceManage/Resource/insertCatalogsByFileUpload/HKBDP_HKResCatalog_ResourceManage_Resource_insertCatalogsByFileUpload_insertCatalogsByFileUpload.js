var HKBDP_HKResCatalog_ResourceManage_Resource_insertCatalogsByFileUpload_insertCatalogsByFileUpload = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：51052
	//创建时间：2018-11-09 16:58:37
	//描述：
	afterWriteLeftName:function(){
		var legtNamrValue = FORM.getFormValue("leftName").toLowerCase()
		FORM.setFormValue("leftName",legtNamrValue);

		return;
	}
,
	//作者：51052
	//创建时间：2018-11-09 16:49:23
	//描述：
	changeAddLeftName:function(){
		// 得到表单的值 
		addFlag = FORM.getFormValue(
			"select5djU"
		);
		if(addFlag=="1"){
			// 禁用和启用表单项 
			FORM.setFieldDisabled(
				"leftName",
				false
			);
		}else{
			// 禁用和启用表单项 
			FORM.setFieldDisabled(
				"leftName",
				true
			);
			FORM.setFormValue("leftName","");
		}

		return;
	}
,
	//作者：51052
	//创建时间：2018-08-21 17:36:12
	//描述：
	onready:function(){
		// 在子窗口中获取父窗口传入的参数 
		params = DIALOG.getParameter();
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"tableSchema",
			params.tableSchema
		);
		// 禁用和启用表单项 
		FORM.setFieldDisabled(
			"leftName",
			true
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-11-07 14:51:40
	//描述：
	saveCatalogs:function(){
		// 验证id为formId的表单的输入是否合法 
		validFlag = FORM.valid(
			"Form"
		);
		if(validFlag){
			var fileName = FORM.getFormValue("fileName");
			var tableSchema = FORM.getFormValue("tableSchema");
			var catalogType = FORM.getFormValue("catalogType");
			var needLeftName = FORM.getFormValue("select5djU");
			var leftName = FORM.getFormValue("leftName");
			if(fileName == ""||tableSchema == ""||catalogType==""){
				MSG.alert("数据不全，请检查！");
				return;
			}
			var myMask = new JFUI.LoadMask(JFUI.getBody(), {
				msg    : "正在执行,请等待...",//你要写成Loading...也可以
				msgCls : 'z-index:10000;'
			});
			myMask.show();
			$.ajax({
			    type: "POST",
			    url: "./data/InsertCatalogsByFileServlet.svt",
			    data: {
			        "fileName": fileName,
			        "tableType": tableSchema,
			        "catalogType": catalogType,
			        "needLeftName": needLeftName,
			        "leftName": leftName,
			        "analisisType":"ddl"
			    },
			    dataType: "json",
			    success: function(data, textStatus, jqXHR) {
					myMask.hide();
					//判断是否有异常
			        var obj = data;
			        
			        if(obj.retcode=="500"){
						// 打开一个浮动的子窗口,传递JSON 
						var errorJson = {
							retCode : "500",
							retMsg : obj.retmsg
						};
						showExceptionMsg(errorJson);
						//MSG.alert(obj.retmsg);
			        	//DIALOG.close();
			        }else{
			        	MSG.tip(obj.retmsg);
			        	DIALOG.close();
			        }
			    },error: function(data, textStatus, jqXHR) {
			    	myMask.hide();
			    }
			});
			function showExceptionMsg(retJson){
				retJson.retmsg = retJson.retMsg;
				DIALOG.show({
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
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"表单不合法！请检查！"
			);
		}

		return;
	}
,
	//作者：admin
	//创建时间：2016-05-13 09:12:40
	//描述：
	showCatalogType:function(){
		// 得到表单的值 
		tableSchema = FORM.getFormValue(
			"tableSchema"
		);
		// 打开一个浮动的子窗口,传递JSON 
		DIALOG.show(
			{
				url:"HKBDP/HKResCatalog/ResourceManage/Resource/catalogTypeChoose.xhtml",
				window:window,
				width:800,
				height:600,
				iconCls:"\"\"",
				title:"资源分类选择",
				data:{id:'0',tableSchema:tableSchema},
				maximizable:1,
				minimizable:1,
				callBack:function(gridDatas){
					if(gridDatas){
						// 设置表单的值（带有表单验证） 
						FORM.setFormValue(
							"catalogTypeName",
							gridDatas[0].typename
						);
						// 设置表单的值（带有表单验证） 
						FORM.setFormValue(
							"catalogType",
							gridDatas[0].id
						);
					}
					//节点 Name[结束] Type[End] External属性为空
				}
			}
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-11-07 14:44:37
	//描述：
	uploadFile:function(){
		// 上传文件组件 
		FILE.fileUpload(
			{
				fileType:"sql",
				saveType:"0",
				pathConfig:"DataCatalogsConfig.fileUploadPath",
				callBack:function(ret){
					var localName = new Array();
					var remoteName = new Array();
					for(var i=0;i<ret.length;i++){
						localName[i]=ret[i].localName;
						remoteName[i] = ret[i].remoteName;
					}
					FORM.setFormValue("fileName",localName[0]);
				}
			}
		);

		return;
	}
,
}
