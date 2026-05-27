var HKBDP_HKEXE_Schedule_jobLogMgr_jobLogMgr = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：Administrator
	//创建时间：2017-07-12 09:13:04
	//描述：
	changecolor:function(row,column){
		
		if(row.data.handle_code == '失败' || row.data.trigger_code == '失败'){
			
			return 'errorRowStyle';
		}

		return;
	}
,
	//作者：10604
	//创建时间：2019-01-04 09:05:44
	//描述：
	dataShow:function(grid,rowIndex,e){
		var data = GRID.getCurrentRowData("Grid1");
		// 打开一个浮动的子窗口,传递JSON 
		DIALOG.show(
			{
				url:"HKBDP/HKEXE/Schedule/jobLogMgr/dataShow.xhtml",
				window:window,
				width:600,
				height:600,
				iconCls:"asas",
				title:"日志",
				data:data,
				maximizable:false,
				minimizable:false
			}
		);

		return;
	}
,
	//作者：51052
	//创建时间：2019-01-22 11:08:40
	//描述：
	down:function(){
		// 打开一个浮动的子窗口,传递JSON 
		DIALOG.show(
			{
				url:"HKBDP/HKEXE/Schedule/jobLogMgr/logDownPage.xhtml",
				window:window,
				width:800,
				height:500,
				iconCls:"\"\"",
				title:"日志下载",
				data:{},
				maximizable:false,
				minimizable:false
			}
		);

		return;
	}
,
	//作者：51052
	//创建时间：2019-01-22 11:15:38
	//描述：
	downloadLog:function(){
		var isToday = FORM.getFormValue("isToday");
		var days = "server.log";
		if(isToday != 'Y'){
			
			dayss = FORM.getFormValue("dates");
			var year = 1900+dayss.getYear();
			var month = dayss.getMonth() + 1;
			if(month <10){
				month = "0"+month;
			}
			var day = dayss.getDate();
			if(day <10){
				day = "0"+day;
			}
			days = "server.log."+year+"-"+month+"-"+day;
		}
		// 下载服务器硬盘上的文件，如果是同时下载多个文件，则打包下载 
		FILE.fileDownload(
			{
				pathConfig:"CommonCFG.jbossLogPath",
				serverFileName:days,
				localFileName:days,
				zipClientName:days
			}
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2017-03-22 17:37:24
	//描述：
	refresh:function(){
		// 刷新当前框架 
		TOPBAR.refresh();

		return;
	}
,
	//作者：Administrator
	//创建时间：2017-03-21 15:19:19
	//描述：
	reset:function(){
		// 重置表单 
		FORM.reset(
			"form1"
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2017-03-21 15:17:15
	//描述：
	select:function(){
		var jso = "";

		// 根据传入的表单名，取得该表单所有的值 
		jso = FORM.getFormDataMapping(
			"form1"
		);
		jso.triggerTimeStart = $("#triggerTimeStart").val();
		jso.triggerTimeEnd = $("#triggerTimeEnd").val();
		// 重新加载表格的数据,重新指定url 
		GRID.reload(
			"Grid1",
			"./data/GridData.svt?sqlid=JobLog.pageList",
			jso
		);

		return;
	}
,
}
