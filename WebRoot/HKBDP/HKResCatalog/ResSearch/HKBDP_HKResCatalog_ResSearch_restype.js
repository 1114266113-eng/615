var HKBDP_HKResCatalog_ResSearch_restype = {
	//作者：admin
	//创建时间：2016-05-16 15:11:09
	//描述：
	inittype:function(){
		// 在子窗口中获取父窗口传入的参数 
		id = DIALOG.getParameter();
		// 通过参数加载表格的数据 
		GRID.reloadWithData(
			"Grid5d3Y",
			id
		);

		return;
	}
,
}
