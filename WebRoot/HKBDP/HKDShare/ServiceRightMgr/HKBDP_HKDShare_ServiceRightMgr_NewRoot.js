$import("HKBDP/HKDShare/ServiceRightMgr/HKBDP_HKDShare_ServiceRightMgr_NewRoot.js");
var HKBDP_HKDShare_ServiceRightMgr_NewRoot = {
	//作者：Administrator
	//创建时间：2016-03-28 11:39:53
	//描述：
	addCatalog:function(){
		// 得到当前选中行（多行）的数据 
		datas = GRID.getCurrentRowsData(
			"GridB4nzaa"
		);
		if(datas !=""){
			// 调用服务器组件方法 
			SERVER.call(
				{
					component:"com.sunsheen.hkbdp.hkdshare.servicerightmgr.NewRoot",
					method:"addCatalogRoot",
					data:[datas],
					callBack:function(ret){
						if(ret.get("retcode") == "1"){
							// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
							MSG.tip(
								ret.get("retmsg")
							);
							// 重新加载表格的数据 
							GRID.reload(
								"GridB4nz"
							);
							// 重新加载表格的数据 
							GRID.reload(
								"GridB4nzaa"
							);
						}else{
							// 调用该构件弹出错误信息提示框 
							MSG.error(
								ret.get("retmsg")
							);
						}
					}
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择要新增的数据"
			);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-03-28 11:39:53
	//描述：
	addService:function(){
		// 得到当前选中行（多行）的数据 
		datas = GRID.getCurrentRowsData(
			"GridB4nzaa"
		);
		if(datas !=""){
			// 调用服务器组件方法 
			SERVER.call(
				{
					component:"com.sunsheen.cn.webservice.publish.NewRoot",
					method:"addServiceRoot",
					data:[datas],
					callBack:function(ret){
						if(ret.get("retcode") == "1"){
							// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
							MSG.tip(
								ret.get("retmsg")
							);
							// 重新加载表格的数据 
							GRID.reload(
								"GridB4nz"
							);
							// 重新加载表格的数据 
							GRID.reload(
								"GridB4nzaa"
							);
						}else{
							// 调用该构件弹出错误信息提示框 
							MSG.error(
								ret.get("retmsg")
							);
						}
					}
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择要新增的数据"
			);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-03-28 11:39:53
	//描述：
	delCatalog:function(){
		// 得到当前选中行（多行）的数据 
		datas = GRID.getCurrentRowsData(
			"GridB4nz"
		);
		if(datas !=""){
			// 调用该构件弹出确认信息提示框 
			MSG.confirm(
				"是否删除？",
				function(ret1){
					if(ret1=="yes"){
						// 调用服务器组件方法 
						SERVER.call(
							{
								component:"com.sunsheen.hkbdp.hkdshare.servicerightmgr.NewRoot",
								method:"delCatalogRoot",
								data:[datas],
								callBack:function(ret){
									if(ret.get("retcode") == "1"){
										// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
										MSG.tip(
											ret.get("retmsg")
										);
										// 重新加载表格的数据 
										GRID.reload(
											"GridB4nz"
										);
										// 重新加载表格的数据 
										GRID.reload(
											"GridB4nzaa"
										);
									}else{
										// 调用该构件弹出错误信息提示框 
										MSG.error(
											ret.get("retmsg")
										);
									}
								}
							}
						);
					}
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择要删除的数据"
			);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-03-28 11:39:53
	//描述：
	delService:function(){
		// 得到当前选中行（多行）的数据 
		datas = GRID.getCurrentRowsData(
			"GridB4nz"
		);
		if(datas !=""){
			// 调用该构件弹出确认信息提示框 
			MSG.confirm(
				"是否删除？",
				function(ret1){
					if(ret1=="yes"){
						// 调用服务器组件方法 
						SERVER.call(
							{
								component:"com.sunsheen.cn.webservice.publish.NewRoot",
								method:"delServiceRoot",
								data:[datas],
								callBack:function(ret){
									if(ret.get("retcode") == "1"){
										// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
										MSG.tip(
											ret.get("retmsg")
										);
										// 重新加载表格的数据 
										GRID.reload(
											"GridB4nz"
										);
										// 重新加载表格的数据 
										GRID.reload(
											"GridB4nzaa"
										);
									}else{
										// 调用该构件弹出错误信息提示框 
										MSG.error(
											ret.get("retmsg")
										);
									}
								}
							}
						);
					}
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择要删除的数据"
			);
		}

		return;
	}
,
	//作者：goldenflash
	//创建时间：2017-06-06 15:56:15
	//描述：
	enterquery:function(){
		if(event.keyCode == JFUI.EventObject.ENTER){
			WebService_Publish_NewRoot.queryService();
		}

		return;
	}
,
	//作者：goldenflash
	//创建时间：2017-06-06 15:56:15
	//描述：
	enterquery2:function(){
		if(event.keyCode == JFUI.EventObject.ENTER){
			WebService_Publish_NewRoot.queryCatalog();
		}

		return;
	}
,
	//作者：小小四代目
	//创建时间：2017-01-11 10:56:50
	//描述：
	queryCatalog:function(){
		// 得到表单的值 
		rescataname = FORM.getFormValue(
			"rescataname"
		);
		// 通过参数加载表格的数据 
		GRID.reloadWithData(
			"Gridservice",
			{rescataname:rescataname}
		);

		return;
	}
,
	//作者：小小四代目
	//创建时间：2017-01-11 10:56:50
	//描述：
	queryService:function(){
		// 得到表单的值 
		servicename = FORM.getFormValue(
			"servicename"
		);
		// 通过参数加载表格的数据 
		GRID.reloadWithData(
			"Gridservice",
			{servicename:servicename}
		);

		return;
	}
,
	//作者：小小四代目
	//创建时间：2017-01-11 11:00:20
	//描述：
	showUser:function(){
		// 得到当前行选中的数据 
		gridData = GRID.getCurrentRowData(
			"Gridservice"
		);
		// 重新加载表格的数据,重新指定url 
		GRID.reload(
			"GridB4nz",
			"./data/GridData.svt?sqlid=NewRoot.selectYesUser",
			gridData
		);
		// 重新加载表格的数据,重新指定url 
		GRID.reload(
			"GridB4nzaa",
			"./data/GridData.svt?sqlid=NewRoot.selectNoUser",
			gridData
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2015-04-30 09:55:55
	//描述：
	treeClick:function(node){
		var treeData = 0;

		if(node.attributes.data!=undefined){
			treeData = node.attributes.data;
			// 通过参数加载表格的数据 
			GRID.reloadWithData(
				"Gridservice",
				treeData
			);
		}

		return;
	}
,
}
