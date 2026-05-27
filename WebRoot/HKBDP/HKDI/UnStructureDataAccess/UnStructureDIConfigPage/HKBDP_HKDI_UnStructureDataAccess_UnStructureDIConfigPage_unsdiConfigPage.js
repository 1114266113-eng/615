$import("ui/jfui/ext/uuid.js");
var HKBDP_HKDI_UnStructureDataAccess_UnStructureDIConfigPage_unsdiConfigPage = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：51052
	//创建时间：2018-04-24 19:14:39
	//描述：
	changeInway:function(){
		// 得到表单的值 
		inway = FORM.getFormValue(
			"inway"
		);
		if(inway=="ftp"){
			FORM.setFieldVisible("username",true);
			FORM.setFieldVisible("passwd",true);
			//FORM.setFieldVisible("filename_rule",true);
			FORM.setFieldVisible("incremental",true);
			FORM.setFieldVisible("is_del",true);
			FORM.setFieldVisible("is_contain_sub_directory",true);
			FORM.setFieldVisible("sub_directory_filename_rule",true);
			
			FORM.setFieldVisible("fileprefix",false);
			FORM.setFieldVisible("hdfsfilesize",false); 
		}else if(inway=="flume"){
			FORM.setFieldVisible("username",false);
			FORM.setFieldVisible("passwd",false);
			//FORM.setFieldVisible("filename_rule",false);
			FORM.setFieldVisible("incremental",false);
			FORM.setFieldVisible("is_del",false);
			FORM.setFieldVisible("is_contain_sub_directory",false);
			FORM.setFieldVisible("sub_directory_filename_rule",false);
			
			FORM.setFieldVisible("fileprefix",true);
			FORM.setFieldVisible("hdfsfilesize",true); 
		}else{
		}

		return;
	}
,
	//作者：10604
	//创建时间：2018-08-15 11:28:20
	//描述：
	openHdfsTree:function(){
		// 打开一个浮动的子窗口,传递JSON 
		DIALOG.show(
			{
				url:"HKBDP/HKDI/UnStructureDataAccess/UnStructureDIConfigPage/HdfsTree.xhtml",
				window:window,
				width:800,
				height:600,
				iconCls:"ctrl_add_png",
				title:"采集任务配置",
				data:{},
				maximizable:true,
				minimizable:true,
				callBack:function(ret){
					if(ret!=null){
						FORM.setFormValue("store_path",ret.url);
					}
				}
			}
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-04-21 11:23:58
	//描述：
	save:function(){
		// 根据传入的表单名，取得该表单所有的值 
		formData = FORM.getFormDataMapping(
			"formQsBp"
		);
		// 得到浏览器URL中的参数值 
		oprateType = URL.getParameter(
			"oprateType"
		);
		if(oprateType=="add"){
			// 调用服务器组件方法 
			SERVER.call(
				{
					component:"com.sunsheen.hkbdp.hkdi.unsdi.UnSDIConfigMgr",
					method:"addUnSDIConfig",
					data:formData,
					callBack:function(ret){
						if(ret.get("retcode") == "200"){
							// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
							MSG.tip(
								ret.get("retmsg")
							);
							// 关闭对话框 
							DIALOG.close();
						}else{
							// 调用该构件弹出警告信息提示框 
							MSG.alert(
								ret.get("retmsg")
							);
						}
					}
				}
			);
		}else{
			// 调用服务器组件方法 
			SERVER.call(
				{
					component:"com.sunsheen.hkbdp.hkdi.unsdi.UnSDIConfigMgr",
					method:"updateUnSDIConfig",
					data:formData,
					callBack:function(ret){
						if(ret.get("retcode") == "200"){
							// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
							MSG.tip(
								ret.get("retmsg")
							);
							// 关闭对话框 
							DIALOG.close();
						}else{
							// 调用该构件弹出警告信息提示框 
							MSG.alert(
								ret.get("retmsg")
							);
						}
					}
				}
			);
		}

		return;
	}
,
	//作者：51052
	//创建时间：2018-04-23 17:11:46
	//描述：
	unsdiConfigInit:function(){
		var _this = this;
		// 得到浏览器URL中的参数值 
		oprateType = URL.getParameter(
			"oprateType"
		);
		if(oprateType=="add"){
			// 随机生成指定长度的随机字符串（16进制） 
			uuid = STRINGUTIL.uuid(
				"32",
				"16"
			);
			// 设置表单的值（带有表单验证） 
			FORM.setFormValue(
				"in_file_config_id",
				uuid
			);
			// 显示或隐藏表单项 
			FORM.setFieldVisible(
				"fileprefix",
				false
			);
			// 显示或隐藏表单项 
			FORM.setFieldVisible(
				"hdfsfilesize",
				false
			);
		}else{
			// 在子窗口中获取父窗口传入的参数 
			parentData = DIALOG.getParameter();
			// 调用sql语句返回List,可匿名调用 
			SERVER.getList$(
				{
					sqlid:"UnSDIConfigMgrSql.unsdiConfigById",
					data:{in_file_config_id:parentData.in_file_config_id},
					callBack:function(ret1){
						// 调用该构件将传入的Map对象转换成Json 
						configData = BASE.convertMapToJson(
							ret1[0]
						);
						// 设置表单中所有表单项的值 
						FORM.setFormValues(
							"formQsBp",
							configData
						);
						// 设置表单的值（带有表单验证） 
						FORM.setFormValue(
							"store_path",
							configData.dataclassname
						);
						// 禁用和启用表单项 
						FORM.setFieldDisabled(
							"inway",
							true
						);
						if(parentData.inway=="ftp"){
							FORM.setFormValue("source_path","ftp://"+configData.server_ip+"/"+configData.file_path);
							FORM.setFieldVisible("fileprefix",false);
							FORM.setFieldVisible("hdfsfilesize",false);
						}else if(parentData.inway=="flume"){
							FORM.setFormValue("source_path",configData.file_path);
							FORM.setFieldVisible("username",false);
							FORM.setFieldVisible("passwd",false);
							//FORM.setFieldVisible("filename_rule",false);
							FORM.setFieldVisible("incremental",false);
							FORM.setFieldVisible("is_del",false);
							FORM.setFieldVisible("is_contain_sub_directory",false);
							FORM.setFieldVisible("sub_directory_filename_rule",false);
							
							FORM.setFieldVisible("fileprefix",true);
							FORM.setFieldVisible("hdfsfilesize",true); 
						}
						//节点 Name[结束] Type[End] External属性为空
					}
				}
			);
		}

		return;
	}
,
}
