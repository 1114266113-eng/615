var HKBDP_HKResCatalog_ResourceManage_ResourceUpdate_showDb = {
	//作者：sunsheen
	//创建时间：2017-10-25 19:24:56
	//描述：
	dbRowClick:function(){
		// 得到当前行选中的数据 
		data = GRID.getCurrentRowData(
			"Griddb"
		);
		window.connect_id = data.connect_id;
		// 通过参数加载表格的数据 
		GRID.reloadWithData(
			"Gridcatalog",
			data
		);

		return;
	}
,
	//作者：sunsheen
	//创建时间：2017-10-20 15:31:07
	//描述：
	queryDatabase:function(e,keys){
		if(keys.keyCode=="13"){
			// 得到表单的值 
			connect_name = FORM.getFormValue(
				"connect_name"
			);
			// 删除表格所有行 
			GRID.removeAllRow(
				"GridCDEl"
			);
			// 通过参数加载表格的数据 
			GRID.reloadWithData(
				"GridCDEl",
				{connect_name:connect_name}
			);
		}

		return;
	}
,
	//作者：sunsheen
	//创建时间：2017-10-25 19:13:31
	//描述：
	showDb:function(){
		// 得到当前行选中的数据 
		data = GRID.getCurrentRowData(
			"Gridcatalog"
		);
		if(data){
			// 打开一个浮动的子窗口,传递JSON 
			DIALOG.show(
				{
					url:"HKBDP/HKResCatalog/RSCommon/InnerCommon/showDb.xhtml",
					window:window,
					width:420,
					height:400,
					iconCls:"\"\"",
					title:"已发布数据库",
					data:data,
					maximizable:1,
					minimizable:1
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择需要查看的目录！"
			);
		}

		return;
	}
,
}
