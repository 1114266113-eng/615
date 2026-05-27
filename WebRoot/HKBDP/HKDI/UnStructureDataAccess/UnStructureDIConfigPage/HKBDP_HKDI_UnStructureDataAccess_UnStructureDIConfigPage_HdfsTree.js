var HKBDP_HKDI_UnStructureDataAccess_UnStructureDIConfigPage_HdfsTree = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：10604
	//创建时间：2018-08-15 16:23:52
	//描述：
	add:function(){
		var data = "";

		// 得到结点所有的数据 
		data = TREE.getCurrentNodeDatas(
			"tree"
		);
		if(data==null){
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择节点"
			);
		}else{
			// 打开一个浮动的子窗口,传递JSON 
			DIALOG.show(
				{
					url:"HKBDP/HKDI/UnStructureDataAccess/UnStructureDIConfigPage/addNodePage.xhtml",
					window:window,
					width:320,
					height:200,
					iconCls:"1111",
					title:"添加子节点",
					data:data,
					maximizable:false,
					minimizable:false
				}
			);
		}

		return;
	}
,
	//作者：10604
	//创建时间：2018-08-15 19:37:09
	//描述：
	close:function(){
		var node = TREE.getCurrentNodeDatas("tree");
		if(node==null){
			MGS.alert("请选择文件路径");
		}else{
			console.log(node);
			var data = node.attributes.data;
			var dept = data.depth;
			var text= "/"+data.text;
			while(dept>1){
				node = node.parentNode;
				text = "/"+node.attributes.data.text+text;
				console.log(text);
				dept--;
			}
			console.log(text);
			DIALOG.close({url:text});
		}

		return;
	}
,
	//作者：10604
	//创建时间：2018-08-15 18:01:45
	//描述：
	del:function(){
		var data = TREE.getCurrentNodeDatas("tree");
		console.log(data.demo);
		if(data==null){
			MSG.alert("请选择节点");
		}else{
			var file = data.text;
			var parent = data.memo;
			SERVER.call({
				component:"com.sunsheen.hkbdp.HdfsDealController",
				method:"delFile",
				data:{'file':file,'parent':parent},
				callBack:function(ret){
					if(ret.get("retcode")==200){
						MSG.tip(ret.get("retmsg"));
						TREE.reload("tree");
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
	//创建时间：2018-08-15 18:03:21
	//描述：
	doubleTreeClick:function(node,e){
		
		var data = node.attributes.data;
		var dept = data.depth;
		var text= "/"+data.text;
		while(dept>1){
			node = node.parentNode;
			text = "/"+node.attributes.data.text+text;
			dept--;
		}
		DIALOG.close({url:text});

		return;
	}
,
	//作者：10604
	//创建时间：2018-08-15 16:38:01
	//描述：
	onReady:function(){
		//setVisible('parent',false);
		//$$("parent").allowBlank=true; 

		return;
	}
,
	//作者：10604
	//创建时间：2018-08-15 16:51:29
	//描述：
	save:function(){
		var file = FORM.getFormValue("file");
		var parent = FORM.getFormValue("parent");
		var node = TREE.getCurrentNodeDatas("tree");
		if(node==null){
			MSG.alert("请选择节点");
		}else if(file==null||file.trim().length==0){
			MSG.alert("请输入文件名称");
		}else{
			SERVER.call({
				component:"com.sunsheen.hkbdp.HdfsDealController",
				method:"mkFile",
				data:{'file':file,'parent':parent},
				callBack:function(ret){
					if(ret.get("retcode")==200){
						MSG.tip(ret.get("retmsg"));
						TREE.reload("tree");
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
	//创建时间：2018-08-15 17:24:33
	//描述：
	treeClick:function(node,e){
		FORM.setFormValue("parent",node.attributes.data.memo) ;
		
		//FORM.setFormValue("file",node.attributes.data.text);

		return;
	}
,
}
