$import("HKBDP/HKFrame/Common/CommonLogic/HKBDP_HKFrame_Common_CommonLogic_Form.js");
$import("HKBDP/HKFrame/Common/CommonLogic/HKBDP_HKFrame_Common_CommonLogic_Grid.js");
var HKBDP_HKDH_DataHandlerComponent_FieldDeal_SplitField = {
	//作者：10604
	//创建时间：2018-12-17 10:26:42
	//描述：
	onready:function(){
		// 在子窗口中获取父窗口传入的参数 
		params = DIALOG.getParameter();
		if (!params || params.length != 2) {	 	 
			for(var i=0; i<10;i++){
				GRID.insertRow("grid",length);
			}
			return; 
		}
		var gridJson = params[0].attribute; 
		var formJson = params[1].attribute;
		HKBDP_HKFrame_Common_CommonLogic_Form.setDatasFromJsonArray(
			"form",
			formJson
		);
		HKBDP_HKFrame_Common_CommonLogic_Grid.setDatasFromJsonArray(
			"grid",
			gridJson
		);
		//节点 Name[自定义] Type[Custom] External属性为空

		return;
	}
,
	//作者：10604
	//创建时间：2018-12-17 10:19:13
	//描述：
	save:function(){
		gridJson = HKBDP_HKFrame_Common_CommonLogic_Grid.getDatasAsJsonArray(
			"grid"
		);
		formJson = HKBDP_HKFrame_Common_CommonLogic_Form.getDatasAsJsonArray(
			"form"
		);
		var temp=[];
		var grid={};
		grid.name="rows";
		grid.attribute=gridJson;
		var form={};
		form.name="items";
		form.attribute=formJson;
		temp.push(grid);
		temp.push(form);
		// 关闭对话框，并且在返回父窗口时通过参数retData传递给父窗口参数 
		DIALOG.close(
			temp
		);

		return;
	}
,
}
