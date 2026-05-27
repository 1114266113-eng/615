var donet = {
	value : {},
	init : function() {

		this.value.initDatas = DIALOG.getParameter();
		this.getDatas();
		this.toGetUrl();
	},
	getDatas : function() {

		SERVER.getList$({
			sqlid : "TaskMgr.taskFileConfigById",
			data : {
				config_id : donet.value.initDatas.in_config_id,
				inway : donet.value.initDatas.inway
			},
			callBack : function(ret) {
				donet.doSetInitData(BASE.convertMapToJson(ret[0]))
			}
		})
	},
	// 服务器地址输入时，触发键盘事件
	toGetUrl : function() {
		document.getElementById("net_server_ip").onkeyup = function() {
			var url = FORM.getFormValue("net_server_ip");
			var filepath = FORM.getFormValue("net_file_path");
			FORM.setFormValue("net_url", "ftp://" + url + "/" + filepath)
		}
		document.getElementById("net_file_path").onkeyup = function() {
			var url = FORM.getFormValue("net_server_ip");
			var filepath = FORM.getFormValue("net_file_path");
			FORM.setFormValue("net_url", "ftp://" + url + "/" + filepath)
		}
	},
	// 设置初始化值
	doSetInitData : function(data) {
		var _this = this, values = _this.value;
		console.info(data)
		FORM.setFieldDisabled("net_in_file_config_name",true);
		FORM.setFieldDisabled("net_dataclassname",true);
		//
		FORM.setFormValue("net_in_file_config_name", values.initDatas.in_db_config_name);
		FORM.setFormValue("config_id", values.initDatas.in_config_id);
		FORM.setFormValue("net_dataclassname", values.initDatas.dataclassname);
		//资料集id
        FORM.setFormValue("net_datasetid",data.dataclassid);
        //资料集名称
        FORM.setFormValue("net_dataclassname",data.dataclassname);
		FORM.setFormValue("net_server_ip", data.server_ip); // 服务器地址
		FORM.setFormValue("net_url", "ftp://" + data.server_ip + "/" + data.file_path); // 服务器地址
		FORM.setFormValue("net_username", data.username);
		FORM.setFormValue("net_passwd", data.passwd);
		FORM.setFormValue("net_filename_rule", data.filename_rule);
		FORM.setFormValue("net_incremental", data.incremental);
		FORM.setFormValue("net_is_del", data.is_del);
		FORM.setFormValue("net_is_contain_sub_directory", data.is_contain_sub_directory);
		FORM.setFormValue("net_is_analysis", data.is_analysis);
		FORM.setFormValue("descr", data.descr);
		FORM.setFormValue("net_file_path", data.file_path);
		
		if (data.is_contain_sub_directory == "N") {
			FORM.setFieldDisabled("net_sub_directory_filename_rule", true); // 设置禁用
		}else{
			FORM.setFormValue("net_sub_directory_filename_rule", data.sub_directory_filename_rule);
		}

	},
	showDataSet : function() {
		DIALOG.show({
			url : "RS/RSCommon/ServiceCommon/chooseDataSet.xhtml",
			window : window,
			width : 1000,
			height : 800,
			iconCls : "app_application_form_edit_png",
			title : "资料集选择",
			data : {
				isYes : "no"
			},
			maximizable : true,
			minimizable : true,
			callBack : function(ret) {
				FORM.setFormValue("net_14", ret.comrescatalogid);
				FORM.setFormValue("net_2", ret.dataclassname);
			}
		})
	},
	savenet : function() {
		var bool = FORM.valid("form_net");
		if (bool) {
			var formDatas = FORM.getFormDataMapping("form_net");
			formDatas['config_id'] = donet.value.initDatas.in_config_id;
			if (formDatas['net_is_contain_sub_directory'] == "N") {
				formDatas['net_sub_directory_filename_rule'] = ""
			}
			SERVER.call({
				component : "com.sunsheen.hkbp.di.config.NetConfigMgr",
				method : "updateftp",
				data : [formDatas],
				callBack : function(ret) {
					MSG.tip(ret.get("retmsg"));
					donet.close();
				}
			});
		} else {
			MSG.tip("必填项不能为空！")
		}

	},
	close : function() {
		DIALOG.close();
	},
	// 切换子目录选择
	isAccFile : function() {
		var isAccFlie = FORM.getFormValue("net_is_contain_sub_directory");
		var bool = (isAccFlie == "Y") ? false : true;
		FORM.setFieldDisabled("net_sub_directory_filename_rule", bool);
		FORM.setFormValue("net_sub_directory_filename_rule", "");
	},
}