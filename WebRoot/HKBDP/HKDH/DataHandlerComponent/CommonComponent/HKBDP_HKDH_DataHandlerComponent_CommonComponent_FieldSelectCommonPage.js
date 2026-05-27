$import("HKBDP/HKDH/DataHandlerComponent/HKBDP_HKDH_DataHandlerComponent_Common.js");
$import("HKBDP/HKFrame/Common/CommonLogic/HKBDP_HKFrame_Common_CommonLogic_Grid.js");
$import("HKBDP/HKFrame/Common/CommonLogic/HKBDP_HKFrame_Common_CommonLogic_JsonArray.js");
var HKBDP_HKDH_DataHandlerComponent_CommonComponent_FieldSelectCommonPage = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：51052
	//创建时间：2018-06-19 19:41:53
	//描述：
	onClickCatalogGrid:function(){
		// 得到当前行选中的数据 
		catalogData = GRID.getCurrentRowData(
			"catalogGrid"
		);
		// 在子窗口中获取父窗口传入的参数 
		parentData = DIALOG.getParameter();
		//判断是否需要过滤字段
		if(parentData.hasPar){
			JSONUTIL.put(catalogData,"theFieldType","1");
		}
		// 通过参数加载表格的数据 
		GRID.reloadWithData(
			"fieldsGrid",
			catalogData
		);

		return;
	}
,
	//作者：commy
	//创建时间：2016-01-25 10:57:31
	//描述：
	onready:function(){
		var params = "";
		var gridAttrs = "";

		// 在子窗口中获取父窗口传入的参数 
		params = DIALOG.getParameter();
		sourceDataParams = HKBDP_HKDH_DataHandlerComponent_Common.getSourceDataParams(
			params
		);
		gridAttrs = HKBDP_HKFrame_Common_CommonLogic_JsonArray.getAttribute(
			sourceDataParams,
			"fields"
		);
		HKBDP_HKFrame_Common_CommonLogic_Grid.setDatasFromJsonArray(
			"catalogGrid",
			gridAttrs
		);

		return;
	}
,
	//作者：commy
	//创建时间：2016-01-22 14:39:49
	//描述：
	save:function(){
		var jsonArr = "";
		var gridArr = "";

		// 得到当前行选中的数据 
		gridData = GRID.getCurrentRowData(
			"fieldsGrid"
		);
		if(gridData!=null&&gridData!=""){
			// 关闭对话框，并且在返回父窗口时通过参数retData传递给父窗口参数 
			DIALOG.close(
				gridData
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请先选择一条数据！"
			);
		}

		return;
	}
,
}
