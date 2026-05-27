$import("ui/jfui/ext/uuid.js");
$import("HKBDP/HKFrame/Common/CommonPage/HKBDP_HKFrame_Common_CommonPage_CommonUtils.js");
$import("HKBDP/HKFrame/Common/CommonLog/HKBDP_HKFrame_Common_CommonLog_LogControl.js");
var HKBDP_HKResCatalog_ResCatalogManage_topType = {
	//作者：admin
	//创建时间：2016-05-05 16:07:26
	//描述：
	add:function(){
		// 验证id为formId的表单的输入是否合法 
		isValid = FORM.valid(
			"form2IcV"
		);
		if(isValid){
			// 根据传入的表单名，取得该表单所有的值 
			formData = FORM.getFormDataMapping(
				"form2IcV"
			);
			// 新增JSON键值对 
			formData = JSONUTIL.put(
				formData,
				"id",
				formData.code
			);
			// 调用sql语句返回Map 
			SERVER.getMap(
				{
					sqlid:"ComRescatalogType.isExist",
					data:formData,
					callBack:function(map){
						// 调用该构件将传入的Map对象转换成Json 
						json = BASE.convertMapToJson(
							map
						);
						if(json.con<1){
							HKBDP_HKFrame_Common_CommonPage_CommonUtils.saveFormData(
								formData,
								"com.sunsheen.hkbp.rs.inner.common.entity.com_rescatalog_type",
								"insert",
								{},
								function(ret){
									if(ret.get("retcode")==1){
										// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
										MSG.tip(
											ret.get("retmsg")
										);
										// 重置表单 
										FORM.reset(
											"form2IcV"
										);
										// 顶部工具条按钮取消操作 
										TOPBAR.cancel();
										// 重新加载表格的数据 
										GRID.reload(
											"Gridb1iQ"
										);
										HKBDP_HKFrame_Common_CommonLog_LogControl.saveLog(
											"add",
											TOPWIN.$$('mainPanel').activeTab.title,
											"新增资源分类类别"+formData.text,
											"com_rescatalog_type",
											formData.id,
											"成功"
										);
									}else{
										// 调用该构件弹出错误信息提示框 
										MSG.error(
											ret.get("retmsg")
										);
										HKBDP_HKFrame_Common_CommonLog_LogControl.saveLog(
											"add",
											TOPWIN.$$('mainPanel').activeTab.title,
											"新增资源分类类别"+formData.text,
											"com_rescatalog_type",
											formData.id,
											"失败"
										);
									}
								}
							);
						}else{
							// 调用该构件弹出警告信息提示框 
							MSG.alert(
								"当前输入代码已存在！"
							);
						}
						//节点 Name[结束] Type[End] External属性为空
					}
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请检查表单项！"
			);
		}

		return;
	}
,
	//作者：admin
	//创建时间：2016-05-05 16:07:36
	//描述：
	addBefore:function(){
		// 重置表单 
		FORM.reset(
			"form2IcV"
		);
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"grade",
			"1"
		);
		// 设置表单中所有表单项都启用或禁用 
		FORM.setDisabled(
			"form2IcV",
			false
		);
		// 随机生成指定长度的随机字符串（16进制） 
		uuid = STRINGUTIL.uuid(
			"32",
			"16"
		);
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"code",
			uuid
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-08-11 17:04:07
	//描述：
	changeCode:function(){
		// 得到表单的值 
		code = FORM.getFormValue(
			"code"
		);
		// 调用sql语句返回Map 
		SERVER.getList(
			{
				sqlid:"ResTypeControls.topResTypeList",
				data:{},
				callBack:function(datas){
					var valid=1;
					for(var i = 0 ; i < datas.length ; i++){
					if(datas[i].get("code") == code){
					valid=2;
					}
					}
					if(valid=="1"){
					}else{
						// 调用该构件弹出警告信息提示框 
						MSG.alert(
							"不能重复添加相同代码！"
						);
						// 设置表单的值（带有表单验证） 
						FORM.setFormValue(
							"code",
							""
						);
					}
				}
			}
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-01-29 14:27:39
	//描述：
	del:function(){
		// 根据传入的表单名，取得该表单所有的值 
		formData = FORM.getFormDataMapping(
			"form2IcV"
		);
		if(formData){
			// 调用sql语句返回Map 
			SERVER.getMap(
				{
					sqlid:"ComCataTypeRel.hasChild",
					data:formData,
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
											formData,
											"com.sunsheen.hkbp.rs.inner.common.entity.com_rescatalog_type",
											"del",
											{},
											function(ret){
												if(ret.get("retcode")==1){
													// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
													MSG.tip(
														ret.get("retmsg")
													);
													// 重置表单 
													FORM.reset(
														"form2IcV"
													);
													// 顶部工具条按钮取消操作 
													TOPBAR.cancel();
													// 重新加载表格的数据 
													GRID.reload(
														"Gridb1iQ"
													);
													HKBDP_HKFrame_Common_CommonLog_LogControl.saveLog(
														"del",
														TOPWIN.$$('mainPanel').activeTab.title,
														"删除资源分类类别"+formData.text,
														"com_rescatalog_type",
														formData.id,
														"成功"
													);
												}else{
													// 调用该构件弹出错误信息提示框 
													MSG.error(
														ret.get("retmsg")
													);
													HKBDP_HKFrame_Common_CommonLog_LogControl.saveLog(
														"del",
														TOPWIN.$$('mainPanel').activeTab.title,
														"删除资源分类类别"+formData.text,
														"com_rescatalog_type",
														formData.id,
														"失败"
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
								"该节点存在子节点或者存在关联数据，不能删除！"
							);
						}
					}
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请先选择需要删除的数据！"
			);
		}

		return;
	}
,
	//作者：admin
	//创建时间：2016-05-23 10:30:40
	//描述：
	init:function(){
		// 设置表单中所有表单项都启用或禁用 
		FORM.setDisabled(
			"form2IcV",
			true
		);

		return;
	}
,
	//作者：admin
	//创建时间：2016-05-05 15:53:40
	//描述：
	rowClick:function(){
		// 得到当前行选中的数据 
		gridData = GRID.getCurrentRowData(
			"Gridb1iQ"
		);
		// 设置表单中所有表单项的值 
		FORM.setFormValues(
			"form2IcV",
			gridData
		);

		return;
	}
,
	//作者：admin
	//创建时间：2016-05-05 16:07:26
	//描述：
	update:function(){
		// 验证id为formId的表单的输入是否合法 
		isValid = FORM.valid(
			"form2IcV"
		);
		if(isValid){
			// 根据传入的表单名，取得该表单所有的值 
			formData = FORM.getFormDataMapping(
				"form2IcV"
			);
			if(formData.id!=null&&formData.id!=""){
				HKBDP_HKFrame_Common_CommonPage_CommonUtils.saveFormData(
					formData,
					"com.sunsheen.hkbp.rs.inner.common.entity.com_rescatalog_type",
					"update",
					{},
					function(ret){
						if(ret.get("retcode")==1){
							// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
							MSG.tip(
								ret.get("retmsg")
							);
							// 重置表单 
							FORM.reset(
								"form2IcV"
							);
							// 顶部工具条按钮取消操作 
							TOPBAR.cancel();
							// 重新加载表格的数据 
							GRID.reload(
								"Gridb1iQ"
							);
							HKBDP_HKFrame_Common_CommonLog_LogControl.saveLog(
								"update",
								TOPWIN.$$('mainPanel').activeTab.title,
								"修改资源分类类别"+formData.text,
								"com_rescatalog_type",
								formData.id,
								"成功"
							);
						}else{
							// 调用该构件弹出错误信息提示框 
							MSG.error(
								ret.get("retmsg")
							);
							HKBDP_HKFrame_Common_CommonLog_LogControl.saveLog(
								"update",
								TOPWIN.$$('mainPanel').activeTab.title,
								"修改资源分类类别"+formData.text,
								"com_rescatalog_type",
								formData.id,
								"失败"
							);
						}
					}
				);
			}else{
				// 调用该构件弹出警告信息提示框 
				MSG.alert(
					"请选择需要修改的数据！"
				);
			}
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请检查表单项！"
			);
		}

		return;
	}
,
	//作者：admin
	//创建时间：2016-05-23 10:00:24
	//描述：
	updateBefore:function(){
		// 得到当前行选中的数据 
		gridData = GRID.getCurrentRowData(
			"Gridb1iQ"
		);
		if(gridData){
			// 设置表单中所有表单项都启用或禁用 
			FORM.setDisabled(
				"form2IcV",
				false
			);
			// 禁用和启用表单项 
			FORM.setFieldDisabled(
				"code",
				true
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择需要修改的数据！",
				function(){
					// 顶部工具条按钮取消操作 
					TOPBAR.cancel();
					//节点 Name[结束] Type[End] External属性为空
				}
			);
		}

		return;
	}
,
}
