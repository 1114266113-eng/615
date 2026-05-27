$import("HKBDP/HKDA/AC/HKBDP_HKDA_AC_ComponentConfiguration.js");
var HKBDP_HKDA_AC_ComponentConfiguration = {
	//global variables ---------------------
	isEdit:false,
	currentNode:"",
	//end ----------------------------------

	//作者：14064
	//创建时间：2018-07-23 19:18:50
	//描述：
	add:function(){
		var isValid = "";
		var formData = "";
		var ret = "";

		// 验证id为formId的表单的输入是否合法 
		isValid = FORM.valid(
			"formComponentConiguration"
		);
		if(isValid){
			// 根据传入的表单名，取得该表单所有的值 
			formData = FORM.getFormDataMapping(
				"formComponentConiguration"
			);
			//节点 Name[自定义] Type[Custom] External属性为空
			// 调用服务器组件方法 
			SERVER.call(
				{
					component:"com.sunsheen.jfids.hkac.controller.ComponentConfiguration",
					method:"add",
					data:formData,
					callBack:function(ret){
						if(ret.code == 200){
							// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
							MSG.tip(
								ret.msg
							);
							// 重置表单 
							FORM.reset(
								"formComponentConiguration"
							);
							// 顶部工具条按钮取消操作 
							TOPBAR.cancel();
							// 重新加载树 
							TREE.reload(
								"treeAlgorithm"
							);
							isEdit = false;
							// 设置表单中所有表单项都启用或禁用 
							FORM.setDisabled(
								"formComponentConiguration",
								true
							);
						}else{
							// 调用该构件弹出警告信息提示框 
							MSG.alert(
								ret.msg
							);
						}
					}
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"表单红色必填选项未填，请检查！"
			);
		}

		return;
	}
,
	//作者：14064
	//创建时间：2018-07-24 11:47:30
	//描述：
	addBefore:function(){
		var rowData = "";

		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"saveType",
			"add"
		);
		// 得到结点所有的数据 
		rowData = TREE.getCurrentNodeDatas(
			"treeAlgorithm"
		);
		console.log(rowData)
		if(rowData != null){
			if(rowData.layer == "classfy"){
				// 设置表单中所有表单项都启用或禁用 
				FORM.setDisabled(
					"formComponentConiguration",
					false
				);
				// 禁用和启用表单项 
				FORM.setFieldDisabled(
					"classfy",
					true
				);
				isEdit = true;
			}else{
				if(rowData.layer == "algorithm"){
					// 禁用和启用表单项 
					FORM.setFieldDisabled(
						"component",
						false
					);
					// 禁用和启用表单项 
					FORM.setFieldDisabled(
						"desc",
						false
					);
					// 禁用和启用表单项 
					FORM.setFieldDisabled(
						"usecase",
						false
					);
					isEdit = true;
				}else{
					// 调用该构件弹出警告信息提示框 
					MSG.alert(
						"叶子节点不能新增数据！",
						function(){
							// 顶部工具条按钮取消操作 
							TOPBAR.cancel();
							isEdit= false;
						}
					);
				}
			}
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择一个分类或算法",
				function(){
					// 顶部工具条按钮取消操作 
					TOPBAR.cancel();
				}
			);
		}

		return;
	}
,
	//作者：14064
	//创建时间：2018-07-24 14:17:35
	//描述：
	cancel:function(){
		isEdit = false;
		// 设置表单中所有表单项都启用或禁用 
		FORM.setDisabled(
			"formComponentConiguration",
			true
		);

		return;
	}
,
	//作者：14064
	//创建时间：2018-07-23 19:19:08
	//描述：
	del:function(){
		var formData = "";
		var rowData = "";
		var ret = "";

		// 得到结点所有的数据 
		rowData = TREE.getCurrentNodeDatas(
			"treeAlgorithm"
		);
		if(rowData != null){
			if(rowData.layer != "classfy"){
				// 调用该构件弹出确认信息提示框 
				MSG.confirm(
					"您确认要删除吗？",
					function(confirm){
						if(confirm == "yes"){
							// 根据传入的表单名，取得该表单所有的值 
							formData = FORM.getFormDataMapping(
								"formComponentConiguration"
							);
							formData.updateType = rowData.layer;
							// 调用服务器组件方法 
							SERVER.call(
								{
									component:"com.sunsheen.jfids.hkac.controller.ComponentConfiguration",
									method:"del",
									data:formData,
									callBack:function(ret){
										if(ret.code == 200){
											// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
											MSG.tip(
												ret.msg
											);
											// 重置表单 
											FORM.reset(
												"formComponentConiguration"
											);
											// 重新加载树 
											TREE.reload(
												"treeAlgorithm"
											);
										}else{
											// 调用该构件弹出警告信息提示框 
											MSG.alert(
												ret.msg
											);
										}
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
					"不能删除类型，请到算法类型维护进行操作",
					function(){
					}
				);
			}
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择要删除的节点！",
				function(){
				}
			);
		}

		return;
	}
,
	//作者：14064
	//创建时间：2018-07-24 20:34:28
	//描述：
	onReady:function(){
		 $$("treeAlgorithm").root.expand(1);
		// 设置表单中所有表单项都启用或禁用 
		FORM.setDisabled(
			"formComponentConiguration",
			true
		);
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"dialog",
			"{\"url\": \"HKBDP/HKDA/DA/componentPage/gpsql/init/init.xhtml\",\"width\": 600,\"height\": 400}"
		);

		return;
	}
,
	//作者：14064
	//创建时间：2018-07-24 10:04:54
	//描述：
	rowCick:function(node,e){
		var data = "";
		var formData = "";

		// 得到结点的所有数据 
		formData = TREE.getNodeDatas(
			node
		);
		if(typeof(currentNode) == "undefined"){
			if(typeof(isEdit) != "undefined"){
				if(isEdit){
					console.log("formData",formData);
					// 调用该构件弹出确认信息提示框 
					MSG.confirm(
						"您确认退出正在进行的编辑？",
						function(confirm){
							if(confirm == "yes"){
								isEdit = false;
								// 设置表单中所有表单项都启用或禁用 
								FORM.setDisabled(
									"formComponentConiguration",
									true
								);
								// 重置表单 
								FORM.reset(
									"formComponentConiguration"
								);
								if(formData != null){
									var datas = JSON.parse(JSON.stringify(formData));
									if(formData.layer == "classfy"){
									    datas = new Object();
									    datas.classfy = formData.classfy;
									} else if(formData.layer == "algorithm"){
									    datas.algorithm = formData.id;
									}else if(formData.layer == "component"){
									    datas.algorithm = formData.belongto;
									    datas.component = formData.id;
										var arr = formData.config.params;
										var form_params = new Object();
										for(var i=0;i<arr.length;i++){
											var key=arr[i].key
											var value=arr[i].value
											form_params[key]=value
										}
										datas.type = formData.type;
										datas.desc = form_params.desc;
										datas.usecase = form_params.usecase;
										datas.class = form_params.class;
									}
									// 设置表单中所有表单项的值 
									FORM.setFormValues(
										"formComponentConiguration",
										datas
									);
								}
								currentNode = formData;
							}else{
								// 选择树的结点并将滚动条滚动到结点的位置 
								TREE.selectNode(
									"treeAlgorithm",
									currentNode.id
								);
							}
							//节点 Name[结束] Type[End] External属性为空
						}
					);
				}else{
					// 重置表单 
					FORM.reset(
						"formComponentConiguration"
					);
					if(formData != null){
						var datas = JSON.parse(JSON.stringify(formData));
						if(formData.layer == "classfy"){
						    datas = new Object();
						    datas.classfy = formData.classfy;
						} else if(formData.layer == "algorithm"){
						    datas.algorithm = formData.id;
						}else if(formData.layer == "component"){
						    datas.algorithm = formData.belongto;
						    datas.component = formData.id;
							var arr = formData.config.params;
							var form_params = new Object();
							for(var i=0;i<arr.length;i++){
								var key=arr[i].key
								var value=arr[i].value
								form_params[key]=value
							}
							datas.type = formData.type;
							datas.desc = form_params.desc;
							datas.usecase = form_params.usecase;
							datas.class = form_params.class;
						}
						// 设置表单中所有表单项的值 
						FORM.setFormValues(
							"formComponentConiguration",
							datas
						);
					}
					currentNode = formData;
				}
			}else{
				// 重置表单 
				FORM.reset(
					"formComponentConiguration"
				);
				if(formData != null){
					var datas = JSON.parse(JSON.stringify(formData));
					if(formData.layer == "classfy"){
					    datas = new Object();
					    datas.classfy = formData.classfy;
					} else if(formData.layer == "algorithm"){
					    datas.algorithm = formData.id;
					}else if(formData.layer == "component"){
					    datas.algorithm = formData.belongto;
					    datas.component = formData.id;
						var arr = formData.config.params;
						var form_params = new Object();
						for(var i=0;i<arr.length;i++){
							var key=arr[i].key
							var value=arr[i].value
							form_params[key]=value
						}
						datas.type = formData.type;
						datas.desc = form_params.desc;
						datas.usecase = form_params.usecase;
						datas.class = form_params.class;
					}
					// 设置表单中所有表单项的值 
					FORM.setFormValues(
						"formComponentConiguration",
						datas
					);
				}
				currentNode = formData;
			}
		}else{
			if(currentNode == formData){
			}else{
				if(typeof(isEdit) != "undefined"){
					if(isEdit){
						console.log("formData",formData);
						// 调用该构件弹出确认信息提示框 
						MSG.confirm(
							"您确认退出正在进行的编辑？",
							function(confirm){
								if(confirm == "yes"){
									isEdit = false;
									// 设置表单中所有表单项都启用或禁用 
									FORM.setDisabled(
										"formComponentConiguration",
										true
									);
									// 重置表单 
									FORM.reset(
										"formComponentConiguration"
									);
									if(formData != null){
										var datas = JSON.parse(JSON.stringify(formData));
										if(formData.layer == "classfy"){
										    datas = new Object();
										    datas.classfy = formData.classfy;
										} else if(formData.layer == "algorithm"){
										    datas.algorithm = formData.id;
										}else if(formData.layer == "component"){
										    datas.algorithm = formData.belongto;
										    datas.component = formData.id;
											var arr = formData.config.params;
											var form_params = new Object();
											for(var i=0;i<arr.length;i++){
												var key=arr[i].key
												var value=arr[i].value
												form_params[key]=value
											}
											datas.type = formData.type;
											datas.desc = form_params.desc;
											datas.usecase = form_params.usecase;
											datas.class = form_params.class;
										}
										// 设置表单中所有表单项的值 
										FORM.setFormValues(
											"formComponentConiguration",
											datas
										);
									}
									currentNode = formData;
								}else{
									// 选择树的结点并将滚动条滚动到结点的位置 
									TREE.selectNode(
										"treeAlgorithm",
										currentNode.id
									);
								}
								//节点 Name[结束] Type[End] External属性为空
							}
						);
					}else{
						// 重置表单 
						FORM.reset(
							"formComponentConiguration"
						);
						if(formData != null){
							var datas = JSON.parse(JSON.stringify(formData));
							if(formData.layer == "classfy"){
							    datas = new Object();
							    datas.classfy = formData.classfy;
							} else if(formData.layer == "algorithm"){
							    datas.algorithm = formData.id;
							}else if(formData.layer == "component"){
							    datas.algorithm = formData.belongto;
							    datas.component = formData.id;
								var arr = formData.config.params;
								var form_params = new Object();
								for(var i=0;i<arr.length;i++){
									var key=arr[i].key
									var value=arr[i].value
									form_params[key]=value
								}
								datas.type = formData.type;
								datas.desc = form_params.desc;
								datas.usecase = form_params.usecase;
								datas.class = form_params.class;
							}
							// 设置表单中所有表单项的值 
							FORM.setFormValues(
								"formComponentConiguration",
								datas
							);
						}
						currentNode = formData;
					}
				}else{
					// 重置表单 
					FORM.reset(
						"formComponentConiguration"
					);
					if(formData != null){
						var datas = JSON.parse(JSON.stringify(formData));
						if(formData.layer == "classfy"){
						    datas = new Object();
						    datas.classfy = formData.classfy;
						} else if(formData.layer == "algorithm"){
						    datas.algorithm = formData.id;
						}else if(formData.layer == "component"){
						    datas.algorithm = formData.belongto;
						    datas.component = formData.id;
							var arr = formData.config.params;
							var form_params = new Object();
							for(var i=0;i<arr.length;i++){
								var key=arr[i].key
								var value=arr[i].value
								form_params[key]=value
							}
							datas.type = formData.type;
							datas.desc = form_params.desc;
							datas.usecase = form_params.usecase;
							datas.class = form_params.class;
						}
						// 设置表单中所有表单项的值 
						FORM.setFormValues(
							"formComponentConiguration",
							datas
						);
					}
					currentNode = formData;
				}
			}
		}

		return;
	}
,
	//作者：wangx
	//创建时间：2025-06-23 13:33:44
	//描述：
	saveComponent:function(){
		// 得到表单的值 
		saveType = FORM.getFormValue(
			"saveType"
		);
		if(saveType =='update'){
			HKBDP_HKDA_AC_ComponentConfiguration.update();
		}else if(saveType =='add'){
			HKBDP_HKDA_AC_ComponentConfiguration.add();
		}else{
		}

		return;
	}
,
	//作者：14064
	//创建时间：2018-07-23 19:19:02
	//描述：
	update:function(){
		var formData = "";
		var rowData = "";

		// 验证id为formId的表单的输入是否合法 
		isValid = FORM.valid(
			"formComponentConiguration"
		);
		if(isValid){
			// 根据传入的表单名，取得该表单所有的值 
			formData = FORM.getFormDataMapping(
				"formComponentConiguration"
			);
			// 得到结点所有的数据 
			rowData = TREE.getCurrentNodeDatas(
				"treeAlgorithm"
			);
			formData.before = rowData.id;
			formData.updateType = rowData.layer;
			// 调用服务器组件方法 
			SERVER.call(
				{
					component:"com.sunsheen.jfids.hkac.controller.ComponentConfiguration",
					method:"update",
					data:formData,
					callBack:function(ret){
						if(ret.code== 200){
							// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
							MSG.tip(
								ret.msg
							);
							// 重置表单 
							FORM.reset(
								"formComponentConiguration"
							);
							// 顶部工具条按钮取消操作 
							TOPBAR.cancel();
							// 重新加载树 
							TREE.reload(
								"treeAlgorithm"
							);
							isEdit = false;
							// 设置表单中所有表单项都启用或禁用 
							FORM.setDisabled(
								"formComponentConiguration",
								true
							);
						}else{
							// 调用该构件弹出警告信息提示框 
							MSG.alert(
								ret.msg
							);
						}
					}
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"表单红色必填选项未填，请检查！"
			);
		}

		return;
	}
,
	//作者：14064
	//创建时间：2018-07-24 19:07:53
	//描述：
	updateBefore:function(){
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"saveType",
			"update"
		);
		// 得到结点所有的数据 
		rowData = TREE.getCurrentNodeDatas(
			"treeAlgorithm"
		);
		if(rowData != null){
			if(rowData.layer == "classfy"){
				// 调用该构件弹出警告信息提示框 
				MSG.alert(
					"不能修改类型，请到算法类型维护进行操作",
					function(){
						// 顶部工具条按钮取消操作 
						TOPBAR.cancel();
					}
				);
			}else{
				if(rowData.layer == "algorithm"){
					// 禁用和启用表单项 
					FORM.setFieldDisabled(
						"algorithm",
						false
					);
					// 禁用和启用表单项 
					FORM.setFieldDisabled(
						"class",
						false
					);
					// 禁用和启用表单项 
					FORM.setFieldDisabled(
						"fileUpload",
						false
					);
				}else{
					// 禁用和启用表单项 
					FORM.setFieldDisabled(
						"component",
						false
					);
					// 禁用和启用表单项 
					FORM.setFieldDisabled(
						"desc",
						false
					);
					// 禁用和启用表单项 
					FORM.setFieldDisabled(
						"usecase",
						false
					);
				}
				isEdit = true;
			}
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择要修改的节点！",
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
