var HKBDP_HKDShare_ServicePublish_ServiceDetail = {
	//作者：Administrator
	//创建时间：2017-02-07 15:28:39
	//描述：
	ManaOnready:function(){
		// 在子窗口中获取父窗口传入的参数 
		param = DIALOG.getParameter();
		// 清空原combo的数据，重新加载url，重载下拉列表数据 
		COMBO.reload(
			"service_catalog_id",
			"./data/ComboData.svt?sqlid=WebServiceInfo.selectResInId",
			{service_catalog_id:param.service_catalog_id}
		);
		// 设置表单中所有表单项都启用或禁用 
		FORM.setDisabled(
			"dataForm",
			true
		);
		// 设置表单中所有表单项的值 
		FORM.setFormValues(
			"dataForm",
			param
		);
		// 重新加载表格的数据,重新指定url 
		GRID.reload(
			"EditGridItem",
			"./data/GridData.svt?sqlid=Item.shareServiceItemSelect",
			{id:param.service_id}
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2017-01-06 10:09:25
	//描述：
	onready:function(node){
		var nodeValues = "";

		// 在子窗口中获取父窗口传入的参数 
		param = DIALOG.getParameter();
		// 设置表单中所有表单项都启用或禁用 
		FORM.setDisabled(
			"dataForm",
			true
		);
		// 设置表单中所有表单项的值 
		FORM.setFormValues(
			"dataForm",
			param
		);
		// 重新加载表格的数据,重新指定url 
		GRID.reload(
			"GridRes",
			"./data/GridData.svt?sqlid=DataTree.queryResByAut",
			{id:param.service_id}
		);
		// 重新加载表格的数据,重新指定url 
		GRID.reload(
			"EditGridItem",
			"./data/GridData.svt?sqlid=Item.shareServiceItemSelect",
			{id:param.service_id}
		);

		return;
	}
,
}
