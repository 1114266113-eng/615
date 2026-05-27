var HKBDP_HKDI_UnStructureDataAccess_Hdfs_fileUpload = {
	//作者：10604
	//创建时间：2018-08-16 16:36:57
	//描述：
	onready:function(){
		setVisible('parent',false);
		$$("parent").allowBlank=true; 
		
		var indata = DIALOG.getParameter("data");
		$$("parent").value = indata.id;
		
		console.log($$("parent").value);

		return;
	}
,
	//作者：10604
	//创建时间：2018-08-16 11:54:22
	//描述：
	save:function(fileUploadObj,files){
		var data = $$("files").value;
		
		console.log(data);

		return;
	}
,
	//作者：10604
	//创建时间：2018-08-16 14:46:34
	//描述：
	upload:function(){
		// 上传文件组件 
		FILE.fileUpload(
			{
				fileType:[],
				saveType:"2",
				pathConfig:"Hadoop.uploadPath",
				callBack:function(ret){
					var parent = $$("parent").value;
					console.log("parent: " + parent);
					SERVER.call({
							component:"com.sunsheen.hkbdp.HdfsDealController",
							method:"upload",
							data:{data:ret,parent:parent},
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
			}
		);

		return;
	}
,
}
