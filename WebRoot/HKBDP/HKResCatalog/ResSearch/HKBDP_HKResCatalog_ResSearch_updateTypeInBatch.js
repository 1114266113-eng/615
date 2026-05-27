$import("HKBDP/HKFrame/Common/CommonPage/HKBDP_HKFrame_Common_CommonPage_TreeUtils.js");
var HKBDP_HKResCatalog_ResSearch_updateTypeInBatch = {
	//作者：51052
	//创建时间：2018-11-22 18:48:31
	//描述：
	addTaskToNew:function(){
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
	//创建时间：2018-09-03 11:26:30
	//描述：
	catalogTreeClick:function(node,e){
		var treeData;
		FORM.setFormValue("selecttSxU","");
		if(node.attributes.data!=undefined){
			treeData = node.attributes.data;
			// 重新加载表格的数据,重新指定url 
			GRID.reload(
				"GridkJwO",
				"./data/GridData.svt?sqlid=TaskExeMgr.selectSchByCatalog",
				{rescatatypeid:treeData.id,state:""}
			);
		}

		return;
	}
,
	//作者：51052
	//创建时间：2018-12-03 14:45:29
	//描述：
	chooseState:function(){
		// 得到表单的值 
		formState = FORM.getFormValue(
			"selecttSxU"
		);
		// 得到树当前选中结点的对象 
		catalogInfo = TREE.getCurrentNode(
			"treeAQMe"
		);
		var url = "";
		var data = {};
		if(formState !=""&&formState!=null){
			data.state = formState;
		}else{
			data.state = "";
		}
		if(catalogInfo !=""&&catalogInfo !=null){
			url = "./data/GridData.svt?sqlid=TaskExeMgr.selectSchByCatalog";
			data.rescatatypeid = catalogInfo.id
		}else{
			url = "./data/GridData.svt?sqlid=TaskExeMgr.selectSchList";
		}
		// 重新加载表格的数据,重新指定url 
		GRID.reload(
			"GridkJwO",
			url,
			data
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-12-03 15:37:08
	//描述：
	onready:function(){
		HKBDP_HKFrame_Common_CommonPage_TreeUtils.searchDataOntree(
			"treeAQMe",
			"rescatanames"
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-12-03 10:23:57
	//描述：
	parseTasks:function(){
		var selectData = GRID.getCurrentRowsData("GridkJwO");
		if(selectData == ""){
			MSG.alert("请先选择需要暂停的任务！");
			return;
		}
		// 调用该构件弹出确认信息提示框 
		MSG.confirm(
			"确定暂停所选任务？",
			function(flag){
				if(flag=="yes"){
					//组装配置数组
					var configArray = new Array();
					for(var ii = 0;ii<selectData.length;ii++){
						//筛选出状态为启用（01）中的任务
						if(selectData[ii].state == "01"){
							configArray.push(selectData[ii]);
						}
					}
					if(configArray.length==0){//说明选择的任务中没有可以暂停的
						MSG.alert("所选任务均无法被暂停！");
						return;
					}
					//组装json格式
					var postJsonString = {
						reqType : "parseTasks",
						reqData : {
							taskList : configArray
						}
					};
					var postJson = JSON.stringify(postJsonString);
					var myMask = new JFUI.LoadMask(JFUI.getBody(), {
						msg    : "正在执行,请等待...",//你要写成Loading...也可以
						msgCls : 'z-index:10000;'
					});
					myMask.show();
					//修改cron表达式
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
					        //刷新表格
					        GRID.reload("GridkJwO");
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
				}
				//节点 Name[结束] Type[End] External属性为空
			}
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-12-03 15:26:56
	//描述：
	refresh:function(){
		// 刷新当前框架 
		TOPBAR.refresh();

		return;
	}
,
	//作者：51052
	//创建时间：2018-12-03 10:24:39
	//描述：
	resumeTasks:function(){
		var selectData = GRID.getCurrentRowsData("GridkJwO");
		if(selectData == ""){
			MSG.alert("请先选择需要恢复的任务！");
			return;
		}
		// 调用该构件弹出确认信息提示框 
		MSG.confirm(
			"确定恢复所选任务？",
			function(flag){
				if(flag=="yes"){
					//组装配置数组
					var configArray = new Array();
					for(var ii = 0;ii<selectData.length;ii++){
						//筛选出状态为暂停（02）中的任务
						if(selectData[ii].state == "02"){
							configArray.push(selectData[ii]);
						}
					}
					if(configArray.length==0){//说明选择的任务中没有可以恢复的
						MSG.alert("所选任务均无法被恢复！");
						return;
					}
					//组装json格式
					var postJsonString = {
						reqType : "resumeTasks",
						reqData : {
							taskList : configArray
						}
					};
					var postJson = JSON.stringify(postJsonString);
					var myMask = new JFUI.LoadMask(JFUI.getBody(), {
						msg    : "正在执行,请等待...",//你要写成Loading...也可以
						msgCls : 'z-index:10000;'
					});
					myMask.show();
					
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
					        //刷新表格
					        GRID.reload("GridkJwO");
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
				}
				//节点 Name[结束] Type[End] External属性为空
			}
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2017-08-17 15:36:43
	//描述：
	showCron:function(){
		if(GRID.getCurrentRowsData("GridkJwO") == ""){
			MSG.alert("请先选择需要修改的数据！");
			return;
		}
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
					
					//获取当前选中的所有数据
					var selectData = GRID.getCurrentRowsData("GridkJwO");
					//组装配置数组
					var configArray = new Array();
					for(var ii = 0;ii<selectData.length;ii++){
						configArray.push(selectData[ii]);
					}
					//组装json格式
					var postJsonString = {
						reqType : "updateTasksCron",
						reqData : {
							cronValue : cronValue,							//源数据库类型（可选值：ORACLE、MYSQL、POSTGRES、SQLSERVER）
							taskList : configArray
						}
					};
					var postJson = JSON.stringify(postJsonString);
					var myMask = new JFUI.LoadMask(JFUI.getBody(), {
						msg    : "正在执行,请等待...",//你要写成Loading...也可以
						msgCls : 'z-index:10000;'
					});
					myMask.show();
					//修改cron表达式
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
					        //刷新表格
					        GRID.reload("GridkJwO");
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
				}
			}
		);

		return;
	}
,
}
