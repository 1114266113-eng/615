var HKBDP_HKFrame_Common_CommonPage_PageUtils = {
	//作者：liaojie
	//创建时间：2015-06-16 22:43:55
	//描述：json格式为{"button1",true,"button2",false}
	//描述： true为禁用，false为启用
	setButtonDisable:function(buttonJson){
		for(var button in buttonJson)
		  {
		     if(buttonJson[button]==true) //禁用
		     {
		     $$(button).disable();
		     }
		     else
		     {
		     $$(button).enable();
		     }
		}

		return;
	}
,
	//作者：liaojie
	//创建时间：2015-06-16 22:43:55
	//描述：json格式为{"button1",true,"button2",false}
	//描述： true为禁用，false为启用
	setButtonVisible:function(buttonJson){
		for(var button in buttonJson)
		  {
		     
		     $$(button).setVisible(buttonJson[button]);
		     
		}

		return;
	}
,
	//作者：liaojie
	//创建时间：2015-06-16 22:43:55
	//描述：json格式为{"button1",true,"button2",false}
	//描述： true为禁用，false为启用
	setTopButtonDisable:function(buttonJson){
		for(var button in buttonJson)
		  {
		     TOPBAR.setTopButtonDisabled(
		     button, 
		     buttonJson[button]
		     );
		}
		for(var button in buttonJson){
			// 设置顶部工具条的按钮是否可用 
			TOPBAR.setTopButtonDisabled(
				button,
				buttonJson[button]
			);
		}

		return;
	}
,
}
