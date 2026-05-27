var HKBDP_HKDI_StructureDataIn_structureDIConfigPage_viewsConfig_chooseSourceView = {
	//作者：51052
	//创建时间：2018-09-30 11:39:17
	//描述：
	onready:function(){
		// 在子窗口中获取父窗口传入的参数 
		pData = DIALOG.getParameter();
		// 通过参数加载表格的数据 
		GRID.reloadWithData(
			"sourceTables",
			{connect_id:pData.connectid,objectType:2}
		);

		return;
	}
,
}
