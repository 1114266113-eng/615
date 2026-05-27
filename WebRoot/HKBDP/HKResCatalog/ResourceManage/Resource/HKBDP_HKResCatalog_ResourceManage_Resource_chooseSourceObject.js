var HKBDP_HKResCatalog_ResourceManage_Resource_chooseSourceObject = {
	//作者：51052
	//创建时间：2018-09-30 11:42:55
	//描述：
	chooseObjectName:function(){
		// 得到表单的值 
		textValue = FORM.getFormValue(
			"textfieldNXJP"
		);
		// 在当前数据源上模糊查询 
		GRID.blurQuery(
			"sourceTables",
			textValue
		);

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
			{connect_id:pData.connectid,objectType:pData.objectType}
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
	showSelectSourceObjectPage:function(){
		// 得到表单的值 
		connectIdValue = FORM.getFormValue(
			"source_connect_id"
		);
		if(connectIdValue!=null&&connectIdValue!=""){
			// 得到表单的值 
			sourceType = FORM.getFormValue(
				"sourceType"
			);
			// 打开一个浮动的子窗口,传递JSON 
			DIALOG.show(
				{
					url:"HKBDP/HKResCatalog/ResourceManage/Resource/chooseSourceObject.xhtml",
					window:window,
					width:500,
					height:600,
					iconCls:"\"\"",
					title:"源对象选择",
					data:{connectid:connectIdValue,objectType:sourceType},
					maximizable:true,
					minimizable:true,
					callBack:function(ret1){
						if(ret1!=null&&ret1!=""){
							// 设置表单的值（带有表单验证） 
							FORM.setFormValue(
								"source_object_name",
								ret1.code
							);
							if(FORM.getFormValue("source_connect_id")==""){
								return;
							}
							// 得到表单的值 
							source_connect_id = FORM.getFormValue(
								"source_connect_id"
							);
							// 调用sql语句返回List,可匿名调用 
							SERVER.getList$(
								{
									sqlid:"ConnectionMgr.getConnMsgById",
									data:{connect_id:source_connect_id},
									callBack:function(ret1){
										// 调用该构件将传入的Map对象转换成Json 
										json = BASE.convertMapToJson(
											ret1[0]
										);
										// 得到表单的值 
										dbTableId = FORM.getFormValue(
											"source_object_name"
										);
										// 得到表单的值 
										objectType = FORM.getFormValue(
											"sourceType"
										);
										// 新增JSON键值对 
										json = JSONUTIL.put(
											json,
											"objectType",
											objectType
										);
										// 新增JSON键值对 
										json = JSONUTIL.put(
											json,
											"dbTableId",
											dbTableId
										);
										// 调用服务器组件方法 
										SERVER.call(
											{
												component:"com.sunsheen.hearken.common.commondb.CommonDBUtils",
												method:"getDatas",
												data:json,
												callBack:function(ret1,ret2,ret3,ret4,ret5){
													
													var sourceData = BASE.convertMapToJson(ret1[0]).resultInfo;
													//先清空表格
													GRID.removeAllRow("itemsGrid");
													//向表格中填值
													for(var n = 0 ; n < sourceData.length;n++){
														var retRowData = BASE.convertMapToJson(sourceData[n]);
														//console.log(retRowData) 
														var name_items = retRowData['name_item'].toLowerCase();
														var length="0";
														if(retRowData['datatype'].toLowerCase()=="date"){
															length = "0";
														}else{
															length = retRowData['length']+"";
														}
														//----------18-10-19 处理number类型的精度问题
														if(retRowData['datatype'].toLowerCase()=="number"||retRowData['datatype'].toLowerCase()=="decimal"){
															if(retRowData['columnPrecision']==0){//若该number的Precision为0 ，说明没有精度，即不设置长度和精度
																length = "";
																retRowData['columnScale'] = "";
															}else{
																if(retRowData['columnScale']==0){
																	retRowData['columnScale']="";
																}
																length = retRowData['columnPrecision']+"";
															}
														}
														//若遇到int 和 integer，直接转换为number
														if(retRowData['datatype'].toLowerCase()=="int"||retRowData['datatype'].toLowerCase()=="integer"){
															retRowData['datatype'] = "number";
														}
														//若长度遇到.，则直接去掉点
														if(length.indexOf(".")>0){
															//length = length.substring(length.indexOf(".")-1,length.length());
															length = length.substring(0,length.indexOf("."));
														}
														var datatype = retRowData['datatype'].toLowerCase();
														var name_cn = retRowData['remarks'];
														var columnScale = retRowData['columnScale'];
														//-----------------------------------
														var gridDatas = {name_item:name_items,name:name_cn,name_en:name_items,length:length,datatype:datatype,columnScale:columnScale};
														
														GRID.insertRow("itemsGrid",gridDatas,"LAST");	
													}
												}
											}
										);
									}
								}
							);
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
