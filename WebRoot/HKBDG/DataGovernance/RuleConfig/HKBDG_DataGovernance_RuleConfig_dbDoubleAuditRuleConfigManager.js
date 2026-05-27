var HKBDG_DataGovernance_RuleConfig_dbDoubleAuditRuleConfigManager = {
	//global variables ---------------------
	auditRule:{},
	auditCondition:{},
	earlyWarning:{},
	//end ----------------------------------

	//作者：14902
	//创建时间：2018-08-28 16:53:09
	//描述：
	addRow:function(){
		// 在表格的最后新增空行 
		EDITGRID.addRowAfter(
			"AuditConditionEditGrid",
			null
		);

		return;
	}
,
	//作者：14902
	//创建时间：2018-08-29 17:29:27
	//描述：
	addRule:function(){
		// 验证id为formId的表单的输入是否合法 
		isValid = FORM.valid(
			"formEuah"
		);
		if(isValid == true){
			// 根据传入的表单名，取得该表单所有的值 
			auditRule = FORM.getFormDataMapping(
				"formEuah"
			);
			// 得到本页表格中所有的数据 
			auditCondition = GRID.getDatas(
				"AuditConditionEditGrid"
			);
			function hasPrimaryKey(auditCondition) {
				return auditCondition
					.filter(a => a["is_primary"] != 0)
					.length != 0;
			}
			
			function hasRepeatRecord(auditCondition) {
				var fieldASet = auditCondition.map(a=>a["a_field"]).sort()
				var fieldBSet = auditCondition.map(a=>a["b_field"]).sort()
				
				for (var i = 0; i < fieldASet.length - 1; i++) {
					if (fieldASet[i] === fieldASet[i+1]) {
						return fieldASet[i];
					}
				}
				
				for (var i = 0; i < fieldBSet.length - 1; i++) {
					if (fieldBSet[i] === fieldBSet[i+1]) {
						return fieldBSet[i];
					}
				}
				
				return false;
			}
			
			function isNotMatch(auditCondition) {
				var fieldASet = auditCondition.map(a=>a["a_field"].toLowerCase())
				var fieldBSet = auditCondition.map(a=>a["b_field"].toLowerCase())
				
				for (var i = 0; i < fieldASet.length; i++) {
					if (fieldASet[i] !== fieldBSet[i]) {
						return [fieldASet[i], fieldBSet[i]]
					}
				}
				return false;
			}
			
			function filterAuditCondition(auditCondition) {
				return auditCondition.map(a => {
					a["is_primary"] = a["is_primary"] == 0 ? false : true;
					return a;
				})
			}
			
			var auditType = auditRule["audit_rule_type"]
			console.log(auditType)
			var isNeedCheck = auditType === "double"
			
			if (isNeedCheck) {
				if (!hasPrimaryKey(auditCondition)) {
					MSG.error("请设置主键")
					return;
				}
				var repeat = hasRepeatRecord(auditCondition);
				if (repeat) {
					MSG.error("发现重复的字段映射：" + repeat)
					return;
				}
				
				var notMatch = isNotMatch(auditCondition);
				if (notMatch) {
					MSG.error("不匹配的字段映射：" + notMatch)
					return;
				}
			}
			
			auditCondition = filterAuditCondition(auditCondition)
			
			function assembleAuditParam(auditRule, keys) {
				var auditParam = {};
				for (var i = 0; i < keys.length; i++) {
					auditParam[keys[i]] = auditRule[keys[i]]
				}
				return auditParam;
			}
			
			auditParam = assembleAuditParam(auditRule, ['a_connect_id','a_table_name','b_connect_id','b_table_name', 'rescatalogname']);
			auditParam['fieldTuples'] = auditCondition;
			auditRule['audit_rule_params'] = JSON.stringify(auditParam)
			auditRule['glue_type']='N'
			this.auditRule = auditRule
			console.log(this.auditRule)
			// 调用服务器组件方法 
			SERVER.call(
				{
					component:"com.sunsheen.jfids.bigdata.govern.audit.rule.audit.AuditRuleConfigManager",
					method:"add",
					data:[this.auditRule],
					callBack:function(ret1,ret2,ret3,ret4,ret5){
						if(ret1.get("code") == "200"){
							// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
							MSG.tip(
								ret1.get("msg") 
							);
							// 刷新当前框架 
							TOPBAR.refresh();
						}else{
							// 调用该构件弹出警告信息提示框 
							MSG.alert(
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
				"请输入必填项"
			);
		}

		return;
	}
,
	//作者：14902
	//创建时间：2018-09-12 15:25:34
	//描述：
	beforeAddRule:function(){
		// 设置表单中所有表单项都启用或禁用 
		FORM.setDisabled(
			"formEuah",
			false
		);
		// 重置表单 
		FORM.reset(
			"formEuah"
		);
		// 删除表格所有行 
		GRID.removeAllRow(
			"AuditConditionEditGrid"
		);

		return;
	}
,
	//作者：14902
	//创建时间：2018-09-14 14:12:34
	//描述：
	beforeUpdateRule:function(){
		// 得到当前选中行（多行）的数据 
		rules = GRID.getCurrentRowsData(
			"audit_rule"
		);
		if(rules.length > 0){
			// 设置表单中所有表单项都启用或禁用 
			FORM.setDisabled(
				"formEuah",
				false
			);
			// 禁用和启用表单项 
			FORM.setFieldDisabled(
				"jobGroup",
				true
			);
		}else{
			// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
			MSG.tip(
				"请选择稽核规则"
			);
			return
		}

		return;
	}
,
	//作者：14902
	//创建时间：2018-09-12 14:25:15
	//描述：
	delRule:function(){
		// 得到当前选中行（多行）的数据 
		rules = GRID.getCurrentRowsData(
			"audit_rule"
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
						component:"com.sunsheen.jfids.bigdata.govern.audit.rule.audit.AuditRuleConfigManager",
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
									"audit_rule"
								);
							}else{
								//显示带有一段消息和一个确认按钮的警告框
								window.alert(
									ret1.get("msg") 
								);
							}
							//节点 Name[Copy_1_结束] Type[End] External属性为空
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
	//作者：14902
	//创建时间：2018-08-28 16:56:49
	//描述：
	deleteRow:function(){
		// 在表格当前选中行进行删除，不保留modify的信息 
		EDITGRID.removeRow(
			"AuditConditionEditGrid"
		);

		return;
	}
,
	//作者：14902
	//创建时间：2018-08-31 14:44:13
	//描述：
	onPageReady:function(){
		$.ajax({
		    url: "./api/rest/rule/config/ruleList/db/audit",
		    async: false,//同步方式发送请求，true为异步发送
		    type: "GET",
		    data: {type: 'double'},
		    success: function (ret) {
		    var selectInfo = JFUI.getCmp("executorHandler");
		        var store=new JFUI.data.SimpleStore({
		            fields: [{
		                name: 'code',
		                mapping: 'code'
		            },{
		                name: 'text',
		                mapping: 'text'
		            }],
		            data:ret
		        });
		        selectInfo.bindStore(store,false);
		 }
		 });
		// 设置表单中所有表单项都启用或禁用 
		FORM.setDisabled(
			"formEuah",
			true
		);

		return;
	}
,
	//作者：14902
	//创建时间：2018-08-29 09:25:45
	//描述：
	onSelectADBType:function(){
		var data = "";

		// 得到表单的值 
		data = FORM.getFormValue(
			"a_connect_id"
		);
		// 清空原combo的数据，重新加载url，重载下拉列表数据 
		COMBO.reload(
			"a_table_name",
			"./data/ComboData.svt?component=com.sunsheen.hearken.common.commondb.reloadCombo.C_com_pageDataListServ",
			{type:"getTablesList",connect_id:data}
		);

		return;
	}
,
	//作者：14902
	//创建时间：2018-08-29 14:34:20
	//描述：
	onSelectATable:function(){
		var table_name = "";
		var db_type = "";

		// 得到表单的值 
		table_name = FORM.getFormValue(
			"a_table_name"
		);
		// 得到表单的值 
		db_type = FORM.getFormValue(
			"a_connect_id"
		);
		// 清空原combo的数据，重新加载url，重载下拉列表数据 
		COMBO.reload(
			"a_fields",
			"./data/ComboData.svt?component=com.sunsheen.hearken.common.commondb.reloadCombo.C_com_pageDataListServ",
			{type:"getSourceFieldsList","connect_id":db_type,"dbTableId":table_name}
		);

		return;
	}
,
	//作者：14902
	//创建时间：2018-08-29 14:32:28
	//描述：
	onSelectBDBType:function(){
		var data = "";

		// 得到表单的值 
		data = FORM.getFormValue(
			"b_connect_id"
		);
		// 清空原combo的数据，重新加载url，重载下拉列表数据 
		COMBO.reload(
			"b_table_name",
			"./data/ComboData.svt?component=com.sunsheen.hearken.common.commondb.reloadCombo.C_com_pageDataListServ",
			{type:"getTablesList",connect_id:data}
		);

		return;
	}
,
	//作者：14902
	//创建时间：2018-08-29 14:34:29
	//描述：
	onSelectBTable:function(){
		// 得到表单的值 
		table_name = FORM.getFormValue(
			"b_table_name"
		);
		// 得到表单的值 
		db_type = FORM.getFormValue(
			"b_connect_id"
		);
		// 清空原combo的数据，重新加载url，重载下拉列表数据 
		COMBO.reload(
			"b_fields",
			"./data/ComboData.svt?component=com.sunsheen.hearken.common.commondb.reloadCombo.C_com_pageDataListServ",
			{type:"getSourceFieldsList","connect_id":db_type,"dbTableId":table_name}
		);

		return;
	}
,
	//作者：14902
	//创建时间：2018-09-19 16:03:20
	//描述：
	pause:function(){
		// 得到当前选中行（多行）的数据 
		rules = GRID.getCurrentRowsData(
			"audit_rule"
		);
		if(rules.length>0){
			var auditRuleId = rules[0]["audit_rule_id"]
			$.ajax({
			    url: "./api/rest/audit/task/pause",
			    async: false,//同步方式发送请求，true为异步发送
			    type: "GET",
			    data: {"auditRuleId": auditRuleId},
			    success: function (ret) {
			    	MSG.tip("任务暂停成功！")
			    },
			    error: function(err) {
			    	MSG.tip("任务暂停失败！")
			    }
			 });
			// 重新加载表格的数据 
			GRID.reload(
				"audit_rule"
			);
		}else{
			// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
			MSG.tip(
				"请选择要修改的数据"
			);
		}

		return;
	}
,
	//作者：14902
	//创建时间：2018-09-19 16:03:44
	//描述：
	resume:function(){
		// 得到当前选中行（多行）的数据 
		rules = GRID.getCurrentRowsData(
			"audit_rule"
		);
		if(rules.length>0){
			var auditRuleId = rules[0]["audit_rule_id"]
			$.ajax({
			    url: "./api/rest/audit/task/resume",
			    async: false,//同步方式发送请求，true为异步发送
			    type: "GET",
			    data: {"auditRuleId": auditRuleId},
			    success: function (ret) {
			    	MSG.tip("任务恢复成功！")
			    },
			    error: function(err) {
			    	MSG.tip("任务恢复失败！")
			    }
			 });
			// 重新加载表格的数据 
			GRID.reload(
				"audit_rule"
			);
		}else{
			// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
			MSG.tip(
				"请选择要修改的数据"
			);
		}

		return;
	}
,
	//作者：14902
	//创建时间：2018-09-12 11:40:03
	//描述：
	rowClick:function(){
		// 设置表单中所有表单项都启用或禁用 
		FORM.setDisabled(
			"formEuah",
			true
		);
		// 得到当前行选中的数据 
		rule = GRID.getCurrentRowData(
			"audit_rule"
		);
		// 设置表单中所有表单项的值 
		FORM.setFormValues(
			"formEuah",
			rule
		);
		var cron = FORM.getFormValue("jobCron")
		var cron_cn = cronstrue.toString(cron, { locale:"zh_CN"});
		FORM.setFormValue("jobCron_cn",cron_cn);
		
		var audit_rule_params = JSON.parse(rule["audit_rule_params"]);
		FORM.setFormValue("a_connect_id", audit_rule_params["a_connect_id"])
		FORM.setFormValue("b_connect_id", audit_rule_params["b_connect_id"])
		
		this.onSelectADBType()
		
		FORM.setFormValue("a_table_name", audit_rule_params["a_table_name"])
		FORM.setFormValue("b_table_name", audit_rule_params["b_table_name"])
		FORM.setFormValue("rescatalogname", audit_rule_params["rescatalogname"])
		
		var fieldTuples = audit_rule_params["fieldTuples"]
		
		GRID.removeAllRow("AuditConditionEditGrid");
		for (var i = 0; i < fieldTuples.length; i++) {
			fieldTuples[i]["$MODE"]="new"
			GRID.insertRow("AuditConditionEditGrid",fieldTuples[i], i)
		}
		
		this.onSelectATable()
		this.onSelectBTable()

		return;
	}
,
	//作者：14902
	//创建时间：2018-10-19 11:23:00
	//描述：
	selectRestcat:function(){
		// 打开一个浮动的子窗口 
		DIALOG.show(
			{
				url:"HKBDG/DataGovernance/RuleConfig/resourceTree.xhtml",
				window:"window",
				width:600,
				height:600,
				title:"资源目录",
				callBack:function(ret){
					if (ret == null)
						return
					
					var comrescatalogid = ret['id']
					var name = ret['dataclassname']
					FORM.setFormValue('rescatalogname', name)
					
					function callback(ret) {
						FORM.setFormValue('b_connect_id', ret['connection_id'])
					    FORM.setFormValue('b_table_name', ret['dataclassid'])
					    var table_name = "";
						var db_type = "";
					
						// 得到表单的值 
						table_name = FORM.getFormValue(
							"b_table_name"
						);
						// 得到表单的值 
						db_type = FORM.getFormValue(
							"b_connect_id"
						);
						// 清空原combo的数据，重新加载url，重载下拉列表数据 
						COMBO.reload(
							"b_fields",
							"./data/ComboData.svt?component=com.sunsheen.hearken.common.commondb.reloadCombo.C_com_pageDataListServ",
							{type:"getSourceFieldsList","connect_id":db_type,"dbTableId":table_name}
						);
					}
					
					$.ajax({
					    url: "./api/rest/rescatalog/dbconfig",
					    async: false,//同步方式发送请求，true为异步发送
					    type: "GET",
					    data: {'rescatalogId': comrescatalogid},
					    success: function (ret) {
					    	callback(ret)
					 	}
					 });
				}
			}
		);

		return;
	}
,
	//作者：14902
	//创建时间：2018-09-19 15:56:19
	//描述：
	trigger:function(){
		// 得到当前选中行（多行）的数据 
		rules = GRID.getCurrentRowsData(
			"audit_rule"
		);
		if(rules.length>0){
			var auditRuleId = rules[0]["audit_rule_id"]
			console.log(auditRuleId)
			$.ajax({
			    url: "./api/rest/audit/task/trigger",
			    async: false,//同步方式发送请求，true为异步发送
			    type: "GET",
			    data: {auditRuleId: auditRuleId},
			    success: function (ret) {
			    	MSG.tip("手动执行成功！")
			    },
			    error: function(err) {
			    	MSG.tip("手动执行失败！")
			    }
			 });
			// 重新加载表格的数据 
			GRID.reload(
				"audit_rule"
			);
		}else{
			// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
			MSG.tip(
				"请选择要修改的数据"
			);
		}

		return;
	}
,
	//作者：14902
	//创建时间：2018-09-12 15:52:44
	//描述：
	updateRule:function(){
		// 得到当前选中行（多行）的数据 
		rules = GRID.getCurrentRowsData(
			"audit_rule"
		);
		if(rules.length > 0){
			// 验证id为formId的表单的输入是否合法 
			isValid = FORM.valid(
				"formEuah"
			);
			if(isValid == true){
				// 根据传入的表单名，取得该表单所有的值 
				auditRule = FORM.getFormDataMapping(
					"formEuah"
				);
				// 得到本页表格中所有的数据 
				auditCondition = GRID.getDatas(
					"AuditConditionEditGrid"
				);
				function hasPrimaryKey(auditCondition) {
					return auditCondition
						.filter(a => a["is_primary"] != 0)
						.length != 0;
				}
				
				function hasRepeatRecord(auditCondition) {
					var fieldASet = auditCondition.map(a=>a["a_field"]).sort()
					var fieldBSet = auditCondition.map(a=>a["b_field"]).sort()
					
					for (var i = 0; i < fieldASet.length - 1; i++) {
						if (fieldASet[i] === fieldASet[i+1]) {
							return fieldASet[i];
						}
					}
					
					for (var i = 0; i < fieldBSet.length - 1; i++) {
						if (fieldBSet[i] === fieldBSet[i+1]) {
							return fieldBSet[i];
						}
					}
					
					return false;
				}
				
				function isNotMatch(auditCondition) {
					var fieldASet = auditCondition.map(a=>a["a_field"].toLowerCase())
					var fieldBSet = auditCondition.map(a=>a["b_field"].toLowerCase())
					
					for (var i = 0; i < fieldASet.length; i++) {
						if (fieldASet[i] !== fieldBSet[i]) {
							return [fieldASet[i], fieldBSet[i]]
						}
					}
					return false;
				}
				
				function filterAuditCondition(auditCondition) {
					return auditCondition.map(a => {
						a["is_primary"] = a["is_primary"] == 0 ? false : true;
						return a;
					})
				}
				
				var auditType = auditRule["audit_rule_type"]
				console.log(auditType)
				var isNeedCheck = auditType === "double"
				
				if (isNeedCheck) {
					if (!hasPrimaryKey(auditCondition)) {
						MSG.error("请设置主键")
						return;
					}
					var repeat = hasRepeatRecord(auditCondition);
					if (repeat) {
						MSG.error("发现重复的字段映射：" + repeat)
						return;
					}
					
					var notMatch = isNotMatch(auditCondition);
					if (notMatch) {
						MSG.error("不匹配的字段映射：" + notMatch)
						return;
					}
				}
				
				auditCondition = filterAuditCondition(auditCondition)
				
				function assembleAuditParam(auditRule, keys) {
					var auditParam = {};
					for (var i = 0; i < keys.length; i++) {
						auditParam[keys[i]] = auditRule[keys[i]]
					}
					return auditParam;
				}
				
				auditParam = assembleAuditParam(auditRule, ['a_connect_id','a_table_name','b_connect_id','b_table_name', 'early_warning_rule', 'rescatalogname']);
				auditParam['fieldTuples'] = auditCondition;
				auditRule['audit_rule_params'] = JSON.stringify(auditParam)
				auditRule['glue_type']='N'
				this.auditRule = auditRule
				console.log(this.auditRule)
				// 调用服务器组件方法 
				SERVER.call(
					{
						component:"com.sunsheen.jfids.bigdata.govern.audit.rule.audit.AuditRuleConfigManager",
						method:"update",
						data:[this.auditRule],
						callBack:function(ret1,ret2,ret3,ret4,ret5){
							if(ret1.get("code") == "200"){
								// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
								MSG.tip(
									ret1.get("msg") 
								);
								// 重新加载表格的数据 
								GRID.reload(
									"audit_rule"
								);
							}else{
								// 调用该构件弹出警告信息提示框 
								MSG.alert(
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
					"请输入必填项"
				);
			}
		}else{
			// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
			MSG.tip(
				"请选择稽核规则"
			);
		}

		return;
	}
,
}
