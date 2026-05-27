$import("HKBDP/HKDA/AC/HKBDP_HKDA_AC_TypeManage.js");
var HKBDP_HKDA_AC_TypeManage = {
	//global variables ---------------------
	isEdit:false,
	currentRow:"",
	//end ----------------------------------

	//作者：14064
	//创建时间：2018-08-23 15:26:15
	//描述：
	add:function(){
		var isValid = "";
		var formData = "";
		var ret = "";

		// 验证id为formId的表单的输入是否合法 
		isValid = FORM.valid(
			"formMain"
		);
		if(isValid){
			// 根据传入的表单名，取得该表单所有的值 
			formData = FORM.getFormDataMapping(
				"formMain"
			);
			// 调用服务器组件方法 
			SERVER.call(
				{
					component:"com.sunsheen.jfids.hkac.controller.ClassfyManagment",
					method:"add",
					data:formData,
					callBack:function(ret){
						console.log(ret);
						console.log(ret.code);
						if(ret.code == 200){
							// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
							MSG.tip(
								ret.msg
							);
							// 重新加载表格的数据 
							GRID.reload(
								"gridAlgorithmType"
							);
							// 重置表单 
							FORM.reset(
								"formMain"
							);
							isEdit = false;
							// 顶部工具条按钮取消操作 
							TOPBAR.cancel();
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
				"有必填参数未填写或填写有误！"
			);
		}

		return;
	}
,
	//作者：14064
	//创建时间：2018-08-23 15:26:50
	//描述：
	addBefore:function(){
		var uuid = "";

		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"saveType",
			"add"
		);
		console.log(21);
		isEdit = true;

		return;
	}
,
	//作者：14064
	//创建时间：2018-08-23 16:41:30
	//描述：
	cancel:function(){
		isEdit = false;

		return;
	}
,
	//作者：14064
	//创建时间：2018-08-23 15:26:35
	//描述：
	del:function(){
		var rowData = "";
		var ret = "";
		var confirm = "";

		// 得到当前行选中的数据 
		rowData = GRID.getCurrentRowData(
			"gridAlgorithmType"
		);
		if(rowData != null){
			// 调用该构件弹出确认信息提示框 
			MSG.confirm(
				"此操作将删除该分类下的所有算法，且删除后不可恢复，您确认要删除吗？",
				function(confirm){
					if(confirm == "yes"){
						// 调用服务器组件方法 
						SERVER.call(
							{
								component:"com.sunsheen.jfids.hkac.controller.ClassfyManagment",
								method:"del",
								data:rowData,
								callBack:function(ret){
									if(ret.code == 200){
										// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
										MSG.tip(
											ret.msg
										);
										// 重新加载表格的数据 
										GRID.reload(
											"gridAlgorithmType"
										);
										// 重置表单 
										FORM.reset(
											"formMain"
										);
									}else{
										// 调用该构件弹出警告信息提示框 
										MSG.alert(
											ret.msg
										);
									}
									//节点 Name[结束] Type[End] External属性为空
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
				"请选择要删除的数据！"
			);
		}

		return;
	}
,
	//作者：14064
	//创建时间：2018-08-23 15:27:33
	//描述：
	rowClick:function(grid,rowIndex,e){
		var rowData = "";
		var confirm = "";
		var rowIndex = "";

		// 得到当前选中行的行号 
		rowIndex = GRID.getCurrentRowIndex(
			"gridAlgorithmType"
		);
		if(typeof(currentRow) == "undefined"){
			if(typeof(isEdit) != "undefined"){
				if(isEdit){
					// 调用该构件弹出确认信息提示框 
					MSG.confirm(
						"您确认退出正在进行的编辑吗？",
						function(confirm){
							if(confirm == "yes"){
								// 顶部工具条按钮取消操作 
								TOPBAR.cancel();
								isEdit = false;
								// 得到当前行选中的数据 
								rowData = GRID.getCurrentRowData(
									"gridAlgorithmType"
								);
								currentRow = rowIndex;
								// 设置表单中所有表单项的值 
								FORM.setFormValues(
									"formMain",
									rowData
								);
							}else{
								// 选择某一行 
								GRID.selectRow(
									"gridAlgorithmType",
									currentRow
								);
							}
							//节点 Name[结束] Type[End] External属性为空
						}
					);
				}else{
					// 得到当前行选中的数据 
					rowData = GRID.getCurrentRowData(
						"gridAlgorithmType"
					);
					currentRow = rowIndex;
					// 设置表单中所有表单项的值 
					FORM.setFormValues(
						"formMain",
						rowData
					);
				}
			}else{
				// 得到当前行选中的数据 
				rowData = GRID.getCurrentRowData(
					"gridAlgorithmType"
				);
				currentRow = rowIndex;
				// 设置表单中所有表单项的值 
				FORM.setFormValues(
					"formMain",
					rowData
				);
			}
		}else{
			if(currentRow == rowIndex){
			}else{
				if(typeof(isEdit) != "undefined"){
					if(isEdit){
						// 调用该构件弹出确认信息提示框 
						MSG.confirm(
							"您确认退出正在进行的编辑吗？",
							function(confirm){
								if(confirm == "yes"){
									// 顶部工具条按钮取消操作 
									TOPBAR.cancel();
									isEdit = false;
									// 得到当前行选中的数据 
									rowData = GRID.getCurrentRowData(
										"gridAlgorithmType"
									);
									currentRow = rowIndex;
									// 设置表单中所有表单项的值 
									FORM.setFormValues(
										"formMain",
										rowData
									);
								}else{
									// 选择某一行 
									GRID.selectRow(
										"gridAlgorithmType",
										currentRow
									);
								}
								//节点 Name[结束] Type[End] External属性为空
							}
						);
					}else{
						// 得到当前行选中的数据 
						rowData = GRID.getCurrentRowData(
							"gridAlgorithmType"
						);
						currentRow = rowIndex;
						// 设置表单中所有表单项的值 
						FORM.setFormValues(
							"formMain",
							rowData
						);
					}
				}else{
					// 得到当前行选中的数据 
					rowData = GRID.getCurrentRowData(
						"gridAlgorithmType"
					);
					currentRow = rowIndex;
					// 设置表单中所有表单项的值 
					FORM.setFormValues(
						"formMain",
						rowData
					);
				}
			}
		}

		return;
	}
,
	//作者：wangx
	//创建时间：2025-06-23 13:53:25
	//描述：
	saveType:function(){
		// 得到表单的值 
		saveType = FORM.getFormValue(
			"saveType"
		);
		if(saveType =='update'){
			HKBDP_HKDA_AC_TypeManage.update();
		}else if(saveType =='add'){
			HKBDP_HKDA_AC_TypeManage.add();
		}else{
		}

		return;
	}
,
	//作者：14064
	//创建时间：2018-08-23 15:26:24
	//描述：
	update:function(){
		var formData = "";
		var isValid = "";
		var ret = "";
		var rowData = "";

		// 验证id为formId的表单的输入是否合法 
		isValid = FORM.valid(
			"formMain"
		);
		if(isValid){
			// 根据传入的表单名，取得该表单所有的值 
			formData = FORM.getFormDataMapping(
				"formMain"
			);
			// 得到指定行号的数据 
			rowData = GRID.getRowData(
				"gridAlgorithmType",
				currentRow
			);
			console.log(currentRow);
			console.log(rowData);
			formData.before = rowData.classfy;
			// 调用服务器组件方法 
			SERVER.call(
				{
					component:"com.sunsheen.jfids.hkac.controller.ClassfyManagment",
					method:"update",
					data:formData,
					callBack:function(ret){
						if(ret.code == 200){
							// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
							MSG.tip(
								ret.msg
							);
							// 重新加载表格的数据 
							GRID.reload(
								"gridAlgorithmType"
							);
							// 重置表单 
							FORM.reset(
								"formMain"
							);
							isEdit = false;
							// 顶部工具条按钮取消操作 
							TOPBAR.cancel();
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
				"有必填参数未填写！"
			);
		}

		return;
	}
,
	//作者：14064
	//创建时间：2018-08-23 15:26:59
	//描述：
	updateBefore:function(){
		var rowData = "";

		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"saveType",
			"update"
		);
		// 得到当前行选中的数据 
		rowData = GRID.getCurrentRowData(
			"gridAlgorithmType"
		);
		if(rowData != null){
			isEdit = true;
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择要修改的数据！",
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
