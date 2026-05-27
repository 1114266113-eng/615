var HKBDG_MetadataManager_MetaAcq_metaAcquisition = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：Administrator
	//创建时间：2018-05-09 09:55:16
	//描述：
	AcquisitionChangeType:function(){
		// 得到表单的值 
		type = FORM.getFormValue(
			"metadata_acquisition_type"
		);
		if(type=="table"){
			// 设置表单中所有表单项都启用或禁用 
			FORM.setDisabled(
				"table_name",
				true
			);
			// 设置表单中所有表单项都启用或禁用 
			FORM.setDisabled(
				"file_path",
				true
			);
			// 设置表单的值（带有表单验证） 
			FORM.setFormValue(
				"file_path",
				""
			);
			// 设置表单的值（带有表单验证） 
			FORM.setFormValue(
				"table_name",
				""
			);
		}else if(type=="file"){
			// 设置表单中所有表单项都启用或禁用 
			FORM.setDisabled(
				"table_name",
				true
			);
			// 设置表单中所有表单项都启用或禁用 
			FORM.setDisabled(
				"file_path",
				true
			);
			// 设置表单的值（带有表单验证） 
			FORM.setFormValue(
				"table_name",
				""
			);
		}else{
			// 设置表单中所有表单项都启用或禁用 
			FORM.setDisabled(
				"table_name",
				false
			);
			// 设置表单中所有表单项都启用或禁用 
			FORM.setDisabled(
				"file_path",
				true
			);
			// 设置表单的值（带有表单验证） 
			FORM.setFormValue(
				"table_name",
				""
			);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2018-08-08 18:35:04
	//描述：
	GetDatabase:function(){
		// 得到表单的值 
		data = FORM.getFormValue(
			"source_type"
		);
		// 清空原combo的数据，重新加载url，重载下拉列表数据 
		COMBO.reload(
			"connect_id",
			"./data/ComboData.svt?sqlid=Db_Config_Connect.dbConfigConnectSelect",
			{"database_type":data}
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2018-05-07 09:10:56
	//描述：
	add:function(){
		// 验证id为formId的表单的输入是否合法 
		form_valid = FORM.valid(
			"meta_acquisition_form"
		);
		if(form_valid == true){
			// 根据传入的表单名，取得该表单所有的值 
			rules = FORM.getFormDataMapping(
				"meta_acquisition_form"
			);
			function valid() {
				var acquisition_type = rules['metadata_acquisition_type']
				if (acquisition_type === 'table') {
					var table_name = rules['table_name'];
					if (table_name === '') {
						MSG.alert("表元数据采集需要指定表！")
						return false;
					}
				} else if (acquisition_type === 'file') {
					var file_path = rules['file_path'];
					if (file_path === '') {
						MSG.alert("PowerDesigner元数据采集需要指定PowerDesigner文件！")
						return false;
					}
				} else {
					MSG.alert("需要指定采集类型！")
					return false;
				}
				var manual = rules['task_type'];
				console.log(manual);
				if (manual === '自动') {
					var jobCron = rules['jobCron'];
					if (jobCron === '') {
						MSG.alert("任务自动模式需要指定采集频率！")
						return false;
					}
				}
				return true;
			}
			
			if (!valid()) return;
			// 调用服务器组件方法 
			SERVER.call(
				{
					component:"com.sunsheen.jfids.bigdata.govern.metadata.acquisition.MetaAcquisitionManager",
					method:"add",
					data:[rules],
					callBack:function(ret1,ret2,ret3,ret4,ret5){
						if(ret1.get("code") == "200"){
							// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
							MSG.tip(
								ret1.get("msg") 
							);
							// 刷新当前框架 
							TOPBAR.refresh();
						}else{
							//显示带有一段消息和一个确认按钮的警告框
							window.alert(
								ret1.get("msg") 
							);
						}
						//节点 Name[结束] Type[End] External属性为空
					}
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请填入必选项"
			);
		}

		return;
	}
,
	//作者：14902
	//创建时间：2018-09-20 19:03:11
	//描述：
	beforeAdd:function(){
		// 设置表单中所有表单项都启用或禁用 
		FORM.setDisabled(
			"meta_acquisition_form",
			false
		);
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"task_type",
			"manual"
		);
		// 禁用和启用表单项 
		FORM.setFieldDisabled(
			"jobGroup",
			true
		);
		// 禁用和启用表单项 
		FORM.setFieldDisabled(
			"jobCron",
			true
		);

		return;
	}
,
	//作者：14902
	//创建时间：2018-09-20 19:19:41
	//描述：
	beforeUpdate:function(){
		// 得到当前选中行（多行）的数据 
		rules = GRID.getCurrentRowsData(
			"meta_acquisition"
		);
		if(rules.length > 0){
			// 设置表单中所有表单项都启用或禁用 
			FORM.setDisabled(
				"meta_acquisition_form",
				false
			);
			// 得到表单的值 
			task_type = FORM.getFormValue(
				"task_type"
			);
			if(task_type == 'auto'){
			}else{
				// 禁用和启用表单项 
				FORM.setFieldDisabled(
					"jobGroup",
					true
				);
				// 禁用和启用表单项 
				FORM.setFieldDisabled(
					"jobCron",
					true
				);
			}
		}else{
			// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
			MSG.tip(
				"请选择采集规则"
			);
			return
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2018-05-07 09:11:13
	//描述：
	del:function(){
		// 得到当前选中行（多行）的数据 
		rules = GRID.getCurrentRowsData(
			"meta_acquisition"
		);
		if(rules.length>0){
			//显示带有一段消息以及确认按钮和取消按钮的对话框
			flag = window.confirm(
				"确认删除选中项"
			);
			if(flag){
				// 调用服务器组件方法 
				SERVER.call(
					{
						component:"com.sunsheen.jfids.bigdata.govern.metadata.acquisition.MetaAcquisitionManager",
						method:"del",
						data:[rules],
						callBack:function(ret1,ret2,ret3,ret4,ret5){
							if(ret1.get("code") == "200"){
								// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
								MSG.tip(
									ret1.get("msg") 
								);
								// 重新加载表格的数据 
								GRID.reload(
									"meta_acquisition"
								);
							}else{
								//显示带有一段消息和一个确认按钮的警告框
								window.alert(
									ret1.get("msg") 
								);
							}
							//节点 Name[结束] Type[End] External属性为空
						}
					}
				);
			}
		}else{
			// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
			MSG.tip(
				"请选择要删除的数据"
			);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2018-05-08 09:42:42
	//描述：
	execTask:function(){
		// 得到当前行选中的数据 
		rules = GRID.getCurrentRowData(
			"meta_acquisition"
		);
		// 调用服务器组件方法 
		SERVER.call(
			{
				component:"com.sunsheen.jfids.bigdata.govern.metadata.acquisition.MetaAcquisitionManager",
				method:"execute",
				data:[rules],
				callBack:function(ret1,ret2,ret3,ret4,ret5){
					if(ret1.get("code") == "200"){
						// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
						MSG.tip(
							ret1.get("msg") 
						);
						// 重新加载表格的数据 
						GRID.reload(
							"meta_acquisition"
						);
					}else{
						//显示带有一段消息和一个确认按钮的警告框
						window.alert(
							ret1.get("msg") 
						);
					}
					//节点 Name[结束] Type[End] External属性为空
				}
			}
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2018-05-08 09:00:35
	//描述：
	fileupload:function(){
		var retData = "";

		// 上传文件组件 
		FILE.fileUpload(
			{
				fileType:["pdm"],
				saveType:"0",
				pathConfig:"FileUpload.path",
				callBack:function(retData){
					// 设置表单的值（带有表单验证） 
					FORM.setFormValue(
						"file_path",
						retData[0].remoteName
					);
				}
			}
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2018-05-09 09:44:53
	//描述：
	manualAndAuto:function(){
		// 得到表单的值 
		type = FORM.getFormValue(
			"task_type"
		);
		if(type == 'auto'){
			// 禁用和启用表单项 
			FORM.setFieldDisabled(
				"jobGroup",
				false
			);
			// 禁用和启用表单项 
			FORM.setFieldDisabled(
				"jobCron",
				false
			);
		}else{
			// 禁用和启用表单项 
			FORM.setFieldDisabled(
				"jobGroup",
				true
			);
			// 禁用和启用表单项 
			FORM.setFieldDisabled(
				"jobCron",
				true
			);
			// 设置表单的值（带有表单验证） 
			FORM.setFormValue(
				"jobCron",
				""
			);
		}

		return;
	}
,
	//作者：14902
	//创建时间：2018-09-20 18:14:48
	//描述：
	onPageReady:function(){
		// 设置表单中所有表单项都启用或禁用 
		FORM.setDisabled(
			"meta_acquisition_form",
			true
		);
		this.reset()

		return;
	}
,
	//作者：Administrator
	//创建时间：2018-05-09 10:16:38
	//描述：
	pauseschedule:function(){
		// 得到当前行选中的数据 
		rules = GRID.getCurrentRowData(
			"meta_acquisition"
		);
		// 调用服务器组件方法 
		SERVER.call(
			{
				component:"com.sunsheen.jfids.bigdata.govern.metadata.acquisition.MetaAcquisitionManager",
				method:"pauseschedule",
				data:[rules],
				callBack:function(ret1,ret2,ret3,ret4,ret5){
					if(ret1.get("code") == "200"){
						// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
						MSG.tip(
							"暂停任务成功"
						);
						// 重新加载表格的数据 
						GRID.reload(
							"meta_acquisition"
						);
					}else{
						//显示带有一段消息和一个确认按钮的警告框
						window.alert(
							"暂停任务失败"
						);
					}
					//节点 Name[结束] Type[End] External属性为空
				}
			}
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2018-05-07 09:11:35
	//描述：
	query:function(){
		// 用表单里所有的表单项的值的过滤表格 
		GRID.queryLoadWithForm(
			"meta_acquisition",
			"meta_acquisition_form"
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2018-05-07 10:28:30
	//描述：
	queryTableName:function(){
		// 得到表单的值 
		connect_id = FORM.getFormValue(
			"connect_id"
		);
		var map={};
		map['id']=connect_id;
		map['sqlid']='DBConnect.dbConnetDetailById';
		// 调用服务器组件方法 
		SERVER.call(
			{
				component:"com.sunsheen.jfids.bigdata.govern.common.CommonDBUtil",
				method:"getValues",
				data:map,
				callBack:function(ret1,ret2,ret3,ret4,ret5){
					// 调用该构件将传入的Map对象转换成Json 
					datas = BASE.convertMapToJson(
						ret1
					);
					// 调用服务器组件方法 
					SERVER.call(
						{
							component:"com.sunsheen.hearken.common.commondb.CommonDBUtils",
							method:"getFields",
							data:datas,
							callBack:function(ret1,ret2,ret3,ret4,ret5){
								console.info(ret1)
								var data = [];
								for(var i = 0,l = ret1.length; i < l;i++){
								     data.push(BASE.convertMapToJson(ret1[i]) );
								}
								console.info("------------------------------")
								console.info(data)
								var selectInfo = JFUI.getCmp("table_name");
								        var store=new JFUI.data.SimpleStore({
								            fields: [{
								                name: 'code',
								                mapping: 'code'
								            },{
								                name: 'text',
								                mapping: 'text'
								            }],
								            data:data
								        });
								        selectInfo.bindStore(store,false);
								//节点 Name[结束] Type[End] External属性为空
							}
						}
					);
					//节点 Name[结束] Type[End] External属性为空
				}
			}
		);

		return;
	}
,
	//作者：14902
	//创建时间：2018-09-20 19:00:37
	//描述：
	reset:function(){
		// 重置表单 
		FORM.reset(
			"meta_acquisition_form"
		);
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"task_type",
			"manual"
		);
		// 禁用和启用表单项 
		FORM.setFieldDisabled(
			"jobGroup",
			true
		);
		// 禁用和启用表单项 
		FORM.setFieldDisabled(
			"jobCron",
			true
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2018-05-09 10:19:43
	//描述：
	resumeschedule:function(){
		// 得到当前行选中的数据 
		rules = GRID.getCurrentRowData(
			"meta_acquisition"
		);
		// 调用服务器组件方法 
		SERVER.call(
			{
				component:"com.sunsheen.jfids.bigdata.govern.metadata.acquisition.MetaAcquisitionManager",
				method:"resumeschedule",
				data:[rules],
				callBack:function(ret1,ret2,ret3,ret4,ret5){
					if(ret1.get("code") == "200"){
						// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
						MSG.tip(
							"恢复任务成功"
						);
						// 重新加载表格的数据 
						GRID.reload(
							"meta_acquisition"
						);
					}else{
						//显示带有一段消息和一个确认按钮的警告框
						window.alert(
							"恢复任务失败"
						);
					}
					//节点 Name[结束] Type[End] External属性为空
				}
			}
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2018-05-07 09:58:27
	//描述：
	rowClick:function(){
		// 得到当前行选中的数据 
		rule = GRID.getCurrentRowData(
			"meta_acquisition"
		);
		// 设置表单中所有表单项的值 
		FORM.setFormValues(
			"meta_acquisition_form",
			rule
		);
		if(rule.metadata_acquisitio_state=='00'){
			// 设置顶部工具条的按钮是否可用 
			TOPBAR.setTopButtonDisabled(
				"buttonGErt",
				true
			);
			// 设置顶部工具条的按钮是否可用 
			TOPBAR.setTopButtonDisabled(
				"buttonAwCA",
				true
			);
		}else if(rule.metadata_acquisitio_state=='01'){
			// 设置顶部工具条的按钮是否可用 
			TOPBAR.setTopButtonDisabled(
				"buttonGErt",
				false
			);
			// 设置顶部工具条的按钮是否可用 
			TOPBAR.setTopButtonDisabled(
				"buttonAwCA",
				true
			);
		}else if(rule.metadata_acquisitio_state=='02'){
			// 设置顶部工具条的按钮是否可用 
			TOPBAR.setTopButtonDisabled(
				"buttonGErt",
				true
			);
			// 设置顶部工具条的按钮是否可用 
			TOPBAR.setTopButtonDisabled(
				"buttonAwCA",
				false
			);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2018-05-07 09:11:09
	//描述：
	update:function(){
		// 得到当前选中行（多行）的数据 
		rules = GRID.getCurrentRowsData(
			"meta_acquisition"
		);
		if(rules.length > 0){
			// 验证id为formId的表单的输入是否合法 
			form_valid = FORM.valid(
				"meta_acquisition_form"
			);
			if(form_valid == true){
				// 根据传入的表单名，取得该表单所有的值 
				rules = FORM.getFormDataMapping(
					"meta_acquisition_form"
				);
				function valid() {
					var acquisition_type = rules['metadata_acquisition_type']
					if (acquisition_type === 'table') {
						var table_name = rules['table_name'];
						if (table_name === '') {
							MSG.alert("表元数据采集需要指定表！")
							return false;
						}
					} else if (acquisition_type === 'file') {
						var file_path = rules['file_path'];
						if (file_path === '') {
							MSG.alert("PowerDesigner元数据采集需要指定PowerDesigner文件！")
							return false;
						}
					} else {
						MSG.alert("需要指定采集类型！")
						return false;
					}
					var manual = rules['task_type'];
					console.log(manual);
					if (manual === '自动') {
						var jobCron = rules['jobCron'];
						if (jobCron === '') {
							MSG.alert("任务自动模式需要指定采集频率！")
							return false;
						}
					}
					return true;
				}
				
				if (!valid()) return;
				// 调用服务器组件方法 
				SERVER.call(
					{
						component:"com.sunsheen.jfids.bigdata.govern.metadata.acquisition.MetaAcquisitionManager",
						method:"update",
						data:[rules],
						callBack:function(ret1,ret2,ret3,ret4,ret5){
							if(ret1.get("code") == "200"){
								// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
								MSG.tip(
									ret1.get("msg") 
								);
								// 重新加载表格的数据 
								GRID.reload(
									"meta_acquisition"
								);
							}else{
								//显示带有一段消息和一个确认按钮的警告框
								window.alert(
									ret1.get("msg") 
								);
							}
							//节点 Name[结束] Type[End] External属性为空
						}
					}
				);
			}else{
				// 调用该构件弹出警告信息提示框 
				MSG.alert(
					"请填入必选项"
				);
			}
		}else{
			// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
			MSG.tip(
				"请选择采集规则"
			);
		}

		return;
	}
,
}
