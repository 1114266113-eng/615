var HKBDP_HKFrame_Common_CommonExcelImport_CommonImport = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：Administrator
	//创建时间：2015-03-05 12:03:27
	//描述：
	importData:function(uploadPath,dataConfigId,callBack){
		// 验证id为formId的表单的输入是否合法 
		valid = FORM.valid(
			"form"
		);
		window.window_callBack = callBack;
		if(valid){
			// 得到表单的值 
			filename = FORM.getFormValue(
				"filename"
			);
			// 得到表单的值 
			changetype = FORM.getFormValue(
				"changetype"
			);
			// 调用该构件将使页面进入等待状态，可调用endLoading构件解除状态 
			MSG.loading(
				"正在执行请求的操作,请稍候..."
			);
			// 调用服务器组件方法 
			SERVER.call(
				{
					component:"com.sunsheen.gbd.imp.DataImportUtils",
					method:"doImport",
					data:[uploadPath,dataConfigId,filename,changetype],
					callBack:function(retData){
						// 调用该构件将使页面结束MSG.loading开启的等待状态 
						MSG.endLoading();
						window.window_callBack(retData);
					}
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请先上传Excel文件！"
			);
		}

		return;
	}
,
}
