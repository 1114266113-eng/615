$import("ui/jfui/ext/uuid.js");
$import("HKBDP/HKDH/DataHandlerTypeMgr/HKBDP_HKDH_DataHandlerTypeMgr_DataHandlerTypeMgr.js");
$import("HKBDP/HKFrame/Common/CommonPage/HKBDP_HKFrame_Common_CommonPage_CommonUtils.js");
var HKBDP_HKDH_DataHandlerTypeMgr_DataHandlerTypeMgr = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：51052
	//创建时间：2018-05-17 11:13:43
	//描述：
	addBefore:function(){
		// 根据传入的表单名，取得该表单所有的值 
		treeParentData = FORM.getFormDataMapping(
			"formData"
		);
		if(treeParentData.id == null||treeParentData.id == ''){
			treeParentData.id='root';
		}
		this.parentData = treeParentData;
		_this = this;
		// 重置表单 
		FORM.reset(
			"formData"
		);
		// 随机生成指定长度的随机字符串（16进制） 
		uuid = STRINGUTIL.uuid(
			"32",
			"16"
		);
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"id",
			uuid
		);
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"belongto",
			_this.parentData.id
		);
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"grade",
			_this.parentData.grade+1
		);
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"saveType",
			"add"
		);
		// 设置表单中所有表单项都启用或禁用 
		FORM.setDisabled(
			"formData",
			false
		);
		// 禁用和启用表单项 
		FORM.setFieldDisabled(
			"grade",
			true
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-05-13 15:57:12
	//描述：
	addSave:function(){
		// 根据传入的表单名，取得该表单所有的值 
		formData = FORM.getFormDataMapping(
			"formData"
		);
		HKBDP_HKFrame_Common_CommonPage_CommonUtils.saveFormData(
			formData,
			"com.sunsheen.jfids.bigdata.hkdi.dhtypemgr.dh_type",
			"insert",
			{},
			function(ret){
				if(ret.get("retcode")=="1"){
					// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
					MSG.tip(
						ret.get("retmsg")
					);
					// 重置表单 
					FORM.reset(
						"formData"
					);
					// 重新加载树 
					TREE.reload(
						"treeData"
					);
					// 顶部工具条按钮取消操作 
					TOPBAR.cancel();
				}else{
					// 调用该构件弹出错误信息提示框 
					MSG.error(
						ret.get("retmsg")
					);
				}
			}
		);

		return;
	}
,
	//作者：wangx
	//创建时间：2025-06-23 15:44:41
	//描述：
	addTypeBefore:function(){
		// 根据传入的表单名，取得该表单所有的值 
		formdata = FORM.getFormDataMapping(
			"formdata"
		);
		console.log("formdata:"+formdata);
		// 重置表单 
		FORM.reset(
			"formdata"
		);
		// 设置表单中所有表单项都启用或禁用 
		FORM.setDisabled(
			"formdata",
			false
		);
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"grade",
			formdata.grade+1
		);
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"saveType",
			"add"
		);
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"belongto",
			formdata.id
		);

		return;
	}
,
	//作者：wangx
	//创建时间：2025-06-23 15:41:55
	//描述：
	delType:function(){
		// 根据传入的表单名，取得该表单所有的值 
		treedata = FORM.getFormDataMapping(
			"formdata"
		);
		
		var ROOTPATH ="localhost:8888/HKBDST";
					if(treedata&&!treedata.grade){
						tip("未选择节点，无法进行删除操作!"); 
						return;
					}
					if(JFUI.getDom("id").value!=""){
					  MSG.confirm("是否确认删除？",function(ok){
						if(ok == "yes"){
							 var data = {
									 data:FORM.getDataMapping({tablename:"",id:""}),
									 type:"POST",
									 url:"http://"+ROOTPATH+"/api/rest/pm/definition/type/delete",
									 success:function(){
										 $$("tree").root.reload();
										 TOPBAR.cancel();
										 FORM.reset("formdata");
										 tip("数据删除成功");
									 },
									 error:function(ret){
										 var d =  eval("("+ret.responseText+")")
										 if(d){
										   tip(d.msg); 
										 }else{
											 tip("数据删除失败"); 
										 }
									 }
									 };
						        request(data);
							
							
						}
					  });
					}else{
						//tip("输入项有错，请检查...");
						tip("不能删除根节点信息!"); 
					}

		return;
	}
,
	//作者：51052
	//创建时间：2018-05-17 14:53:39
	//描述：
	deleteSave:function(){
		// 得到树当前选中结点的对象 
		treeData = TREE.getCurrentNode(
			"treeData"
		);
		// 根据传入的表单名，取得该表单所有的值 
		formData = FORM.getFormDataMapping(
			"formData"
		);
		this.treeData = treeData;
		this.formData = formData;
		var _this = this;
		//console.info(treeData);
		if(treeData.leaf==true){
			// 调用该构件弹出确认信息提示框 
			MSG.confirm(
				"确认删除？",
				function(flag){
					if(flag=="yes"){
						// 调用sql语句返回Map（带参数） 
						SERVER.getMapWithParam(
							{
								sqlid:"DHTypeMgr.getTypesFlow",
								data:{id:treeData.id},
								callBack:function(ret1){
									if(ret1.get("fcount")==0){
										HKBDP_HKFrame_Common_CommonPage_CommonUtils.saveFormData(
											_this.formData,
											"com.sunsheen.jfids.bigdata.hkdi.dhtypemgr.dh_type",
											"del",
											{},
											function(ret){
												if(ret.get("retcode")=="1"){
													// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
													MSG.tip(
														ret.get("retmsg")
													);
													// 重置表单 
													FORM.reset(
														"formData"
													);
													// 重新加载树 
													TREE.reload(
														"treeData"
													);
													// 顶部工具条按钮取消操作 
													TOPBAR.cancel();
												}else{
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
											"该分类已关联流程，不能删除！"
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
				"\"不能删除非叶子节点\""
			);
		}

		return;
	}
,
	//作者：wangx
	//创建时间：2025-06-23 15:40:42
	//描述：
	insertType:function(){
		
		var ROOTPATH ="localhost:8888/HKBDST";
				console.log("ROOTPATH"+ROOTPATH);
				if(JFUI.getCmp("formdata").form.isValid()){
					//如果要保存多个实体，可以用数组
					//保存单个实体，数据全都从页面上的表单中来
			        var json=FORM.getDataMapping({tablename:"",id:"",belongto:"",text:"",grade:"",sequence:"",iconcls:"",memo:""});
			        //json.belongto=treedata.id;
			        json.grade=""+(parseInt(json.grade)+1);
			        
			       　var re = /^[1-9]+[0-9]*]*$/; //判断正整数 
					if(json.sequence && !re.test(json.sequence)){
						tip("排序必须为正整数!"); 
						return;
					}else{
						json.sequence=1;
					}
			        
			        if(json&&!json.grade){
					tip("未选择节点，无法进新增改操作!"); 
					return;
				 }
			        
			        var data = {data:json,
			        		type:"POST",
			        		url:"http://"+ROOTPATH+"/api/rest/pm/definition/type/add",
			        		 success:function(ret){
								  $$("tree").root.reload();
								  FORM.reset("formdata");
								  TOPBAR.cancel();
				                  tip("数据新增成功");
							 },
							 error:function(ret){
								 var d =  eval("("+ret.responseText+")")
								 if(d){
								   tip(d.msg); 
								 }else{
								   tip("数据新增失败"); 
								 }
							 }
			        }
			        HKBDP_HKDH_DataHandlerTypeMgr_DataHandlerTypeMgr.request(data);
			        
				}else{
					tip("输入项有错，请检查...");
				}

		return;
	}
,
	//作者：wangx
	//创建时间：2025-06-23 16:45:34
	//描述：
	request:function(data){
		
				 $.ajax({
						url : data.url,
						type : data.type || "GET",
						async : data.async || true,
						contentType : data.contentType
								|| "application/x-www-form-urlencoded" + ";charset=utf-8",
						data : data.data || {},
						timeout : data.timeout || 60000,
						success : data.success,
						error : data.error || function(e, messagge) {
							if (messagge == null) {
							} else if (messagge == "timeout") {
								alert(data.url + "请求超时")
							} else if (messagge == "error") {
								alert(e.responseText + "请求错误")
							} else if (messagge == "notmodified") {
								alert(data.url + "notmodified")
							} else if (messagge == "parsererror") {
								alert(data.url + "parsererror")
							}
						}
					});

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
			if(treeData.id=="root"){
				var formData = {
					id:"root",
					grade:0
				}
				// 设置表单中所有表单项的值 
				FORM.setFormValues(
					"formData",
					formData
				);
				// 顶部工具条按钮取消操作 
				TOPBAR.cancel();
			}else{
				// 重置表单 
				FORM.reset(
					"formData"
				);
				// 调用sql语句返回Map（带参数） 
				SERVER.getMapWithParam(
					{
						sqlid:"DHTypeMgr.getTreeDataById",
						data:{id:node.id},
						callBack:function(ret1){
							// 调用该构件将传入的Map对象转换成Json 
							formData = BASE.convertMapToJson(
								ret1
							);
							// 设置表单中所有表单项的值 
							FORM.setFormValues(
								"formData",
								formData
							);
							// 顶部工具条按钮取消操作 
							TOPBAR.cancel();
							//节点 Name[结束] Type[End] External属性为空
						}
					}
				);
			}
		}

		return;
	}
,
	//作者：wangx
	//创建时间：2025-06-23 12:42:25
	//描述：
	saveHandlerType:function(){
		// 得到表单的值 
		saveType = FORM.getFormValue(
			"saveType"
		);
		if(saveType =='update'){
			HKBDP_HKDH_DataHandlerTypeMgr_DataHandlerTypeMgr.updateSave();
		}else if(saveType =='add'){
			HKBDP_HKDH_DataHandlerTypeMgr_DataHandlerTypeMgr.addSave();
		}else{
		}

		return;
	}
,
	//作者：wangx
	//创建时间：2025-06-23 15:34:23
	//描述：
	saveType:function(){
		// 得到表单的值 
		saveType = FORM.getFormValue(
			"saveType"
		);
		if(saveType=='add'){
			HKBDP_HKDH_DataHandlerTypeMgr_DataHandlerTypeMgr.insertType();
		}else if(saveType=='update'){
			HKBDP_HKDH_DataHandlerTypeMgr_DataHandlerTypeMgr.updateType();
		}else{
			//节点 Name[自定义] Type[Custom] External属性为空
		}

		return;
	}
,
	//作者：wangx
	//创建时间：2025-06-23 15:49:00
	//描述：
	typeTreeClick:function(node){
		var treedata = "";

		// 根据传入的表单名，取得该表单所有的值 
		data = FORM.getFormDataMapping(
			"formdata"
		);
		var treedata = node.attributes.data;
		if(treedata!=undefined){
			          FORM.setFormValues("formdata",treedata);
			        }else{
			          treedata={id:"",belongto:"",text:"",grade:"0",sequence:"",iconcls:"",memo:""};
			          FORM.setFormValues("formdata",treedata);
			          MSG.alert("请选择需要修改的数据");
			        }

		return;
	}
,
	//作者：51052
	//创建时间：2018-05-17 11:49:40
	//描述：
	updateBefore:function(){
		// 根据传入的表单名，取得该表单所有的值 
		formData = FORM.getFormDataMapping(
			"formData"
		);
		if(formData.id == "root"){
			// 调用该构件弹出错误信息提示框 
			MSG.error(
				"\"不能修改根节点！\""
			);
			// 顶部工具条按钮取消操作 
			TOPBAR.cancel();
		}else{
			// 设置表单的值（带有表单验证） 
			FORM.setFormValue(
				"saveType",
				"update"
			);
			// 设置表单中所有表单项都启用或禁用 
			FORM.setDisabled(
				"formData",
				false
			);
			// 禁用和启用表单项 
			FORM.setFieldDisabled(
				"grade",
				true
			);
		}

		return;
	}
,
	//作者：51052
	//创建时间：2018-05-17 11:53:52
	//描述：
	updateSave:function(){
		// 根据传入的表单名，取得该表单所有的值 
		formData = FORM.getFormDataMapping(
			"formData"
		);
		HKBDP_HKFrame_Common_CommonPage_CommonUtils.saveFormData(
			formData,
			"com.sunsheen.jfids.bigdata.hkdi.dhtypemgr.dh_type",
			"update",
			{},
			function(ret){
				if(ret.get("retcode")=="1"){
					// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
					MSG.tip(
						ret.get("retmsg")
					);
					// 重置表单 
					FORM.reset(
						"formData"
					);
					// 重新加载树 
					TREE.reload(
						"treeData"
					);
					// 顶部工具条按钮取消操作 
					TOPBAR.cancel();
				}else{
					// 调用该构件弹出错误信息提示框 
					MSG.error(
						ret.get("retmsg")
					);
				}
			}
		);

		return;
	}
,
	//作者：wangx
	//创建时间：2025-06-23 15:41:21
	//描述：
	updateType:function(){
		var ROOTPATH = "localhost:8888/HKBDST";
					if(JFUI.getCmp("formdata").form.isValid()){
						var json = FORM.getDataMapping({tablename:"",id:"",belongto:"",text:"",grade:"",sequence:"",iconcls:"",memo:""});
						var re = /^[1-9]+[0-9]*]*$/; //判断正整数 
						if(json.sequence && !re.test(json.sequence)){
							tip("排序必须为正整数!"); 
							return;
						}else{
							json.sequence=1;
						}
				        
						
						 var data = {
								 data:json,
								 type:"POST",
								 url:"http://"+ROOTPATH+"/api/rest/pm/definition/type/update",
								 success:function(){
									 $$("tree").root.reload();
									 FORM.reset("formdata");
									 TOPBAR.cancel();
					                 tip("数据修改成功");
								 },
								 error:function(ret){
									 var d =  eval("("+ret.responseText+")")
									 if(d){
									   tip(d.msg); 
									 }else{
										 tip("数据修改失败"); 
									 }
								 }
								 };
					        HKBDP_HKDH_DataHandlerTypeMgr_DataHandlerTypeMgr.request(data);
					        
					        
					}else{
						tip("输入项有错，请检查...");
					}

		return;
	}
,
	//作者：wangx
	//创建时间：2025-06-23 15:45:31
	//描述：
	updateTypeBefore:function(){
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"saveType",
			"update"
		);
		// 设置表单中所有表单项都启用或禁用 
		FORM.setDisabled(
			"formdata",
			false
		);
		// 禁用和启用表单项 
		FORM.setFieldDisabled(
			"id",
			true
		);

		return;
	}
,
}
