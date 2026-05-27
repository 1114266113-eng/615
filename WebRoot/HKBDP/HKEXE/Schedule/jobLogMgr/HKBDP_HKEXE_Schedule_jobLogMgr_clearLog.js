var HKBDP_HKEXE_Schedule_jobLogMgr_clearLog = {
	//作者：Administrator
	//创建时间：2017-12-04 14:34:12
	//描述：
	clearLog:function(){
		// 根据传入的表单名，取得该表单所有的值 
		json = FORM.getFormDataMapping(
			"formYiws"
		);
		// 调用数据库存储过程 
		SERVER.callProcedure(
			"JobLog.clearLog",
			json,
			function(ret1){
				// 关闭对话框 
				DIALOG.close();
			}
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2017-12-04 11:56:00
	//描述：
	showClearLog:function(){
		// 打开一个浮动的子窗口 
		DIALOG.show(
			{
				url:"HKBDP/HKEXE/Schedule/jobLogMgr/clearLog.xhtml",
				window:"window",
				width:350,
				height:300,
				title:"调度日志清理",
				callBack:function(ret1){
					// 重新加载表格的数据 
					GRID.reload(
						"Grid1"
					);
				}
			}
		);

		return;
	}
,
}
