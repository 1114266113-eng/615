var HKBDP_HKFrame_Common_CommonPage_MessagePage_MessagePage = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：51052
	//创建时间：2018-07-19 15:59:45
	//描述：
	setMsg:function(){
		// 在子窗口中获取父窗口传入的参数 
		params = DIALOG.getParameter();
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"message",
			params.retmsg
		);

		return;
	}
,
}
