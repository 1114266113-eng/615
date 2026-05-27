$import("HKBDP/HKDH/DataHandlerComponent/HKBDP_HKDH_DataHandlerComponent_Common.js");
$import("HKBDP/HKFrame/Common/CommonLogic/HKBDP_HKFrame_Common_CommonLogic_Grid.js");
$import("HKBDP/HKFrame/Common/CommonLogic/HKBDP_HKFrame_Common_CommonLogic_JsonArray.js");
var HKBDP_HKDH_DataHandlerComponent_FieldDeal_AddConstant = {
	//作者：10604
	//创建时间：2018-12-14 10:51:21
	//描述：
	add:function(){
		var length = GRID.getDatas("grid").length;
		GRID.insertRow("grid",length);

		return;
	}
,
	//作者：commy
	//创建时间：2016-01-25 10:57:31
	//描述：
	ready:function(){
		var params = "";
		var gridAttrs = "";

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
	//创建时间：2018-12-13 10:17:18
	//描述：
	remove:function(){
		GRID.removeSelectedRow("grid");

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
	//作者：10604
	//创建时间：2018-12-14 10:45:51
	//描述：
	self:function(){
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
		var length = GRID.getDatas("grid").length;
		if(length == 0) {
			for(var i=0; i<10;i++){
				GRID.insertRow("grid",length);
			}
		}

		return;
	}
,
	//作者：10604
	//创建时间：2018-12-13 10:17:53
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
						var row = {};
						row.name_item = info[i].data.name_item;
						row.datatype = info[i].data.datatype;
						GRID.insertRow("grid",row,i);
					}
				}
			}
		);

		return;
	}
,
}
