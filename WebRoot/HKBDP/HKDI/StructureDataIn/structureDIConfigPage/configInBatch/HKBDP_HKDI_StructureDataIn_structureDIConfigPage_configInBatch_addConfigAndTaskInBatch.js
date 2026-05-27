$import("HKBDP/HKFrame/Common/CommonPage/HKBDP_HKFrame_Common_CommonPage_TreeUtils.js");
var HKBDP_HKDI_StructureDataIn_structureDIConfigPage_configInBatch_addConfigAndTaskInBatch = {
	//global variables ---------------------
	sourceTablesMaps:{},
	configMaps:new Map(),
	//end ----------------------------------

	//作者：51052
	//创建时间：2018-11-22 18:48:31
	//描述：
	addCatalogsToConfig:function(){
		if(FORM.getFormValue("sourceConnect")==""){
			MSG.alert("请先选择源库！");
			return;
		}
		// 得到当前选中行（多行）的数据 
		catalogsData = GRID.getCurrentRowsData(
			"GridkJwO"
		);
		_this = this;
		if(catalogsData==""){
			MSG.alert("请先选择资料集！");
			return;
		}
		
		//准备前缀、后缀以及采用的名称
		var cleft = FORM.getFormValue("cleft");
		var cright = FORM.getFormValue("cright");
		var cuse = FORM.getFormValue("cuse");
		var cmiddle = "";
		//判断增量
		var incremental = FORM.getFormValue("incrementalForm");
		var incremental_field = "";
		if(incremental == "Y"){
			incremental_field = FORM.getFormValue("incremental_fieldForm");
		}
		//判断是否定时
		var is_scheduling = FORM.getFormValue("is_schedulingForm");
		var jobDesc = "";
		var jobGroup = "";
		var jobCron = "";
		if(is_scheduling == "Y"){
			var jobGroup = FORM.getFormValue("jobGroupForm");
			var jobCron = FORM.getFormValue("jobCronForm");
		}
		//循环判断
		for(var i =0;i<catalogsData.length;i++){
			var catalogMsgData = catalogsData[i];
			//判断该资料集是否已在配置中；若已存在，则不处理
			if(!(_this.configMaps.get(catalogMsgData.comrescatalogid)===undefined)){
				continue;
			}
			if(cuse == "dataclassname"){
				cmiddle = catalogMsgData.dataclassname;
			}else{
				cmiddle = catalogMsgData.dataclassid;
			}
			if(is_scheduling == "Y"){
				var jobDesc = cleft+cmiddle+cright+"_调度任务";
			}
			//组装数据
			var rowData = {
				comrescatalogid : catalogMsgData.comrescatalogid,
				in_db_config_name : cleft+cmiddle+cright,
				source_table_name : getSourceDataByTarget(catalogMsgData.dataclassid),
				dataclassname : catalogMsgData.dataclassname,
				target_table_name : catalogMsgData.dataclassid,
				incremental : incremental,
				incremental_field : incremental_field,
				descr : "通过批量新增的配置",
				is_scheduling : is_scheduling,
				jobDesc : jobDesc,
				jobGroup : jobGroup,
				jobCron : jobCron
			};
			EDITGRID.addRow("EditGridWsDO","after",rowData);
			_this.configMaps.set(catalogMsgData.comrescatalogid,catalogMsgData.comrescatalogid);
		}
		function getSourceDataByTarget(targetName){
			var tleft = FORM.getFormValue("tleft");
			
			if(tleft!=""){
				var targetNameWithoutL = targetName.substring(tleft.length);
				var sourceTableNameString = _this.sourceTablesMaps[targetNameWithoutL.toLowerCase()];
				if(sourceTableNameString === undefined){
					sourceTableNameString = _this.sourceTablesMaps[targetNameWithoutL.toUpperCase()];
				}
				return sourceTableNameString;
			}else{
				var sourceTableNameString = _this.sourceTablesMaps[targetName.toLowerCase()];
				if(sourceTableNameString === undefined){
					sourceTableNameString = _this.sourceTablesMaps[targetName.toUpperCase()];
				}
				return sourceTableNameString;
			}
		}

		return;
	}
,
	//作者：51052
	//创建时间：2018-11-29 11:19:39
	//描述：
	afterChangeIncField:function(){
		var rowNum = EDITGRID.getActiveEditorRow("EditGridWsDO");
		GRID.setCellBackGroundColor("EditGridWsDO",rowNum,"incremental_field","#FFFFFF");

		return;
	}
,
	//作者：51052
	//创建时间：2018-09-03 11:26:30
	//描述：
	catalogTreeClick:function(node,e){
		var treeData;
		if(node.attributes.data!=undefined){
			treeData = node.attributes.data;
			// 重新加载表格的数据,重新指定url 
			GRID.reload(
				"GridkJwO",
				"./data/GridData.svt?sqlid=SDITaskConfigMgrSql.selectCByTypeNinConfig",
				{rescatatypeid:treeData.id}
			);
		}

		return;
	}
,
	//作者：51052
	//创建时间：2018-11-28 17:25:25
	//描述：
	changeCron:function(){
		var currentIndexs = GRID.getCurrentRowsIndex("EditGridWsDO");
		if(currentIndexs == ""){
			MSG.alert("请先选中数据！");
			return;
		}
		var tValue = FORM.getFormValue("jobCronForm");
		//表格，行号，数据索引，设置的值
		for(var i=0;i<currentIndexs.length;i++){
			EDITGRID.setCellData("EditGridWsDO",currentIndexs[i],"jobCron",tValue);
		}

		return;
	}
,
	//作者：51052
	//创建时间：2018-11-28 17:08:04
	//描述：
	changeIncremental:function(){
		var currentIndexs = GRID.getCurrentRowsIndex("EditGridWsDO");
		if(currentIndexs == ""){
			MSG.alert("请先选中数据！");
			return;
		}
		var tValue = FORM.getFormValue("incrementalForm");
		//表格，行号，数据索引，设置的值
		for(var i=0;i<currentIndexs.length;i++){
			EDITGRID.setCellData("EditGridWsDO",currentIndexs[i],"incremental",tValue);
		}

		return;
	}
,
	//作者：51052
	//创建时间：2018-11-28 17:24:33
	//描述：
	changeIsScheduling:function(){
		var currentIndexs = GRID.getCurrentRowsIndex("EditGridWsDO");
		if(currentIndexs == ""){
			MSG.alert("请先选中数据！");
			return;
		}
		var tValue = FORM.getFormValue("is_schedulingForm");
		//表格，行号，数据索引，设置的值
		for(var i=0;i<currentIndexs.length;i++){
			EDITGRID.setCellData("EditGridWsDO",currentIndexs[i],"is_scheduling",tValue);
		}

		return;
	}
,
	//作者：51052
	//创建时间：2018-11-28 18:48:43
	//描述：
	checkInc:function(){
		var gridDatas = GRID.getDatas("EditGridWsDO");
		var formData = FORM.getFormDataMapping("formxecX");
		
		if(gridDatas == ""){
			MSG.alert("表格中无数据，不能检查！");
			return;
		}
		//组装json对象
		//组装配置数组
		var configArray = new Array();
		for(var ii = 0;ii<gridDatas.length;ii++){
			if(gridDatas[ii].incremental == "N"){
				continue;
			}	
			var configMapJson = {
				grid_index : ii,
				in_db_config_name : gridDatas[ii].in_db_config_name,
				source_table_name : gridDatas[ii].source_table_name,
				incremental_field : gridDatas[ii].incremental_field
			} 
			configArray.push(gridDatas[ii]);
		}
		if(configArray.length==0){
			MSG.alert("没有增量的配置，不需检查！");
			return;
		}
		//组装json格式
		var postJsonString = {
			reqType : "checkConfigIncremental",
			reqData : {
				sourceDBType : formData.sourceDBType,							//源数据库类型（可选值：ORACLE、MYSQL、POSTGRES、SQLSERVER）
				sourceDBConnId : formData.sourceConnect,							//源数据库连接id
				configTaskList : configArray
			}
		};
		var postJson = JSON.stringify(postJsonString);
		var myMask = new JFUI.LoadMask(JFUI.getBody(), {
			msg    : "正在执行,请等待...",//你要写成Loading...也可以
			msgCls : 'z-index:10000;'
		});
		myMask.show();
		//生成源表列表
		$.ajax({
		    type: "POST",
		    url: "./sdiMgrServlet.svt",
		    contentType: 'application/json',
		    data:postJson,
		    dataType: "text",
		    success: function(data, textStatus, jqXHR) {
		    	myMask.hide();
		        //var obj = data;
		        var obj = JSON.parse(data);
		        if(obj.retCode=="500"){
		        	showExceptionMsg(obj)
		        	//MSG.alert(obj.retMsg);
		        	//在页面中标识出有异常的记录
		        	logoErrorData(obj.retData);
		        }else{
		        	MSG.tip(obj.retMsg);
		        	
		        	//setSourceTablesObject(obj.retData);
		        }
		    }
		});
		function showExceptionMsg(retJson){
			retJson.retmsg = retJson.retMsg;
			DIALOG.show({
				url:"HKBDP/HKFrame/Common/CommonPage/MessagePage/messagePage.xhtml",
				window:window,
				width:800,
				height:600,
				iconCls:"\"\"",
				title:"\"结果信息\"",
					data:retJson,
					maximizable:true,
					minimizable:true,
					callBack:function(ret1){
					}
				}
			);
		}
		
		//将检查有误的数据标红 以及将无时间类型字段的表设置为全量
		function logoErrorData(indexData){
			GRID.clearSelections("EditGridWsDO");
			var errorString = indexData.split(";")[0];
			var nullDateString = indexData.split(";")[1];
			if(errorString!=""&&errorString!=null){
				//设置异常列背景为红色
				var indexErrorArray = errorString.split(",");
				for(var i = 0;i<indexErrorArray.length;i++){
					GRID.setCellBackGroundColor("EditGridWsDO",indexErrorArray[i],"incremental_field","#FF0000");
				}
			}
			if(nullDateString!=""&&nullDateString!=null){
				//设置无时间类型的为全量，置空增量字段
				var indexNullDateArray = nullDateString.split(",");
				for(var i = 0;i<indexNullDateArray.length;i++){
					EDITGRID.setCellData("EditGridWsDO", indexNullDateArray[i], "incremental", "N");
					EDITGRID.setCellData("EditGridWsDO", indexNullDateArray[i], "incremental_field", "");
				}
			}
		}

		return;
	}
,
	//作者：51052
	//创建时间：2018-08-23 08:56:48
	//描述：
	chooseSourceDBType:function(){
		// 得到表单的值 
		sourceDBType = FORM.getFormValue(
			"sourceDBType"
		);
		// 清空原combo的数据，重新加载url，重载下拉列表数据 
		COMBO.reload(
			"sourceConnect",
			"./data/ComboData.svt?sqlid=DBConnect.dbList",
			{database_type:sourceDBType}
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-11-23 16:21:18
	//描述：
	deleteRow:function(){
		// 得到当前选中行（多行）的行号 
		gridIndex = GRID.getCurrentRowsIndex(
			"EditGridWsDO"
		);
		if(gridIndex == ""){
			MSG.alert("没有选择任何数据，删除无效！");
			return;
		}
		// 调用该构件弹出确认信息提示框 
		MSG.confirm(
			"确认移除当前选择的配置数据？",
			function(ret1){
				if(ret1=="yes"){
					for(var i=0;i<gridIndex.length;i++){
						var deleteRowData = GRID.getRowData("EditGridWsDO",gridIndex[i]);
						_this.configMaps.delete(deleteRowData.comrescatalogid);
					}
					// 在表格当前选中行进行删除，不保留modify的信息 
					EDITGRID.removeRow(
						"EditGridWsDO"
					);
				}
				//节点 Name[结束] Type[End] External属性为空
			}
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-07-05 17:46:29
	//描述：
	getSourceTables:function(){
		// 得到表单的值 
		sourceConnect = FORM.getFormValue(
			"sourceConnect"
		);
		_this = this;
		function setSourceTablesObject(obbj){
			_this.sourceTablesMaps = obbj;
		}
		//组装json格式
		var postJsonString = {
			reqType : "getSourceTables",
			reqData : {
				sourceDBConnId : sourceConnect
			}
		};
		var postJson = JSON.stringify(postJsonString);
		//var postJsonString =postJson;
		//生成源表列表
		$.ajax({
		    type: "POST",
		    url: "./sdiMgrServlet.svt",
		    contentType: 'application/json',
		    data:postJson,
		    dataType: "text",
		    success: function(data, textStatus, jqXHR) {
		        //var obj = data;
		        var obj = JSON.parse(data);
		        if(obj.retCode=="500"){
		        	MSG.alert(obj.retMsg);
		        	return;
		        }else{
		        	setSourceTablesObject(obj.retData);
		        }
		    }
		});

		return;
	}
,
	//作者：51052
	//创建时间：2018-11-28 09:37:26
	//描述：
	initIncrementalField:function(){
		// 得到表单的值 
		connect_id = FORM.getFormValue(
			"sourceConnect"
		);
		var rowNum = EDITGRID.getActiveEditorRow("EditGridWsDO");
		var rowData = GRID.getRowData("EditGridWsDO",rowNum);
		var source_table_name = rowData.source_table_name;
		
		if(connect_id == ""){
			MSG.alert("请先选择数据库连接！");
			return;
		}
		if(source_table_name == ""){
			MSG.alert("请先配置源表名称！");
			return;
		}
		// 打开一个浮动的子窗口,传递JSON 
		DIALOG.show(
			{
				url:"HKBDP/HKDI/StructureDataIn/structureDIConfigPage/configInBatch/chooseIncField.xhtml",
				window:window,
				width:800,
				height:600,
				iconCls:"\"\"",
				title:"增量字段选择",
				data:{source_table_name:source_table_name,connect_id:connect_id},
				maximizable:true,
				minimizable:true,
				callBack:function(ret1){
					if(ret1===undefined){
						return;
					}
					if(ret1.flag=="0"){
						MSG.tip("该源表没有时间类型字段！");
						//没有时间类型字段，则将该条记录设为全量，并且将增量字段置空
						//获取该行号
						var rowIndex = EDITGRID.getActiveEditorRow("EditGridWsDO");
						EDITGRID.setCellData("EditGridWsDO", rowIndex, "incremental", "N");
						FORM.setFormValue("broswerS5E4","");
						return;
					}
					if(ret1!=""&&!(ret1.code===undefined)){
						FORM.setFormValue("broswerS5E4",ret1.code);
					}
				}
			}
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-11-22 11:32:52
	//描述：
	onready:function(){
		HKBDP_HKFrame_Common_CommonPage_TreeUtils.searchDataOntree(
			"treeAQMe",
			"rescatanames"
		);
		// 清空原combo的数据，重新加载url，重载下拉列表数据 
		COMBO.reload(
			"sourceConnect",
			"./data/ComboData.svt?sqlid=DBConnect.dbList",
			{database_type:"ORACLE"}
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-11-23 08:58:51
	//描述：
	saveConfigs:function(){
		// 验证id为formId的表单的输入是否合法 
		formFlag = FORM.valid(
			"formxecX"
		);
		if(formFlag==true){
			// 验证表格中的表单输入是否合法 
			gridFlag = EDITGRID.isValid(
				"EditGridWsDO"
			);
			if(gridFlag==true){
				//检查数据
				var formData = FORM.getFormDataMapping("formxecX");
				var gridData = GRID.getDatas("EditGridWsDO");
				//组装配置数组
				var configArray = new Array();
				for(var ii = 0;ii<gridData.length;ii++){
					configArray.push(gridData[ii]);
				}
				//组装json格式
				var postJsonString = {
					reqType : "saveConfigsAndTasks",
					reqData : {
						sourceDBType : formData.sourceDBType,							//源数据库类型（可选值：ORACLE、MYSQL、POSTGRES、SQLSERVER）
						sourceDBConnId : formData.sourceConnect,							//源数据库连接id
						configTaskList : configArray
					}
				};
				var postJson = JSON.stringify(postJsonString);
				var myMask = new JFUI.LoadMask(JFUI.getBody(), {
					msg    : "正在执行,请等待...",//你要写成Loading...也可以
					msgCls : 'z-index:10000;'
				});
				myMask.show();
				//生成源表列表
				$.ajax({
				    type: "POST",
				    url: "./sdiMgrServlet.svt",
				    contentType: 'application/json',
				    data:postJson,
				    dataType: "text",
				    success: function(data, textStatus, jqXHR) {
				    	myMask.hide();
				        //var obj = data;
				        var obj = JSON.parse(data);
				        if(obj.retCode=="500"){
				        	showExceptionMsg(obj)
				        	//MSG.alert(obj.retMsg);
				        	
				        }else{
				        	MSG.tip(obj.retMsg);
				        	
				        	//setSourceTablesObject(obj.retData);
				        }
				        DIALOG.close();
				    }
				});
				function showExceptionMsg(retJson){
					retJson.retmsg = retJson.retMsg;
					DIALOG.show({
						url:"HKBDP/HKFrame/Common/CommonPage/MessagePage/messagePage.xhtml",
						window:window,
						width:800,
						height:600,
						iconCls:"\"\"",
						title:"\"结果信息\"",
							data:retJson,
							maximizable:true,
							minimizable:true,
							callBack:function(ret1){
							}
						}
					);
				}
			}else{
				// 调用该构件弹出警告信息提示框 
				MSG.alert(
					"表格输入不合法！请检查！"
				);
			}
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"表单输入不合法，请检查！"
			);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2017-08-17 15:36:43
	//描述：
	showCron:function(){
		// 打开一个浮动的子窗口 
		DIALOG.show(
			{
				url:"cron/getCron.htm",
				window:"window",
				width:900,
				height:600,
				title:"Cron配置",
				callBack:function(ret1){
					//* * * * * ?
					var cronValue = ret1[0].value;
					if(cronValue.substring(0,1)=="*"){
						MSG.alert("不允许选择频率为每秒！");
						return;
					}
					FORM.setFormValue("jobCronForm",cronValue);
				}
			}
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2017-08-17 15:36:43
	//描述：
	showCronFromG:function(){
		// 打开一个浮动的子窗口 
		DIALOG.show(
			{
				url:"cron/getCron.htm",
				window:"window",
				width:900,
				height:600,
				title:"Cron配置",
				callBack:function(ret1){
					//* * * * * ?
					var cronValue = ret1[0].value;
					if(cronValue.substring(0,1)=="*"){
						MSG.alert("不允许选择频率为每秒！");
						return;
					}
					FORM.setFormValue("brosweru2JX",cronValue);
				}
			}
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-09-30 11:46:33
	//描述：
	showSelectSourceTablePage:function(){
		// 得到表单的值 
		connectIdValue = FORM.getFormValue(
			"sourceConnect"
		);
		if(connectIdValue!=null&&connectIdValue!=""){
			// 打开一个浮动的子窗口,传递JSON 
			DIALOG.show(
				{
					url:"HKBDP/HKDI/StructureDataIn/structureDIConfigPage/chooseSourceTable.xhtml",
					window:window,
					width:400,
					height:600,
					iconCls:"\"\"",
					title:"源表选择",
					data:{connectid:connectIdValue},
					maximizable:true,
					minimizable:true,
					callBack:function(ret1){
						if(ret1!=null&&ret1!=""){
							// 设置表单的值（带有表单验证） 
							FORM.setFormValue(
								"broswer7dwM",
								ret1.code
							);
						}
					}
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请先选择源数据库连接！"
			);
		}

		return;
	}
,
}
