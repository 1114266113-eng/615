var HKBDP_Control_DAControl_batchErrorMsgPage = {
	//作者：51052
	//创建时间：2018-09-04 15:32:58
	//描述：
	onready:function(){
		// 在子窗口中获取父窗口传入的参数 
		pdata = DIALOG.getParameter();
		// 调用sql语句返回Map 
		SERVER.getMap(
			{
				sqlid:"DbAccessMon.inBatchErrorMsgSelectByID",
				data:{id:pdata.id},
				callBack:function(ret1){
					// 设置表单的值（带有表单验证） 
					FORM.setFormValue(
						"errorMsg",
						ret1.get("batch_msg")
					);
				}
			}
		);

		return;
	}
,
}
