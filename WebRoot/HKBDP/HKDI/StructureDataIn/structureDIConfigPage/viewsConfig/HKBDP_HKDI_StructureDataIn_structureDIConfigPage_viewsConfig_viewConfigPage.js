$import("ui/jfui/ext/uuid.js");
$import("HKBDP/HKDI/StructureDataIn/structureDIConfigPage/viewsConfig/HKBDP_HKDI_StructureDataIn_structureDIConfigPage_viewsConfig_viewConfigPage.js");
$import("HKBDP/HKDI/StructureDataIn/structureDIConfigPage/HKBDP_HKDI_StructureDataIn_structureDIConfigPage_sdiConfigPage.js");
$import("HKBDP/HKDI/DICommon/HKBDP_HKDI_DICommon_DICommon.js");
var HKBDP_HKDI_StructureDataIn_structureDIConfigPage_viewsConfig_viewConfigPage = {
	//global variables ---------------------
	sourceFieldsJson:{},
	connectionJson:"",
	targetFieldsJson:"",
	configMsg:{},
	//end ----------------------------------

	//作者：51052
	//创建时间：2018-10-29 09:20:40
	//描述：
	addFieldMapping:function(){
		// 得到本页表格中所有的数据 
		gridDatas = GRID.getDatas(
			"EditGridAM5L"
		);
		// 得到表单的值 
		dataclassid = FORM.getFormValue(
			"dataclassid"
		);
		// 调用sql语句返回List,可匿名调用 
		SERVER.getList$(
			{
				sqlid:"SDIConfigMgrSql.classItem",
				data:{id:dataclassid},
				callBack:function(ret1){
					//比较两个结果集，只保留表格中不存在的字段信息
					var arrayResultFields = new Array();
					for(var i = 0;i < ret1.length;i++){
						var isHas = 0;
						for(var j = 0;j<gridDatas.length;j++){
							if(ret1[i].get("target_field").toLowerCase() == gridDatas[j].source_field.toLowerCase()){
								isHas++;
							}
						}
						if(isHas==0){
							arrayResultFields.push(ret1[i]);
						}
					}
					//console.info(arrayResultFields);
					// 打开一个浮动的子窗口,传递JSON 
					DIALOG.show(
						{
							url:"HKBDP/HKDI/StructureDataIn/structureDIConfigPage/chooseTargetFields.xhtml",
							window:window,
							width:800,
							height:600,
							iconCls:"\"\"",
							title:"字段选择",
							data:arrayResultFields,
							maximizable:true,
							minimizable:true,
							callBack:function(ret1){
							},
							beforeClose:function(ret1){
								if(ret1==null||ret1==""||ret1.length==0){
									return;
								}
								for(var i = 0;i<ret1.length;i++){
									EDITGRID.addRowBefore("EditGridAM5L",ret1[i]);
								}
							}
						}
					);
				}
			}
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-09-30 17:18:00
	//描述：
	afterIncrementalReload:function(){
		// 得到浏览器URL中的参数值 
		oprateType = URL.getParameter(
			"oprateType"
		);
		if(oprateType=="update"){
			var field = this.configMsg.incremental_field;
			FORM.setFormValue("incremental_field",field);
		}

		return;
	}
,
	//作者：51052
	//创建时间：2018-10-26 09:22:57
	//描述：
	chackFieldMapping:function(){
		// 得到本页表格中所有的数据 
		gridDatas = GRID.getDatas(
			"EditGridAM5L"
		);
		var fieldMapping = {
			"longtext":"text",
			"tinyint":"int",
			"timestamp":"timestamp",
			"datetime":"timestamp",
			"smallint":"int",
			"tinyblob":"bytea",
			"blob":"bytea",
			"mediumint":"bytea",
			"longblob":"bytea",
			"text":"text",
			"decimal":"numeric",
			"binary":"bytea",
			"varbinary":"bytea",
			"int":"int",
			"integer":"integer",
			"bigint":"bigint",
			"bit":"bit",
			"float":"float",
			"real":"float",
			"double":"numeric",
			"numeric":"numeric",
			"char":"char",
			"varchar":"varchar",
			"date":"timestamp",
			"time":"time",
			"year":"datetime",
			"number":"numeric",
			"varchar2":"varchar",
			"clob":"text",
			"nvarchar2":"varchar",
			"nclob":"text",
			"raw":"bytea",
			"bytea":"bytea",
			"long":"text"
		};
		if(gridDatas == null || gridDatas == "" || gridDatas.length == 0){
			MSG.alert("还未配置字段映射，无法检查！");
			return;
		}
		var warnMsg = "";
		var nullNum = 0;
		//声明数组，保存所有可能类型
		for(var i = 0;i<gridDatas.length;i++){
			if(gridDatas[i].source_field == ""){
				warnMsg +="["+(i+1)+"]行:没有配置源字段\n";
				nullNum++;
			}else{
				var sType = gridDatas[i].source_field_type.toLowerCase();
				if(sType.indexOf("(")!=-1){
					sType = sType.split("(")[0];
				}
				var tType = gridDatas[i].target_field_type.toLowerCase();
				if(tType.indexOf("(")!=-1){
					tType = tType.split("(")[0];
				}
				if(sType != tType){
					if(fieldMapping[sType] != tType){
						warnMsg +="["+(i+1)+"]行:源字段类型["+sType+"]与目标字段类型["+tType+"]不一致，请确认\n";
					}
				}
			}
		}
		if(nullNum == gridDatas.length){
			MSG.alert("所有映射均未配置！");
			return;
		}
		if(warnMsg == ""){
			MSG.alert("配置合理！");
			return;
		}
		// 打开一个浮动的子窗口,传递JSON 
		DIALOG.show(
			{
				url:"HKBDP/HKDI/StructureDataIn/structureDIConfigPage/fieldMappingChackResult.xhtml",
				window:window,
				width:800,
				height:600,
				iconCls:"\"\"",
				title:"检测结果",
				data:{retmsg:warnMsg},
				maximizable:true,
				minimizable:true,
				callBack:function(ret1){
				}
			}
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-04-17 18:01:52
	//描述：
	changeDBType:function(){
		var data = "";

		// 得到表单的值 
		data = FORM.getFormValue(
			"source_connect_id"
		);
		HKBDP_HKDI_DICommon_DICommon.clearCombo(
			"incremental_field"
		);
		FORM.setFormValue("incremental_field","");
		// 得到本页表格中所有的数据 
		gridDatas = GRID.getDatas(
			"EditGridAM5L"
		);
		if(gridDatas!=null&&gridDatas!=""){
			HKBDP_HKDI_StructureDataIn_structureDIConfigPage_viewsConfig_viewConfigPage.clearSourceFieldMap(
				gridDatas.length
			);
		}

		return;
	}
,
	//作者：51052
	//创建时间：2018-04-17 19:34:29
	//描述：
	changeIncre:function(){
		var isIncremental = "";
		var kong = "";
		var connect_id = "";
		var dbTableId = "";

		// 得到表单的值 
		isIncremental = FORM.getFormValue(
			"incremental"
		);
		if(isIncremental=="Y"){
			// 禁用和启用表单项 
			FORM.setFieldDisabled(
				"incremental_field",
				false
			);
			// 得到表单的值 
			connect_id = FORM.getFormValue(
				"source_connect_id"
			);
			// 得到表单的值 
			dbTableId = FORM.getFormValue(
				"source_table_name"
			);
			// 清空原combo的数据，重新加载url，重载下拉列表数据 
			COMBO.reload(
				"incremental_field",
				"./data/ComboData.svt?component=com.sunsheen.hearken.common.commondb.reloadCombo.C_com_pageDataListServ",
				{type:"getFieldsList",connect_id:connect_id,dbTableId:dbTableId}
			);
			// 设置表单的值（带有表单验证） 
			FORM.setFormValue(
				"incremental_type",
				"DATE"
			);
		}else{
			// 禁用和启用表单项 
			FORM.setFieldDisabled(
				"incremental_field",
				true
			);
			// 设置表单的值（带有表单验证） 
			FORM.setFormValue(
				"incremental_type",
				kong
			);
			// 设置表单的值（带有表单验证） 
			FORM.setFormValue(
				"incremental_field",
				kong
			);
		}

		return;
	}
,
	//作者：51052
	//创建时间：2018-08-22 17:45:14
	//描述：
	chooseDBType:function(){
		// 得到表单的值 
		sourceDBType = FORM.getFormValue(
			"sourceDBType"
		);
		// 清空原combo的数据，重新加载url，重载下拉列表数据 
		COMBO.reload(
			"source_connect_id",
			"./data/ComboData.svt?sqlid=DBConnect.dbList",
			{database_type:sourceDBType}
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-04-23 09:23:17
	//描述：
	clearSourceFieldMap:function(gridLength){
		HKBDP_HKDI_DICommon_DICommon.clearCombo(
			"selectGrKQ"
		);
		var length = gridLength;
		for(var i = 0 ;i < length ; i++){
			EDITGRID.setCellData("EditGridAM5L", i, "source_field", "");
			EDITGRID.setCellData("EditGridAM5L", i, "source_field_name", "");
			EDITGRID.setCellData("EditGridAM5L", i, "source_field_type", "");
			EDITGRID.setCellData("EditGridAM5L", i, "source_field_length", "");
		}

		return;
	}
,
	//作者：51052
	//创建时间：2018-10-29 09:08:37
	//描述：
	deleteFiledMapping:function(){
		// 得到当前行选中的数据 
		gridSelectedData = GRID.getCurrentRowData(
			"EditGridAM5L"
		);
		if(gridSelectedData!=null&&gridSelectedData!=""){
			// 调用该构件弹出确认信息提示框 
			MSG.confirm(
				"确认删除选中的字段映射？",
				function(ret1){
					if(ret1=="yes"){
						// 删除表格当前选中的行 
						GRID.removeSelectedRow(
							"EditGridAM5L"
						);
					}
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请先选择需要删除的字段映射！"
			);
		}

		return;
	}
,
	//作者：51052
	//创建时间：2018-04-20 16:40:54
	//描述：
	getConnectionJson:function(){
		var source_connect_id = "";
		var json = "";

		var _this = this;
		// 得到表单的值 
		source_connect_id = FORM.getFormValue(
			"source_connect_id"
		);
		// 调用sql语句返回List,可匿名调用 
		SERVER.getList$(
			{
				sqlid:"ConnectionMgr.getConnMsgById",
				data:{connect_id:source_connect_id},
				callBack:function(ret1){
					// 调用该构件将传入的Map对象转换成Json 
					json = BASE.convertMapToJson(
						ret1[0]
					);
					_this.connectionJson = json;
					//节点 Name[结束] Type[End] External属性为空
				}
			}
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-04-20 16:35:21
	//描述：
	getSourceFiledsAll:function(){
		if(FORM.getFormValue("source_table_name")==""){
			return;
		}
		var cJson = this.connectionJson;
		var _this = this;
		var dbTableId = "";
		// 得到表单的值 
		dbTableId = FORM.getFormValue(
			"source_table_name"
		);
		// 新增JSON键值对 
		cJson = JSONUTIL.put(
			cJson,
			"dbTableId",
			dbTableId
		);
		// 调用服务器组件方法 
		SERVER.call(
			{
				component:"com.sunsheen.hearken.common.commondb.CommonDBUtils",
				method:"getDatas",
				data:cJson,
				callBack:function(ret1){
					var sourceData = BASE.convertMapToJson(ret1[0]).resultInfo;
					_this.sourceFieldsJson = {};
					for(var n = 0 ; n < sourceData.length;n++){
						var retRowData = BASE.convertMapToJson(sourceData[n]);
						//console.log(retRowData) 
						var name_items = retRowData['name_item'].toLowerCase();
						var length = retRowData['length'];
						var datatype = retRowData['datatype'].toLowerCase();
						var name_cn = retRowData['remarks'];
								
						_this.sourceFieldsJson[name_items] = {
						source_field:name_items,source_field_length:length,source_field_type:datatype,source_field_name:name_cn
						}
					}
				}
			}
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-04-21 11:23:58
	//描述：
	save:function(){
		// 验证id为formId的表单的输入是否合法 
		flags = FORM.valid(
			"formpDsZ"
		);
		if(flags==true){
			// 根据传入的表单名，取得该表单所有的值 
			formData = FORM.getFormDataMapping(
				"formpDsZ"
			);
			// 得到本页表格中所有的数据 
			gridData = GRID.getDatas(
				"EditGridAM5L"
			);
			//判断增量类型
			if(formData.incremental == "Y"){
				if(formData.incremental_field == ""){
					MSG.alert("增量采集需要配置增量字段！");
					return;
				}
			}
			//判断配置名称
			if(formData.in_db_config_name.replace(/^\s+|\s+$/g,"") == ""){
				MSG.alert("配置名称不能为空！");
				return;
				
			}
			//循环判断字段映射
			if(gridData.length == 0){
				MSG.alert("字段映射关系不能为空！请检查！");
				return;
			}
			var incrementalFlag = 0;
			
			for(var i=0;i<gridData.length;i++){
				if(formData.incremental == 'Y'){
					if(formData.incremental_field.toLowerCase() == gridData[i].target_field.toLowerCase()){
						incrementalFlag = 1;
					}
				}
				if(gridData[i].source_field == ""){
					MSG.alert("存在未配置的字段映射！请检查！");
					return;
				}
			}
			if(formData.incremental == 'Y'){
				if(incrementalFlag==0){
					MSG.alert("增量采集的目标表中必须存在同名的增量字段！请检查！！");
					return;
				}
			}
			// 合并两个JSON的值，覆盖目标对象中的属性 
			configData = JSONUTIL.apply(
				formData,
				gridData
			);
			// 得到浏览器URL中的参数值 
			oprateType = URL.getParameter(
				"oprateType"
			);
			if(oprateType=="add"){
				// 调用服务器组件方法 
				SERVER.call(
					{
						component:"com.sunsheen.hkbdp.hkdi.sdi.SDIConfigMgr",
						method:"addSDIConfig",
						data:[{formData:formData,gridData:gridData}],
						callBack:function(ret){
							if(ret.get("retcode") == "200"){
								// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
								MSG.tip(
									ret.get("retmsg")
								);
								// 关闭对话框 
								DIALOG.close();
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
				// 调用服务器组件方法 
				SERVER.call(
					{
						component:"com.sunsheen.hkbdp.hkdi.sdi.SDIConfigMgr",
						method:"updateSDIConfig",
						data:[{formData:formData,gridData:gridData}],
						callBack:function(ret){
							if(ret.get("retcode") == "200"){
								// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
								MSG.tip(
									ret.get("retmsg")
								);
								// 关闭对话框 
								DIALOG.close();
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
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"表单输入不合法！请检查！"
			);
		}

		return;
	}
,
	//作者：51052
	//创建时间：2018-04-17 15:57:11
	//描述：
	sdiViewConfigInit:function(){
		var sdiId = "";
		var oprateType = "";

		var _this = this;
		// 得到浏览器URL中的参数值 
		oprateType = URL.getParameter(
			"oprateType"
		);
		if(oprateType=="add"){
			// 随机生成指定长度的随机字符串（16进制） 
			sdiId = STRINGUTIL.uuid(
				"32",
				"16"
			);
			// 设置表单的值（带有表单验证） 
			FORM.setFormValue(
				"sdiId",
				sdiId
			);
			// 清空原combo的数据，重新加载url，重载下拉列表数据 
			COMBO.reload(
				"source_connect_id",
				"./data/ComboData.svt?sqlid=DBConnect.dbList",
				{database_type:"ORACLE"}
			);
			// 设置表单的值（带有表单验证） 
			FORM.setFormValue(
				"incremental",
				"N"
			);
			// 禁用和启用表单项 
			FORM.setFieldDisabled(
				"incremental_type",
				true
			);
			// 禁用和启用表单项 
			FORM.setFieldDisabled(
				"incremental_field",
				true
			);
			// 设置表单的值（带有表单验证） 
			FORM.setFormValue(
				"sourceDBType",
				"ORACLE"
			);
		}else{
			// 在子窗口中获取父窗口传入的参数 
			data = DIALOG.getParameter();
			// 调用sql语句返回List,可匿名调用 
			SERVER.getList$(
				{
					sqlid:"SDIConfigMgrSql.taskDBConfigById",
					data:{config_id:data.in_config_id},
					callBack:function(ret1){
						// 调用该构件将传入的Map对象转换成Json 
						configData = BASE.convertMapToJson(
							ret1[0]
						);
						_this.configMsg = configData;
						// 调用sql语句返回List,可匿名调用 
						SERVER.getList$(
							{
								sqlid:"ConnectionMgr.getConnMsgById",
								data:{connect_id:configData.source_connect_id},
								callBack:function(ret1){
									// 调用该构件将传入的Map对象转换成Json 
									connJson = BASE.convertMapToJson(
										ret1[0]
									);
									_this.connectionJson = connJson;
									
									var cJson = connJson;
									
									FORM.setFormValue("sourceDBType",cJson.database_type);
									// 清空原combo的数据，重新加载url，重载下拉列表数据 
									COMBO.reload(
										"source_connect_id",
										"./data/ComboData.svt?sqlid=DBConnect.dbList",
										{database_type:cJson.database_type}
									);
									// 设置表单的值（带有表单验证） 
									FORM.setFormValue(
										"sdiId",
										configData.in_db_config_id
									);
									// 设置表单的值（带有表单验证） 
									FORM.setFormValue(
										"source_connect_id",
										configData.source_connect_id
									);
									HKBDP_HKDI_StructureDataIn_structureDIConfigPage_sdiConfigPage.changeIncre();
									// 新增JSON键值对 
									cJson = JSONUTIL.put(
										cJson,
										"dbTableId",
										_this.configMsg.source_table_name
									);
									// 调用服务器组件方法 
									SERVER.call(
										{
											component:"com.sunsheen.hearken.common.commondb.CommonDBUtils",
											method:"getDatas",
											data:cJson,
											callBack:function(ret1){
												
												var sourceData = BASE.convertMapToJson(ret1[0]).resultInfo;
												
												for(var n = 0 ; n < sourceData.length;n++){
													var retRowData = BASE.convertMapToJson(sourceData[n]);
													//console.log(retRowData) 
													var name_items = retRowData['name_item'].toLowerCase();
													var length = retRowData['length'];
													var datatype = retRowData['datatype'].toLowerCase();
													var name_cn = retRowData['remarks'];
															
													_this.sourceFieldsJson[name_items] = {
													source_field:name_items,source_field_length:length,source_field_type:datatype,source_field_name:name_cn
													}
												}
												FORM.setFormValue("incremental_field",configData.incremental_field);
												// 通过参数加载表格的数据 
												GRID.reloadWithData(
													"EditGridAM5L",
													_this.configMsg
												);
												// 清空原combo的数据，重新加载url，重载下拉列表数据 
												COMBO.reload(
													"selectGrKQ",
													"./data/ComboData.svt?component=com.sunsheen.hearken.common.commondb.reloadCombo.C_com_pageDataListServ",
													{type:"getSourceFieldsList",connect_id:_this.configMsg.source_connect_id,dbTableId:_this.configMsg.source_table_name}
												);
											}
										}
									);
								}
							}
						);
						// 设置表单的值（带有表单验证） 
						FORM.setFormValue(
							"source_table_name",
							configData.source_table_name
						);
						// 设置表单的值（带有表单验证） 
						FORM.setFormValue(
							"incremental",
							configData.incremental
						);
						// 设置表单中所有表单项的值 
						FORM.setFormValues(
							"formpDsZ",
							configData
						);
						// 禁用和启用表单项 
						FORM.setFieldDisabled(
							"dataclassname",
							true
						);
					}
				}
			);
		}

		return;
	}
,
	//作者：51052
	//创建时间：2018-06-01 14:54:14
	//描述：
	setEachMapping:function(){
		var zidong_this = this;
		var fmGridDatas = GRID.getDatas("EditGridAM5L");
		var sourceCombStore = $$("selectGrKQ").store;
		for(var i = 0;i<fmGridDatas.length;i++){
			for(var j=0;j<sourceCombStore.getCount();j++){
		    	var tfieldname = sourceCombStore.getAt(j).data.code;    
				if(tfieldname.toLowerCase() == fmGridDatas[i].target_field.toLowerCase()){
					EDITGRID.setCellData("EditGridAM5L",i,"source_field",tfieldname);
				
				EDITGRID.setCellData("EditGridAM5L", i, "source_field_name", zidong_this.sourceFieldsJson[tfieldname.toLowerCase()]['source_field_name']);
				EDITGRID.setCellData("EditGridAM5L", i, "source_field_type", zidong_this.sourceFieldsJson[tfieldname.toLowerCase()]['source_field_type']);
				EDITGRID.setCellData("EditGridAM5L", i, "source_field_length", zidong_this.sourceFieldsJson[tfieldname.toLowerCase()]['source_field_length']);
				
				
				}
				
				//console.info("record=="+recored);
				//console.info(""+recored.data.code);
			} 
			//if(fmGridDatas[i].target_Field){
			//	
			//}
		}

		return;
	}
,
	//作者：51052
	//创建时间：2018-04-20 15:07:51
	//描述：
	setFieldMapping:function(){
		// 得到表单的值 
		dataclassid = FORM.getFormValue(
			"dataclassid"
		);
		_this = this;
		// 调用sql语句返回List,可匿名调用 
		SERVER.getList$(
			{
				sqlid:"SDIConfigMgrSql.classItem",
				data:{id:dataclassid},
				callBack:function(fieldDatas){
					_this.targetFieldsJson = fieldDatas;
					EDITGRID.removeAll("EditGridAM5L");
					for(var i=0; i<fieldDatas.length; i++){
						// 调用该构件将传入的Map对象转换成Json 
						gridDatas = BASE.convertMapToJson(
							fieldDatas[i]
						);
						// 随机生成指定长度的随机字符串（16进制） 
						uid = STRINGUTIL.uuid(
							"32",
							"16"
						);
						// 新增JSON键值对 
						gridDatas = JSONUTIL.put(
							gridDatas,
							"in_config_fieldmapping_id",
							uid
						);
						// 在表格的最后新增带数据的行 
						EDITGRID.addRowAfter(
							"EditGridAM5L",
							gridDatas
						);
					}
					//节点 Name[自定义] Type[Custom] External属性为空
					//节点 Name[结束] Type[End] External属性为空
				}
			}
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-04-20 17:10:47
	//描述：
	setSourceFieldMsg:function(){
		var sField = "";
		var tindex = "";

		// 得到当前活动输入框的行号，如果不存在则返回-1 
		tindex = EDITGRID.getActiveEditorRow(
			"EditGridAM5L"
		);
		// 返回下拉框的显示值 
		sField = FORM.getComboText(
			"selectGrKQ"
		);
		
		EDITGRID.setCellData("EditGridAM5L", tindex, "source_field_name", this.sourceFieldsJson[sField.toLowerCase()]['source_field_name']);
		EDITGRID.setCellData("EditGridAM5L", tindex, "source_field_type", this.sourceFieldsJson[sField.toLowerCase()]['source_field_type']);
		EDITGRID.setCellData("EditGridAM5L", tindex, "source_field_length", this.sourceFieldsJson[sField.toLowerCase()]['source_field_length']);

		return;
	}
,
	//作者：51052
	//创建时间：2018-04-20 16:17:13
	//描述：
	setSourceFields:function(){
		// 得到表单的值 
		connect_id = FORM.getFormValue(
			"source_connect_id"
		);
		// 得到表单的值 
		dbTableId = FORM.getFormValue(
			"source_table_name"
		);
		// 清空原combo的数据，重新加载url，重载下拉列表数据 
		COMBO.reload(
			"selectGrKQ",
			"./data/ComboData.svt?component=com.sunsheen.hearken.common.commondb.reloadCombo.C_com_pageDataListServ",
			{type:"getSourceFieldsList",connect_id:connect_id,dbTableId:dbTableId}
		);
		// 得到表单的值 
		t_incremental = FORM.getFormValue(
			"incremental"
		);
		if(t_incremental=="Y"){
			// 得到表单的值 
			connect_id = FORM.getFormValue(
				"source_connect_id"
			);
			// 得到表单的值 
			dbTableId = FORM.getFormValue(
				"source_table_name"
			);
			// 清空原combo的数据，重新加载url，重载下拉列表数据 
			COMBO.reload(
				"incremental_field",
				"./data/ComboData.svt?component=com.sunsheen.hearken.common.commondb.reloadCombo.C_com_pageDataListServ",
				{type:"getFieldsList",connect_id:connect_id,dbTableId:dbTableId}
			);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2017-11-27 15:12:37
	//描述：
	showDataSet:function(){
		// 打开一个浮动的子窗口,传递JSON 
		DIALOG.show(
			{
				url:"HKBDP/HKResCatalog/RSCommon/ServiceCommon/chooseDataSet.xhtml",
				window:window,
				width:1000,
				height:800,
				iconCls:"app_application_form_edit_png",
				title:"资料集选择",
				data:{tabletype:'A'},
				maximizable:true,
				minimizable:true,
				callBack:function(ret1){
					// 设置表单的值（带有表单验证） 
					FORM.setFormValue(
						"dataclassid",
						ret1.comrescatalogid
					);
					// 设置表单的值（带有表单验证） 
					FORM.setFormValue(
						"dataclassname",
						ret1.dataclassname
					);
					HKBDP_HKDI_StructureDataIn_structureDIConfigPage_sdiConfigPage.setFieldMapping();
				}
			}
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-11-01 19:56:10
	//描述：
	showSelectPrimaryKeys:function(){
		var fields = this.sourceFieldsJson;
		if(fields == ""||typeof(fields)=="undefined"){
			MSG.alert("请先选择源数据！");
			return;
		}
		
		var selectedFields = FORM.getFormValue("repetition_strategy");
		var paramData = {allFields:fields,selectedFields:selectedFields};
		// 打开一个浮动的子窗口,传递JSON 
		DIALOG.show(
			{
				url:"HKBDP/HKDI/StructureDataIn/structureDIConfigPage/viewsConfig/chooseSourcePrimarys.xhtml",
				window:window,
				width:600,
				height:800,
				iconCls:"“”",
				title:"选择主键",
				data:paramData,
				maximizable:true,
				minimizable:true,
				callBack:function(ret1){
					if(ret1!=null&&ret1!=""){
						FORM.setFormValue("repetition_strategy",ret1);
					}
				}
			}
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-09-30 11:46:33
	//描述：
	showSelectSourceViewPage:function(){
		// 得到表单的值 
		connectIdValue = FORM.getFormValue(
			"source_connect_id"
		);
		if(connectIdValue!=null&&connectIdValue!=""){
			// 打开一个浮动的子窗口,传递JSON 
			DIALOG.show(
				{
					url:"HKBDP/HKDI/StructureDataIn/structureDIConfigPage/viewsConfig/chooseSourceView.xhtml",
					window:window,
					width:400,
					height:600,
					iconCls:"\"\"",
					title:"源视图选择",
					data:{connectid:connectIdValue},
					maximizable:true,
					minimizable:true,
					callBack:function(ret1){
						if(ret1!=null&&ret1!=""){
							// 设置表单的值（带有表单验证） 
							FORM.setFormValue(
								"source_table_name",
								ret1.code
							);
							HKBDP_HKDI_StructureDataIn_structureDIConfigPage_viewsConfig_viewConfigPage.setSourceFields();
							HKBDP_HKDI_StructureDataIn_structureDIConfigPage_viewsConfig_viewConfigPage.getSourceFiledsAll();
							FORM.setFormValue("repetition_strategy","");
						}
					}
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请先选择源数据库连接！"
			);
		}

		return;
	}
,
}
