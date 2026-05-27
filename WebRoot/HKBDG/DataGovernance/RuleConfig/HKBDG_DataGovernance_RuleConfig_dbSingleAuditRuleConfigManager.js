var HKBDG_DataGovernance_RuleConfig_dbSingleAuditRuleConfigManager = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：14902
	//创建时间：2018-09-19 16:58:51
	//描述：
	onPageReady:function(){
		$.ajax({
		    url: "./api/rest/rule/config/ruleList/db/audit",
		    async: false,//同步方式发送请求，true为异步发送
		    type: "GET",
		    data: {type: 'single'},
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
	//创建时间：2018-09-20 14:27:18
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
		FORM.setFormValue("a_table_name", audit_rule_params["a_table_name"])
		FORM.setFormValue("rescatalogname", audit_rule_params["rescatalogname"])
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
		var fieldTuples = audit_rule_params["fieldTuples"]
		
		GRID.removeAllRow("AuditConditionEditGrid");
		for (var i = 0; i < fieldTuples.length; i++) {
			fieldTuples[i]["$MODE"]="new"
			GRID.insertRow("AuditConditionEditGrid",fieldTuples[i], i)
		}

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
						FORM.setFormValue('a_connect_id', ret['connection_id'])
					    FORM.setFormValue('a_table_name', ret['dataclassid'])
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
}
