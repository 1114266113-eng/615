var HKBDP_HKDI_StructureDataIn_structureDIConfigPage_chooseTargetFields = {
	//作者：51052
	//创建时间：2018-10-29 10:23:47
	//描述：
	initGrid:function(){
		// 在子窗口中获取父窗口传入的参数 
		paramDatas = DIALOG.getParameter();
		//debugger;
		//var gridDatasArray = new Array();
		//var paramsDatasJson = BASE.convertMapToJson(paramDatas);
		for(var i = 0;i<paramDatas.length;i++){
			var uid = STRINGUTIL.uuid("32","16");
			var gridJson = {}
			gridJson=JSONUTIL.put(gridJson,"in_config_fieldmapping_id",uid);
			gridJson=JSONUTIL.put(gridJson,"target_field",paramDatas[i].get("target_field"));
			gridJson=JSONUTIL.put(gridJson,"target_field_name",paramDatas[i].get("target_field_name"));
			gridJson=JSONUTIL.put(gridJson,"target_field_length",paramDatas[i].get("target_field_length"));
			gridJson=JSONUTIL.put(gridJson,"target_field_type",paramDatas[i].get("target_field_type"));
			
			GRID.insertRow("targetFields",gridJson,"LAST");
			//gridJson.put("in_config_fieldmapping_id",uid);
			//gridDatasArray.push(gridJson);
		}

		return;
	}
,
	//作者：51052
	//创建时间：2018-10-29 19:50:23
	//描述：
	saveChoose:function(){
		// 得到当前选中行（多行）的数据 
		fieldsDatas = GRID.getCurrentRowsData(
			"targetFields"
		);
		if(fieldsDatas!=null&&fieldsDatas!=""){
			// 关闭对话框，并且在返回父窗口时通过参数retData传递给父窗口参数 
			DIALOG.close(
				fieldsDatas
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"没有选择数据！"
			);
		}

		return;
	}
,
}
