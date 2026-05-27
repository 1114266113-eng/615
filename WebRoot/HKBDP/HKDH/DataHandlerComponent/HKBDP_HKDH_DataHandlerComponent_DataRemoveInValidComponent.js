$import("HKBDP/HKFrame/Common/CommonLogic/HKBDP_HKFrame_Common_CommonLogic_Form.js");
var HKBDP_HKDH_DataHandlerComponent_DataRemoveInValidComponent = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：liu
	//创建时间：2025-07-11 17:00:30
	//描述：
	save:function(){
		formJson = HKBDP_HKFrame_Common_CommonLogic_Form.getDatasAsJsonArray(
			"form"
		);
		var temp=[];
		var form={};
		form.name="items";
		form.attribute=formJson;
		temp.push(form);
		// 关闭对话框，并且在返回父窗口时通过参数retData传递给父窗口参数 
		DIALOG.close(
			temp
		);

		return;
	}
,
}
