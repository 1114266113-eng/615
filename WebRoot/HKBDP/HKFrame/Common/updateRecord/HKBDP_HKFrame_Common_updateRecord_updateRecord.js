var HKBDP_HKFrame_Common_updateRecord_updateRecord = {
	//作者：51052
	//创建时间：2019-03-22 10:10:15
	//描述：
	onready:function(){
		// 调用服务器组件方法 
		SERVER.call(
			{
				component:"com.sunsheen.hearken.common.updaterecord.SystemUpdateRecord",
				method:"getUpdateMsg",
				data:[],
				callBack:function(ret1){
					if(ret1.get("retcode")=='200'){
						// 设置表单的值（带有表单验证） 
						FORM.setFormValue(
							"textareansFm",
							ret1.get("retData")
						);
					}else{
						// 调用该构件弹出警告信息提示框 
						MSG.alert(
							ret1.get("retmsg")
						);
					}
				}
			}
		);

		return;
	}
,
}
