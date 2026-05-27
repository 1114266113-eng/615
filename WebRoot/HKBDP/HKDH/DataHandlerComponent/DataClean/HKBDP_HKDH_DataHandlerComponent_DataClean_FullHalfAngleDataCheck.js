$import("HKBDP/HKDH/DataHandlerComponent/HKBDP_HKDH_DataHandlerComponent_Common.js");
$import("HKBDP/HKFrame/Common/CommonLogic/HKBDP_HKFrame_Common_CommonLogic_Grid.js");
$import("HKBDP/HKFrame/Common/CommonLogic/HKBDP_HKFrame_Common_CommonLogic_JsonArray.js");
var HKBDP_HKDH_DataHandlerComponent_DataClean_FullHalfAngleDataCheck = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：51052
	//创建时间：2018-06-19 20:36:17
	//描述：
	insertChangeType:function(){
		//节点 Name[自定义] Type[Custom] External属性为空

		return;
	}
,
	//作者：51052
	//创建时间：2018-06-19 19:41:53
	//描述：
	onClickCatalogGrid:function(){
		// 得到当前行选中的数据 
		catalogData = GRID.getCurrentRowData(
			"catalogGrid"
		);
		// 通过参数加载表格的数据 
		GRID.reloadWithData(
			"fieldsGrid",
			catalogData
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-06-19 16:19:05
	//描述：
	onClickGrid:function(grid,rowIndex,e){
		// 得到当前行选中的数据 
		gridData = GRID.getCurrentRowData(
			"fieldsGrid"
		);
		// 得到本页表格中所有的数据 
		targetGridData = GRID.getDatas(
			"grid"
		);
		var flag = false;
		for(var i=0;i<targetGridData.length;i++){
			if(gridData.name_item == targetGridData[i].name_item){
				flag = true;
				break;
			}
		}
		if(!flag){
			// 新增JSON键值对 
			gridData = JSONUTIL.put(
				gridData,
				"changeType",
				"ATH"
			);
			// 在表格中插入新行并初始化值 
			GRID.insertRow(
				"grid",
				gridData,
				"LAST"
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"该字段已添加！"
			);
		}

		return;
	}
,
	//作者：51052
	//创建时间：2018-06-19 15:55:33
	//描述：
	onClickTree:function(node,e){
		// 得到结点的所有数据 
		nodeData = TREE.getNodeDatas(
			node
		);
		// 通过参数加载表格的数据 
		GRID.reloadWithData(
			"catalogGrid",
			nodeData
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
		gridAttrs2 = HKBDP_HKFrame_Common_CommonLogic_JsonArray.getAttribute(
			params,
			"fields"
		);
		HKBDP_HKFrame_Common_CommonLogic_Grid.setDatasFromJsonArray(
			"grid",
			gridAttrs2
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-06-19 16:50:25
	//描述：
	removeRow:function(){
		// 得到当前选中行的行号 
		rowIndex = GRID.getCurrentRowIndex(
			"grid"
		);
		if(rowIndex!=-1){
			// 通过行号删除表格行 
			GRID.removeRow(
				"grid",
				rowIndex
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
	//作者：commy
	//创建时间：2016-01-22 14:39:49
	//描述：
	save:function(){
		var jsonArr = "";
		var gridArr = "";

		HKBDP_HKDH_DataHandlerComponent_Common.CommonSave_Grid();

		return;
	}
,
}
