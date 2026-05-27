$import("HKBDP/HKDI/StructureDataIn/structureDIConfigPage/HKBDP_HKDI_StructureDataIn_structureDIConfigPage_sdiConfigPage.js");
var HKBDP_HKDI_StructureDataIn_structureDIConfigPage_chooseSourceTable = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：51052
	//创建时间：2018-09-30 11:42:55
	//描述：
	chooseTableName:function(){
		//MSG.tip("开始查询");
		// 得到表单的值 
		textValue = FORM.getFormValue(
			"textfieldNXJP"
		);
		// 在当前数据源上模糊查询 
		GRID.blurQuery(
			"sourceTables",
			textValue
		);
		//MSG.tip("查询结束");
		//debugger;

		return;
	}
,
	//作者：51052
	//创建时间：2018-09-30 11:39:17
	//描述：
	onready:function(){
		// 在子窗口中获取父窗口传入的参数 
		pData = DIALOG.getParameter();
		// 通过参数加载表格的数据 
		GRID.reloadWithData(
			"sourceTables",
			{connect_id:pData.connectid}
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-09-30 14:17:19
	//描述：
	rowDoubleClick:function(grid,rowIndex,e){
		// 得到当前行选中的数据 
		rowData = GRID.getCurrentRowData(
			"sourceTables"
		);
		// 关闭对话框，并且在返回父窗口时通过参数retData传递给父窗口参数 
		DIALOG.close(
			rowData
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-09-30 11:46:33
	//描述：
	showSelectSourceTablePage:function(){
		// 得到表单的值 
		connectIdValue = FORM.getFormValue(
			"source_connect_id"
		);
		if(connectIdValue!=null&&connectIdValue!=""){
			// 打开一个浮动的子窗口,传递JSON 
			DIALOG.show(
				{
					url:"HKBDP/HKDI/StructureDataIn/structureDIConfigPage/chooseSourceTable.xhtml",
					window:window,
					width:400,
					height:600,
					iconCls:"\"\"",
					title:"源表选择",
					data:{connectid:connectIdValue},
					maximizable:true,
					minimizable:true,
					callBack:function(ret1){
						if(ret1!=null&&ret1!=""){
							// 设置表单的值（带有表单验证） 
							FORM.setFormValue(
								"source_table_name",
								ret1.code
							);
							HKBDP_HKDI_StructureDataIn_structureDIConfigPage_sdiConfigPage.setSourceFields();
							HKBDP_HKDI_StructureDataIn_structureDIConfigPage_sdiConfigPage.getSourceFiledsAll();
						}
					}
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请先选择源数据库连接！"
			);
		}

		return;
	}
,
}
