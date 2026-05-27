$import("HKBDP/HKFrame/Common/CommonPage/HKBDP_HKFrame_Common_CommonPage_CommonUtils.js");
var HKBDP_HKResCatalog_ResourceManage_ResourceCheck_Reback = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：admin
	//创建时间：2016-05-04 08:52:01
	//描述：
	reback:function(){
		// 在子窗口中获取父窗口传入的参数 
		gridData = DIALOG.getParameter();
		// 得到表单的值 
		comment = FORM.getFormValue(
			"comment"
		);
		// 合并两个JSON的值，覆盖目标对象中的属性 
		gridData = JSONUTIL.apply(
			gridData,
			{comment:comment}
		);
		// 调用该构件弹出确认信息提示框 
		MSG.confirm(
			"确认退回当前选择的资料集？",
			function(isPass){
				if(isPass=="yes"){
					dy = HKBDP_HKFrame_Common_CommonPage_CommonUtils.assembleDynamicPara(
						"0",
						"com.sunsheen.hkbp.rs.catalog.check.Check.reback",
						"java",
						gridData
					);
					HKBDP_HKFrame_Common_CommonPage_CommonUtils.dynamicInvokedSimple(
						{},
						dy,
						function(ret){
							if(ret.get("retcode")=="1"){
								// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
								MSG.tip(
									"操作成功！"
								);
								// 关闭对话框，并且在返回父窗口时通过参数retData传递给父窗口参数 
								DIALOG.close(
									"11"
								);
							}else{
								// 调用该构件弹出错误信息提示框 
								MSG.error(
									"操作失败！"
								);
							}
						}
					);
				}
				//节点 Name[结束] Type[End] External属性为空
			}
		);

		return;
	}
,
}
