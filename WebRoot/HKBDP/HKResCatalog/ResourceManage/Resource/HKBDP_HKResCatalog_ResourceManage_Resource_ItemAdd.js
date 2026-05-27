$import("ui/jfui/ext/uuid.js");
$import("HKBDP/HKResCatalog/RSCommon/InnerCommon/HKBDP_HKResCatalog_RSCommon_InnerCommon_PageLogic.js");
$import("HKBDP/HKFrame/Common/CommonPage/HKBDP_HKFrame_Common_CommonPage_CommonUtils.js");
$import("HKBDP/HKFrame/Common/CommonPage/HKBDP_HKFrame_Common_CommonPage_CommBack.js");
var HKBDP_HKResCatalog_ResourceManage_Resource_ItemAdd = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：Administrator
	//创建时间：2016-05-04 09:25:58
	//描述：
	onready:function(){
		// 在子窗口中获取父窗口传入的参数 
		jso = DIALOG.getParameter();
		if(jso.mode=='update'){
			// 禁用和启用表单项 
			FORM.setFieldDisabled(
				"comdataitemid",
				true
			);
			// 清空原combo的数据，重新加载url，重载下拉列表数据 
			COMBO.reload(
				"sharescopeid",
				"./data/GridData.svt?sqlid=SelectCatalog.shareRang",
				{}
			);
			// 清空原combo的数据，重新加载url，重载下拉列表数据 
			COMBO.reload(
				"sharewayid",
				"./data/GridData.svt?sqlid=SelectCatalog.sharewaySelect",
				{}
			);
			// 设置表单中所有表单项的值 
			FORM.setFormValues(
				"formt93G",
				jso
			);
		}else{
			// 设置表单的值（带有表单验证） 
			FORM.setFormValue(
				"mode",
				jso.mode
			);
			// 随机生成指定长度的随机字符串（16进制） 
			uuid = STRINGUTIL.uuid(
				"32",
				"16"
			);
			// 设置表单的值（带有表单验证） 
			FORM.setFormValue(
				"comdataitemid",
				uuid
			);
		}

		return;
	}
,
	//作者：admin
	//创建时间：2016-05-08 15:39:53
	//描述：
	rang:function(){
		// 在子窗口中获取父窗口传入的参数 
		jso = DIALOG.getParameter();
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"sharescopeid",
			jso.sharescopeid
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-05-03 17:39:45
	//描述：
	reset:function(){
		// 重置表单 
		FORM.reset(
			"formt93G"
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-05-03 17:39:35
	//描述：
	save:function(){
		// 验证id为formId的表单的输入是否合法 
		valid = FORM.valid(
			"formt93G"
		);
		if(valid){
			// 在子窗口中获取父窗口传入的参数 
			paData = DIALOG.getParameter();
			// 根据传入的表单名，取得该表单所有的值 
			data = FORM.getFormDataMapping(
				"formt93G"
			);
			if(/^[a-zA-Z\d_]+$/.test(data.name_item)){
				// 调用服务器组件方法 
				SERVER.call(
					{
						component:"com.sunsheen.rs.cataloginternet.Mysqlremovekey",
						method:"checkkey",
						data:{comdataitemid:data.name_item},
						callBack:function(checkmap){
							if(checkmap.get("retcode")=="1"){
								if(checkmap.get("ret")=="2"){
									// 调用该构件弹出警告信息提示框 
									MSG.alert(
										"英文数据项首字母不能为下划线或者数字，长度不能大于30个字符,首字母前三位不能为sys"
									);
								}else{
									// 根据传入的表单名，取得该表单所有的值 
									datas = FORM.getFormDataMapping(
										"formt93G"
									);
									validFlag = HKBDP_HKResCatalog_RSCommon_InnerCommon_PageLogic.itemFormValid(
										datas
									);
									if(validFlag == 3){
										// 新增JSON键值对 
										datas = JSONUTIL.put(
											datas,
											"rescataid",
											paData.rescataid
										);
										// 新增JSON键值对 
										formData = JSONUTIL.put(
											datas,
											"dataitemid",
											datas.comdataitemid
										);
										if(formData.mode=='update'){
											HKBDP_HKFrame_Common_CommonPage_CommonUtils.saveMultiBean(
												[{formData:formData,sqlId:'ComDataItem.updateTempItemById'},{formData:formData,sqlId:'ComClassItemRel.updateItemById'}],
												[],
												{},
												function(ret1){
													// 关闭对话框 
													DIALOG.close();
													HKBDP_HKFrame_Common_CommonPage_CommBack.commBack(
														ret1,
														[],
														["formt93G"],
														false
													);
												}
											);
										}else{
											// 调用sql语句返回Map 
											SERVER.getMap(
												{
													sqlid:"ComDataItem.queryConByNameItem",
													data:{id:datas.name_item},
													callBack:function(map){
														// 调用该构件将传入的Map对象转换成Json 
														json = BASE.convertMapToJson(
															map
														);
														if(json.con<1){
															HKBDP_HKFrame_Common_CommonPage_CommonUtils.saveMultiBean(
																[{formData:formData,beanName:'com.sunsheen.hkbp.rs.inner.common.entity.com_data_item',mode:'insert'},{formData:formData,beanName:'com.sunsheen.hkbp.rs.inner.common.entity.com_class_item_rel',mode:'insert'}],
																[],
																{},
																function(ret1){
																	// 关闭对话框 
																	DIALOG.close();
																	HKBDP_HKFrame_Common_CommonPage_CommBack.commBack(
																		ret1,
																		[],
																		["formt93G"],
																		false
																	);
																}
															);
														}else{
															// 调用该构件弹出警告信息提示框 
															MSG.alert(
																"该元数据字段名已被使用！"
															);
														}
														//节点 Name[结束] Type[End] External属性为空
													}
												}
											);
										}
									}
								}
							}else{
								// 调用该构件弹出警告信息提示框 
								MSG.alert(
									"元数据字段名不能有关键字:"+data.name_item
								);
							}
							//节点 Name[结束] Type[End] External属性为空
						}
					}
				);
			}else{
				// 调用该构件弹出警告信息提示框 
				MSG.alert(
					"元数据字段名：只能包含英文、数字、下划线"
				);
			}
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请检查输入正确性！"
			);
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
	//创建时间：2016-05-08 15:44:18
	//描述：
	way:function(){
		// 在子窗口中获取父窗口传入的参数 
		jso = DIALOG.getParameter();
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"sharewayid",
			jso.sharewayid
		);

		return;
	}
,
}
