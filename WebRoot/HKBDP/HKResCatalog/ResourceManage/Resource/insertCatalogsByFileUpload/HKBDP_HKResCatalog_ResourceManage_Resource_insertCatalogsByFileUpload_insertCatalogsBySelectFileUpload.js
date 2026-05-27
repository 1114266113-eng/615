var HKBDP_HKResCatalog_ResourceManage_Resource_insertCatalogsByFileUpload_insertCatalogsBySelectFileUpload = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：51052
	//创建时间：2018-11-14 10:50:40
	//描述：
	checkTableName:function(){
		// 得到表单的值 
		tableName = FORM.getFormValue(
			"tableName"
		);
		if(tableName == ""){
			return;
		}
		if(tableName.substring(tableName.length-3,tableName.length).toLowerCase()=="tab"){
			MSG.alert("表名不能以tab结尾!");
			FORM.setFormValue("tableName",tableName.substring(0,tableName.length-3));
			return;
		}

		return;
	}
,
	//作者：51052
	//创建时间：2018-09-10 17:14:32
	//描述：
	chooseDBType:function(){
		// 得到表单的值 
		database_type = FORM.getFormValue(
			"database_type"
		);
		// 清空原combo的数据，重新加载url，重载下拉列表数据 
		COMBO.reload(
			"source_connect_id",
			"./data/ComboData.svt?sqlid=DBConnect.dbList",
			{database_type:database_type}
		);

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
		// 清空原combo的数据，重新加载url，重载下拉列表数据 
		COMBO.reload(
			"source_connect_id",
			"./data/ComboData.svt?sqlid=DBConnect.dbList",
			{database_type:"ORACLE"}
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
			var tableName = FORM.getFormValue("tableName");
			var catalogName = FORM.getFormValue("catalogName");
			var connectId = FORM.getFormValue("source_connect_id");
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
			        "fileName" : fileName,
			        "tableType" : tableSchema,
			        "catalogType" : catalogType,
			        "tableName" : tableName,
			        "connectId" : connectId,
			        "catalogName" :catalogName,
			        "analisisType" : "dql"
			    },
			    dataType: "json",
			    success: function(data, textStatus, jqXHR) {
					myMask.hide();
					//判断是否有异常
			        var obj = data;
			        if(obj.retcode=="500"){
						// 打开一个浮动的子窗口,传递JSON 
						MSG.alert(obj.retmsg);
			        	DIALOG.close();
			        }else{
			        	MSG.tip(obj.retmsg);
			        	DIALOG.close();
			        }
			    },error: function(data, textStatus, jqXHR) {
			    	myMask.hide();
			    }
			});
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
