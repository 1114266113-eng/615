var HKBDP_HKResCatalog_RSCommon_InnerCommon_PageLogic = {
	//作者：admin
	//创建时间：2016-05-12 10:44:34
	//描述：
	close:function(){
		// 关闭对话框 
		DIALOG.close();

		return;
	}
,
	//作者：ZDQ
	//创建时间：2017-08-15 16:10:28
	//描述：
	itemFormValid:function(formData){
		var validFlag;
		var validFlag = 0;
		if(formData.length==null||formData.length==""||/^\+?[1-9][0-9]*$/.test(formData.length) ){
			validFlag++;
			formData.name_item=formData.name_item.toLowerCase();
			if(formData.sequence==null || formData.sequence ==""){
			formData.sequence=1;
			}
			if(formData.sequence==0||/^\+?[1-9][0-9]*$/.test(formData.sequence) ){
				validFlag++;
				if(formData.length2==null||formData.length2==""||/^\+?[1-9][0-9]*$/.test(formData.length2) ){
					if(formData.datatype.substring(0,6)=="number"){
						if(formData.length2!=null&formData.length2>0){
							formData.datatype=formData.datatype+"("+formData.length+","+formData.length2+")";
							//formData.length = "";//防止表无法创建
						}
						//else{
						//	formData.datatype=formData.datatype+"("+formData.length+")";
						//}
						
					}
					validFlag++;
				}else{
					// 调用该构件弹出警告信息提示框 
					MSG.alert(
						"数据精度必须为正整数！"
					);
				}
			}else{
				// 调用该构件弹出警告信息提示框 
				MSG.alert(
					"排序号只能为非负整数"
				);
			}
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"数据长度必须为正整数！"
			);
		}

		return validFlag;
	}
,
	//作者：admin
	//创建时间：2017-08-09 16:46:26
	//描述：
	refreshPage:function(){
		// 刷新当前框架 
		TOPBAR.refresh();

		return;
	}
,
}
