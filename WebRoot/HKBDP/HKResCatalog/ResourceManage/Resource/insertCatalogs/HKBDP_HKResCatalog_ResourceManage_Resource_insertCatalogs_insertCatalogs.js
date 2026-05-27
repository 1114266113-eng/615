$import("ui/jfui/ext/uuid.js");
var HKBDP_HKResCatalog_ResourceManage_Resource_insertCatalogs_insertCatalogs = {
	//global variables ---------------------
	//end ----------------------------------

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
	//创建时间：2018-07-05 17:46:29
	//描述：
	getSourceTables:function(){
		// 得到表单的值 
		sourceConnect = FORM.getFormValue(
			"sourceConnect"
		);
		// 重新加载表格的数据,重新指定url 
		GRID.reload(
			"sourceTables",
			"./data/ComboData.svt?component=com.sunsheen.hearken.common.commondb.reloadCombo.C_com_pageDataListServ",
			{type:"getTablesList",connect_id:sourceConnect}
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-07-05 17:46:29
	//描述：
	getTables:function(){
		// 得到表单的值 
		sourceConnect = FORM.getFormValue(
			"sourceConnect"
		);
		//ajax
		var catalogtype = FORM.getFormValue("catalogType");
		var tabletype = FORM.getFormValue("tableSchema");
		//先清空表格
		GRID.removeAllRow("sourceTableGrid");
		$.ajax({
		    type: "POST",
		    url: "./data/ComboData.svt?component=com.sunsheen.hearken.common.commondb.reloadCombo.C_com_pageDataListServ",
		    data: {
		        type:"getTablesList",connect_id:sourceConnect
		    },
		    dataType: "json",
		    success: function(data, textStatus, jqXHR) {
				
				//判断是否有异常
				//console.info(data);
				for(var i =0;i<data.length;i++){
					var rowData = {sourceTableName:data[i].code,targetTableName:data[i].code.toLowerCase(),catalogName:data[i].code.toLowerCase(),catalogType:catalogtype,catalogId:STRINGUTIL.uuid("32","16"),tabletype:tabletype}
					EDITGRID.addRowAfter("sourceTableGrid",rowData);
				}
				/*
		        var obj = JSON.parse(data);
		        if(obj.code=="500"){
		        	FORM.setFormValue("sqlDoResult",obj.msg);
		        	GRID.removeAllRow("sqlDoResultTableData");
		        	document.getElementById('thePage').innerHTML =0;
		        	myMask.hide();
		        	return;
		        }
		        var cols = [];
		        if (obj != null && obj.length > 0) {
		            var o = obj[0];
		            for (i in o) {
		               if (i.split(".").length>1) {
		            	 cols.push(i.split(".")[1]);
		            	} else {
		            	cols.push(i.split(".")[0]);
		            	}
		            }
		        }
		*/
		       
		    }
		});
		// 随机生成指定长度的随机字符串（16进制） 
		eeee = STRINGUTIL.uuid(
			"16",
			"16"
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-08-21 17:36:12
	//描述：
	reload:function(){
		// 在子窗口中获取父窗口传入的参数 
		params = DIALOG.getParameter();
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"tableSchema",
			params.tableSchema
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-07-05 19:50:05
	//描述：
	saveCatalogs:function(){
		// 根据传入的表单名，取得该表单所有的值 
		formData = FORM.getFormDataMapping(
			"catalogMsgForm"
		);
		// 得到当前选中行（多行）的数据 
		gridData = GRID.getCurrentRowsData(
			"sourceTableGrid"
		);
		// 调用服务器组件方法 
		SERVER.call(
			{
				component:"com.sunsheen.hkbp.rs.resource.InsertCatalogs",
				method:"checkCatalogs",
				data:[formData,gridData],
				callBack:function(ret){
					if(ret.get("retcode")=='200'){
						var formData1 = FORM.getFormDataMapping("catalogMsgForm");
						var gridData1 = GRID.getCurrentRowsData("sourceTableGrid");
						var paramsData = [formData1,gridData1];
						// 调用服务器组件方法 
						SERVER.call(
							{
								component:"com.sunsheen.hkbp.rs.resource.InsertCatalogs",
								method:"insertCatalogs",
								data:paramsData,
								callBack:function(ret){
									if(ret.get("retcode")=='200'){
										// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
										MSG.tip(
											ret.get("retmsg")
										);
									}else{
										// 调用该构件将传入的Map对象转换成Json 
										retJson = BASE.convertMapToJson(
											ret
										);
										// 打开一个浮动的子窗口,传递JSON 
										DIALOG.show(
											{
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
									// 关闭对话框 
									DIALOG.close();
									//节点 Name[结束] Type[End] External属性为空
								}
							}
						);
					}else{
						// 调用该构件将传入的Map对象转换成Json 
						retJson = BASE.convertMapToJson(
							ret
						);
						// 打开一个浮动的子窗口,传递JSON 
						DIALOG.show(
							{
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
					//节点 Name[结束] Type[End] External属性为空
				}
			}
		);

		return;
	}
,
	//作者：admin
	//创建时间：2016-05-13 09:12:40
	//描述：
	showCatalogType:function(){
		// 得到表单的值 
		tableSchema = FORM.getFormValue(
			"tableSchema"
		);
		// 打开一个浮动的子窗口,传递JSON 
		DIALOG.show(
			{
				url:"HKBDP/HKResCatalog/ResourceManage/Resource/catalogTypeChoose.xhtml",
				window:window,
				width:800,
				height:600,
				iconCls:"\"\"",
				title:"资源分类选择",
				data:{id:'0',tableSchema:tableSchema},
				maximizable:1,
				minimizable:1,
				callBack:function(gridDatas){
					if(gridDatas){
						// 设置表单的值（带有表单验证） 
						FORM.setFormValue(
							"catalogTypeName",
							gridDatas[0].typename
						);
						// 设置表单的值（带有表单验证） 
						FORM.setFormValue(
							"catalogType",
							gridDatas[0].id
						);
					}
					//节点 Name[结束] Type[End] External属性为空
				}
			}
		);

		return;
	}
,
}
