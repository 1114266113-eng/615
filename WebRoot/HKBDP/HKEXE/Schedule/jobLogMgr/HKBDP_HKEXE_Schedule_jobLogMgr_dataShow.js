var HKBDP_HKEXE_Schedule_jobLogMgr_dataShow = {
	//作者：10604
	//创建时间：2019-01-04 09:11:21
	//描述：
	onReady:function(){
		var data = DIALOG.getParameter();
		divs.add("panel1",data.trigger_msg);
		//divs.add("panel2",data.handle_msg);
		
		FORM.setFormValue("handle_msg",data.handle_msg);
		//FORM.setFormValue("trigger_msg",data.trigger_msg);

		return;
	}
,
}
