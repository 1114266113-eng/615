var HKBDP_HKDI_UnStructureDataAccess_Hdfs_fileInfoTree = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：10604
	//创建时间：2018-08-15 16:23:52
	//描述：
	add:function(){
		var data = "";

		// 得到结点所有的数据 
		data = TREE.getCurrentNodeDatas(
			"fileGridTree"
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
					url:"HKBDP/HKDI/UnStructureDataAccess/Hdfs/addNodePage.xhtml",
					window:window,
					width:320,
					height:200,
					iconCls:"1111",
					title:"添加子节点",
					data:data,
					maximizable:false,
					minimizable:false,
					callBack:function(ret1){
						TREE.reload("fileGridTree");
					}
				}
			);
		}

		return;
	}
,
	//作者：10604
	//创建时间：2018-08-15 18:01:45
	//描述：
	del:function(){
		var data = TREE.getCurrentNodeDatas("fileGridTree");
		console.log(data.id+"-"+data.text);
		if(data==null){
			MSG.alert("请选择节点");
		}else{
			var file = data.text;
			var parent = data.id;
			SERVER.call({
				component:"com.sunsheen.hkbdp.HdfsDealController",
				method:"delFile",
				data:{'file':file,'parent':parent},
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
	//作者：杨波
	//创建时间：2018-08-16 09:53:36
	//描述：
	doFileMerge:function(){
		var valid = "";
		var formData = "";
		var path = HKBDP_HKDI_UnStructureDataAccess_Hdfs_fileInfoTree.path;

		// 验证id为formId的表单的输入是否合法 
		valid = FORM.valid(
			"formMysO"
		);
		if(valid == true){
			// 根据传入的表单名，取得该表单所有的值 
			formData = FORM.getFormDataMapping(
				"formMysO"
			);
			var filePath = DIALOG.getParameter();
			JSONUTIL.put(formData, 'filePath', filePath.filePath);
			// 调用服务器组件方法 
			SERVER.call(
				{
					component:"com.sunsheen.hkbdp.hkdi.hdfs.FileMerge",
					method:"fileMerge",
					data:[formData],
					callBack:function(ret1){
						// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
						MSG.tip(
							ret1
						);
						// 关闭对话框 
						DIALOG.close();
					}
				}
			);
		}else{
			// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
			MSG.tip(
				"表单验证失败"
			);
		}

		return;
	}
,
	//作者：杨波
	//创建时间：2018-08-15 12:35:28
	//描述：
	fileMerge:function(){
		var nodeDatas = "";
		var path = "";

		// 得到结点所有的数据 
		nodeDatas = TREE.getCurrentNodeDatas(
			"fileGridTree"
		);
		if(nodeDatas != null && nodeDatas != ''){
			path = nodeDatas.id
			// 调用服务器组件方法 
			SERVER.call(
				{
					component:"com.sunsheen.hkbdp.hkdi.hdfs.ValidateDirectory",
					method:"validateDirectory",
					data:nodeDatas.id,
					callBack:function(ret1){
						if(ret1 == true){
							HKBDP_HKDI_UnStructureDataAccess_Hdfs_fileInfoTree.path = path;
							// 打开一个浮动的子窗口,传递JSON 
							DIALOG.show(
								{
									url:"HKBDP/HKDI/UnStructureDataAccess/Hdfs/mergeForm.xhtml",
									window:window,
									width:400,
									height:500,
									iconCls:"app_application_form_edit_png",
									title:"编辑合并信息",
									data:{'filePath' : path},
									maximizable:true,
									minimizable:true,
									callBack:function(ret1){
										// 重新加载树 
										TREE.reload(
											"fileGridTree"
										);
									}
								}
							);
						}else{
							// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
							MSG.tip(
								"请选择文件夹"
							);
						}
					}
				}
			);
		}else{
			// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
			MSG.tip(
				"请选择要操作的文件或文件夹！"
			);
		}

		return;
	}
,
	//作者：10604
	//创建时间：2018-08-16 11:07:09
	//描述：
	fileUpload:function(){
		var isDir = "";

		// 得到结点所有的数据 
		data = TREE.getCurrentNodeDatas(
			"fileGridTree"
		);
		if(data==null){
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择上传的文件路径"
			);
		}else{
			// 调用服务器组件方法 
			SERVER.call(
				{
					component:"com.sunsheen.hkbdp.HdfsDealController",
					method:"isDir",
					data:{'parent':data.id},
					callBack:function(ret){
						if(ret.get("retcode")!=200){
							// 调用该构件弹出警告信息提示框 
							MSG.alert(
								"请选择文件夹"
							);
						}else{
							// 打开一个浮动的子窗口,传递JSON 
							DIALOG.show(
								{
									url:"HKBDP/HKDI/UnStructureDataAccess/Hdfs/fileUplod.xhtml",
									window:window,
									width:600,
									height:400,
									iconCls:"1111",
									title:"添加子节点",
									data:data,
									maximizable:false,
									minimizable:false,
									callBack:function(ret1){
										TREE.reload("fileGridTree");
									}
								}
							);
						}
						//节点 Name[结束] Type[End] External属性为空
					}
				}
			);
		}

		return;
	}
,
	//作者：10604
	//创建时间：2018-08-16 11:18:10
	//描述：
	isDir:function(path){
		var isDir;
		
			SERVER.call({
				component:"com.sunsheen.hkbdp.HdfsDealController",
				method:"isDir",
				data:{'parent':path},
				callBack:function(rets){
					if(rets.get("retcode")==200){
						return true;
					}else{
						 return  false;
					}
				}
			});

		return isDir;
	}
,
	//作者：杨波
	//创建时间：2018-08-16 11:16:23
	//描述：
	mergeClose:function(){
		// 关闭对话框 
		DIALOG.close();

		return;
	}
,
	//作者：杨波
	//创建时间：2018-08-09 14:55:02
	//描述：
	topBarRefresh:function(){
		// 刷新当前框架 
		TOPBAR.refresh();

		return;
	}
,
	//作者：10604
	//创建时间：2018-09-04 14:38:34
	//描述：
	treeclick:function(node,e){
		var data = node.attributes.data;
		FORM.setFormValue("file",data.text);
		FORM.setFormValue("parent",data.belongto);

		return;
	}
,
}
