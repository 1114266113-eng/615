$import("ui/jfui/ext/uuid.js");
$import("HKBDP/HKResCatalog/RSCommon/InnerCommon/HKBDP_HKResCatalog_RSCommon_InnerCommon_PageLogic.js");
$import("HKBDP/HKResCatalog/MetaDataManage/HKBDP_HKResCatalog_MetaDataManage_metaDataManage.js");
$import("HKBDP/HKFrame/Common/CommonPage/HKBDP_HKFrame_Common_CommonPage_CommonUtils.js");
$import("HKBDP/HKFrame/Common/CommonLog/HKBDP_HKFrame_Common_CommonLog_LogControl.js");
var HKBDP_HKResCatalog_MetaDataManage_metaDataManage = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：Administrator
	//创建时间：2016-02-02 17:50:42
	//描述：
	add:function(){
		// 验证id为formId的表单的输入是否合法 
		isValid = FORM.valid(
			"formItem"
		);
		if(isValid){
			// 得到表单的值 
			name_item = FORM.getFormValue(
				"name_item"
			);
			// 得到表单的值 
			name = FORM.getFormValue(
				"name"
			);
			// 得到表单的值 
			data_item_type = FORM.getFormValue(
				"data_item_type"
			);
			// 得到表单的值 
			name_en = FORM.getFormValue(
				"name_en"
			);
			if(/^[a-zA-Z\d_]+$/.test(name_item)){
				// 调用服务器组件方法 
				SERVER.call(
					{
						component:"com.sunsheen.rs.cataloginternet.Mysqlremovekey",
						method:"checkkey",
						data:{comdataitemid:name_item},
						callBack:function(checkmap){
							if(checkmap.get("retcode")=="1"){
								if(checkmap.get("ret")=="2"){
									// 调用该构件弹出警告信息提示框 
									MSG.alert(
										"字段名首字母不能为下划线或者数字，长度不能大于30个字符,首字母前三位不能为sys"
									);
								}else{
									// 调用sql语句返回Map 
									SERVER.getMap(
										{
											sqlid:"ComDataItem.selectNameCount",
											data:{id:name_item,name:name,data_item_type:data_item_type,name_en:name_en},
											callBack:function(map){
												// 调用该构件将传入的Map对象转换成Json 
												conJson = BASE.convertMapToJson(
													map
												);
												if(conJson.con==0){
													if(conJson.con2==0){
														// 根据传入的表单名，取得该表单所有的值 
														formData = FORM.getFormDataMapping(
															"formItem"
														);
														validFlag = HKBDP_HKResCatalog_RSCommon_InnerCommon_PageLogic.itemFormValid(
															formData
														);
														if(validFlag == 3){
															HKBDP_HKFrame_Common_CommonPage_CommonUtils.saveFormData(
																formData,
																"com.sunsheen.hkbp.rs.inner.common.entity.com_data_item",
																"insert",
																{},
																function(ret){
																	if(ret.get("retcode")=="1"){
																		HKBDP_HKFrame_Common_CommonLog_LogControl.saveLog(
																			"insert",
																			"元数据管理",
																			"新增了一条元数据："+formData.name_item+"["+formData.name+"]",
																			"com_data_item",
																			formData.comdataitemid,
																			"成功"
																		);
																		// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
																		MSG.tip(
																			ret.get("retmsg")
																		);
																		// 重新加载表格的数据 
																		GRID.reload(
																			"GridItem"
																		);
																		// 重置表单 
																		FORM.reset(
																			"formItem"
																		);
																		// 顶部工具条按钮取消操作 
																		TOPBAR.cancel();
																		HKBDP_HKResCatalog_MetaDataManage_metaDataManage.init();
																	}else{
																		HKBDP_HKFrame_Common_CommonLog_LogControl.saveLog(
																			"insert",
																			"元数据管理",
																			"新增了一条元数据："+formData.name_item+"["+formData.name+"]",
																			"com_data_item",
																			formData.comdataitemid,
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
													}else{
														// 调用该构件弹出确认信息提示框 
														MSG.confirm(
															"存在相似元数据中文名，是否取消新增？",
															function(isAdd){
																if(isAdd=='yes'){
																	// 通过参数加载表格的数据 
																	GRID.reloadWithData(
																		"GridItem",
																		{name:name}
																	);
																}else{
																	validFlag = HKBDP_HKResCatalog_RSCommon_InnerCommon_PageLogic.itemFormValid(
																		formData
																	);
																	if(validFlag == 3){
																		HKBDP_HKFrame_Common_CommonPage_CommonUtils.saveFormData(
																			formData,
																			"com.sunsheen.hkbp.rs.inner.common.entity.com_data_item",
																			"insert",
																			{},
																			function(ret){
																				if(ret.get("retcode")=="1"){
																					HKBDP_HKFrame_Common_CommonLog_LogControl.saveLog(
																						"insert",
																						"元数据管理",
																						"新增了一条元数据："+formData.name_item+"["+formData.name+"]",
																						"com_data_item",
																						formData.comdataitemid,
																						"成功"
																					);
																					// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
																					MSG.tip(
																						ret.get("retmsg")
																					);
																					// 重新加载表格的数据 
																					GRID.reload(
																						"GridItem"
																					);
																					// 重置表单 
																					FORM.reset(
																						"formItem"
																					);
																					// 顶部工具条按钮取消操作 
																					TOPBAR.cancel();
																					HKBDP_HKResCatalog_MetaDataManage_metaDataManage.init();
																				}else{
																					HKBDP_HKFrame_Common_CommonLog_LogControl.saveLog(
																						"insert",
																						"元数据管理",
																						"新增了一条元数据："+formData.name_item+"["+formData.name+"]",
																						"com_data_item",
																						formData.comdataitemid,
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
																//节点 Name[结束] Type[End] External属性为空
															}
														);
													}
												}else{
													// 调用该构件弹出警告信息提示框 
													MSG.alert(
														"同一分类下不同元数据的字段名、英文名、中文名不能同时相等。"
													);
												}
												//节点 Name[结束] Type[End] External属性为空
											}
										}
									);
								}
							}else{
								// 调用该构件弹出警告信息提示框 
								MSG.alert(
									"字段名不能有关键字:"+name_item
								);
							}
							//节点 Name[结束] Type[End] External属性为空
						}
					}
				);
			}else{
				// 调用该构件弹出警告信息提示框 
				MSG.alert(
					"字段名：只能包含英文、数字、下划线"
				);
			}
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请检查表单数据！"
			);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-02-02 17:53:29
	//描述：
	addBefore:function(){
		// 设置表单中所有表单项的值 
		FORM.setFormValues(
			"formItem",
			{}
		);
		// 设置表单中所有表单项都启用或禁用 
		FORM.setDisabled(
			"formItem",
			false
		);
		// 禁用和启用表单项 
		FORM.setFieldDisabled(
			"name_item",
			false
		);
		// 重置表单 
		FORM.reset(
			"formItem"
		);
		// 随机生成指定长度的随机字符串（16进制） 
		uuid = STRINGUTIL.uuid(
			"32",
			"16"
		);
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"state",
			"20"
		);
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"comdataitemid",
			uuid
		);
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"saveType",
			"add"
		);

		return;
	}
,
	//作者：小小四代目
	//创建时间：2017-03-08 15:34:16
	//描述：
	chooseNumber:function(){
		// 得到表单的值 
		datatype = FORM.getFormValue(
			"datatype"
		);
		var types= datatype;
		if(types == 'number'||types == 'numeric'||types == 'decimal'||types=='float'){
			FORM.setFormValue("length",22);
			FORM.setFormValue("length2",0);
		}else if(types == 'date'||types == 'datetime'||types == 'timestamp'){
			FORM.setFormValue("length",0);
			FORM.setFormValue("length2","");
		}else if(types == 'varchar'){
			FORM.setFormValue("length",32);
			FORM.setFormValue("length2","");
		}else if(types == 'text'){
			FORM.setFormValue("length",4000);
			FORM.setFormValue("length2","");
		}else if(types == 'tinyint'){
			FORM.setFormValue("length",4);
			FORM.setFormValue("length2","");
		}else if(types == 'char'){
			FORM.setFormValue("length",1);
			FORM.setFormValue("length2","");
		}
		if(types=="number"||types=="numeric"){
			// 显示或隐藏表单项 
			FORM.setFieldVisible(
				"length2",
				true
			);
		}else{
			// 显示或隐藏表单项 
			FORM.setFieldVisible(
				"length2",
				false
			);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-02-02 17:09:21
	//描述：
	del:function(){
		// 得到表单的值 
		id = FORM.getFormValue(
			"comdataitemid"
		);
		// 合并两个JSON的值，覆盖目标对象中的属性 
		jso = JSONUTIL.apply(
			{},
			{id:id}
		);
		// 得到表单的值 
		name_item = FORM.getFormValue(
			"name_item"
		);
		if(name_item!=null&&name_item!=""){
			// 得到表单的值 
			state = FORM.getFormValue(
				"state"
			);
			if(state=="20"){
				// 调用sql语句返回Map 
				SERVER.getMap(
					{
						sqlid:"ComClassItemRel.selectRelCount",
						data:{id:id},
						callBack:function(map){
							// 调用该构件将传入的Map对象转换成Json 
							json = BASE.convertMapToJson(
								map
							);
							// 得到表单的值 
							name = FORM.getFormValue(
								"name"
							);
							if(parseInt(json.con)>0){
								// 调用该构件弹出确认信息提示框 
								MSG.confirm(
									"数据库存在关联数据，是否级联删除？",
									function(isDel){
										if(isDel=='yes'){
											HKBDP_HKFrame_Common_CommonPage_CommonUtils.saveMultiBean(
												[{formData:jso,sqlId:'ComDataItem.delDataItem'},{formData:jso,sqlId:'ComClassItemRel.delRel'}],
												[],
												{},
												function(ret){
													if(ret.get("retcode")=="1"){
														HKBDP_HKFrame_Common_CommonLog_LogControl.saveLog(
															"del",
															"元数据管理",
															"删除了一条元数据："+formData.name_item+"["+formData.name+"]",
															"com_data_item",
															formData.comdataitemid,
															"成功"
														);
														// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
														MSG.tip(
															ret.get("retmsg")
														);
														// 重新加载表格的数据 
														GRID.reload(
															"GridItem"
														);
														// 顶部工具条按钮取消操作 
														TOPBAR.cancel();
														// 重置表单 
														FORM.reset(
															"formItem"
														);
													}else{
														HKBDP_HKFrame_Common_CommonLog_LogControl.saveLog(
															"del",
															"元数据管理",
															"删除了一条元数据："+formData.name_item+"["+formData.name+"]",
															"com_data_item",
															formData.comdataitemid,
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
								// 调用该构件弹出确认信息提示框 
								MSG.confirm(
									"确认删除？",
									function(isDel){
										if(isDel=="yes"){
											HKBDP_HKFrame_Common_CommonPage_CommonUtils.saveFormData(
												{comdataitemid:id},
												"com.sunsheen.hkbp.rs.inner.common.entity.com_data_item",
												"del",
												{},
												function(ret){
													if(ret.get("retcode")=="1"){
														HKBDP_HKFrame_Common_CommonLog_LogControl.saveLog(
															"del",
															"元数据管理",
															"删除了一条元数据："+formData.name_item+"["+formData.name+"]",
															"com_data_item",
															formData.comdataitemid,
															"成功"
														);
														// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
														MSG.tip(
															ret.get("retmsg")
														);
														// 重新加载表格的数据 
														GRID.reload(
															"GridItem"
														);
														// 顶部工具条按钮取消操作 
														TOPBAR.cancel();
														// 重置表单 
														FORM.reset(
															"formItem"
														);
													}else{
														HKBDP_HKFrame_Common_CommonLog_LogControl.saveLog(
															"del",
															"元数据管理",
															"删除了一条元数据："+formData.name_item+"["+formData.name+"]",
															"com_data_item",
															formData.comdataitemid,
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
							}
						}
					}
				);
			}else{
				// 调用该构件弹出警告信息提示框 
				MSG.alert(
					"当前选择数据项已发布，不能删除！"
				);
			}
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择需要删除的数据！"
			);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-02-02 18:00:24
	//描述：
	init:function(){
		// 设置表单中所有表单项都启用或禁用 
		FORM.setDisabled(
			"formItem",
			true
		);
		// 显示或隐藏表单项 
		FORM.setFieldVisible(
			"length2",
			false
		);

		return;
	}
,
	//作者：admin
	//创建时间：2016-05-11 10:59:05
	//描述：
	publish:function(){
		// 得到表单的值 
		comdataitemid = FORM.getFormValue(
			"comdataitemid"
		);
		// 得到表单的值 
		name_item = FORM.getFormValue(
			"name_item"
		);
		if(name_item!=null&&name_item!=""){
			// 合并两个JSON的值，覆盖目标对象中的属性 
			jso = JSONUTIL.apply(
				{comdataitemid:comdataitemid},
				{}
			);
			// 得到表单的值 
			state = FORM.getFormValue(
				"state"
			);
			if(state=='20'){
				// 调用该构件弹出确认信息提示框 
				MSG.confirm(
					"确认发布？",
					function(isPublish){
						if(isPublish=="yes"){
							// 得到表单的值 
							name = FORM.getFormValue(
								"name"
							);
							HKBDP_HKFrame_Common_CommonPage_CommonUtils.saveMultiBean(
								[{formData:jso,sqlId:'ComDataItem.publish'}],
								[],
								{},
								function(ret){
									if(ret.get("retcode")=="1"){
										HKBDP_HKFrame_Common_CommonLog_LogControl.saveLog(
											"update",
											"元数据管理",
											"发布了一条元数据："+name_item+"["+name+"]",
											"com_data_item",
											comdataitemid,
											"成功"
										);
										// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
										MSG.tip(
											"发布成功"
										);
										// 重新加载表格的数据 
										GRID.reload(
											"GridItem"
										);
									}else{
										HKBDP_HKFrame_Common_CommonLog_LogControl.saveLog(
											"update",
											"元数据管理",
											"发布了一条元数据："+name_item+"["+name+"]",
											"com_data_item",
											comdataitemid,
											"失败"
										);
										// 调用该构件弹出错误信息提示框 
										MSG.error(
											"发布失败"
										);
									}
								}
							);
						}
						//节点 Name[结束] Type[End] External属性为空
					}
				);
			}else{
				// 调用该构件弹出警告信息提示框 
				MSG.alert(
					"已发布的元数据不能再次发布！"
				);
			}
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择需要发布的元数据！"
			);
		}

		return;
	}
,
	//作者：l
	//创建时间：2016-08-11 17:22:16
	//描述：
	query:function(){
		// 得到表单的值 
		name = FORM.getFormValue(
			"dataitemnamea"
		);
		// 得到表单的值 
		name_en = FORM.getFormValue(
			"comdataitemida"
		);
		// 得到表单的值 
		name_item = FORM.getFormValue(
			"name_items"
		);
		// 合并两个JSON的值，覆盖目标对象中的属性 
		json = JSONUTIL.apply(
			{name_item:name_item},
			{name:name}
		);
		// 合并两个JSON的值，覆盖目标对象中的属性 
		json = JSONUTIL.apply(
			json,
			{name_en:name_en}
		);
		// 重新加载表格的数据,重新指定url 
		GRID.reload(
			"GridItem",
			"./data/GridData.svt?sqlid=ComDataItem.comDataItemSelect",
			json
		);

		return;
	}
,
	//作者：l
	//创建时间：2016-08-11 17:31:16
	//描述：
	reset:function(){
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"statec",
			""
		);
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"dataitemnamea",
			""
		);
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"comdataitemida",
			""
		);
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"name_items",
			""
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-02-02 16:22:47
	//描述：
	rowClick:function(){
		// 得到当前行选中的数据 
		gridData = GRID.getCurrentRowData(
			"GridItem"
		);
		if(gridData.datatype.substring(0,6)=="number"){
			$$('datatype').focus();
			var other=gridData.datatype.substring(6,gridData.datatype.length);//截取后面部分
			var length2=null;
			var xx=other.split(',')[1];
			if(xx!=null && xx!=""){
			var yy=xx.split(')')[0];
			if(yy!=null && yy!=""){
			length2=parseInt(yy);
			}
			}
			gridData.datatype=gridData.datatype.substring(0,6);//赋值到表单的类型
			// 设置表单的值（带有表单验证） 
			FORM.setFormValue(
				"length2",
				length2
			);
		}
		// 设置表单中所有表单项的值 
		FORM.setFormValues(
			"formItem",
			gridData
		);
		HKBDP_HKResCatalog_MetaDataManage_metaDataManage.chooseNumber();

		return;
	}
,
	//作者：wangx
	//创建时间：2025-06-23 10:27:12
	//描述：
	saveItemData:function(){
		// 得到表单的值 
		saveType = FORM.getFormValue(
			"saveType"
		);
		if(saveType =='update'){
			HKBDP_HKResCatalog_MetaDataManage_metaDataManage.update();
		}else if(saveType =='add'){
			HKBDP_HKResCatalog_MetaDataManage_metaDataManage.add();
		}else{
		}

		return;
	}
,
	//作者：admin
	//创建时间：2016-05-11 10:21:58
	//描述：
	stateChoose:function(){
		// 得到表单的值 
		state = FORM.getFormValue(
			"statec"
		);
		// 通过参数加载表格的数据 
		GRID.reloadWithData(
			"GridItem",
			{state:state}
		);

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
			// 通过参数加载表格的数据 
			GRID.reloadWithData(
				"GridItem",
				{id:treeData.id}
			);
			// 设置表单的值（带有表单验证） 
			FORM.setFormValue(
				"data_item_type",
				treeData.id
			);
			// 设置表单的值（带有表单验证） 
			FORM.setFormValue(
				"data_item_type2",
				treeData.text
			);
		}

		return;
	}
,
	//作者：admin
	//创建时间：2016-05-11 10:59:05
	//描述：
	unpublish:function(){
		// 得到表单的值 
		comdataitemid = FORM.getFormValue(
			"comdataitemid"
		);
		// 得到表单的值 
		name_item = FORM.getFormValue(
			"name_item"
		);
		if(name_item!=null&&name_item!=""){
			// 合并两个JSON的值，覆盖目标对象中的属性 
			jso = JSONUTIL.apply(
				{comdataitemid:comdataitemid},
				{}
			);
			// 得到表单的值 
			state = FORM.getFormValue(
				"state"
			);
			if(state=='20'){
				// 调用该构件弹出警告信息提示框 
				MSG.alert(
					"待发布的元数据不能取消发布！"
				);
			}else{
				// 调用该构件弹出确认信息提示框 
				MSG.confirm(
					"确认退回？",
					function(isPublish){
						if(isPublish=="yes"){
							// 得到表单的值 
							name = FORM.getFormValue(
								"name"
							);
							HKBDP_HKFrame_Common_CommonPage_CommonUtils.saveMultiBean(
								[{formData:jso,sqlId:'ComDataItem.unpublish'}],
								[],
								{},
								function(ret){
									if(ret.get("retcode")=="1"){
										HKBDP_HKFrame_Common_CommonLog_LogControl.saveLog(
											"update",
											"元数据管理",
											"退回了一条元数据："+name_item,
											"com_data_item",
											comdataitemid,
											"成功"
										);
										// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
										MSG.tip(
											"取消发布成功"
										);
										// 重新加载表格的数据 
										GRID.reload(
											"GridItem"
										);
									}else{
										HKBDP_HKFrame_Common_CommonLog_LogControl.saveLog(
											"update",
											"元数据管理",
											"退回了一条元数据："+name_item,
											"com_data_item",
											comdataitemid,
											"失败"
										);
										// 调用该构件弹出错误信息提示框 
										MSG.error(
											"取消发布失败"
										);
									}
								}
							);
						}
						//节点 Name[结束] Type[End] External属性为空
					}
				);
			}
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择需要退回的元数据！"
			);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-02-02 16:31:07
	//描述：
	update:function(){
		var validFlag;
		// 验证id为formId的表单的输入是否合法 
		isValid = FORM.valid(
			"formItem"
		);
		if(isValid){
			// 根据传入的表单名，取得该表单所有的值 
			formData = FORM.getFormDataMapping(
				"formItem"
			);
			if(formData.name_item!=null&&formData.name_item!=""){
				validFlag = HKBDP_HKResCatalog_RSCommon_InnerCommon_PageLogic.itemFormValid(
					formData
				);
				if(validFlag == 3){
					HKBDP_HKFrame_Common_CommonPage_CommonUtils.saveFormData(
						formData,
						"com.sunsheen.hkbp.rs.inner.common.entity.com_data_item",
						"update",
						{},
						function(ret){
							if(ret.get("retcode")=="1"){
								HKBDP_HKFrame_Common_CommonLog_LogControl.saveLog(
									"update",
									"元数据管理",
									"修改了一条元数据："+formData.name_item+"["+formData.name+"]",
									"com_data_item",
									formData.comdataitemid,
									"成功"
								);
								// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
								MSG.tip(
									ret.get("retmsg")
								);
								// 重新加载表格的数据 
								GRID.reload(
									"GridItem"
								);
								// 顶部工具条按钮取消操作 
								TOPBAR.cancel();
								HKBDP_HKResCatalog_MetaDataManage_metaDataManage.init();
							}else{
								HKBDP_HKFrame_Common_CommonLog_LogControl.saveLog(
									"update",
									"元数据管理",
									"修改了一条元数据："+formData.name_item+"["+formData.name+"]",
									"com_data_item",
									formData.comdataitemid,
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
			}else{
				// 调用该构件弹出警告信息提示框 
				MSG.alert(
					"请先选择需要修改的数据！"
				);
			}
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请检查表单数据！"
			);
		}

		return validFlag;
	}
,
	//作者：Administrator
	//创建时间：2016-02-02 17:53:29
	//描述：
	updateBefore:function(){
		// 得到当前行选中的数据 
		gridData = GRID.getCurrentRowData(
			"GridItem"
		);
		if(gridData!==null){
			// 设置表单中所有表单项都启用或禁用 
			FORM.setDisabled(
				"formItem",
				false
			);
			// 禁用和启用表单项 
			FORM.setFieldDisabled(
				"name_item",
				true
			);
			// 得到表单的值 
			state = FORM.getFormValue(
				"state"
			);
			if(state!="20"){
				// 调用该构件弹出警告信息提示框 
				MSG.alert(
					"请选择未发布的数据！",
					function(ret){
						// 顶部工具条按钮取消操作 
						TOPBAR.cancel();
						HKBDP_HKResCatalog_MetaDataManage_metaDataManage.init();
						//节点 Name[结束] Type[End] External属性为空
					}
				);
			}else{
				// 设置表单的值（带有表单验证） 
				FORM.setFormValue(
					"saveType",
					"update"
				);
			}
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择需要修改的数据"
			);
		}

		return;
	}
,
}
