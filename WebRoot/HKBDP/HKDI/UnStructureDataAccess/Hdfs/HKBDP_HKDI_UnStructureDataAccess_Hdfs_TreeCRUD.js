var HKBDP_HKDI_UnStructureDataAccess_Hdfs_TreeCRUD = {
	//作者：10604
	//创建时间：2018-09-04 14:49:50
	//描述：
	add:function(){
		var node = TREE.getCurrentNodeDatas("fileGridTree");
		var file = FORM.getFormValue("file");
		if(node==null){
			MSG.alert("请选择节点");
		}else if(file==null||file.trim().length==0){
			MSG.alert("请输入文件名称");
		}else{
			SERVER.call({
				component:"com.sunsheen.hkbdp.HdfsDealController",
				method:"mkFile",
				data:{'file':file,'parent':node.id},
				callBack:function(ret){
					if(ret.get("retcode")==200){
						MSG.tip(ret.get("retmsg"));
						TREE.reload("fileGridTree");
						FORM.reset("form");
					}else{
						MSG.alert(ret.get("retmsg"));
					}
				}
			});
		}

		return;
	}
,
	//作者：10604
	//创建时间：2018-09-04 15:29:21
	//描述：
	del:function(){
		var data = TREE.getCurrentNodeDatas("fileGridTree");
		if(data==null){
			MSG.alert("请选择节点");
		}else{
			SERVER.call({
				component:"com.sunsheen.hkbdp.HdfsDealController",
				method:"delFile",
				data:{'path':data.id},
				callBack:function(ret){
					if(ret.get("retcode")==200){
						MSG.tip(ret.get("retmsg"));
						TREE.reload("fileGridTree");
					}else{
						MSG.alert(ret.get("retmsg"));
					}
				}
			});
		}

		return;
	}
,
	//作者：10604
	//创建时间：2018-09-04 15:47:05
	//描述：
	update:function(){
		var node = TREE.getCurrentNodeDatas("fileGridTree");
		var file = FORM.getFormValue("file");
		if(node==null){
			MSG.alert("请选择节点");
		}else if(file==null||file.trim().length==0){
			MSG.alert("请输入文件名称");
		}else{
			SERVER.call({
				component:"com.sunsheen.hkbdp.HdfsDealController",
				method:"update",
				data:{'file':file,'parent':node.belongto,"path":node.id},
				callBack:function(ret){
					if(ret.get("retcode")==200){
						MSG.tip(ret.get("retmsg"));
						TREE.reload("fileGridTree");
						FORM.reset("form");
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
