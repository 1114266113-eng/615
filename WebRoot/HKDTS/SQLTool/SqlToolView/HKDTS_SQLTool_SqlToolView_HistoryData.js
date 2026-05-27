var HKDTS_SQLTool_SqlToolView_HistoryData = {
	//作者：51052
	//创建时间：2018-05-02 09:09:51
	//描述：
	doSql:function(){
		var sql = FORM.getFormValue("sqlLeft")+" "+FORM.getFormValue("sqlRight");
		if(FORM.getFormValue("sqlRight")==""){
			sql +=" 1=1 and sysisnew='Y' ";
		}else{
			sql +=" and sysisnew='Y' ";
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
		        "dbType":"greenplum(DI)",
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
	//创建时间：2018-05-25 18:04:40
	//描述：
	onready:function(){
		// 在子窗口中获取父窗口传入的参数 
		cparentData = DIALOG.getParameter();
		var sql = cparentData.sql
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
		        "dbType":"ODS",
		        "thePage":1
		    },
		    dataType: "text",
		    success: function(data, textStatus, jqXHR) {
				
				//判断是否有异常
				
		        var obj = JSON.parse(data);
		        if(obj.code=="500"){
		        	
		        	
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
		
		        var table = JFUI.getCmp("historyData");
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
				//document.getElementById('cthePage').innerHTML =1;
		    }
		});

		return;
	}
,
}
