var HKBDG_DataGovernance_AuditInfo_auditGraphical = {
	//作者：14902
	//创建时间：2018-10-30 14:19:12
	//描述：
	onPageReady:function(){
		// 在子窗口中获取父窗口传入的参数 
		result = DIALOG.getParameter();
		setTimeout(function() {
			var audit_rule_id = result["audit_rule_id"]
			CHART.reload("chartPanelwyUo", "./data/ChartData.svt?chartId=auditInfoualnzueq",
			{"audit_rule_id": audit_rule_id})
		}, 200)

		return;
	}
,
}
