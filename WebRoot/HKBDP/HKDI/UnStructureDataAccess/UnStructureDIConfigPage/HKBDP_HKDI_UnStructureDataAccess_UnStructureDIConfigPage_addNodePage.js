var HKBDP_HKDI_UnStructureDataAccess_UnStructureDIConfigPage_addNodePage = {
	//作者：10604
	//创建时间：2018-08-15 16:38:01
	//描述：
	onReady:function(){
		setVisible('parent',false);
		$$("parent").allowBlank=true; 
		
		var indata = DIALOG.getParameter("data");
		$$("parent").value = indata.memo;

		return;
	}
,
	//作者：10604
	//创建时间：2018-08-15 16:51:29
	//描述：
	save:function(){
		var file = $$("file").value;
		var parent = $$("parent").value;
		if(file==null||file.trim().length==0){
			MSG.alert("请输入文件名称");
		}else{
			SERVER.call({
				component:"com.sunsheen.hkbdp.HdfsDealController",
				method:"mkFile",
				data:{'file':file,'parent':parent},
				callBack:function(ret){
					console.log(ret);
				}
			});
		}

		return;
	}
,
}
