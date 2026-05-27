var HKBDP_Control_DAControl_dataInBatchControl_batchControl = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：51052
	//创建时间：2018-09-26 11:36:51
	//描述：
	refresh:function(){
		// 刷新当前框架 
		TOPBAR.refresh();

		return;
	}
,
	//作者：51052
	//创建时间：2018-09-26 11:41:48
	//描述：
	reload:function(){
		// 调用sql语句返回Map 
		SERVER.getMap(
			{
				sqlid:"DataInBatchControl.getAllNum",
				data:{},
				callBack:function(ret1){
					FORM.setFormValue("allNum",ret1.get("dnum"));
					FORM.setFormValue("refTime",ret1.get("fday"));
					//var a = TOPBAR.getFormValue("allNum");
					//$$("allNum").val = ret1.get("dnum");
					//$$("refTime").val = ret1.get("fday");
				}
			}
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-09-27 17:10:36
	//描述：
	showPage:function(){
		// 打开一个浮动的子窗口,传递JSON 
		DIALOG.show(
			{
				url:"HKBDP/Control/DAControl/dataInBatchControl/batchControl.xhtml",
				window:window,
				width:1600,
				height:1000,
				iconCls:"\"\"",
				title:"数据采集情况",
				data:{},
				maximizable:true,
				minimizable:true
			}
		);

		return;
	}
,
}
