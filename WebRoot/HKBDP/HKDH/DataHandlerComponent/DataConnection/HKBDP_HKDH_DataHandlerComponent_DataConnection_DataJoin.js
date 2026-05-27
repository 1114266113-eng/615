$import("HKBDP/HKFrame/Common/CommonLogic/HKBDP_HKFrame_Common_CommonLogic_Form.js");
$import("HKBDP/HKFrame/Common/CommonLogic/HKBDP_HKFrame_Common_CommonLogic_JsonArray.js");
var HKBDP_HKDH_DataHandlerComponent_DataConnection_DataJoin = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：51052
	//创建时间：2018-06-20 10:28:19
	//描述：
	addRow:function(){
		// 在表格的最后新增带数据的行 
		EDITGRID.addRowAfter(
			"grid",
			{dengyu:"="}
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-06-19 19:41:53
	//描述：
	onClickCatalogGrid:function(){
		// 得到当前行选中的数据 
		catalogData = GRID.getCurrentRowData(
			"catalogGrid"
		);
		// 通过参数加载表格的数据 
		GRID.reloadWithData(
			"fieldsGrid",
			catalogData
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-06-19 16:19:05
	//描述：
	onClickGrid:function(grid,rowIndex,e){
		// 得到当前行选中的数据 
		gridData = GRID.getCurrentRowData(
			"fieldsGrid"
		);
		// 得到本页表格中所有的数据 
		targetGridData = GRID.getDatas(
			"grid"
		);
		var flag = false;
		for(var i=0;i<targetGridData.length;i++){
			if(gridData.name_item == targetGridData[i].name_item){
				flag = true;
				break;
			}
		}
		if(!flag){
			// 在表格中插入新行并初始化值 
			GRID.insertRow(
				"grid",
				gridData,
				"LAST"
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"该字段已添加！"
			);
		}

		return;
	}
,
	//作者：51052
	//创建时间：2018-06-19 15:55:33
	//描述：
	onClickTree:function(node,e){
		// 得到结点的所有数据 
		nodeData = TREE.getNodeDatas(
			node
		);
		// 通过参数加载表格的数据 
		GRID.reloadWithData(
			"catalogGrid",
			nodeData
		);

		return;
	}
,
	//作者：commy
	//创建时间：2016-01-25 10:57:31
	//描述：
	onready:function(){
		var params = "";
		var gridAttrs = "";

		// 在子窗口中获取父窗口传入的参数 
		params = DIALOG.getParameter();
		gridAttrs2 = HKBDP_HKFrame_Common_CommonLogic_JsonArray.getAttribute(
			params,
			"fields"
		);
		HKBDP_HKFrame_Common_CommonLogic_Form.setDatasFromJsonArray(
			"form",
			params
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-06-19 16:50:25
	//描述：
	removeRow:function(){
		// 得到当前选中行的行号 
		rowIndex = GRID.getCurrentRowIndex(
			"grid"
		);
		if(rowIndex!=-1){
			// 通过行号删除表格行 
			GRID.removeRow(
				"grid",
				rowIndex
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请先选择一条数据！"
			);
		}

		return;
	}
,
	//作者：commy
	//创建时间：2016-01-22 14:39:49
	//描述：
	save:function(){
		var jsonArr = "";
		var gridArr = "";

		// 验证id为formId的表单的输入是否合法 
		flag = FORM.valid(
			"form"
		);
		if(flag == true){
			jsonArr = HKBDP_HKFrame_Common_CommonLogic_Form.getDatasAsJsonArray(
				"form"
			);
			HKBDP_HKFrame_Common_CommonLogic_JsonArray.addAttribute(
				jsonArr,
				"fields",
				gridArr
			);
			// 关闭对话框，并且在返回父窗口时通过参数retData传递给父窗口参数 
			DIALOG.close(
				jsonArr
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请检查表单！"
			);
		}

		return;
	}
,
	//作者：51052
	//创建时间：2018-06-20 10:36:18
	//描述：
	selectField1:function(){
		// 在子窗口中获取父窗口传入的参数 
		params = DIALOG.getParameter();
		// 打开一个浮动的子窗口,传递JSON 
		DIALOG.show(
			{
				url:"HKBDP/HKDH/DataHandlerComponent/CommonComponent/FieldSelectCommonPage.xhtml",
				window:window,
				width:800,
				height:600,
				iconCls:"\"\"",
				title:"字段选择",
				data:params,
				maximizable:true,
				minimizable:true,
				callBack:function(ret1){
					if(ret1!=""&&ret1!=null){
						// 得到当前活动输入框的行号，如果不存在则返回-1 
						tindex = EDITGRID.getActiveEditorRow(
							"grid"
						);
						
						
						
						EDITGRID.setCellData("grid", tindex, "rescataid1", ret1.rescataid);
						EDITGRID.setCellData("grid", tindex, "rescataname1", ret1.rescataname);
						EDITGRID.setCellData("grid", tindex, "tablename1", ret1.tablename);
						// 设置表单的值（带有表单验证） 
						FORM.setFormValue(
							"broswertWOh",
							ret1.name_item
						);
					}
					//节点 Name[结束] Type[End] External属性为空
				}
			}
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-06-20 10:36:39
	//描述：
	selectField2:function(){
		// 在子窗口中获取父窗口传入的参数 
		params = DIALOG.getParameter();
		// 打开一个浮动的子窗口,传递JSON 
		DIALOG.show(
			{
				url:"HKBDP/HKDH/DataHandlerComponent/CommonComponent/FieldSelectCommonPage.xhtml",
				window:window,
				width:800,
				height:600,
				iconCls:"\"\"",
				title:"字段选择",
				data:params,
				maximizable:true,
				minimizable:true,
				callBack:function(ret1){
					if(ret1!=null&&ret1!=""){
						// 得到当前活动输入框的行号，如果不存在则返回-1 
						tindex = EDITGRID.getActiveEditorRow(
							"grid"
						);
						
						
						
						EDITGRID.setCellData("grid", tindex, "rescataid2", ret1.rescataid);
						EDITGRID.setCellData("grid", tindex, "rescataname2", ret1.rescataname);
						EDITGRID.setCellData("grid", tindex, "tablename2", ret1.tablename);
						// 设置表单的值（带有表单验证） 
						FORM.setFormValue(
							"broswerMZD1",
							ret1.name_item
						);
					}
					//节点 Name[结束] Type[End] External属性为空
				}
			}
		);

		return;
	}
,
}
