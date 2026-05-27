$import("HKBDP/HKResCatalog/ResCatalogManage/HKBDP_HKResCatalog_ResCatalogManage_restypeManage.js");
$import("HKBDP/HKFrame/Common/CommonPage/HKBDP_HKFrame_Common_CommonPage_CommonUtils.js");
$import("HKBDP/HKFrame/Common/CommonLog/HKBDP_HKFrame_Common_CommonLog_LogControl.js");
var HKBDP_HKResCatalog_ResCatalogManage_restypeManage = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：Administrator
	//创建时间：2016-01-29 11:14:00
	//描述：
	addBefore:function(){
		// 根据传入的表单名，取得该表单所有的值 
		formData = FORM.getFormDataMapping(
			"form2IcV"
		);
		// 重置表单 
		FORM.reset(
			"form2IcV"
		);
		if(formData.id!=null&&formData.id!=""){
			// 设置表单中所有表单项的值 
			FORM.setFormValues(
				"form2IcV",
				{grade:1+parseInt(formData.grade),belongtotext:formData.text,belongto:formData.id,belongtocode:formData.belongtocode}
			);
		}else{
			// 得到表单的值 
			id = FORM.getFormValue(
				"selectmqdd"
			);
			// 返回下拉框的显示值 
			text = FORM.getComboText(
				"selectmqdd"
			);
			// 得到表单的值 
			code = FORM.getFormValue(
				"grade2code"
			);
			// 设置表单中所有表单项的值 
			FORM.setFormValues(
				"form2IcV",
				{grade:2,belongto:id,belongtotext:text}
			);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-01-29 14:27:39
	//描述：
	del:function(){
		var selectCode = "";
		var jso = "";

		// 根据传入的表单名，取得该表单所有的值 
		formData = FORM.getFormDataMapping(
			"form2IcV"
		);
		if(formData){
			// 调用sql语句返回Map 
			SERVER.getMap(
				{
					sqlid:"ComCataTypeRel.hasChild",
					data:{id:formData.id},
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
										// 得到表单的值 
										selectCode = FORM.getFormValue(
											"selectmqdd"
										);
										if(selectCode=="D"){
											// 调用服务器组件方法 
											SERVER.call(
												{
													component:"com.sunsheen.hkbp.rs.rescatalogmanage.common.HdfsCatalogOperate",
													method:"delHdfsCatalog",
													data:formData,
													callBack:function(ret){
														// 调用该构件将传入的Map对象转换成Json 
														jso = BASE.convertMapToJson(
															ret
														);
														if(jso.retcode==1){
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
																		HKBDP_HKFrame_Common_CommonLog_LogControl.saveLog(
																			"del",
																			TOPWIN.$$('mainPanel').activeTab.title,
																			"删除资源目录类型"+formData.text,
																			"com_rescatalog_type",
																			formData.id,
																			"成功"
																		);
																		HKBDP_HKResCatalog_ResCatalogManage_restypeManage.reload();
																		// 顶部工具条按钮取消操作 
																		TOPBAR.cancel();
																	}else{
																		// 调用该构件弹出错误信息提示框 
																		MSG.error(
																			ret.get("retmsg")
																		);
																		HKBDP_HKFrame_Common_CommonLog_LogControl.saveLog(
																			"del",
																			TOPWIN.$$('mainPanel').activeTab.title,
																			"删除资源目录类型"+formData.text,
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
																"删除失败！"
															);
														}
													}
												}
											);
										}else{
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
														HKBDP_HKFrame_Common_CommonLog_LogControl.saveLog(
															"del",
															TOPWIN.$$('mainPanel').activeTab.title,
															"删除资源目录类型"+formData.text,
															"com_rescatalog_type",
															formData.id,
															"成功"
														);
														HKBDP_HKResCatalog_ResCatalogManage_restypeManage.reload();
														// 顶部工具条按钮取消操作 
														TOPBAR.cancel();
													}else{
														// 调用该构件弹出错误信息提示框 
														MSG.error(
															ret.get("retmsg")
														);
														HKBDP_HKFrame_Common_CommonLog_LogControl.saveLog(
															"del",
															TOPWIN.$$('mainPanel').activeTab.title,
															"删除资源目录类型"+formData.text,
															"com_rescatalog_type",
															formData.id,
															"失败"
														);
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
	//作者：Administrator
	//创建时间：2016-08-17 16:26:23
	//描述：
	onready:function(){
		// 显示或隐藏表单项 
		FORM.setFieldVisible(
			"grade2code",
			false
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-01-29 11:26:02
	//描述：
	reload:function(){
		// 得到表单的值 
		catalog = FORM.getFormValue(
			"selectmqdd"
		);
		// 重置表单 
		FORM.reset(
			"form2IcV"
		);
		// 顶部工具条按钮取消操作 
		TOPBAR.cancel();
		// 重新指定数据源并加载树 
		TREE.reload(
			"treeS071",
			"./data/TreeData.svt?sqlid=Rscommon.getResTypeByRoot&type="+catalog
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-01-29 11:26:02
	//描述：
	reloadchilsList:function(){
		// 得到表单的值 
		catalog = FORM.getFormValue(
			"selectmqdd"
		);
		// 重置表单 
		FORM.reset(
			"form2IcV"
		);
		// 顶部工具条按钮取消操作 
		TOPBAR.cancel();
		// 重新指定数据源并加载树 
		TREE.reload(
			"treeS071",
			"./data/TreeData.svt?sqlid=Rscommon.getResTypeByRoot&type="+catalog
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2015-04-30 09:55:55
	//描述：
	rowClick:function(node){
		var treeData = 0;

		if(node.attributes.data!=undefined){
			treeData = node.attributes.data;
			// 重置表单 
			FORM.reset(
				"form2IcV"
			);
			// 设置表单中所有表单项的值 
			FORM.setFormValues(
				"form2IcV",
				treeData
			);
			// 设置表单的值（带有表单验证） 
			FORM.setFormValue(
				"belongtocode",
				treeData.code
			);
			// 顶部工具条按钮取消操作 
			TOPBAR.cancel();
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-01-29 14:00:15
	//描述：
	save:function(){
		var selectCode = "";
		var jso = "";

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
							// 得到表单的值 
							selectCode = FORM.getFormValue(
								"selectmqdd"
							);
							if(selectCode=="D"){
								// 调用服务器组件方法 
								SERVER.call(
									{
										component:"com.sunsheen.hkbp.rs.rescatalogmanage.common.HdfsCatalogOperate",
										method:"createHdfsCatalog",
										data:formData,
										callBack:function(ret){
											// 调用该构件将传入的Map对象转换成Json 
											jso = BASE.convertMapToJson(
												ret
											);
											if(jso.retcode==1){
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
															HKBDP_HKFrame_Common_CommonLog_LogControl.saveLog(
																"add",
																TOPWIN.$$('mainPanel').activeTab.title,
																"新增资源目录类型"+formData.text,
																"com_rescatalog_type",
																formData.id,
																"成功"
															);
															HKBDP_HKResCatalog_ResCatalogManage_restypeManage.reload();
															// 顶部工具条按钮取消操作 
															TOPBAR.cancel();
														}else{
															// 调用该构件弹出错误信息提示框 
															MSG.error(
																ret.get("retmsg")
															);
															HKBDP_HKFrame_Common_CommonLog_LogControl.saveLog(
																"add",
																TOPWIN.$$('mainPanel').activeTab.title,
																"新增资源目录类型"+formData.text,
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
													"创建失败！"
												);
											}
										}
									}
								);
							}else{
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
											HKBDP_HKFrame_Common_CommonLog_LogControl.saveLog(
												"add",
												TOPWIN.$$('mainPanel').activeTab.title,
												"新增资源目录类型"+formData.text,
												"com_rescatalog_type",
												formData.id,
												"成功"
											);
											HKBDP_HKResCatalog_ResCatalogManage_restypeManage.reload();
											// 顶部工具条按钮取消操作 
											TOPBAR.cancel();
										}else{
											// 调用该构件弹出错误信息提示框 
											MSG.error(
												ret.get("retmsg")
											);
											HKBDP_HKFrame_Common_CommonLog_LogControl.saveLog(
												"add",
												TOPWIN.$$('mainPanel').activeTab.title,
												"新增资源目录类型"+formData.text,
												"com_rescatalog_type",
												formData.id,
												"失败"
											);
										}
									}
								);
							}
						}else{
							// 调用该构件弹出警告信息提示框 
							MSG.alert(
								"该目录下已存在同名资源！"
							);
						}
					}
				}
			);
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
	//创建时间：2025-06-23 11:53:52
	//描述：
	saveCatalogType:function(){
		// 得到表单的值 
		saveType = FORM.getFormValue(
			"saveType"
		);
		if(saveType =='update'){
			HKBDP_HKResCatalog_ResCatalogManage_restypeManage.update();
		}else if(saveType =='add'){
			HKBDP_HKResCatalog_ResCatalogManage_restypeManage.save();
		}else{
		}

		return;
	}
,
	//作者：admin
	//创建时间：2016-05-05 16:08:56
	//描述：
	showType:function(){
		// 打开一个浮动的子窗口,传递JSON 
		DIALOG.show(
			{
				url:"HKBDP/HKResCatalog/ResCatalogManage/topResTypeManage.xhtml",
				window:window,
				width:900,
				height:600,
				iconCls:"\"\"",
				title:"资源目录类别管理",
				data:{},
				maximizable:1,
				minimizable:1,
				callBack:function(ret1){
					// 刷新当前框架 
					TOPBAR.refresh();
				}
			}
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-01-29 14:49:55
	//描述：
	update:function(){
		var selectCode = "";
		var jso = "";

		// 验证id为formId的表单的输入是否合法 
		isValid = FORM.valid(
			"form2IcV"
		);
		if(isValid){
			// 根据传入的表单名，取得该表单所有的值 
			formData = FORM.getFormDataMapping(
				"form2IcV"
			);
			if(formData.id!=null&&formData!=""){
				// 得到表单的值 
				selectCode = FORM.getFormValue(
					"selectmqdd"
				);
				if(selectCode=="D"){
					// 调用服务器组件方法 
					SERVER.call(
						{
							component:"com.sunsheen.hkbp.rs.rescatalogmanage.common.HdfsCatalogOperate",
							method:"renameHdfsCatalog",
							data:formData,
							callBack:function(ret){
								// 调用该构件将传入的Map对象转换成Json 
								jso = BASE.convertMapToJson(
									ret
								);
								if(jso.retcode==1){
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
												HKBDP_HKFrame_Common_CommonLog_LogControl.saveLog(
													"update",
													TOPWIN.$$('mainPanel').activeTab.title,
													"修改资源目录类型"+formData.text,
													"com_rescatalog_type",
													formData.id,
													"成功"
												);
												HKBDP_HKResCatalog_ResCatalogManage_restypeManage.reload();
												// 顶部工具条按钮取消操作 
												TOPBAR.cancel();
											}else{
												// 调用该构件弹出错误信息提示框 
												MSG.error(
													ret.get("retmsg")
												);
												HKBDP_HKFrame_Common_CommonLog_LogControl.saveLog(
													"update",
													TOPWIN.$$('mainPanel').activeTab.title,
													"修改资源目录类型"+formData.text,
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
										"修改失败！"
									);
								}
								//节点 Name[结束] Type[End] External属性为空
							}
						}
					);
					//节点 Name[自定义] Type[Custom] External属性为空
				}else{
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
								HKBDP_HKFrame_Common_CommonLog_LogControl.saveLog(
									"update",
									TOPWIN.$$('mainPanel').activeTab.title,
									"修改资源目录类型"+formData.text,
									"com_rescatalog_type",
									formData.id,
									"成功"
								);
								HKBDP_HKResCatalog_ResCatalogManage_restypeManage.reload();
								// 顶部工具条按钮取消操作 
								TOPBAR.cancel();
							}else{
								// 调用该构件弹出错误信息提示框 
								MSG.error(
									ret.get("retmsg")
								);
								HKBDP_HKFrame_Common_CommonLog_LogControl.saveLog(
									"update",
									TOPWIN.$$('mainPanel').activeTab.title,
									"修改资源目录类型"+formData.text,
									"com_rescatalog_type",
									formData.id,
									"失败"
								);
							}
						}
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
	//作者：admin
	//创建时间：2016-06-22 17:37:37
	//描述：
	updatebefore:function(){
		// 根据传入的表单名，取得该表单所有的值 
		formData = FORM.getFormDataMapping(
			"form2IcV"
		);
		if(formData.id!=null&&formData.id!=""){
			// 设置表单的值（带有表单验证） 
			FORM.setFormValue(
				"saveType",
				"update"
			);
			// 禁用和启用表单项 
			FORM.setFieldDisabled(
				"memo",
				false
			);
			// 禁用和启用表单项 
			FORM.setFieldDisabled(
				"text",
				false
			);
			// 禁用和启用表单项 
			FORM.setFieldDisabled(
				"sequence",
				false
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择需要修改的节点！",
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
