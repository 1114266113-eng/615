var HKBDP_HKDShare_ServiceConfig_DownCheck = {
	//作者：小小四代目
	//创建时间：2017-01-20 09:47:04
	//描述：
	down:function(){
		// 在子窗口中获取父窗口传入的参数 
		data = DIALOG.getParameter();
		// 得到表单的值 
		filename = FORM.getFormValue(
			"filename"
		);
		// 下载服务器硬盘上的文件，如果是同时下载多个文件，则打包下载 
		FILE.fileDownload(
			{
				pathConfig:"CheckConfig.txtPath",
				serverFileName:filename,
				localFileName:"检查结果.txt",
				zipClientName:"检查结果.zip"
			}
		);

		return;
	}
,
	//作者：小小四代目
	//创建时间：2017-01-20 09:46:39
	//描述：
	onready:function(){
		// 在子窗口中获取父窗口传入的参数 
		data = DIALOG.getParameter();
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"result",
			data.get("retmsg")
		);
		// 调用服务器组件方法 
		SERVER.call(
			{
				component:"com.sunsheen.hkbdp.hkdshare.serviceconfig.check.CreateTxt",
				method:"createtxt",
				data:data.get("retmsg"),
				callBack:function(ret){
					if(ret.get("retcode")=="1"){
						// 设置表单的值（带有表单验证） 
						FORM.setFormValue(
							"filename",
							ret.get("retmsg")
						);
					}else{
						// 调用该构件弹出警告信息提示框 
						MSG.alert(
							ret.get("retmsg")
						);
					}
				}
			}
		);

		return;
	}
,
}
