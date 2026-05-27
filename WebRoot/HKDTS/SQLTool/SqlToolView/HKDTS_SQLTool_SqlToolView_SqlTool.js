var HKDTS_SQLTool_SqlToolView_SqlTool = {
	//作者：51052
	//创建时间：2018-05-02 17:52:12
	//描述：
	changeDBType:function(){
		// 得到表单的值 
		dbType = FORM.getFormValue(
			"dbType"
		);
		FORM.setFormValue("sqlDoResult","");
		var url = "./data/SqlToolServlet.svt?toolFlag=getDBTreeData&dbType="+dbType;
		if(dbType=="ODS"||dbType=="DW"||dbType=="DM"){
			var catalogType = "";
			if(dbType=="ODS"){
				catalogType = "A";
			}else if(dbType=="DW"){
				catalogType = "B";
			}else if(dbType=="DM"){
				catalogType = "C";
			}
			url = "./data/TreeData.svt?sqlid=SqlToolMix.selectCatalog&rootId="+catalogType;
			$$("buttond5YP").setVisible(true);
			$$("buttonASle").setVisible(true);
			$$("button8c1D").setVisible(true);
			$$("buttonuidt").setVisible(false);
		}else if(dbType == "hive"){
			$$("buttonASle").setVisible(false);
			$$("button8c1D").setVisible(false);
			$$("buttonuidt").setVisible(false);
		}else if(dbType=="hbase"){
			$$("buttonASle").setVisible(false);
			$$("button8c1D").setVisible(false);
			$$("buttonuidt").setVisible(true);
		}else if(dbType=="Teradata"){
			//
			TREE.reload("sourceTypeTreeO","1");
			$$("buttond5YP").setVisible(false);
			$$("buttonASle").setVisible(false);
			$$("button8c1D").setVisible(false);
			$$("buttonuidt").setVisible(false);
			return;
			
		}
		// 重新指定数据源并加载树 
		TREE.reload(
			"sourceTypeTreeO",
			url
		);
		// 删除表格所有行 
		GRID.removeAllRow(
			"sqlDoResultTableData"
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-05-02 09:09:51
	//描述：
	doSql:function(){
		// 得到表单的值 
		dbType = FORM.getFormValue(
			"dbType"
		);
		// 得到表单的值 
		sql = FORM.getFormValue(
			"sqlText"
		);
		this.thesql = sql;
		_this = this;
		TabUtil = {
		    renderDynamicTable: function(fieldDatas, data,tab) {
		
		        var json = new JFUI.util.JSON.decode(fieldDatas);
		        var cm = new JFUI.grid.ColumnModel(json.columModle);
		        var store = new JFUI.data.SimpleStore({
		            fields: json.fieldsNames
		        });
		        store.loadData(data);
		        //给表格重写配置store和列  
		        tab.reconfigure(store, cm);
		    }
		
		}
		if (sql == null || sql == "") {
		    MSG.tip("sql语句不能为空")
		    return;
		}
		var myMask = new JFUI.LoadMask(JFUI.getBody(), {
			msg    : "正在执行,请等待...",//你要写成Loading...也可以
			msgCls : 'z-index:10000;'
		});
		myMask.show();
		FORM.setFormValue("sqlDoResult","");
		
		$.ajax({
		    type: "POST",
		    url: "./data/SqlToolServlet.svt",
		    data: {
		        "sql": sql,
		        "toolFlag":"getDataFromSql",
		        "dbType":dbType,
		        "thePage":1
		    },
		    dataType: "text",
		    success: function(data, textStatus, jqXHR) {
				
				//判断是否有异常
				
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
		
		        var fieldDatas = "{'columModle':[";
		
		        for (var i = 0; i < cols.length; i++) {
		            fieldDatas += "{'header':'" + cols[i] + "'," + "'dataIndex':'" + cols[i] + "'" + ",'width':150},"
		
		        }
		        fieldDatas += "],'fieldsNames':["
		        for (var i = 0; i < cols.length; i++) {
		            fieldDatas += "{'name':'" + cols[i] + "'},";
		
		        }
		        fieldDatas += "]}";
		
		        var table = JFUI.getCmp("sqlDoResultTableData");
		        var griddata = [];
		
		        for (var i = 0; i < obj.length; i++) {
		            var data1 = [];
		            for (key in obj[i]) {
		                data1.push(obj[i][key]);
		            }
		            griddata.push(data1);
		        }
		        TabUtil.renderDynamicTable(fieldDatas, griddata, table)
				myMask.hide();
				//若是hive,则禁用上一页和下一页
				//var theDbType = FORM.getFormValue("dbType");
				//if(theDbType == "hive"){
				//	JFUI.getCmp('buttonASle').setDisabled(false);
				//	JFUI.getCmp('button8c1D').setDisabled(false);
				//}
				document.getElementById('thePage').innerHTML =1;
		    }
		});

		return;
	}
,
	//作者：51052
	//创建时间：2018-05-25 16:11:55
	//描述：
	gpTreeClick:function(node,e){
		//console.info(node);
		var gpType = FORM.getFormValue("dbType");
		node.attributes.gpType = gpType;
		if(node.attributes.data.flag=="table"){
			// 打开一个浮动的子窗口,传递JSON 
			DIALOG.show(
				{
					url:"HKDTS/SQLTool/SqlToolView/NewDataPage.xhtml",
					window:window,
					width:1200,
					height:800,
					iconCls:"“”",
					title:"历史数据查看",
					data:{gpType:gpType,code:node.attributes.data.dataclassid},
					maximizable:true,
					minimizable:true
				}
			);
		}

		return;
	}
,
	//作者：51052
	//创建时间：2018-05-02 16:40:30
	//描述：
	initTreeData:function(){
		// 重新指定数据源并加载树 
		TREE.reload(
			"sourceTypeTreeO",
			"./data/SqlToolServlet.svt?dbType=ODS&toolFlag=getDBTreeData"
		);
		$$("buttonuidt").setVisible(false);

		return;
	}
,
	//作者：51052
	//创建时间：2018-05-02 16:40:30
	//描述：
	initTreeDataNew:function(){
		// 重新指定数据源并加载树 
		TREE.reload(
			"sourceTypeTreeO",
			"./data/TreeData.svt?sqlid=SqlToolMix.selectCatalog&rootId=A"
		);
		$$("buttonuidt").setVisible(false);

		return;
	}
,
	//作者：51052
	//创建时间：2018-05-26 15:34:26
	//描述：
	showCreateTable:function(){
		// 得到表单的值 
		dbType = FORM.getFormValue(
			"dbType"
		);
		var createPageUrl = "";
		if(dbType=="greenplum(DI)"||dbType=="greenplum(DW)"){
			
		}else if(dbType == "hive"){
			
		}else if(dbType=="hbase"){
			createPageUrl = "HKDTS/SQLTool/TableToolView/HBaseNewTable.xhtml";
		}
		// 打开一个浮动的子窗口,传递JSON 
		DIALOG.show(
			{
				url:createPageUrl,
				window:window,
				width:400,
				height:600,
				iconCls:"\"\"",
				title:"HBase建表",
				data:{},
				maximizable:true,
				minimizable:true,
				callBack:function(ret1){
					// 刷新当前框架 
					TOPBAR.refresh();
					//节点 Name[结束] Type[End] External属性为空
				}
			}
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-05-04 10:53:30
	//描述：
	toLeftpage:function(){
		var page = document.getElementById('thePage').innerHTML;
		if(""==page||null==page||page<1){
			MSG.alert("当前不能翻页！");
			return;
		}
		if(page == 1){
			MSG.alert("已经是第一页，不能跳转上一页！");
			return;
		}else{
			var myMask = new JFUI.LoadMask(JFUI.getBody(), {
				msg    : "正在执行,请等待...",//你要写成Loading...也可以
				msgCls : 'z-index:10000;'
			});
			myMask.show();
			$.ajax({
			    type: "POST",
			    url: "./data/SqlToolServlet.svt",
			    data: {
			        "sql": sql,
			        "toolFlag":"getDataFromSql",
			        "dbType":dbType,
			        "thePage":parseInt(page)-1
			    },
			    dataType: "text",
			    success: function(data, textStatus, jqXHR) {
					
			        var obj = JSON.parse(data);
			       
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
			
			        var fieldDatas = "{'columModle':[";
			
			        for (var i = 0; i < cols.length; i++) {
			            fieldDatas += "{'header':'" + cols[i] + "'," + "'dataIndex':'" + cols[i] + "'" + ",'width':150},"
			
			        }
			        fieldDatas += "],'fieldsNames':["
			        for (var i = 0; i < cols.length; i++) {
			            fieldDatas += "{'name':'" + cols[i] + "'},";
			
			        }
			        fieldDatas += "]}";
			
			        var table = JFUI.getCmp("sqlDoResultTableData");
			        var griddata = [];
			
			        for (var i = 0; i < obj.length; i++) {
			            var data1 = [];
			            for (key in obj[i]) {
			                data1.push(obj[i][key]);
			            }
			            griddata.push(data1);
			        }
			        //
			        var json = new JFUI.util.JSON.decode(fieldDatas);
			        var cm = new JFUI.grid.ColumnModel(json.columModle);
			        var store = new JFUI.data.SimpleStore({
			            fields: json.fieldsNames
			        });
			        
			        store.loadData(griddata);
			        // var ds = new JFUI.data.JsonStore({
			        //         data:store.toSource(),
			        //         fields:json.fieldsNames
			        //         });
			
			
			
			        //给表格重写配置store和列  
			        table.reconfigure(store, cm);
			        //
					myMask.hide();
					
					document.getElementById('thePage').innerHTML =parseInt(page)-1;
			    }
			});
		}

		return;
	}
,
	//作者：51052
	//创建时间：2018-05-04 11:02:25
	//描述：
	toRightPage:function(){
		var page = document.getElementById('thePage').innerHTML;
		//var allPage = document.getElementById('allPage').innerHTML;
		if(""==page||null==page||page<1){
			MSG.alert("当前不能翻页！");
			return;
		}
		if(page == 99){//总页数
			MSG.alert("已经是最后一页，不能跳转下一页！");
			return;
		}else{
			var myMask = new JFUI.LoadMask(JFUI.getBody(), {
				msg    : "正在执行,请等待...",//你要写成Loading...也可以
				msgCls : 'z-index:10000;'
			});
			myMask.show();
			$.ajax({
			    type: "POST",
			    url: "./data/SqlToolServlet.svt",
			    data: {
			        "sql": sql,
			        "toolFlag":"getDataFromSql",
			        "dbType":dbType,
			        "thePage":parseInt(page)+1
			    },
			    dataType: "text",
			    success: function(data, textStatus, jqXHR) {
					//若没有值了，则不翻页
					
			        var obj = JSON.parse(data);
			        if(obj.length == 0){
			        	myMask.hide();
			        	MSG.alert("已经是最后一页！");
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
			
			        var fieldDatas = "{'columModle':[";
			
			        for (var i = 0; i < cols.length; i++) {
			            fieldDatas += "{'header':'" + cols[i] + "'," + "'dataIndex':'" + cols[i] + "'" + ",'width':150},"
			
			        }
			        fieldDatas += "],'fieldsNames':["
			        for (var i = 0; i < cols.length; i++) {
			            fieldDatas += "{'name':'" + cols[i] + "'},";
			
			        }
			        fieldDatas += "]}";
			
			        var table = JFUI.getCmp("sqlDoResultTableData");
			        var griddata = [];
			
			        for (var i = 0; i < obj.length; i++) {
			            var data1 = [];
			            for (key in obj[i]) {
			                data1.push(obj[i][key]);
			            }
			            griddata.push(data1);
			        }
			        
			        
			        var json = new JFUI.util.JSON.decode(fieldDatas);
			        var cm = new JFUI.grid.ColumnModel(json.columModle);
			        var store = new JFUI.data.SimpleStore({
			            fields: json.fieldsNames
			        });
			        
			        store.loadData(griddata);
			        // var ds = new JFUI.data.JsonStore({
			        //         data:store.toSource(),
			        //         fields:json.fieldsNames
			        //         });
			
			
			
			        //给表格重写配置store和列  
			        table.reconfigure(store, cm);
			        
			        
					myMask.hide();
					
					document.getElementById('thePage').innerHTML =parseInt(page)+1;
			    }
			});
		}

		return;
	}
,
}
