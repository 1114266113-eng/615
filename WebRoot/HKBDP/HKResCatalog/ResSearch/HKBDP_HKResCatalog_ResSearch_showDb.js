var HKBDP_HKResCatalog_ResSearch_showDb = {
	//作者：sunsheen
	//创建时间：2017-10-25 19:13:31
	//描述：
	showDb:function(){
		// 得到表单的值 
		rescatacode = FORM.getFormValue(
			"code"
		);
		if(rescatacode){
			// 打开一个浮动的子窗口,传递JSON 
			DIALOG.show(
				{
					url:"HKBDP/HKResCatalog/RSCommon/InnerCommon/showDb.xhtml",
					window:window,
					width:420,
					height:400,
					iconCls:"\"\"",
					title:"已发布数据库",
					data:{rescatacode:rescatacode},
					maximizable:1,
					minimizable:1
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择需要查看的目录！"
			);
		}

		return;
	}
,
}
