var historyInfo = {
		showDetail : function() {
			
			var curData = GRID.getCurrentRowData(
					"historyGrid"
				);
			
			// 格式化日期
			var startTime = GRID.getCurrentRowCellData("historyGrid","startTime");
			var endTime = GRID.getCurrentRowCellData("historyGrid","endTime");
			startTime = JFUI.util.Format.date(new Date(startTime), "Y-m-d H:i:s")
			endTime = JFUI.util.Format.date(new Date(endTime), "Y-m-d H:i:s")
			curData.startTime = startTime;
			curData.endTime = endTime;
			
			JGBUtils.show({
				url:"./com/sunsheen/jfids/pm/workflow/task/historyDetail.xhtml",
				window:window.parent,
				width:420,
				height:350,
				iconCls:"app_fatcow_217_png",
				title:"任务详细",
				data:{
					curData : curData
				},
				maximizable:false,
				minimizable:false
			});
		}
}

// 日期格式化
function dateFormat(a,b,c) {
	var newDate =   new Date();
	newDate.setTime(a);
	return JFUI.util.Format.date(newDate, "Y-m-d H:i:s");
}