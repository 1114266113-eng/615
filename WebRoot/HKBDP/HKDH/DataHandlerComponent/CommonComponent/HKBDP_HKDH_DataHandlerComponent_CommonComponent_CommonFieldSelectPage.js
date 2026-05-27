$import("HKBDP/HKFrame/Common/CommonPage/HKBDP_HKFrame_Common_CommonPage_TreeUtils.js");
var HKBDP_HKDH_DataHandlerComponent_CommonComponent_CommonFieldSelectPage = {
	//作者：10604
	//创建时间：2018-12-12 15:32:20
	//描述：
	onReady:function(){
		HKBDP_HKFrame_Common_CommonPage_TreeUtils.searchDataOntree(
			"treeAQMe",
			"rescatanames"
		);

		return;
	}
,
	//作者：10604
	//创建时间：2018-12-12 15:41:18
	//描述：
	save:function(){
		var choose = GRID.getSelections("Griddata");
		if(choose.length==0){
			MSG.alert("请选择字段")
		}else {
			var data = {msg:choose};
			DIALOG.close(data);
		}

		return;
	}
,
}
