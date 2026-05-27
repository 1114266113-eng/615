$import("HKBDP/HKDH/DataHandlerComponent/HKBDP_HKDH_DataHandlerComponent_Common.js");
$import("HKBDP/HKFrame/Common/CommonLogic/HKBDP_HKFrame_Common_CommonLogic_Grid.js");
$import("HKBDP/HKFrame/Common/CommonLogic/HKBDP_HKFrame_Common_CommonLogic_JsonArray.js");
var HKBDP_HKDH_DataHandlerComponent_DataClean_SpaceClean = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：10604
	//创建时间：2018-12-12 16:29:13
	//描述：
	onReady:function(){
		// 在子窗口中获取父窗口传入的参数 
		params = DIALOG.getParameter();
		gridAttrs = HKBDP_HKFrame_Common_CommonLogic_JsonArray.getAttribute(
			params,
			"fields"
		);
		HKBDP_HKFrame_Common_CommonLogic_Grid.setDatasFromJsonArray(
			"grid",
			gridAttrs
		);

		return;
	}
,
	//作者：10604
	//创建时间：2018-12-12 16:06:58
	//描述：
	remove:function(){
		GRID.removeSelectedRow("grid");

		return;
	}
,
	//作者：10604
	//创建时间：2018-12-12 15:37:57
	//描述：
	save:function(){
		HKBDP_HKDH_DataHandlerComponent_Common.CommonSave_Grid();

		return;
	}
,
	//作者：10604
	//创建时间：2018-12-13 10:20:04
	//描述：
	update:function(){
		// 打开一个浮动的子窗口 
		DIALOG.show(
			{
				url:"HKBDP/HKDH/DataHandlerComponent/CommonComponent/CommonFieldSelectPage.xhtml",
				window:"window",
				width:1200,
				height:600,
				title:"字段选择",
				callBack:function(ret){
					var info = ret.msg;
					GRID.removeAllRow("grid");
					for(var i=0;i<info.length;i++){
						GRID.insertRow("grid",info[i].data,i);
					}
				}
			}
		);

		return;
	}
,
}
