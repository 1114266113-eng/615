var HKBDP_Control_DAControl_dbAccess = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：Administrator
	//创建时间：2017-03-21 15:04:58
	//描述：
	changecolor:function(row,column){
		if(row=="1"){
		  column.css='redcolor';
		  return "异常";
		}else{
		  return "成功";
		}

		return;
	}
,
	//作者：51052
	//创建时间：2018-09-04 17:04:17
	//描述：
	onready:function(){
		// 在子窗口中获取父窗口传入的参数 
		paramData = DIALOG.getParameter();
		$$("buttonbEK2").setVisible(false);
		var _inway = '';
		if(typeof(paramData)!="undefined"){
			_inway = paramData.inway;
			if(_inway == 'db'){
				FORM.setFieldVisible("inway",false);
				FORM.removeField("formbatch",'inway');
			}
		}
		// 通过参数加载表格的数据 
		GRID.reloadWithData(
			"Gridbatch",
			{inway:_inway}
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2017-03-21 15:01:06
	//描述：
	querydbAccess:function(){
		// 根据传入的表单名，取得该表单所有的值 
		data = FORM.getFormDataMapping(
			"formbatch"
		);
		data.starttime = $("#starttime").val();
		data.endtime = $("#endtime").val();
		// 通过参数加载表格的数据 
		GRID.reloadWithData(
			"Gridbatch",
			data
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2017-08-22 15:01:49
	//描述：
	refresh:function(){
		// 刷新当前框架 
		TOPBAR.refresh();

		return;
	}
,
	//作者：JANE
	//创建时间：2017-03-23 13:15:55
	//描述：
	reset:function(){
		// 重置表单 
		FORM.reset(
			"formbatch"
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2017-03-21 15:11:35
	//描述：
	rowChangeRed:function(record){
		if(record.data.state=='20'){
		     return 'redcolor';
		}

		return;
	}
,
	//作者：51052
	//创建时间：2018-09-04 17:06:25
	//描述：
	rowClick:function(grid,rowIndex,e){
		// 得到当前行选中的数据 
		rowData = GRID.getCurrentRowData(
			"Gridbatch"
		);
		if(rowData.state=="1"){
			$$("buttonbEK2").setVisible(true);
		}else{
			$$("buttonbEK2").setVisible(false);
		}

		return;
	}
,
	//作者：51052
	//创建时间：2018-09-04 15:29:12
	//描述：
	showErrorMsg:function(){
		// 得到当前行选中的数据 
		gridData = GRID.getCurrentRowData(
			"Gridbatch"
		);
		if(gridData!=null&&gridData!=""){
			// 打开一个浮动的子窗口,传递JSON 
			DIALOG.show(
				{
					url:"HKBDP/Control/DAControl/batchErrorMsgPage.xhtml",
					window:window,
					width:1200,
					height:600,
					iconCls:"\"\"",
					title:"批次失败信息展示",
					data:{id:gridData.in_batch_id},
					maximizable:true,
					minimizable:true
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请先选择一条数据"
			);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2017-03-21 15:03:45
	//描述：
	showFiles:function(grid,rowIndex,e){
		// 得到当前行选中的数据 
		data = GRID.getCurrentRowData(
			"Gridbatch"
		);
		if(data.inway=="数据库接入" || data.failnum>0){
			// 打开一个浮动的子窗口,传递JSON 
			DIALOG.show(
				{
					url:"MeteoManage/Control/Control/show_dbdata.xhtml",
					window:window,
					width:1100,
					height:600,
					iconCls:"app_fatcow_033_png",
					title:"错误数据",
					data:data,
					maximizable:true,
					minimizable:true
				}
			);
		}else{
			// 调用sql语句返回Map 
			SERVER.getMap(
				{
					sqlid:"DbAccessMon.inFileBatchSelect",
					data:data,
					callBack:function(ret1){
						// 调用该构件将传入的Map对象转换成Json 
						dataNew = BASE.convertMapToJson(
							ret1
						);
						if(dataNew){
							// 得到当前行选中的数据 
							data1 = GRID.getCurrentRowData(
								"Gridbatch"
							);
							// 打开一个浮动的子窗口,传递JSON 
							DIALOG.show(
								{
									url:"MeteoManage/Control/Control/show_dbfiles.xhtml",
									window:window,
									width:700,
									height:600,
									iconCls:"app_fatcow_036_png",
									title:"接入文件详情",
									data:data1,
									maximizable:true,
									minimizable:true
								}
							);
						}else{
							// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
							MSG.tip(
								"没有相关接入文件！"
							);
						}
					}
				}
			);
		}

		return;
	}
,
	//作者：51052
	//创建时间：2018-09-10 14:56:09
	//描述：
	showInway:function(row){
		if(row=='db'){
		     return '结构化数据采集';
		}else if(row=='ftp'){
		     return '非结构化数据采集';
		}else{
			return '其他采集';
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2017-03-21 15:14:03
	//描述：
	showOnredy:function(){
		// 在子窗口中获取父窗口传入的参数 
		data = DIALOG.getParameter();
		// 通过参数加载表格的数据 
		GRID.reloadWithData(
			"GridfilesDetails",
			data
		);

		return;
	}
,
}
