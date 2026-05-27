var HKBDP_HKResCatalog_ResourceManage_Resource_CheckComment = {
	//作者：admin
	//创建时间：2016-05-11 18:06:37
	//描述：
	initComment:function(){
		// 在子窗口中获取父窗口传入的参数 
		json = DIALOG.getParameter();
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"comment",
			json.comment
		);

		return;
	}
,
}
