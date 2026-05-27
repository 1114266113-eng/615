$import("HKBDP/HKDH/DataHandlerComponent/HKBDP_HKDH_DataHandlerComponent_Common.js");
$import("HKBDP/HKFrame/Common/CommonLogic/HKBDP_HKFrame_Common_CommonLogic_Grid.js");
$import("HKBDP/HKFrame/Common/CommonLogic/HKBDP_HKFrame_Common_CommonLogic_JsonArray.js");
var HKBDP_HKDH_DataHandlerComponent_TableOutputComp_DIDataOutComponent = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：51052
	//创建时间：2018-06-20 10:28:19
	//描述：
	addFieldMapping:function(){
		// 在表格的最后新增带数据的行 
		EDITGRID.addRowAfter(
			"fieldMappingGrid",
			{}
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-06-20 15:07:38
	//描述：
	addTargetRes:function(){
		// 打开一个浮动的子窗口,传递JSON 
		DIALOG.show(
			{
				url:"HKBDP/HKDH/DataHandlerComponent/CommonComponent/RescataSelectCommonPage.xhtml",
				window:window,
				width:1200,
				height:800,
				iconCls:"\"\"",
				title:"目标资源目录选择",
				data:{},
				maximizable:true,
				minimizable:true,
				callBack:function(ret1){
					//判断是否有重复的资源目录，若有的话就不加载到表格中
					
					var targetResDatas = GRID.getDatas("grid");//获取当前已选资源目录
					var newTargetResDatas = ret1;//新选择的资源目录
					var sameDatas = {};
					var k = 0;
					//对比，若存在新的则新增一行，存在相同的则记录下来
					if(targetResDatas.length == 0){
						for(var l = 0;l<newTargetResDatas.length;l++){
							GRID.insertRow("grid",newTargetResDatas[l],"LAST");
						}
					}else{
						for(var j = 0;j<newTargetResDatas.length;j++){
							for(var jj = 0;jj<targetResDatas.length;jj++){
								if(newTargetResDatas[j].comrescatalogid==targetResDatas[jj].comrescatalogid){
									sameDatas[k] = newTargetResDatas[j];
								}else{
									GRID.insertRow("grid",newTargetResDatas[j],"LAST");
								}
							}
						}
					}
				}
			}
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
		gridAttrs = HKBDP_HKFrame_Common_CommonLogic_JsonArray.getAttribute(
			params,
			"fields0"
		);
		HKBDP_HKFrame_Common_CommonLogic_Grid.setDatasFromJsonArray(
			"grid",
			gridAttrs
		);
		gridAttrs1 = HKBDP_HKFrame_Common_CommonLogic_JsonArray.getAttribute(
			params,
			"fields1"
		);
		HKBDP_HKFrame_Common_CommonLogic_Grid.setDatasFromJsonArray(
			"fieldMappingGrid",
			gridAttrs1
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-06-20 15:21:35
	//描述：
	removeFieldMapping:function(){
		// 得到当前选中行的行号 
		rowIndex = GRID.getCurrentRowIndex(
			"fieldMappingGrid"
		);
		if(rowIndex!=-1){
			// 通过行号删除表格行 
			GRID.removeRow(
				"fieldMappingGrid",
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
	//作者：51052
	//创建时间：2018-06-20 15:21:35
	//描述：
	removeTargetRes:function(){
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

		HKBDP_HKDH_DataHandlerComponent_Common.CommonSave_Grids(
			"grid,fieldMappingGrid"
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-06-20 10:36:39
	//描述：
	selectSourceField:function(){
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
							"fieldMappingGrid"
						);
						
						
						
						EDITGRID.setCellData("fieldMappingGrid", tindex, "sourceRescataid", ret1.rescataid);
						EDITGRID.setCellData("fieldMappingGrid", tindex, "sourceRescataname", ret1.rescataname);
						EDITGRID.setCellData("fieldMappingGrid", tindex, "sourceFieldType", ret1.datatype);
						EDITGRID.setCellData("fieldMappingGrid", tindex, "sourceFieldLength", ret1.length);
						EDITGRID.setCellData("fieldMappingGrid", tindex, "sourceFieldName", ret1.name);
						EDITGRID.setCellData("fieldMappingGrid", tindex, "sourceTableName", ret1.tablename);
						// 设置表单的值（带有表单验证） 
						FORM.setFormValue(
							"broswer1slz",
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
	selectTargetField:function(){
		// 得到本页表格中所有的数据 
		gridData = GRID.getDatas(
			"grid"
		);
		// 打开一个浮动的子窗口,传递JSON 
		DIALOG.show(
			{
				url:"HKBDP/HKDH/DataHandlerComponent/CommonComponent/TargetFieldSelectCommonPage.xhtml",
				window:window,
				width:800,
				height:600,
				iconCls:"\"\"",
				title:"字段选择",
				data:gridData,
				maximizable:true,
				minimizable:true,
				callBack:function(ret1){
					if(ret1!=null&&ret1!=""){
						// 得到当前活动输入框的行号，如果不存在则返回-1 
						tindex = EDITGRID.getActiveEditorRow(
							"fieldMappingGrid"
						);
						EDITGRID.setCellData("fieldMappingGrid", tindex, "targetRescataid", ret1.rescataid);
						EDITGRID.setCellData("fieldMappingGrid", tindex, "targetRescataname", ret1.rescataname);
						EDITGRID.setCellData("fieldMappingGrid", tindex, "targetFieldType", ret1.datatype);
						EDITGRID.setCellData("fieldMappingGrid", tindex, "targetFieldLength", ret1.length);
						EDITGRID.setCellData("fieldMappingGrid", tindex, "targetFieldName", ret1.name);
						EDITGRID.setCellData("fieldMappingGrid", tindex, "targetTableName", ret1.tablename);
						// 设置表单的值（带有表单验证） 
						FORM.setFormValue(
							"broswerijlq",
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
