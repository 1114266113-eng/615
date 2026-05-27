var HKBDP_HKDI_StructureDataIn_structureDIMainPage_chooseTaskType = {
	//global variables ---------------------
	//end ----------------------------------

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
		var configsUrl = "";
		var titleName = "";
		//----------
		configsUrl = gridData.url;
		titleName = gridData.di_type_name;
		width = gridData.width;
		height = gridData.height;
		/*
		var width = 1200;
		if(gridData.di_type==null||gridData.di_type==""){
			configsUrl = "HKBDP/HKDI/StructureDataIn/structureDIConfigPage/sdiConfigPage.xhtml?oprateType=add";
			width = 1200;
			titleName = "单表采集";
		}else if(gridData.di_type=="sql_query"){
			configsUrl = "HKBDP/HKDI/StructureDataIn/structureDIConfigPage/querySqlConfig/querySqlConfigPage.xhtml?oprateType=add";
			width = 1600;
			titleName = "sql语句（多表）采集";
		}else if(gridData.di_type=="view"){
			configsUrl = "HKBDP/HKDI/StructureDataIn/structureDIConfigPage/viewsConfig/viewConfigPage.xhtml?oprateType=add";
			width = 1200;
			titleName = "视图采集";
		}
		*/
		// 打开一个浮动的子窗口,传递JSON 
		DIALOG.show(
			{
				url:configsUrl,
				window:window,
				width:width,
				height:height,
				iconCls:"\"\"",
				title:titleName,
				data:{},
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
