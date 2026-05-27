$import("HKBDP/HKFrame/Common/CommonLogic/HKBDP_HKFrame_Common_CommonLogic_Form.js");
$import("HKBDP/HKFrame/Common/CommonLogic/HKBDP_HKFrame_Common_CommonLogic_Grid.js");
$import("HKBDP/HKFrame/Common/CommonLogic/HKBDP_HKFrame_Common_CommonLogic_JsonArray.js");
var HKBDP_HKDH_DataHandlerComponent_TableOutputComp_DataOutBySql = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：commy
	//创建时间：2016-01-25 10:57:31
	//描述：
	onready:function(){
		var params = "";
		var gridAttrs = "";

		// 在子窗口中获取父窗口传入的参数 
		params = DIALOG.getParameter();
		HKBDP_HKFrame_Common_CommonLogic_Form.setDatasFromJsonArray(
			"formTld8",
			params
		);
		gridAttrs = HKBDP_HKFrame_Common_CommonLogic_JsonArray.getAttribute(
			params,
			"fields"
		);
		HKBDP_HKFrame_Common_CommonLogic_Grid.setDatasFromJsonArray(
			"EditGridhQfJ",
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

		// 验证id为formId的表单的输入是否合法 
		flag = FORM.valid(
			"formTld8"
		);
		if(flag == true){
			var sqlText = FORM.getFormValue("sqltext");
			//if(sqlText.substring(0,6).toLowerCase()!="select"){
			//	MSG.alert("查询语句不规范！必须以select开头！");
			//	return;
			//}
			jsonArr = HKBDP_HKFrame_Common_CommonLogic_Form.getDatasAsJsonArray(
				"formTld8"
			);
			HKBDP_HKFrame_Common_CommonLogic_JsonArray.addAttribute(
				jsonArr,
				"fields",
				gridArr
			);
			//console.info(jsonArr)
			// 关闭对话框，并且在返回父窗口时通过参数retData传递给父窗口参数 
			DIALOG.close(
				jsonArr
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请检查表单！"
			);
		}

		return;
	}
,
}
