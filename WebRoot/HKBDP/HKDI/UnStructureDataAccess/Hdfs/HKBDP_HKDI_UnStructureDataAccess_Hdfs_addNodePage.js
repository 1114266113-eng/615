var HKBDP_HKDI_UnStructureDataAccess_Hdfs_addNodePage = {
	//作者：10604
	//创建时间：2018-08-16 09:45:39
	//描述：
	onReady:function(){
		setVisible('parent',false);
		$$("parent").allowBlank=true; 
		
		var indata = DIALOG.getParameter("data");
		$$("parent").value = indata.id;
		
		console.log(indata);
		console.log($$("parent").value);

		return;
	}
,
	//作者：10604
	//创建时间：2018-08-16 09:47:02
	//描述：
	save:function(){
		var file = FORM.getFormValue("file");
		var parent = $$("parent").value;
		console.log(file+"-"+parent)
		if(file==null||file.trim().length==0){
			MSG.alert("请输入文件名称");
		}else{
			SERVER.call({
				component:"com.sunsheen.hkbdp.HdfsDealController",
				method:"mkFile",
				data:{'file':file,'parent':parent},
				callBack:function(ret){
					if(ret.get("retcode")==200){
						MSG.tip(ret.get("retmsg"));
						DIALOG.close(ret);
					}else{
						MSG.alert(ret.get("retmsg"));
					}
				}
			});
		}

		return;
	}
,
}
