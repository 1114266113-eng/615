var HKBDP_HKResCatalog_ResourceManage_ResourceCheck_ShowDetail = {
	//作者：Administrator
	//创建时间：2016-05-03 15:23:52
	//描述：
	onreadyDataDetail:function(){
		// 设置表单中所有表单项都启用或禁用 
		FORM.setDisabled(
			"formHD1w",
			true
		);
		// 在子窗口中获取父窗口传入的参数 
		json = DIALOG.getParameter();
		// 设置表单中所有表单项的值 
		FORM.setFormValues(
			"formHD1w",
			json
		);
		// 通过参数加载表格的数据 
		GRID.reloadWithData(
			"GridsJE5",
			{id:json.id}
		);
		// 重新加载表格的数据,重新指定url 
		GRID.reload(
			"GridnkOC",
			"./data/GridData.svt?sqlid=ComDataItemOwn.queryDataItemById",
			{id:json.id}
		);

		return;
	}
,
	//作者：admin
	//创建时间：2016-05-08 15:39:53
	//描述：
	rang:function(){
		// 在子窗口中获取父窗口传入的参数 
		json = DIALOG.getParameter();
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"sharescopeid",
			json.sharescopeid
		);

		return;
	}
,
	//作者：admin
	//创建时间：2016-05-08 15:44:18
	//描述：
	way:function(){
		// 在子窗口中获取父窗口传入的参数 
		json = DIALOG.getParameter();
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"sharewayid",
			json.sharewayid
		);

		return;
	}
,
}
