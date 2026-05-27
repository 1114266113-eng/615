var HKBDP_HKResCatalog_ResourceManage_ResourcePublish_ShowDatabase = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：Administrator
	//创建时间：2016-10-21 17:14:28
	//描述：
	delRow:function(){
		// 在子窗口中获取父窗口传入的参数 
		old = DIALOG.getParameter();
		// 得到当前行选中的数据 
		data = GRID.getCurrentRowData(
			"EditGridxj7o"
		);
		if(data && data!=""){
			// 调用sql语句返回Map 
			SERVER.getMap(
				{
					sqlid:"ComClassConnection.judgeDbclass",
					data:{connect_id:data.connect_id,rescatacode:old.rescatacode},
					callBack:function(ret1){
						// 调用该构件将传入的Map对象转换成Json 
						dbJson = BASE.convertMapToJson(
							ret1
						);
						if(dbJson&&dbJson!=""){
							// 调用该构件弹出警告信息提示框 
							MSG.alert(
								"该数据库已发布并创建物理表，无法删除！"
							);
						}else{
							// 在表格当前选中行进行删除，不保留modify的信息 
							EDITGRID.removeRow(
								"EditGridxj7o"
							);
						}
						//节点 Name[结束] Type[End] External属性为空
					}
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请先选择数据"
			);
		}

		return;
	}
,
	//作者：sunsheen
	//创建时间：2017-10-25 15:04:42
	//描述：
	onready:function(){
		// 在子窗口中获取父窗口传入的参数 
		data = DIALOG.getParameter();
		// 重新加载表格的数据,重新指定url 
		GRID.reload(
			"EditGridxj7o",
			"./data/GridData.svt?sqlid=ComClassConnection.comClassConnectionSelect",
			data
		);

		return;
	}
,
	//作者：admin
	//创建时间：2016-05-04 08:51:50
	//描述：
	publishCatalogshow:function(){
		// 得到当前行选中的数据 
		gridData = GRID.getCurrentRowData(
			"catalog"
		);
		if(gridData!=null&&gridData!=""){
			// 打开一个浮动的子窗口,传递JSON 
			DIALOG.show(
				{
					url:"HKBDP/HKResCatalog/ResourceManage/ResourcePublish/showDatabase.xhtml",
					window:window,
					width:1024,
					height:800,
					iconCls:"app_fatcow_042_png",
					title:"发布数据库选择",
					data:gridData,
					maximizable:true,
					minimizable:true,
					callBack:function(ret1){
						// 得到表单的值 
						depid = FORM.getFormValue(
							"depart"
						);
						// 通过参数加载表格的数据 
						GRID.reloadWithData(
							"catalog",
							{depid:depid}
						);
						//节点 Name[结束] Type[End] External属性为空
					}
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择需要发布的资源目录！"
			);
		}

		return;
	}
,
	//作者：sunsheen
	//创建时间：2017-10-20 15:31:07
	//描述：
	queryDatabase:function(e,keys){
		// 得到表单的值 
		connect_name = FORM.getFormValue(
			"connect_name"
		);
		// 得到表单的值 
		db_classify = FORM.getFormValue(
			"db_classify"
		);
		// 合并两个JSON的值，覆盖目标对象中的属性 
		data = JSONUTIL.apply(
			{connect_name:connect_name},
			{db_classify:db_classify}
		);
		// 删除表格所有行 
		GRID.removeAllRow(
			"GridCDEl"
		);
		// 通过参数加载表格的数据 
		GRID.reloadWithData(
			"GridCDEl",
			data
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-10-20 15:25:45
	//描述：
	rowClick:function(grid,rowIndex,e){
		// 得到当前行选中的数据 
		data = GRID.getCurrentRowData(
			"GridCDEl"
		);
		// 得到本页表格中所有的数据 
		griddata = GRID.getDatas(
			"EditGridxj7o"
		);
		var valid =00;
		for(var i = 0 ;i <griddata.length ; i ++)
		{
			if(griddata[i].connect_id==data.connect_id){
			valid=11;
			}
			if(griddata[i].db_classify=='接入库'){
			valid=22;
			}
		}
		if(valid==11){
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请勿重复选择数据库连接！"
			);
		}else if(valid==22){
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"最多只能选择一个接入库"
			);
		}else{
			// 在表格的最后新增带数据的行 
			EDITGRID.addRowAfter(
				"EditGridxj7o",
				{connect_name:data.connect_name,database_type:data.database_type,db_classify:data.db_classify,connect_id:data.connect_id}
			);
		}

		return;
	}
,
	//作者：sunsheen
	//创建时间：2017-10-20 17:26:31
	//描述：
	save:function(){
		// 在子窗口中获取父窗口传入的参数 
		gridData = DIALOG.getParameter();
		// 得到本页表格中所有的数据 
		datas = GRID.getDatas(
			"EditGridxj7o"
		);
		if(datas.length>0){
			// 调用该构件弹出确认信息提示框 
			MSG.confirm(
				"确认发布当前选择的资源目录？",
				function(isPublic){
					if(isPublic=="yes"){
						// 调用该构件将使页面进入等待状态，可调用endLoading构件解除状态 
						MSG.loading(
							"正在创建物理表......"
						);
						// 调用该构件将采取递归的方式将数组转换成系统固定格式的List，用来传到后台 
						list = BASE.convertArrayToList(
							datas
						);
						// 调用服务器组件方法 
						SERVER.call(
							{
								component:"com.sunsheen.hkbg.rs.catalog.publish.Publish",
								method:"publish",
								data:[gridData,list],
								callBack:function(ret){
									// 调用该构件将使页面结束MSG.loading开启的等待状态 
									MSG.endLoading();
									if(ret.get("retcode")=="1"){
										// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
										MSG.tip(
											"操作成功！"
										);
										// 关闭对话框 
										DIALOG.close();
									}else{
										// 调用该构件弹出错误信息提示框 
										MSG.error(
											"操作失败！"
										);
									}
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
				"请选择数据库连接！"
			);
		}

		return;
	}
,
}
