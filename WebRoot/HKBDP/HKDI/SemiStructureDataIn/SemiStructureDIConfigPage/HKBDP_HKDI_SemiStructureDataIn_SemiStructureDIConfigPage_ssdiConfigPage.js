$import("ui/jfui/ext/uuid.js");
var HKBDP_HKDI_SemiStructureDataIn_SemiStructureDIConfigPage_ssdiConfigPage = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：51052
	//创建时间：2018-04-27 16:28:16
	//描述：
	addMapRow:function(){
		// 随机生成指定长度的随机字符串（16进制） 
		uuid = STRINGUTIL.uuid(
			"32",
			"16"
		);
		// 得到表单的值 
		configid = FORM.getFormValue(
			"configid"
		);
		var newJson = {fieldmapping_id:uuid,ss_config_id:configid};
		// 在表格的最后新增带数据的行 
		EDITGRID.addRowAfter(
			"ssdiFieldMappingGrid",
			newJson
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-05-03 16:49:57
	//描述：
	changeDB:function(){
		// 得到表单的值 
		connectionid = FORM.getFormValue(
			"connectionid"
		);
		// 清空原combo的数据，重新加载url，重载下拉列表数据 
		COMBO.reload(
			"intablename",
			"./data/SSDIConfigServlet.svt",
			{toolFlag:"getTablesByDB",dbconnectionid:connectionid}
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-05-03 17:53:15
	//描述：
	changeSourceType:function(){
		// 得到表单的值 
		inway = FORM.getFormValue(
			"inway"
		);
		if(inway=="mongodb"){
			FORM.setFieldVisible("connectionid",true);
			FORM.setFieldVisible("intablename",true);
			
			FORM.setFieldVisible("temp_file_address",false);
		}else{
			FORM.setFieldVisible("connectionid",false);
			FORM.setFieldVisible("intablename",false);
			
			FORM.setFieldVisible("temp_file_address",true);
		}

		return;
	}
,
	//作者：51052
	//创建时间：2018-05-03 17:19:07
	//描述：
	changeTable:function(){
		// 得到表单的值 
		intablename = FORM.getFormValue(
			"intablename"
		);
		// 得到表单的值 
		connectionid = FORM.getFormValue(
			"connectionid"
		);
		// 清空原combo的数据，重新加载url，重载下拉列表数据 
		COMBO.reload(
			"intablename",
			"./data/SSDIConfigServlet.svt",
			{toolFlag:"getFilesByTable",dbconnectionid:connectionid,intablename:intablename}
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-04-27 16:35:32
	//描述：
	delMapRow:function(){
		// 在表格当前选中行进行删除，不保留modify的信息 
		EDITGRID.removeRow(
			"ssdiFieldMappingGrid"
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-04-26 11:38:39
	//描述：
	ssdiConfigSave:function(){
		var _this = this;
		// 验证id为formId的表单的输入是否合法 
		flag = FORM.valid(
			"ssdiConfigForm"
		);
		if(flag){
			// 根据传入的表单名，取得该表单所有的值 
			formData = FORM.getFormDataMapping(
				"ssdiConfigForm"
			);
			// 得到本页表格中所有的数据 
			gridData = GRID.getDatas(
				"ssdiFieldMappingGrid"
			);
			// 得到浏览器URL中的参数值 
			oprateType = URL.getParameter(
				"oprateType"
			);
			if(oprateType=="add"){
				// 调用服务器组件方法 
				SERVER.call(
					{
						component:"com.sunsheen.jfids.bigdata.hkdi.ssdi.SSDIConfigMgr",
						method:"addSSDIConfig",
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
			}else if(oprateType=="update"){
				// 调用服务器组件方法 
				SERVER.call(
					{
						component:"com.sunsheen.jfids.bigdata.hkdi.ssdi.SSDIConfigMgr",
						method:"updateSSDIConfig",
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
				"表单输入有误！请检查！"
			);
		}

		return;
	}
,
	//作者：51052
	//创建时间：2018-04-26 11:09:47
	//描述：
	ssdiConfiginit:function(){
		this.fieldMappingJson = "";
		this.t_configData = {};
		var _this = this;
		// 得到浏览器URL中的参数值 
		oprateType = URL.getParameter(
			"oprateType"
		);
		// 清空原combo的数据，重新加载url，重载下拉列表数据 
		COMBO.reload(
			"intable",
			"./data/ComboData.svt?component=C_com_pageDataListServ",
			{type:"getHBaseTablesList"}
		);
		if(oprateType=="add"){
			// 随机生成指定长度的随机字符串（16进制） 
			uuid = STRINGUTIL.uuid(
				"32",
				"16"
			);
			// 设置表单的值（带有表单验证） 
			FORM.setFormValue(
				"configid",
				uuid
			);
			FORM.setFieldVisible("connectionid",false);
			FORM.setFieldVisible("intablename",false);
		}else{
			// 在子窗口中获取父窗口传入的参数 
			parentData = DIALOG.getParameter();
			// 调用sql语句返回List,可匿名调用 
			SERVER.getList$(
				{
					sqlid:"SSDIConfigMgrSql.getSSDIConfigById",
					data:{configid:parentData.configid},
					callBack:function(ret1){
						// 调用该构件将传入的Map对象转换成Json 
						configDatas = BASE.convertMapToJson(
							ret1[0]
						);
						_this.t_configData = configDatas;
						if(configDatas.inway=="mongodb"){
							FORM.setFieldVisible("connectionid",true);
							FORM.setFieldVisible("intablename",true);
							
							FORM.setFieldVisible("temp_file_address",false);
							
							var t_connection_id = configDatas.connectionid;
							// 清空原combo的数据，重新加载url，重载下拉列表数据 
							COMBO.reload(
								"intablename",
								"./data/SSDIConfigServlet.svt",
								{toolFlag:"getTablesByDB",dbconnectionid:t_connection_id}
							);
						}else{
							FORM.setFieldVisible("connectionid",false);
							FORM.setFieldVisible("intablename",false);
						}
						// 设置表单中所有表单项的值 
						FORM.setFormValues(
							"ssdiConfigForm",
							_this.t_configData
						);
						// 通过参数加载表格的数据 
						GRID.reloadWithData(
							"ssdiFieldMappingGrid",
							_this.t_configData
						);
						// 禁用和启用表单项 
						FORM.setFieldDisabled(
							"inway",
							true
						);
					}
				}
			);
		}

		return;
	}
,
}
