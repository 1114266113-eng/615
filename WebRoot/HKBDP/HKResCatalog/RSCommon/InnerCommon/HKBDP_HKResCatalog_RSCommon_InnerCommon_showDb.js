var HKBDP_HKResCatalog_RSCommon_InnerCommon_showDb = {
	//作者：sunsheen
	//创建时间：2017-10-25 15:04:42
	//描述：
	onready:function(){
		// 在子窗口中获取父窗口传入的参数 
		data = DIALOG.getParameter();
		// 重新加载表格的数据,重新指定url 
		GRID.reload(
			"Griddb",
			"./data/GridData.svt?sqlid=ComClassConnection.comClassConnectionSelect",
			data
		);

		return;
	}
,
}
