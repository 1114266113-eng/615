$import("ui/jfui/ext/uuid.js");
$import("HKBDP/HKFrame/Common/CommonPage/HKBDP_HKFrame_Common_CommonPage_CommonUtils.js");
$import("HKBDP/HKFrame/Common/CommonLog/HKBDP_HKFrame_Common_CommonLog_LogControl.js");
$import("HKBDP/HKResCatalog/MetaDataManage/HKBDP_HKResCatalog_MetaDataManage_metaDataTypeManage.js");
var HKBDP_HKResCatalog_MetaDataManage_metaDataTypeManage = {
	//作者：Administrator
	//创建时间：2016-01-29 11:14:00
	//描述：
	addBefore:function(){
		// 根据传入的表单名，取得该表单所有的值 
		formData = FORM.getFormDataMapping(
			"formQpo0"
		);
		// 重置表单 
		FORM.reset(
			"formQpo0"
		);
		if(formData.id!=null&&formData.id!=""){
			// 设置表单中所有表单项的值 
			FORM.setFormValues(
				"formQpo0",
				{grade:1+parseInt(formData.grade),belongtotext:formData.name,belongto:formData.id}
			);
			// 设置表单中所有表单项都启用或禁用 
			FORM.setDisabled(
				"formQpo0",
				false
			);
		}else{
			// 设置表单中所有表单项的值 
			FORM.setFormValues(
				"formQpo0",
				{grade:1}
			);
			// 设置表单中所有表单项都启用或禁用 
			FORM.setDisabled(
				"formQpo0",
				false
			);
		}
		// 随机生成指定长度的随机字符串（16进制） 
		uudis = STRINGUTIL.uuid(
			"32",
			"16"
		);
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"id",
			uudis
		);
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"saveType",
			"add"
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-01-29 14:27:39
	//描述：
	del:function(){
		// 得到表单的值 
		id = FORM.getFormValue(
			"id"
		);
		if(id==null||id==""){
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请先选择需要删除的节点！"
			);
		}else{
			// 调用sql语句返回Map 
			SERVER.getMap(
				{
					sqlid:"ComDataItemType.hasChild",
					data:{id:id},
					callBack:function(map){
						// 调用该构件将传入的Map对象转换成Json 
						json = BASE.convertMapToJson(
							map
						);
						if(json.con=="0"){
							// 调用该构件弹出确认信息提示框 
							MSG.confirm(
								"确定删除？",
								function(isDel){
									if(isDel=='yes'){
										HKBDP_HKFrame_Common_CommonPage_CommonUtils.saveFormData(
											{id:id},
											"com.sunsheen.hkbp.rs.inner.common.entity.com_data_item_type",
											"del",
											{},
											function(ret){
												if(ret.get("retcode")=="1"){
													HKBDP_HKFrame_Common_CommonLog_LogControl.saveLog(
														"del",
														"元数据分类管理",
														"删除了一条元数据分类",
														"com_data_item_type",
														id,
														"成功"
													);
													// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
													MSG.tip(
														ret.get("retmsg")
													);
													// 刷新当前框架 
													TOPBAR.refresh();
												}else{
													HKBDP_HKFrame_Common_CommonLog_LogControl.saveLog(
														"del",
														"元数据分类管理",
														"删除了一条元数据分类",
														"com_data_item_type",
														id,
														"失败"
													);
													// 调用该构件弹出错误信息提示框 
													MSG.error(
														ret.get("retmsg")
													);
												}
											}
										);
									}
								}
							);
						}else{
							// 调用该构件弹出警告信息提示框 
							MSG.alert(
								"该节点存在子节点,不能删除！"
							);
						}
					}
				}
			);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-01-29 11:26:02
	//描述：
	init:function(){
		// 重置表单 
		FORM.reset(
			"formQpo0"
		);
		// 设置表单中所有表单项都启用或禁用 
		FORM.setDisabled(
			"formQpo0",
			true
		);
		// 顶部工具条按钮取消操作 
		TOPBAR.cancel();
		// 重新指定数据源并加载树 
		TREE.reload(
			"GridTreeKeb2",
			"./data/TreeData.svt?sqlid=ComDataItemType.dataItemType"
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-06-27 17:35:57
	//描述：
	onready:function(){
		// 设置表单中所有表单项都启用或禁用 
		FORM.setDisabled(
			"formQpo0",
			true
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-01-29 14:00:15
	//描述：
	save:function(){
		// 验证id为formId的表单的输入是否合法 
		isValid = FORM.valid(
			"formQpo0"
		);
		if(isValid){
			// 根据传入的表单名，取得该表单所有的值 
			formData = FORM.getFormDataMapping(
				"formQpo0"
			);
			if(formData.sequence==null || formData.sequence ==""){
			formData.sequence=1;
			}
			if(formData.sequence==0||/^\+?[1-9][0-9]*$/.test(formData.sequence) ){
				HKBDP_HKFrame_Common_CommonPage_CommonUtils.saveFormData(
					formData,
					"com.sunsheen.hkbp.rs.inner.common.entity.com_data_item_type",
					"insert",
					{},
					function(ret){
						if(ret.get("retcode")=="1"){
							HKBDP_HKFrame_Common_CommonLog_LogControl.saveLog(
								"insert",
								"元数据分类管理",
								"新增了一条元数据分类："+formData.name,
								"com_data_item_type",
								formData.id,
								"成功"
							);
							// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
							MSG.tip(
								ret.get("retmsg")
							);
							// 刷新当前框架 
							TOPBAR.refresh();
						}else{
							HKBDP_HKFrame_Common_CommonLog_LogControl.saveLog(
								"insert",
								"元数据分类管理",
								"新增了一条元数据分类："+formData.name,
								"com_data_item_type",
								formData.id,
								"失败"
							);
							// 调用该构件弹出错误信息提示框 
							MSG.error(
								ret.get("retmsg")
							);
						}
					}
				);
			}else{
				// 调用该构件弹出警告信息提示框 
				MSG.alert(
					"排序号只能为非负整数"
				);
			}
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请检查表单输入项！"
			);
		}

		return;
	}
,
	//作者：wangx
	//创建时间：2025-06-23 11:43:39
	//描述：
	saveItemType:function(){
		// 得到表单的值 
		saveType = FORM.getFormValue(
			"saveType"
		);
		if(saveType =='update'){
			HKBDP_HKResCatalog_MetaDataManage_metaDataTypeManage.update();
		}else if(saveType =='add'){
			HKBDP_HKResCatalog_MetaDataManage_metaDataTypeManage.save();
		}else{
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
			// 重置表单 
			FORM.reset(
				"formQpo0"
			);
			// 设置表单中所有表单项的值 
			FORM.setFormValues(
				"formQpo0",
				treeData
			);
			// 顶部工具条按钮取消操作 
			TOPBAR.cancel();
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-01-29 14:49:55
	//描述：
	update:function(){
		// 验证id为formId的表单的输入是否合法 
		isValid = FORM.valid(
			"formQpo0"
		);
		if(isValid){
			// 根据传入的表单名，取得该表单所有的值 
			formData = FORM.getFormDataMapping(
				"formQpo0"
			);
			if(formData.sequence==null || formData.sequence ==""){
			formData.sequence=1;
			}
			if(formData.id!=null&&formData!=""){
				if(formData.sequence==0||/^\+?[1-9][0-9]*$/.test(formData.sequence) ){
					HKBDP_HKFrame_Common_CommonPage_CommonUtils.saveFormData(
						formData,
						"com.sunsheen.hkbp.rs.inner.common.entity.com_data_item_type",
						"update",
						{},
						function(ret){
							if(ret.get("retcode")=="1"){
								HKBDP_HKFrame_Common_CommonLog_LogControl.saveLog(
									"update",
									"元数据分类管理",
									"修改了一条元数据分类："+formData.name,
									"com_data_item_type",
									formData.id,
									"成功"
								);
								// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
								MSG.tip(
									ret.get("retmsg")
								);
								HKBDP_HKResCatalog_MetaDataManage_metaDataTypeManage.init();
								// 顶部工具条按钮取消操作 
								TOPBAR.cancel();
							}else{
								HKBDP_HKFrame_Common_CommonLog_LogControl.saveLog(
									"update",
									"元数据分类管理",
									"修改了一条元数据分类："+formData.name,
									"com_data_item_type",
									formData.id,
									"失败"
								);
								// 调用该构件弹出错误信息提示框 
								MSG.error(
									ret.get("retmsg")
								);
							}
						}
					);
				}else{
					// 调用该构件弹出警告信息提示框 
					MSG.alert(
						"排序号只能为非负整数"
					);
				}
			}else{
				// 调用该构件弹出警告信息提示框 
				MSG.alert(
					"请选择需要修改的节点！"
				);
			}
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请检查表单输入项！"
			);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-06-27 17:50:00
	//描述：
	updatebefore:function(){
		// 得到表单的值 
		id = FORM.getFormValue(
			"id"
		);
		if(id!=null && id !=""){
			// 禁用和启用表单项 
			FORM.setFieldDisabled(
				"code",
				false
			);
			// 禁用和启用表单项 
			FORM.setFieldDisabled(
				"name",
				false
			);
			// 禁用和启用表单项 
			FORM.setFieldDisabled(
				"sequence",
				false
			);
			// 禁用和启用表单项 
			FORM.setFieldDisabled(
				"memo",
				false
			);
			// 设置表单的值（带有表单验证） 
			FORM.setFormValue(
				"saveType",
				"update"
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择指标项进行修改！",
				function(){
					// 顶部工具条按钮取消操作 
					TOPBAR.cancel();
				}
			);
		}

		return;
	}
,
}
