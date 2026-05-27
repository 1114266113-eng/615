var HKBDP_HKDShare_ServiceTest_OnReady = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：LQ
	//创建时间：2017-01-18 12:02:06
	//描述：
	OnReady:function(){
		// 在子窗口中获取父窗口传入的参数 
		json = DIALOG.getParameter();
		// 清空原combo的数据，重新加载url，重载下拉列表数据 
		COMBO.reload(
			"selectHdAQ",
			"./data/ComboData.svt?sqlid=ServiceInfo.selectCatalogByService",
			json
		);

		return;
	}
,
	//作者：LQ
	//创建时间：2017-01-18 15:57:02
	//描述：
	callService:function(){
		var url="http://localhost:8888/MeteoBasicBD/webservice.svt?dataFormat=";
		url+=FORM.getRadioText("type");
		url+="&dataCode="+$$("selectHdAQ").getRawValue("");
		alert(url);

		return;
	}
,
	//作者：LQ
	//创建时间：2017-01-18 14:09:03
	//描述：
	selectCatelog:function(){
		// 得到表单的值 
		cid = FORM.getFormValue(
			"dataCode"
		);
		// 返回下拉框的显示值 
		dataCode = FORM.getComboText(
			"dataCode"
		);
		if(dataCode.indexOf("[")>=0 && dataCode.indexOf("]")>=0){
			// 设置表单的值（带有表单验证） 
			FORM.setFormValue(
				"types",
				"00"
			);
		}else{
			// 设置表单的值（带有表单验证） 
			FORM.setFormValue(
				"types",
				"11"
			);
		}
		// 得到表单的值 
		types = FORM.getFormValue(
			"types"
		);
		// 清空原combo的数据，重新加载url，重载下拉列表数据 
		COMBO.reload(
			"elements",
			"./data/ComboData.svt?sqlid=OnlyShareDo.selectZDs",
			{cid:cid,types:types}
		);

		return;
	}
,
}
