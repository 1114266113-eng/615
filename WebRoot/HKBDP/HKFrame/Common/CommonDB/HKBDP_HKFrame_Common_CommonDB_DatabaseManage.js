$import("ui/jfui/ext/uuid.js");
$import("HKBDP/HKFrame/Common/CommonPage/HKBDP_HKFrame_Common_CommonPage_CommonUtils.js");
$import("HKBDP/HKFrame/Common/CommonDB/HKBDP_HKFrame_Common_CommonDB_DatabaseManage.js");
$import("HKBDP/HKFrame/Common/CommonLog/HKBDP_HKFrame_Common_CommonLog_LogControl.js");
var HKBDP_HKFrame_Common_CommonDB_DatabaseManage = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：Administrator
	//创建时间：2016-01-29 11:14:00
	//描述：
	addBefore:function(){
		// 重置表单 
		FORM.reset(
			"form1"
		);
		// 设置表单中所有表单项都启用或禁用 
		FORM.setDisabled(
			"form1",
			false
		);
		// 随机生成指定长度的随机字符串（16进制） 
		uudis = STRINGUTIL.uuid(
			"32",
			"16"
		);
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"connect_id",
			uudis
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2017-11-28 11:15:23
	//描述：
	afterConnectType:function(){
		var str = "";

		// 得到表单的值 
		str = FORM.getFormValue(
			"db_classify"
		);
		var application_type="";
		if(str=="源库"){
			application_type="source";
		}else if(str=="共享库"){
			application_type="share";
		}else{
			application_type="access";
		}
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"application_type",
			application_type
		);

		return;
	}
,
	//作者：sunsheen
	//创建时间：2017-10-31 17:08:49
	//描述：
	connectTest:function(){
		// 得到当前行选中的数据 
		data = GRID.getCurrentRowData(
			"Grid1"
		);
		if(data){
			if(data.database_type=="MONGODB"){
				// 调用服务器组件方法 
				SERVER.call(
					{
						component:"com.sunsheen.hearken.common.commondb.MongoDBUtils",
						method:"chickDatabase",
						data:data,
						callBack:function(ret){
							// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
							MSG.tip(
								ret.get("retmsg")
							);
							//节点 Name[结束] Type[End] External属性为空
						}
					}
				);
			}else{
				// 调用服务器组件方法 
				SERVER.call(
					{
						component:"com.sunsheen.hearken.common.commondb.CommonDBUtils",
						method:"getConnection",
						data:data,
						callBack:function(ret){
							// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
							MSG.tip(
								ret.get("retmsg")
							);
							//节点 Name[结束] Type[End] External属性为空
						}
					}
				);
			}
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择一条数据库连接配置信息！"
			);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-01-29 14:27:39
	//描述：
	del:function(){
		// 得到表单的值 
		id = FORM.getFormValue(
			"connect_id"
		);
		if(id==null||id==""){
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请先选择需要删除的节点！"
			);
		}else{
			// 调用sql语句返回Map 
			SERVER.getMap(
				{
					sqlid:"ComClassConnection.delconfigjudge",
					data:{connect_id:id},
					callBack:function(ret1){
						// 调用该构件将传入的Map对象转换成Json 
						count = BASE.convertMapToJson(
							ret1
						);
						if(count&&count.bol>0){
							// 调用该构件弹出警告信息提示框 
							MSG.alert(
								"该数据库连接已经被资源目录使用，无法删除！"
							);
						}else{
							// 调用该构件弹出确认信息提示框 
							MSG.confirm(
								"确定删除？",
								function(isDel){
									if(isDel=='yes'){
										HKBDP_HKFrame_Common_CommonPage_CommonUtils.saveFormData(
											{connect_id:id},
											"com.sunsheen.hearken.common.commondb.db_config_connect",
											"del",
											{},
											function(ret){
												if(ret.get("retcode")=="1"){
													HKBDP_HKFrame_Common_CommonLog_LogControl.saveLog(
														"del",
														"数据库连接管理",
														"删除了一条数据库连接",
														"db_config_connect",
														id,
														"成功"
													);
													// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
													MSG.tip(
														ret.get("retmsg")
													);
													HKBDP_HKFrame_Common_CommonDB_DatabaseManage.init();
													// 重置表单 
													FORM.reset(
														"form2IcV"
													);
												}else{
													HKBDP_HKFrame_Common_CommonLog_LogControl.saveLog(
														"del",
														"数据库连接管理",
														"删除了一条数据库连接信息",
														"db_config_connect",
														id,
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
									//节点 Name[结束] Type[End] External属性为空
								}
							);
						}
						//节点 Name[结束] Type[End] External属性为空
					}
				}
			);
		}

		return;
	}
,
	//作者：sunsheen
	//创建时间：2017-11-01 09:45:40
	//描述：
	getDriver:function(){
		var str = "";

		// 得到表单的值 
		data = FORM.getFormValue(
			"database_type"
		);
		var driver="";
		if(data=='POSTGRESQL'){
		  driver='org.postgresql.Driver';
		}else if(data=='ORACLE'){
		  driver='oracle.jdbc.driver.OracleDriver';
		}else if(data=='SQLSERVER'){
		  driver='com.microsoft.sqlserver.jdbc.SQLServerDriver';
		}else if(data=='MYSQL'){
		  driver='com.mysql.jdbc.Driver';
		}
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"database_driver",
			driver
		);
		// 得到表单的值 
		str = FORM.getFormValue(
			"database_type"
		);
		
		FORM.setFormValue("connect_method","");
		if(str=="ORACLE"){
			var jsona={code:"SSID",text:"SSID"};
			var jsonb={code:"SERVICE_NAME",text:"SERVICE_NAME"};
			var data=new Array();
			data.push(jsona);
			data.push(jsonb);
			var selectInfo = JFUI.getCmp("connect_method");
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
			FORM.setFormValue("connect_method","SERVICE_NAME");
		}else if(str=="MONGODB"){
			var jsona={code:"Y",text:"开启认证"};
			var jsonb={code:"N",text:"未开启认证"};
			var data=new Array();
			data.push(jsona);
			data.push(jsonb);
			var selectInfo = JFUI.getCmp("connect_method");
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
			FORM.setFormValue("connect_method","N");
		
		}else{
			var data=new Array();
			var selectInfo = JFUI.getCmp("connect_method");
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
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-01-29 11:26:02
	//描述：
	init:function(){
		// 重置表单 
		FORM.reset(
			"form1"
		);
		// 设置表单中所有表单项都启用或禁用 
		FORM.setDisabled(
			"form1",
			true
		);
		// 顶部工具条按钮取消操作 
		TOPBAR.cancel();
		// 重新加载表格的数据 
		GRID.reload(
			"Grid1"
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-06-27 17:35:57
	//描述：
	onready:function(){
		// 设置表单中所有表单项都启用或禁用 
		FORM.setDisabled(
			"form1",
			true
		);

		return;
	}
,
	//作者：sunsheen
	//创建时间：2017-10-20 15:31:07
	//描述：
	queryDatabase:function(e,keys){
		// 得到表单的值 
		name = FORM.getFormValue(
			"name"
		);
		// 得到表单的值 
		db_classify1 = FORM.getFormValue(
			"db_classify1"
		);
		// 合并两个JSON的值，覆盖目标对象中的属性 
		data = JSONUTIL.apply(
			{name:name},
			{db_classify1:db_classify1}
		);
		// 删除表格所有行 
		GRID.removeAllRow(
			"Grid1"
		);
		// 通过参数加载表格的数据 
		GRID.reloadWithData(
			"Grid1",
			data
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-01-29 14:00:15
	//描述：
	save:function(){
		// 验证id为formId的表单的输入是否合法 
		isValid = FORM.valid(
			"form1"
		);
		if(isValid){
			// 根据传入的表单名，取得该表单所有的值 
			formData = FORM.getFormDataMapping(
				"form1"
			);
			// 调用sql语句返回List,可匿名调用 
			SERVER.getList$(
				{
					sqlid:"ConnectionMgr.checkConnName",
					data:{connect_name:formData.connect_name},
					callBack:function(ret1){
						if(ret1[0].get("cNum") == 0){
							HKBDP_HKFrame_Common_CommonPage_CommonUtils.saveFormData(
								formData,
								"com.sunsheen.hearken.common.commondb.db_config_connect",
								"insert",
								{},
								function(ret){
									if(ret.get("retcode")=="1"){
										HKBDP_HKFrame_Common_CommonLog_LogControl.saveLog(
											"insert",
											"数据库连接管理",
											"新增了一条数据库连接信息："+formData.database_name,
											"db_config_connect",
											formData.connect_id,
											"成功"
										);
										// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
										MSG.tip(
											ret.get("retmsg")
										);
										HKBDP_HKFrame_Common_CommonDB_DatabaseManage.init();
										// 顶部工具条按钮取消操作 
										TOPBAR.cancel();
									}else{
										HKBDP_HKFrame_Common_CommonLog_LogControl.saveLog(
											"insert",
											"元数据分类管理",
											"新增了一条元数据分类："+formData.database_name,
											"db_config_connect",
											formData.connect_id,
											"失败"
										);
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
								"该连接名称已存在！请重新命名！"
							);
						}
						//节点 Name[结束] Type[End] External属性为空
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
	//作者：Administrator
	//创建时间：2015-04-30 09:55:55
	//描述：
	treeClick:function(node){
		var treeData = 0;

		// 得到当前行选中的数据 
		gridData = GRID.getCurrentRowData(
			"Grid1"
		);
		var theDBType = gridData.database_type;
		if(theDBType == 'ORACLE'){
			var jsona={code:"SSID",text:"SSID"};
			var jsonb={code:"SERVICE_NAME",text:"SERVICE_NAME"};
			var data=new Array();
			data.push(jsona);
			data.push(jsonb);
			var selectInfo = JFUI.getCmp("connect_method");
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
		}else if(theDBType == 'MONGODB'){
			var jsona={code:"Y",text:"开启认证"};
			var jsonb={code:"N",text:"未开启认证"};
			var data=new Array();
			data.push(jsona);
			data.push(jsonb);
			var selectInfo = JFUI.getCmp("connect_method");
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
			
		}
		// 重置表单 
		FORM.reset(
			"form1"
		);
		// 设置表单中所有表单项的值 
		FORM.setFormValues(
			"form1",
			gridData
		);
		// 顶部工具条按钮取消操作 
		TOPBAR.cancel();

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-01-29 14:49:55
	//描述：
	update:function(){
		// 验证id为formId的表单的输入是否合法 
		isValid = FORM.valid(
			"form1"
		);
		if(isValid){
			// 根据传入的表单名，取得该表单所有的值 
			formData = FORM.getFormDataMapping(
				"form1"
			);
			HKBDP_HKFrame_Common_CommonPage_CommonUtils.saveFormData(
				formData,
				"com.sunsheen.hearken.common.commondb.db_config_connect",
				"update",
				{},
				function(ret){
					if(ret.get("retcode")=="1"){
						HKBDP_HKFrame_Common_CommonLog_LogControl.saveLog(
							"update",
							"数据库连接管理",
							"修改了一条数据库连接信息："+formData.database_name,
							"db_config_connect",
							formData.connect_id,
							"成功"
						);
						// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
						MSG.tip(
							ret.get("retmsg")
						);
						HKBDP_HKFrame_Common_CommonDB_DatabaseManage.init();
						// 顶部工具条按钮取消操作 
						TOPBAR.cancel();
					}else{
						HKBDP_HKFrame_Common_CommonLog_LogControl.saveLog(
							"update",
							"数据库连接管理",
							"修改了一条数据库连接信息："+formData.database_name,
							"db_config_connect",
							formData.connect_id,
							"失败"
						);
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
				"请检查表单输入项！"
			);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-06-27 17:50:00
	//描述：
	updatebefore:function(){
		// 得到表单的值 
		id = FORM.getFormValue(
			"connect_id"
		);
		if(id!=null && id !=""){
			// 调用sql语句返回Map 
			SERVER.getMap(
				{
					sqlid:"ComClassConnection.delconfigjudge",
					data:{connect_id:id},
					callBack:function(ret1){
						// 调用该构件将传入的Map对象转换成Json 
						count = BASE.convertMapToJson(
							ret1
						);
						if(count&&count.bol>0){
							// 调用该构件弹出确认信息提示框 
							MSG.confirm(
								"该数据库连接已经在使用中，是否确认修改？",
								function(ret1){
									if(ret1=='yes'){
										// 设置表单中所有表单项都启用或禁用 
										FORM.setDisabled(
											"form1",
											false
										);
									}else{
										// 顶部工具条按钮取消操作 
										TOPBAR.cancel();
									}
									//节点 Name[结束] Type[End] External属性为空
								}
							);
						}else{
							// 设置表单中所有表单项都启用或禁用 
							FORM.setDisabled(
								"form1",
								false
							);
						}
						//节点 Name[结束] Type[End] External属性为空
					}
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择数据进行修改！",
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
