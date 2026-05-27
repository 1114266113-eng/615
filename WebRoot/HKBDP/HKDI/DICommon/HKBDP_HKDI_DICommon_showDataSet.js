var HKBDP_HKDI_DICommon_showDataSet = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：Administrator
	//创建时间：2017-11-27 15:12:37
	//描述：
	showDataSet:function(){
		// 打开一个浮动的子窗口,传递JSON 
		DIALOG.show(
			{
				url:"HKBDP/HKResCatalog/RSCommon/ServiceCommon/chooseDataSet.xhtml",
				window:window,
				width:1000,
				height:800,
				iconCls:"app_application_form_edit_png",
				title:"资料集选择",
				data:{tabletype:'A'},
				maximizable:true,
				minimizable:true,
				callBack:function(ret1){
					// 设置表单的值（带有表单验证） 
					FORM.setFormValue(
						"dataclassid",
						ret1.comrescatalogid
					);
					// 设置表单的值（带有表单验证） 
					FORM.setFormValue(
						"dataclassname",
						ret1.dataclassname
					);
				}
			}
		);

		return;
	}
,
}
