var HKBDG_DataGovernance_RuleConfig_common = {
	//作者：14902
	//创建时间：2018-09-21 10:11:30
	//描述：
	showCron:function(){
		// 打开一个浮动的子窗口 
		DIALOG.show(
			{
				url:"cron/getCron.htm",
				window:"window",
				width:900,
				height:600,
				title:"Cron配置",
				callBack:function(ret1){
					// 设置表单的值（带有表单验证） 
					FORM.setFormValue(
						"jobCron",
						ret1[0].value
					);
					var cron = cronstrue.toString(ret1[0].value, { locale:"zh_CN"});
					FORM.setFormValue("jobCron_cn",cron);
				}
			}
		);

		return;
	}
,
}
