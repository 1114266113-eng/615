$import("HKDTS/SQLTool/SqlToolView/HKDTS_SQLTool_SqlToolView_NewDataPage.js");
var HKDTS_SQLTool_SqlToolView_NewDataPage = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：51052
	//创建时间：2018-05-02 09:09:51
	//描述：
	doSql:function(){
		var sql = FORM.getFormValue("sqlLeft")+" "+FORM.getFormValue("sqlRight");
		var gpType = FORM.getFormValue("schema");
		if(gpType == "ODS"){
			if(FORM.getFormValue("sqlRight")==""){
				sql +=" 1=1 and sysisnew='Y' ";
			}else{
				sql +=" and sysisnew='Y' ";
			}
		}else{
			if(FORM.getFormValue("sqlRight")==""){
				sql +=" 1=1";
			}
		}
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
		
		
		$.ajax({
		    type: "POST",
		    url: "./data/SqlToolServlet.svt",
		    data: {
		        "sql": sql,
		        "toolFlag":"getDataFromSql",
		        //"dbType":"greenplum(DI)",
		        "dbType":gpType,
		        "thePage":1
		    },
		    dataType: "text",
		    success: function(data, textStatus, jqXHR) {
				
				//判断是否有异常
				
		        var obj = JSON.parse(data);
		        if(obj.code=="500"){
		        	
		        	document.getElementById('cthePage').innerHTML =0;
		        	myMask.hide();
		        	MSG.error("执行失败！错误信息为："+obj.msg);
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
		
		        var table = JFUI.getCmp("NewDataGrid");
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
				document.getElementById('cthePage').innerHTML =1;
		    }
		});

		return;
	}
,
	//作者：51052
	//创建时间：2018-05-25 17:15:03
	//描述：
	onready:function(){
		// 在子窗口中获取父窗口传入的参数 
		parentData = DIALOG.getParameter();
		//判断表的schema
		var pgSchema = parentData.gpType;
		var tableSchema = "";
		if(pgSchema == "DW"){
			tableSchema = "dw.";
			//屏蔽历史数据查看按钮
			$$("button6jXZ").setVisible(false);
		}else if(pgSchema == "DM"){
			tableSchema = "dw.";
			//屏蔽历史数据查看按钮
			$$("button6jXZ").setVisible(false);
		}
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"ctableName",
			parentData.code
		);
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"sqlLeft",
			"select * from "+tableSchema+parentData.code+" where "
		);
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"schema",
			parentData.gpType
		);
		HKDTS_SQLTool_SqlToolView_NewDataPage.doSql();

		return;
	}
,
	//作者：51052
	//创建时间：2018-05-25 22:27:57
	//描述：
	showHistoryData:function(){
		// 得到当前行选中的数据 
		gridData = GRID.getCurrentRowData(
			"NewDataGrid"
		);
		if(gridData){
			
			var theTableName = FORM.getFormValue("ctableName");
			var theTableId = FORM.getFormValue("ctableName")+"_id";
			
			var theId = gridData.syssourceid;
			var thesql = "select * from "+theTableName+" where syssourceid='"+theId+"' order by sysintime desc limit 100";
			// 打开一个浮动的子窗口,传递JSON 
			DIALOG.show(
				{
					url:"HKDTS/SQLTool/SqlToolView/historyDataPage.xhtml",
					window:window,
					width:1200,
					height:800,
					iconCls:"\"\"",
					title:"历史数据浏览",
					data:{sql:thesql},
					maximizable:true,
					minimizable:true
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请先选择一条数据！"
			);
		}

		return;
	}
,
	//作者：51052
	//创建时间：2018-05-04 10:53:30
	//描述：
	toLeftpage:function(){
		var sql = FORM.getFormValue("sqlLeft")+" "+FORM.getFormValue("sqlRight");
		var gpType = FORM.getFormValue("schema");
		if(gpType == "ODS"){
			if(FORM.getFormValue("sqlRight")==""){
				sql +=" 1=1 and sysisnew='Y' ";
			}else{
				sql +=" and sysisnew='Y' ";
			}
		}else{
			if(FORM.getFormValue("sqlRight")==""){
				sql +=" 1=1";
			}
		}
		
		var page = document.getElementById('cthePage').innerHTML;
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
			        "dbType":gpType,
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
			
			        var table = JFUI.getCmp("NewDataGrid");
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
					
					document.getElementById('cthePage').innerHTML =parseInt(page)-1;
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
		var sql = FORM.getFormValue("sqlLeft")+" "+FORM.getFormValue("sqlRight");
		var gpType = FORM.getFormValue("schema");
		if(gpType == "ODS"){
			if(FORM.getFormValue("sqlRight")==""){
				sql +=" 1=1 and sysisnew='Y' ";
			}else{
				sql +=" and sysisnew='Y' ";
			}
		}else{
			if(FORM.getFormValue("sqlRight")==""){
				sql +=" 1=1";
			}
		}
		
		var page = document.getElementById('cthePage').innerHTML;
		//var allPage = document.getElementById('allPage').innerHTML;
		if(""==page||null==page||page<1){
			MSG.alert("当前不能翻页！");
			return;
		}
		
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
			        "dbType":gpType,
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
			
			        var table = JFUI.getCmp("NewDataGrid");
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
					
					document.getElementById('cthePage').innerHTML =parseInt(page)+1;
			    }
			});

		return;
	}
,
}
