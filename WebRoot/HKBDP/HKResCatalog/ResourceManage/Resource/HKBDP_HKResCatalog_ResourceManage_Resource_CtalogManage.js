$import("ui/jfui/ext/uuid.js");
$import("HKBDP/HKResCatalog/ResourceManage/Resource/HKBDP_HKResCatalog_ResourceManage_Resource_CtalogManage.js");
$import("HKBDP/HKFrame/Common/CommonPage/HKBDP_HKFrame_Common_CommonPage_CommonUtils.js");
$import("HKBDP/HKFrame/Common/CommonLog/HKBDP_HKFrame_Common_CommonLog_LogControl.js");
$import("HKBDP/HKFrame/Common/CommonPage/HKBDP_HKFrame_Common_CommonPage_CommBack.js");
var HKBDP_HKResCatalog_ResourceManage_Resource_CtalogManage = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：Administrator
	//创建时间：2016-03-17 17:40:53
	//描述：
	addRow:function(){
		// 重置表单 
		FORM.reset(
			"formHD1w"
		);
		// 禁用和启用表单项 
		FORM.setFieldDisabled(
			"dataclassid",
			false
		);
		// 随机生成指定长度的随机字符串（16进制） 
		id = STRINGUTIL.uuid(
			"32",
			"16"
		);
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"comrescatalogid",
			id
		);
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"mode",
			"insert"
		);
		// 得到表单的值 
		depid = FORM.getFormValue(
			"depid"
		);
		// 在子窗口中获取父窗口传入的参数 
		mode = DIALOG.getParameter();
		// 得到表单的值 
		depid = FORM.getFormValue(
			"depid"
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-09-10 17:00:57
	//描述：
	checkNameTab:function(){
		// 得到表单的值 
		_tableName = FORM.getFormValue(
			"rescatacode"
		);
		if(_tableName.length>2){
			if(_tableName.substring(_tableName.length-3,_tableName.length).toLowerCase()=="tab"){
				MSG.tip("表名不能以tab结尾！");
				FORM.setFormValue("rescatacode",_tableName.substring(0,_tableName.length-3).toLowerCase());
				FORM.setFormValue("rescataen",_tableName.substring(0,_tableName.length-3).toLowerCase());
			}
		}

		return;
	}
,
	//作者：51052
	//创建时间：2018-08-23 08:56:48
	//描述：
	chooseDBType:function(){
		// 得到表单的值 
		sourceDBType = FORM.getFormValue(
			"extend2"
		);
		// 清空原combo的数据，重新加载url，重载下拉列表数据 
		COMBO.reload(
			"extend3",
			"./data/ComboData.svt?sqlid=DBConnect.dbList",
			{database_type:sourceDBType}
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-01-30 15:10:35
	//描述：
	itemAdd:function(){
		// 根据传入的表单名，取得该表单所有的值 
		formData = FORM.getFormDataMapping(
			"formHD1w"
		);
		// 打开一个浮动的子窗口,传递JSON 
		DIALOG.show(
			{
				url:"HKBDP/HKResCatalog/ResourceManage/Resource/itemAdd.xhtml",
				window:window,
				width:1000,
				height:400,
				iconCls:"\"\"",
				title:"新增数据项明细",
				data:{rescataid:formData.comrescatalogid,mode:'insert'},
				maximizable:1,
				minimizable:1,
				callBack:function(ret1){
					// 重新加载表格的数据,重新指定url 
					GRID.reload(
						"GridnkOC",
						"./data/GridData.svt?sqlid=ComDataItem.queryDataItemById",
						{id:formData.comrescatalogid}
					);
				}
			}
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-01-30 15:10:35
	//描述：
	itemChoose:function(){
		// 根据传入的表单名，取得该表单所有的值 
		formData = FORM.getFormDataMapping(
			"formHD1w"
		);
		// 打开一个浮动的子窗口,传递JSON 
		DIALOG.show(
			{
				url:"HKBDP/HKResCatalog/ResourceManage/Resource/itemChoose.xhtml",
				window:window,
				width:1100,
				height:600,
				iconCls:"\"\"",
				title:"选择数据项明细",
				data:formData,
				maximizable:1,
				minimizable:1,
				callBack:function(ret1){
					// 重新加载表格的数据,重新指定url 
					GRID.reload(
						"GridnkOC",
						"./data/GridData.svt?sqlid=ComDataItemOwn.queryDataItemById",
						{id:formData.comrescatalogid}
					);
				}
			}
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-07-03 16:08:55
	//描述：
	itemChooseBySource:function(){
		// 根据传入的表单名，取得该表单所有的值 
		formData = FORM.getFormDataMapping(
			"formHD1w"
		);
		// 打开一个浮动的子窗口,传递JSON 
		DIALOG.show(
			{
				url:"HKBDP/HKResCatalog/ResourceManage/Resource/itemsAddBySource.xhtml",
				window:window,
				width:1100,
				height:600,
				iconCls:"\"\"",
				title:"选择数据项明细",
				data:formData,
				maximizable:1,
				minimizable:1,
				callBack:function(ret1){
					// 重新加载表格的数据,重新指定url 
					GRID.reload(
						"GridnkOC",
						"./data/GridData.svt?sqlid=ComDataItemOwn.queryDataItemById",
						{id:formData.comrescatalogid}
					);
				}
			}
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-05-04 09:21:34
	//描述：
	itemDel:function(){
		// 得到当前行选中的数据 
		jso = GRID.getCurrentRowData(
			"GridnkOC"
		);
		if(jso!=null&&jso!=""){
			// 新增JSON键值对 
			jso = JSONUTIL.put(
				jso,
				"dataitemid",
				jso.dataitemid
			);
			// 得到表单的值 
			comrescatalogid = FORM.getFormValue(
				"comrescatalogid"
			);
			// 新增JSON键值对 
			jso = JSONUTIL.put(
				jso,
				"rescataid",
				comrescatalogid
			);
			// 调用该构件弹出确认信息提示框 
			MSG.confirm(
				"是否删除该数据？",
				function(ret1){
					if(ret1=='yes'){
						if(jso.state=='00' || jso.state=='10'){
							HKBDP_HKFrame_Common_CommonPage_CommonUtils.saveMultiBean(
								[{formData:jso, sqlId:"ComDataItem.delTempItem"},{formData:jso, sqlId:"ComClassItemRel.delRelOnItemAndCatalogOnly"}],
								[],
								{},
								function(ret1){
									HKBDP_HKFrame_Common_CommonPage_CommBack.commBack(
										ret1,
										["GridnkOC"],
										[],
										false
									);
								}
							);
						}else if(jso.state=='25' || jso.state=='30'){
							HKBDP_HKFrame_Common_CommonPage_CommonUtils.saveMultiBean(
								[{formData:jso, sqlId:"ComClassItemRel.delRelOnItemAndCatalogOnly"}],
								[],
								{},
								function(ret1){
									HKBDP_HKFrame_Common_CommonPage_CommBack.commBack(
										ret1,
										["GridnkOC"],
										[],
										false
									);
								}
							);
						}else{
							// 调用该构件弹出警告信息提示框 
							MSG.alert(
								"请选择未发布的元数据！"
							);
						}
					}
					//节点 Name[结束] Type[End] External属性为空
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择需要删除的元数据！"
			);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-01-30 15:10:35
	//描述：
	itemUpdate:function(){
		// 得到表单的值 
		iddd = FORM.getFormValue(
			"comrescatalogid"
		);
		// 得到当前行选中的数据 
		jso = GRID.getCurrentRowData(
			"GridnkOC"
		);
		if(jso==null || jso==''){
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择需要修改的元数据！"
			);
		}else if(jso.state!='00'&&jso.state!='10'){
			// 新增JSON键值对 
			jso = JSONUTIL.put(
				jso,
				"id",
				iddd
			);
			// 新增JSON键值对 
			jso = JSONUTIL.put(
				jso,
				"mode",
				"update"
			);
			// 打开一个浮动的子窗口,传递JSON 
			DIALOG.show(
				{
					url:"HKBDP/HKResCatalog/ResourceManage/Resource/itemUpdate.xhtml",
					window:window,
					width:1000,
					height:600,
					iconCls:"\"\"",
					title:"修改元数据明细",
					data:jso,
					maximizable:1,
					minimizable:1,
					callBack:function(ret1){
						// 得到表单的值 
						comrescatalogid = FORM.getFormValue(
							"comrescatalogid"
						);
						// 重新加载表格的数据,重新指定url 
						GRID.reload(
							"GridnkOC",
							"./data/GridData.svt?sqlid=ComDataItemOwn.queryDataItemById",
							{id:comrescatalogid}
						);
					}
				}
			);
		}else{
			// 新增JSON键值对 
			jso = JSONUTIL.put(
				jso,
				"rescataid",
				iddd
			);
			// 新增JSON键值对 
			jso = JSONUTIL.put(
				jso,
				"mode",
				"update"
			);
			// 打开一个浮动的子窗口,传递JSON 
			DIALOG.show(
				{
					url:"HKBDP/HKResCatalog/ResourceManage/Resource/itemAdd.xhtml",
					window:window,
					width:1000,
					height:600,
					iconCls:"\"\"",
					title:"修改元数据明细",
					data:jso,
					maximizable:1,
					minimizable:1,
					callBack:function(ret1){
						// 得到表单的值 
						comrescatalogid = FORM.getFormValue(
							"comrescatalogid"
						);
						// 重新加载表格的数据,重新指定url 
						GRID.reload(
							"GridnkOC",
							"./data/GridData.svt?sqlid=ComDataItemOwn.queryDataItemById",
							{id:comrescatalogid}
						);
					}
				}
			);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-05-03 15:23:52
	//描述：
	onready:function(){
		// 在子窗口中获取父窗口传入的参数 
		mode = DIALOG.getParameter();
		console.log("mode",mode)
		var type ="";
		if(mode.tableSchema == 'dm'){
			type = 'dw'
		}
		if(mode.tableSchema == 'dw'){
			type = 'ods'
		}
		console.log("type",type)
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"f_id",
			mode.f_id
		);
		// 清空原combo的数据，重新加载url，重载下拉列表数据 
		COMBO.reload(
			"extend1",
			"./data/ComboData.svt?sqlid=ComRescatalog.queryResListByType",
			{type:type}
		);
		if(mode.mode=='update'){
			HKBDP_HKResCatalog_ResourceManage_Resource_CtalogManage.saveEnd();
			// 设置表单的值（带有表单验证） 
			FORM.setFormValue(
				"tableSchema",
				mode.tableSchema
			);
		}else if(mode.mode=='insert'){
			HKBDP_HKResCatalog_ResourceManage_Resource_CtalogManage.addRow();
			// 设置表单的值（带有表单验证） 
			FORM.setFormValue(
				"tableSchema",
				mode.tableSchema
			);
		}

		return;
	}
,
	//作者：admin
	//创建时间：2016-05-08 15:39:53
	//描述：
	rang:function(){
		// 得到表单的值 
		sharescopeid = FORM.getFormValue(
			"sharescopeid2"
		);
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"sharescopeid",
			sharescopeid
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-03-17 17:48:49
	//描述：
	save:function(){
		// 得到本页表格中所有的数据 
		gridCount = GRID.getDatas(
			"GridnkOC"
		);
		var gridValidFlagO ={};
		
		for(var i=0;i<gridCount.length;i++){
			gridValidFlagO[gridCount[i].name_item.toLowerCase()]=gridCount[i].name_item.toLowerCase();
		}
		
		var tlength = Object.keys(gridValidFlagO).length;
		if(tlength!=gridCount.length){
			MSG.error("配置的元数据存在同名字段！请检查！");
			return;
		}
		FORM.setFormValue("sequence","1");
		// 得到本页表格中所有的数据 
		GridsJE5 = GRID.getDatas(
			"GridsJE5"
		);
		if(gridCount.length>0 && GridsJE5.length>0){
			// 验证id为formId的表单的输入是否合法 
			valid = FORM.valid(
				"formHD1w"
			);
			// 在子窗口中获取父窗口传入的参数 
			parjson = DIALOG.getParameter();
			if(parjson.flag=="update"){
				// 设置表单的值（带有表单验证） 
				FORM.setFormValue(
					"state",
					"35"
				);
			}else{
				if(parjson.state=="10"){
					// 设置表单的值（带有表单验证） 
					FORM.setFormValue(
						"state",
						"10"
					);
				}else{
					// 设置表单的值（带有表单验证） 
					FORM.setFormValue(
						"state",
						"00"
					);
				}
			}
			if(valid){
				// 根据传入的表单名，取得该表单所有的值 
				json1 = FORM.getFormDataMapping(
					"formHD1w"
				);
				if(json1.sequence==null||json1.sequence==""||/^\+?[1-9][0-9]*$/.test(json1.sequence)){
					if(json1.sequence==null || json1.sequence ==""){
						json1.sequence=0;
					}
					json1.dataclassname=json1.rescataname;
					json1.tabletype = FORM.getFormValue("tableSchema");
					// 得到本页表格中所有的数据 
					gridDatas = GRID.getDatas(
						"GridsJE5"
					);
					dy = HKBDP_HKFrame_Common_CommonPage_CommonUtils.assembleDynamicPara(
						"1",
						"com.sunsheen.hkbp.rs.resource.SaveTypeRel.save",
						"java",
						{gridDatas:gridDatas,id:json1.comrescatalogid,rescataname:json1.rescataname,tablecode:json1.dataclassid,json1:json1,parjson:parjson}
					);
					HKBDP_HKFrame_Common_CommonPage_CommonUtils.saveMultiBean(
						[{formData:json1,beanName:'com.sunsheen.hkbp.rs.inner.common.entity.com_rescatalog_record',mode:json1.mode}],
						[],
						dy,
						function(ret){
							var modecode = "";
							var modetext = "";
							if(json1.mode!=null &&json1.mode!=""){
								if(json1.mode=="insert"){
									modecode="add";
									modetext="新增";
								}else if(json1.mode=="update"){
									modecode="update";
									modetext="修改";
								}
							}
							if(ret.get("retcode")=='1'){
								// 关闭对话框 
								DIALOG.close();
								// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
								MSG.tip(
									"保存成功！"
								);
								HKBDP_HKFrame_Common_CommonLog_LogControl.saveLog(
									modecode,
									"资料集管理",
									"结构化资源编目"+modetext+"操作，"+json.rescataname,
									"com_rescatalog_record",
									json.comrescatalogid,
									"成功"
								);
								// 刷新当前框架 
								TOPBAR.refresh();
								HKBDP_HKResCatalog_ResourceManage_Resource_CtalogManage.saveEnd();
							}else if(ret.get("retcode")=='2'){
								// 调用该构件弹出警告信息提示框 
								MSG.alert(
									ret.get("retmsg")
								);
							}else{
								// 关闭对话框 
								DIALOG.close();
								// 调用该构件弹出错误信息提示框 
								MSG.error(
									"保存失败"
								);
								HKBDP_HKFrame_Common_CommonLog_LogControl.saveLog(
									modecode,
									"资源目录管理",
									"结构化资源编目"+modetext+"操作，"+json.rescataname,
									"com_rescatalog_record",
									json.comrescatalogid,
									"失败"
								);
							}
							//节点 Name[结束] Type[End] External属性为空
						}
					);
				}else{
					// 调用该构件弹出警告信息提示框 
					MSG.alert(
						"排序号只能是大于等于0的整数！"
					);
				}
			}else{
				// 调用该构件弹出警告信息提示框 
				MSG.alert(
					"请检查表单输入项！"
				);
			}
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择元数据与资源目录分类！"
			);
		}

		return;
	}
,
	//作者：admin
	//创建时间：2016-05-26 10:32:14
	//描述：
	saveEnd:function(){
		// 在子窗口中获取父窗口传入的参数 
		mode = DIALOG.getParameter();
		//$("#rescatacode").attr("readonly","readonly");
		// 得到表单的值 
		depid = FORM.getFormValue(
			"did"
		);
		// 调用sql语句返回Map 
		SERVER.getMap(
			{
				sqlid:"ComRescatalogRecord.queryRescatalogRecord",
				data:{comrescatalogid:mode.comrescatalogid,flag:mode.flag,tabletype:mode.tabletype},
				callBack:function(map){
					// 调用该构件将传入的Map对象转换成Json 
					json = BASE.convertMapToJson(
						map
					);
					// 设置表单中所有表单项的值 
					FORM.setFormValues(
						"formHD1w",
						json
					);
					// 设置表单的值（带有表单验证） 
					FORM.setFormValue(
						"mode",
						"update"
					);
					// 在子窗口中获取父窗口传入的参数 
					mode2 = DIALOG.getParameter();
					// 重新加载表格的数据,重新指定url 
					GRID.reload(
						"GridnkOC",
						"./data/GridData.svt?sqlid=ComDataItemOwn.queryDataItemById",
						{id:json.comrescatalogid}
					);
					// 通过参数加载表格的数据 
					GRID.reloadWithData(
						"GridsJE5",
						{id:json.comrescatalogid}
					);
					//节点 Name[结束] Type[End] External属性为空
				}
			}
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-03-28 20:30:11
	//描述：
	setEn:function(){
		// 得到表单的值 
		data = FORM.getFormValue(
			"rescatacode"
		);
		//若是数字开头则警告并且清空
		if(data==""){
			return;
		}
		var firstChar = data.substring(0,1);
		
		var reg = /^[0-9]*$/;
		if (reg.test(firstChar)){//说明是数字
			MSG.tip("表名不能以数字开头！");
			FORM.setFormValue("rescatacode","");
			return;
		}
		FORM.setFormValue("rescatacode",FORM.getFormValue("rescatacode").toLowerCase());
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"rescataen",
			data
		);

		return;
	}
,
	//作者：admin
	//创建时间：2016-05-13 09:12:40
	//描述：
	showCatalogType:function(){
		// 得到表单的值 
		comrescatalogid = FORM.getFormValue(
			"comrescatalogid"
		);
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
				title:"资源目录选择",
				data:{id:comrescatalogid,tableSchema:tableSchema},
				maximizable:1,
				minimizable:1,
				callBack:function(gridDatas){
					if(gridDatas){
						// 删除表格所有行 
						GRID.removeAllRow(
							"GridsJE5"
						);
						for(var i=0; i<gridDatas.length; i++){
							// 在表格中插入新行并初始化值 
							GRID.insertRow(
								"GridsJE5",
								gridDatas[i],
								1
							);
						}
					}
					//节点 Name[结束] Type[End] External属性为空
				}
			}
		);

		return;
	}
,
	//作者：admin
	//创建时间：2016-05-08 15:44:18
	//描述：
	way:function(){
		// 得到表单的值 
		sharewayid = FORM.getFormValue(
			"sharewayid2"
		);
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"sharewayid",
			sharewayid
		);

		return;
	}
,
}
