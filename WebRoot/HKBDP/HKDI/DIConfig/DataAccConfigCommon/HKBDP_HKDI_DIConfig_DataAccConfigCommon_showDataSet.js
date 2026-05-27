var HKBDP_HKDI_DIConfig_DataAccConfigCommon_showDataSet = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：Administrator
	//创建时间：2017-11-27 15:12:37
	//描述：
	showDataSet:function(){
		//节点 Name[自定义] Type[Custom] External属性为空
		// 打开一个浮动的子窗口,传递JSON 
		DIALOG.show(
			{
				url:"RS/RSCommon/ServiceCommon/chooseDataSet.xhtml",
				window:window,
				width:1000,
				height:800,
				iconCls:"app_application_form_edit_png",
				title:"资料集选择",
				data:{},
				maximizable:true,
				minimizable:true,
				callBack:function(ret1){
					if(dataconfig.value.currRadioId == "radioDB"){
						// 设置表单的值（db） 
								FORM.setFormValue(
									"dataclassname",
									ret1.dataclassname
								);
					// 设置表单的值（db） 
								FORM.setFormValue(
									"datasetid",
									ret1.comrescatalogid
								);
					}else if(dataconfig.value.currRadioId == "radioFTP"){
						// 设置表单的值（ftp） 
								FORM.setFormValue(
									"ftp_dataclassname",
									ret1.dataclassname
								);
					// 设置表单的值（ftp） 
								FORM.setFormValue(
									"ftp_datasetid",
									ret1.comrescatalogid
								);
					}else if(dataconfig.value.currRadioId == "radioNet"){
						// 设置表单的值（net） 
								FORM.setFormValue(
									"net_dataclassname",
									ret1.dataclassname
								);
					// 设置表单的值（net） 
								FORM.setFormValue(
									"net_datasetid",
									ret1.comrescatalogid
								);
					}
				}
			}
		);

		return;
	}
,
}
