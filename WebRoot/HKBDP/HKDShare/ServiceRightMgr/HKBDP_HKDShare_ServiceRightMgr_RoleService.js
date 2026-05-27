$import("HKBDP/HKDShare/ServiceRightMgr/HKBDP_HKDShare_ServiceRightMgr_RoleService.js");
var HKBDP_HKDShare_ServiceRightMgr_RoleService = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：Administrator
	//创建时间：2016-03-28 11:39:53
	//描述：
	addCatalog:function(){
		// 得到当前选中行（多行）的数据 
		data1 = GRID.getCurrentRowsData(
			"GridB4nz"
		);
		// 得到当前选中行（多行）的数据 
		data2 = GRID.getCurrentRowsData(
			"Gridla2U"
		);
		// 得到当前选中行（多行）的数据 
		data3 = GRID.getCurrentRowsData(
			"EditGridWxYy"
		);
		// 得到本页表格中所有的数据 
		data4 = GRID.getDatas(
			"Gridla2U"
		);
		// 得到本页表格中所有的数据 
		data5 = GRID.getDatas(
			"EditGridWxYy"
		);
		// 调用服务器组件方法 
		SERVER.call(
			{
				component:"com.sunsheen.hkbdp.hkdshare.servicerightmgr.RoleService",
				method:"addroot",
				data:[data1,data2,data3,data4,data5],
				callBack:function(ret){
					if(ret.get("retcode") == "1"){
						// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
						MSG.tip(
							ret.get("retmsg")
						);
						// 重新加载表格的数据 
						GRID.reload(
							"EditGridWxYy"
						);
						// 重新加载表格的数据 
						GRID.reload(
							"Gridla2U"
						);
						// 重新加载表格的数据 
						GRID.reload(
							"GridB4nz"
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

		return;
	}
,
	//作者：小小四代目
	//创建时间：2017-02-13 09:59:15
	//描述：
	chooseType:function(){
		// 得到表单的值 
		types = FORM.getFormValue(
			"types"
		);
		// 重新加载表格的数据,重新指定url 
		GRID.reload(
			"Gridla2U",
			"./data/GridData.svt?sqlid=UserService.selectCatalog",
			{types:types}
		);
		// 重新加载表格的数据,重新指定url 
		GRID.reload(
			"EditGridWxYy",
			"./data/GridData.svt?sqlid=UserService.selectService",
			{types:types}
		);

		return;
	}
,
	//作者：小小四代目
	//创建时间：2017-01-10 11:45:31
	//描述：
	close:function(){
		// 关闭对话框 
		DIALOG.close();

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-03-28 11:39:53
	//描述：
	delCatalog:function(){
		// 得到当前选中行（多行）的数据 
		datas = GRID.getCurrentRowsData(
			"EditGridWxYy"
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
								component:"com.sunsheen.cn.webservice.publish.UserService",
								method:"delroot",
								data:[datas],
								callBack:function(ret){
									if(ret.get("retcode") == "1"){
										// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
										MSG.tip(
											ret.get("retmsg")
										);
										// 重新加载表格的数据 
										GRID.reload(
											"EditGridWxYy"
										);
										// 重新加载表格的数据 
										GRID.reload(
											"Gridla2U"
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
				"请选择要删除授权的资料集"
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
			WebService_Publish_RoleService.query();
		}

		return;
	}
,
	//作者：goldenflash
	//创建时间：2017-05-09 17:19:45
	//描述：
	onready:function(){
		// 重新加载表格的数据,重新指定url 
		GRID.reload(
			"Gridla2U",
			"./data/GridData.svt?sqlid=UserService.selectCatalog",
			{}
		);
		// 重新加载表格的数据,重新指定url 
		GRID.reload(
			"EditGridWxYy",
			"./data/GridData.svt?sqlid=UserService.selectService",
			{}
		);

		return;
	}
,
	//作者：小小四代目
	//创建时间：2017-01-10 11:45:21
	//描述：
	query:function(){
		// 得到表单的值 
		role_name = FORM.getFormValue(
			"role_name"
		);
		// 通过参数加载表格的数据 
		GRID.reloadWithData(
			"GridB4nz",
			{role_name:role_name}
		);

		return;
	}
,
	//作者：小小四代目
	//创建时间：2017-01-10 11:46:06
	//描述：
	refresh:function(){
		// 刷新当前框架 
		TOPBAR.refresh();

		return;
	}
,
	//作者：goldenflash
	//创建时间：2017-07-03 10:04:05
	//描述：
	rowClick:function(grid,rowIndex,e){
		// 得到当前选中行（多行）的数据 
		gridDatas = GRID.getCurrentRowsData(
			"GridB4nz"
		);
		if(gridDatas.length==1){
			// 调用sql语句返回Map 
			SERVER.getList(
				{
					sqlid:"RoleService.roleService",
					data:{roleid:gridDatas[0].roleid},
					callBack:function(ret){
						
						var arr = new Array();
						var grid = $$("EditGridWxYy");
						var gridData = GRID.getDatas("EditGridWxYy");
						if(ret.length > 0){
							for(var i = 0; i < ret.length; i++){
								for(var j = 0; j < gridData.length; j++){
									if(ret[i].get("service_id") == gridData[j].service_id){
										arr.push(j);
									}
								}
							
							}
							$$("EditGridWxYy").getSelectionModel().selectRows(arr);
						}
								
								
						// 调用sql语句返回Map 
						SERVER.getList(
							{
								sqlid:"RoleService.roleCatalog",
								data:{roleid:gridDatas[0].roleid},
								callBack:function(ret1){
									
									var arr = new Array();
									var grid = $$("Gridla2U");
									var gridData2 = GRID.getDatas("Gridla2U");
									if(ret1.length > 0){
										for(var i = 0; i < ret1.length; i++){
											for(var j = 0; j < gridData2.length; j++){
												if(ret1[i].get("catalogid") == gridData2[j].catalogid){
													arr.push(j);
												}
											}
										
										}
										$$("Gridla2U").getSelectionModel().selectRows(arr);
									}
											
											
								}
							}
						);
					}
				}
			);
		}else{
			var arr = new Array();
			$$("EditGridWxYy").getSelectionModel().selectRows(arr);
			$$("Gridla2U").getSelectionModel().selectRows(arr);
		}

		return;
	}
,
	//作者：小小四代目
	//创建时间：2017-01-10 11:42:08
	//描述：
	showCatalog:function(grid,rowIndex,e){
		// 得到当前行选中的数据 
		gridData = GRID.getCurrentRowData(
			"GridB4nz"
		);
		// 在子窗口中获取父窗口传入的参数 
		datas = DIALOG.getParameter();
		// 重新加载表格的数据,重新指定url 
		GRID.reload(
			"Gridla2U",
			"./data/GridData.svt?sqlid=UserService.selectCatalog",
			{service_id:datas.service_id,userid:gridData.userid}
		);
		// 重新加载表格的数据,重新指定url 
		GRID.reload(
			"EditGridWxYy",
			"./data/GridData.svt?sqlid=UserService.selectCatalog2",
			{service_id:datas.service_id,userid:gridData.userid}
		);

		return;
	}
,
}
