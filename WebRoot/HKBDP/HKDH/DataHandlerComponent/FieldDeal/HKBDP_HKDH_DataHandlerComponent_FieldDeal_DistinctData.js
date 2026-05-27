var HKBDP_HKDH_DataHandlerComponent_FieldDeal_DistinctData = {
	//作者：10604
	//创建时间：2018-12-14 10:56:21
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
