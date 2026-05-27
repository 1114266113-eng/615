$import("HKBDP/HKFrame/Common/CommonPage/HKBDP_HKFrame_Common_CommonPage_TreeUtils.js");
var HKBDP_HKDI_StructureDataIn_structureDIConfigPage_chooseCatalogForTask = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：Administrator
	//创建时间：2016-10-20 10:31:18
	//描述：
	choose:function(){
		// 得到当前行选中的数据 
		gridData = GRID.getCurrentRowData(
			"gird"
		);
		if(gridData){
			// 关闭对话框，并且在返回父窗口时通过参数retData传递给父窗口参数 
			DIALOG.close(
				gridData
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择一个资料集"
			);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-10-20 10:20:56
	//描述：
	onClickTree:function(node){
		// 得到结点的所有数据 
		nodeData = TREE.getNodeDatas(
			node
		);
		// 通过参数加载表格的数据 
		GRID.reloadWithData(
			"gird",
			nodeData
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-10-20 11:15:21
	//描述：
	onReady:function(){
		var data = DIALOG.getParameter();
		
		//var url ='./data/TreeData.svt?sqlid=Dataset.dataset&type='+data.isYes;
		var url ='./data/TreeData.svt?sqlid=Dataset.getCatalogType&tabletype='+data.tabletype;
		// 重新指定数据源并加载树 
		TREE.reload(
			"treeg5pW",
			url
		);
		HKBDP_HKFrame_Common_CommonPage_TreeUtils.searchDataOntree(
			"treeg5pW",
			"textfield3lgW"
		);

		return;
	}
,
	//作者：huangjunquan
	//创建时间：2017-03-10 14:30:07
	//描述：
	rowclick:function(grid,rowIndex,e){
		// 得到当前行选中的数据 
		rowData = GRID.getCurrentRowData(
			"gird"
		);
		//console.log(rowData)

		return;
	}
,
	//作者：Administrator
	//创建时间：2017-07-02 18:23:36
	//描述：
	selectcidinfo:function(){
		var infoData = "";

		// 根据传入的表单名，取得该表单所有的值 
		infoData = FORM.getFormDataMapping(
			"formcL0X"
		);
		// 通过参数加载表格的数据 
		GRID.reloadWithData(
			"gird",
			infoData
		);

		return;
	}
,
}
