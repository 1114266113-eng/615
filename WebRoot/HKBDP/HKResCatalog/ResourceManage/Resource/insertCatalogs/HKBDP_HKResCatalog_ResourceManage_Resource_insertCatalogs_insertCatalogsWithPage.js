$import("ui/jfui/ext/uuid.js");
var HKBDP_HKResCatalog_ResourceManage_Resource_insertCatalogs_insertCatalogsWithPage = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：51052
	//创建时间：2018-09-11 11:01:38
	//描述：
	changeTargetTableName:function(){
		// 得到表单的值 
		data = FORM.getFormValue(
			"textfieldKDec"
		);
		//若是数字开头则警告并且清空
		if(data==""){
			return;
		}
		var firstChar = data.substring(0,1);
		
		var reg = /^[0-9]*$/;
		if (reg.test(firstChar)){//说明是数字
			MSG.tip("表名不能以数字开头！");
			FORM.setFormValue("textfieldKDec","");
			return;
		}
		//FORM.setFormValue("textfieldKDec",FORM.getFormValue("textfieldKDec").toLowerCase());

		return;
	}
,
	//作者：51052
	//创建时间：2018-09-11 11:16:20
	//描述：
	checkTab:function(){
		// 得到表单的值 
		_tableName = FORM.getFormValue(
			"textfieldKDec"
		);
		FORM.setFormValue("textfieldKDec",_tableName.toLowerCase());
		if(_tableName.length>2){
			if(_tableName.substring(_tableName.length-3,_tableName.length).toLowerCase()=="tab"){
				MSG.tip("表名不能以tab结尾！");
				FORM.setFormValue("textfieldKDec",_tableName.substring(0,_tableName.length-3).toLowerCase());
			}
		}

		return;
	}
,
	//作者：51052
	//创建时间：2018-08-23 08:56:48
	//描述：
	chooseSourceDBType:function(){
		// 得到表单的值 
		sourceDBType = FORM.getFormValue(
			"sourceDBType"
		);
		// 清空原combo的数据，重新加载url，重载下拉列表数据 
		COMBO.reload(
			"sourceConnect",
			"./data/ComboData.svt?sqlid=DBConnect.dbList",
			{database_type:sourceDBType}
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-09-10 20:08:21
	//描述：
	deleteRow:function(){
		// 得到当前行选中的数据 
		da = GRID.getCurrentRowData(
			"sourceTableGrid"
		);
		if(da!=""&&da!=null){
			// 调用该构件弹出确认信息提示框 
			MSG.confirm(
				"确认删除选中的行？",
				function(ret1){
					if(ret1=="yes"){
						// 删除表格当前选中的行 
						GRID.removeSelectedRow(
							"sourceTableGrid"
						);
					}
					//节点 Name[结束] Type[End] External属性为空
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"没有选中数据！"
			);
		}

		return;
	}
,
	//作者：51052
	//创建时间：2018-07-05 17:46:29
	//描述：
	getSourceTables:function(){
		// 得到表单的值 
		sourceConnect = FORM.getFormValue(
			"sourceConnect"
		);
		// 得到表单的值 
		objectType = FORM.getFormValue(
			"objectType"
		);
		// 通过参数加载表格的数据 
		GRID.reloadWithData(
			"sourceTables",
			{connect_id:sourceConnect,objectType:objectType}
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-07-05 17:46:29
	//描述：
	getTables:function(){
		// 得到表单的值 
		sourceConnect = FORM.getFormValue(
			"sourceConnect"
		);
		// 通过参数加载表格的数据 
		GRID.reloadWithData(
			"sourceTables",
			{connect_id:sourceConnect}
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-08-21 17:36:12
	//描述：
	reload:function(){
		// 在子窗口中获取父窗口传入的参数 
		params = DIALOG.getParameter();
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"tableSchema",
			params.tableSchema
		);
		// 清空原combo的数据，重新加载url，重载下拉列表数据 
		COMBO.reload(
			"sourceConnect",
			"./data/ComboData.svt?sqlid=DBConnect.dbList",
			{database_type:"ORACLE"}
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-09-10 19:54:02
	//描述：
	rowClick:function(grid,rowIndex,e){
		// 得到当前行选中的数据 
		sourceRowData = GRID.getCurrentRowData(
			"sourceTables"
		);
		var targetGridData = GRID.getDatas("sourceTableGrid");
		//循环对比，若表已经存在，则不能重复添加
		for(var i = 0;i<targetGridData.length;i++){
			if(sourceRowData.code.toLowerCase() == targetGridData[i].sourceTableName.toLowerCase()){
				MSG.alert("已经选择该表！不能重复选择！");
				return;
			}
		}
		//----判断表名是否有特殊字符
		var sourceTabeNameV = sourceRowData.code;
		var regu = /^[0-9a-zA-Z_]*$/;
		if(!regu.test(sourceTabeNameV)){
			MSG.confirm(
				"该源表名称含有特殊字符，确认选择？\n若选择则需重新指定目标表名及资料集名！",
				function(ret1){
					if(ret1=="yes"){
						var catalogtype = FORM.getFormValue("catalogType");
						var tabletype = FORM.getFormValue("tableSchema");
						var rowData = {sourceTableName:sourceRowData.code,targetTableName:"",catalogName:"",catalogType:catalogtype,catalogId:STRINGUTIL.uuid("32","16"),tabletype:tabletype}
						EDITGRID.addRowAfter("sourceTableGrid",rowData);
					}else{
						return;
					}
				}
			);
		}
		else{
			var catalogtype = FORM.getFormValue("catalogType");
			var tabletype = FORM.getFormValue("tableSchema");
			var rowData = {sourceTableName:sourceRowData.code,targetTableName:sourceRowData.code.toLowerCase(),catalogName:sourceRowData.code.toLowerCase(),catalogType:catalogtype,catalogId:STRINGUTIL.uuid("32","16"),tabletype:tabletype}
			EDITGRID.addRowAfter("sourceTableGrid",rowData);
		}
		// 随机生成指定长度的随机字符串（16进制） 
		eeee = STRINGUTIL.uuid(
			"16",
			"16"
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-07-05 19:50:05
	//描述：
	saveCatalogs:function(){
		// 验证id为formId的表单的输入是否合法 
		formFlag = FORM.valid(
			"catalogMsgForm"
		);
		if(formFlag){
			// 验证表格中的表单输入是否合法 
			gridFlag = EDITGRID.isValid(
				"sourceTableGrid"
			);
			if(gridFlag){
				// 得到当前选中行（多行）的数据 
				gridData = GRID.getCurrentRowsData(
					"sourceTableGrid"
				);
				if(gridData!=null&&gridData!=""){
					//判断表格中资料集名称
					for(var i=0;i<gridData.length;i++){
						var catalogNames = gridData[i].catalogName.replace(/^\s+|\s+$/g,"");
						var targetTableNames = gridData[i].targetTableName.replace(/^\s+|\s+$/g,"");
						if(catalogNames == ""){
							MSG.alert("存在资料集无数据！请检查！");
							return;
						}else if(targetTableNames == ""){
							MSG.alert("存在目标表表名无数据！请检查！");
							return;
						}
					}
					// 根据传入的表单名，取得该表单所有的值 
					formData = FORM.getFormDataMapping(
						"catalogMsgForm"
					);
					// 调用服务器组件方法 
					SERVER.call(
						{
							component:"com.sunsheen.hkbp.rs.resource.InsertCatalogs",
							method:"checkCatalogs",
							data:[formData,gridData],
							callBack:function(ret){
								if(ret.get("retcode")=='200'){
									var formData1 = FORM.getFormDataMapping("catalogMsgForm");
									var gridData1 = GRID.getCurrentRowsData("sourceTableGrid");
									var paramsData = [formData1,gridData1];
									// 调用服务器组件方法 
									SERVER.call(
										{
											component:"com.sunsheen.hkbp.rs.resource.InsertCatalogs",
											method:"insertCatalogs",
											data:paramsData,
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
												// 关闭对话框 
												DIALOG.close();
												//节点 Name[结束] Type[End] External属性为空
											}
										}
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
								//节点 Name[结束] Type[End] External属性为空
							}
						}
					);
				}else{
					// 调用该构件弹出警告信息提示框 
					MSG.alert(
						"没有配置资料集信息！"
					);
				}
			}else{
				// 调用该构件弹出警告信息提示框 
				MSG.alert(
					"新增资料集列表输入有误！请检查！"
				);
			}
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"表单输入不合法！请检查！"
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
}
