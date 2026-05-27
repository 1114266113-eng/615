var HKBDP_HKResCatalog_ResourceManage_Resource_chooseAddCatalogType = {
	//作者：51052
	//创建时间：2018-11-06 09:28:56
	//描述：
	reload:function(){
		// 重新加载表格的数据 
		GRID.reload(
			"GridKtcQ"
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-11-05 20:38:10
	//描述：
	showConfigPages:function(){
		// 得到当前行选中的数据 
		gridData = GRID.getCurrentRowData(
			"GridKtcQ"
		);
		var mode = DIALOG.getParameter();
		var configsUrl = "";
		var width = 1200;
		var height = 680;
		if(gridData.add_type=="simple"){
			configsUrl = "HKBDP/HKResCatalog/ResourceManage/Resource/catalogManage.xhtml";
		}else if(gridData.add_type=="batch"){
			configsUrl = "HKBDP/HKResCatalog/ResourceManage/Resource/insertCatalogs/insertCatalogsWithPage.xhtml";
			height = 800;
		}else if(gridData.add_type=="ddl"){
			configsUrl = "HKBDP/HKResCatalog/ResourceManage/Resource/insertCatalogsByFileUpload/insertCatalogsByFileUpload.xhtml";
			width = 600;
			height = 450;
		}else if(gridData.add_type=="dql"){
			configsUrl = "HKBDP/HKResCatalog/ResourceManage/Resource/insertCatalogsByFileUpload/insertCatalogsBySelectFileUpload.xhtml";
			width = 600;
			height = 480;
		}
		// 打开一个浮动的子窗口,传递JSON 
		DIALOG.show(
			{
				url:configsUrl,
				window:window,
				width:width,
				height:height,
				iconCls:"\"\"",
				title:"资料集管理",
				data:mode,
				maximizable:true,
				minimizable:true,
				callBack:function(ret1){
					// 关闭对话框 
					DIALOG.close();
				}
			}
		);

		return;
	}
,
}
