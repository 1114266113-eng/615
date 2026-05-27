var HKBDP_HKResCatalog_ResourceManage_ResourcePublish_PublishCatalogOnly = {
	//作者：admin
	//创建时间：2016-10-19 16:41:44
	//描述：
	getResByType:function(node){
		var treeData = 0;

		if(node.attributes.data!=undefined){
			treeData = node.attributes.data;
			// 删除表格所有行 
			GRID.removeAllRow(
				"Gridcatalog"
			);
			// 通过参数加载表格的数据 
			GRID.reloadWithData(
				"Gridcatalog",
				treeData
			);
		}

		return;
	}
,
	//作者：admin
	//创建时间：2016-10-20 16:35:02
	//描述：
	publishOnly:function(){
		// 在子窗口中获取父窗口传入的参数 
		gridData = DIALOG.getParameter();
		// 得到当前行选中的数据 
		relData = GRID.getCurrentRowData(
			"Gridcatalog"
		);
		if(gridData!=null&&gridData!=""){
			// 调用该构件弹出确认信息提示框 
			MSG.confirm(
				"确认发布？",
				function(isPublic){
					if(isPublic=="yes"){
						gridData.dataclassid=relData.dataclassid;
						//console.log(datas);
						// 调用服务器组件方法 
						SERVER.call(
							{
								component:"com.sunsheen.hkbg.rs.catalog.publish.Publish",
								method:"publish",
								data:[gridData,relData],
								callBack:function(ret1,ret2,ret3,ret4,ret5){
									if(ret.get("retcode")=="1"){
										// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
										MSG.tip(
											"操作成功！"
										);
									}else{
										// 调用该构件弹出错误信息提示框 
										MSG.error(
											"操作失败！"
										);
									}
									// 关闭对话框 
									DIALOG.close();
								}
							}
						);
					}
					//节点 Name[结束] Type[End] External属性为空
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择需要发布需要关联的资源目录！"
			);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-01-29 11:26:02
	//描述：
	reloadTree:function(){
		// 得到表单的值 
		catalog = FORM.getFormValue(
			"selectmqdd"
		);
		// 重新指定数据源并加载树 
		TREE.reload(
			"treeS071",
			"./data/TreeData.svt?sqlid=Rscommon.getResTypeByRoot&type="+catalog
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-10-14 16:41:12
	//描述：
	showCatalog:function(){
		// 得到当前行选中的数据 
		gridData = GRID.getCurrentRowData(
			"catalog"
		);
		if(gridData){
			if(gridData.version==null||gridData.version==""){
				// 打开一个浮动的子窗口,传递JSON 
				DIALOG.show(
					{
						url:"HKBDP/HKResCatalog/ResourceManage/ResourcePublish/publishCatalogOnly.xhtml",
						window:window,
						width:1000,
						height:800,
						iconCls:"app_application_form_edit_png",
						title:"选择物理表",
						data:gridData,
						maximizable:true,
						minimizable:true,
						callBack:function(ret1){
							// 重新加载表格的数据 
							GRID.reload(
								"catalog"
							);
						}
					}
				);
			}else{
				// 调用该构件弹出警告信息提示框 
				MSG.alert(
					"该资源目录已成功发布过版本，无法再次关联！"
				);
			}
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择需要发布的资源目录！"
			);
		}

		return;
	}
,
}
