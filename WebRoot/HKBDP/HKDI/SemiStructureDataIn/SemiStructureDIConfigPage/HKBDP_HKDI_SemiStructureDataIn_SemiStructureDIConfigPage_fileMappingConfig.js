var HKBDP_HKDI_SemiStructureDataIn_SemiStructureDIConfigPage_fileMappingConfig = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：Administrator
	//创建时间：2017-06-14 11:19:43
	//描述：
	clickconfirm:function(){
		var arr = "";
		var jso = "";
		var boo = "";

		// 验证id为formId的表单的输入是否合法 
		boo = FORM.valid(
			"form"
		);
		if(boo){
			// 根据传入的表单名，取得该表单所有的值 
			jso = FORM.getFormDataMapping(
				"form"
			);
			// 返回可编辑表格中当前被修改行的所有数据 
			arr = EDITGRID.getModifiedRowData(
				"EditGriditem"
			);
			//console.log(arr);
			
			var a=0;
			var retArr=new Array();
			for(var i=0;i<arr.length;i++){
				if((arr[i].data.field!=null&&arr[i].data.field!="")||(arr[i].data.expression!=null&&arr[i].data.expression!="")||(arr[i].data.location!=null&&arr[i].data.location!="")){
						var retJso={};
						retJso.fieldmapping_id=arr[i].data.fieldmapping_id;
						retJso.db_config_id=arr[i].data.db_config_id;
						retJso.source_field=arr[i].data.name_item;
						retJso.source_field_type=arr[i].data.datatype;
						if(arr[i].data.field){
							retJso.target_field=arr[i].data.field;
						}
						if(arr[i].data.expression){
							retJso.expression=arr[i].data.expression;
						}
						if(arr[i].data.location){
							retJso.location=arr[i].data.location;
						}
						retArr.push(retJso);
						a++;
					}
				}
				retArr.push({formData:jso});
			//console.log(retArr);
			if(a!=0){
				// 关闭对话框，并且在返回父窗口时通过参数retData传递给父窗口参数 
				DIALOG.close(
					retArr
				);
			}else{
				// 调用该构件弹出警告信息提示框 
				MSG.alert(
					"字段映射配置不能全为空！"
				);
			}
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请正确填写表单信息！"
			);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2017-06-14 11:19:43
	//描述：
	clickconfirmxml:function(){
		var arr = "";

		// 返回可编辑表格中当前被修改行的所有数据 
		arr = EDITGRID.getModifiedRowData(
			"EditGriditem"
		);
		//console.log(arr);
		var a=0;
		var retArr=new Array();
		for(var i=0;i<arr.length;i++){
			if(arr[i].data.field&&arr[i].data.field!=""){
					var retJso={};
					retJso.fieldmapping_id=arr[i].data.fieldmapping_id;
					retJso.ss_config_id=arr[i].data.ss_config_id;
					retJso.source_field=arr[i].data.name_item;
					retJso.target_field=arr[i].data.field;
					retJso.source_field_type=arr[i].data.source_field_type;
					retJso.location=arr[i].data.location;
					retArr.push(retJso);
					a++;
				}
			}
		//console.log(retArr);
		if(a!=0){
			// 关闭对话框，并且在返回父窗口时通过参数retData传递给父窗口参数 
			DIALOG.close(
				retArr
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"字段映射配置不能全为空！"
			);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2017-06-14 11:44:07
	//描述：
	onready:function(){
		// 在子窗口中获取父窗口传入的参数 
		jso = DIALOG.getParameter();
		
		for(var j in jso){
		//console.log(j.mappingid);
			EDITGRID.addRow("EditGriditem","after",jso[j]);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2017-06-14 15:16:57
	//描述：
	refresh:function(){
		// 刷新当前框架 
		TOPBAR.refresh();

		return;
	}
,
}
