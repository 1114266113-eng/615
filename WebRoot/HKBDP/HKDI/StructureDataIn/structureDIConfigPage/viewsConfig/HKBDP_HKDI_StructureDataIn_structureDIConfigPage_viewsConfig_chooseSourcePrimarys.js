var HKBDP_HKDI_StructureDataIn_structureDIConfigPage_viewsConfig_chooseSourcePrimarys = {
	//作者：51052
	//创建时间：2018-09-30 11:39:17
	//描述：
	onready:function(){
		// 在子窗口中获取父窗口传入的参数 
		pData = DIALOG.getParameter();
		//var allFields = {};
		//Object.assign(allFields,pData.allFields);
		var allFields = pData.allFields;
		var selectedFields = pData.selectedFields;
		//处理字段
		if(selectedFields != ""){
			//处理已经选择了的
			var selectedArray = new Array();
			if(selectedFields.indexOf(",")>-1){
				selectedArray = selectedFields.split(",");
			}else{
				selectedArray.push(selectedFields);
			}
			
			//for(var j = 0;j<selectedArray.length;j++){
			//	allFields[selectedArray[j]].isSelected = true;
			//}
			
		}
		var selectedArrays = new Array();
		var index = 0;
		for(var key in allFields){
			var rowData = {source_field:allFields[key].source_field.toUpperCase(),source_field_length:allFields[key].source_field_length,source_field_type:allFields[key].source_field_type,source_field_name:allFields[key].source_field_name};
			//if(allFields[key].isSelected){
			if($.inArray(allFields[key].source_field.toUpperCase(),selectedArray)>-1){
			//if(selectedArray.indexOf(allFields[key].source_field)>-1){
				selectedArrays.push(index);
			}
			GRID.insertRow("sourceFields",rowData,"LAST");
			index++;
		}
		//设置选择的数据
		if(selectedArrays.length != 0){
			GRID.selectRows("sourceFields",selectedArrays);
		}

		return;
	}
,
	//作者：51052
	//创建时间：2018-11-02 11:04:34
	//描述：
	saveSourcePrimarys:function(){
		// 得到当前选中行（多行）的数据 
		pDatas = GRID.getCurrentRowsData(
			"sourceFields"
		);
		if(pDatas!=null&&pDatas!=""){
			var results = "";
			for(var i=0;i<pDatas.length;i++){
				results+=pDatas[i].source_field+",";
			}
			results=results.substring(0,results.length-1);
			// 关闭对话框，并且在返回父窗口时通过参数retData传递给父窗口参数 
			DIALOG.close(
				results
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择数据！"
			);
		}

		return;
	}
,
}
