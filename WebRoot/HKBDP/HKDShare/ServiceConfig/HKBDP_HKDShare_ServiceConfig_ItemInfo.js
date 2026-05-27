var HKBDP_HKDShare_ServiceConfig_ItemInfo = {
	//作者：Administrator
	//创建时间：2017-01-09 15:53:28
	//描述：
	addItem:function(){
		// 得到表单的值 
		service_id = FORM.getFormValue(
			"service_id"
		);
		// 得到表单的值 
		apply_type = FORM.getFormValue(
			"apply_type"
		);
		if(apply_type!=null && apply_type!=""){
			// 在表格的最前新增带数据的行 
			EDITGRID.addRowBefore(
				"EditGridItem",
				{datatype:apply_type}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请先选择服务类型！"
			);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2017-01-13 11:35:17
	//描述：
	chooseHandle:function(){
		// 打开一个浮动的子窗口 
		DIALOG.show(
			{
				url:"WebService/ServiceConfig/Useage.xhtml",
				window:"window",
				width:1000,
				height:800,
				title:"\"\"",
				callBack:function(ret){
					// 得到当前活动输入框的行号，如果不存在则返回-1 
					rowIndex = EDITGRID.getActiveEditorRow(
						"EditGridItem"
					);
					// 对表格指定的行设置数据 
					EDITGRID.setRowData(
						"EditGridItem",
						rowIndex,
						{handleway:ret[0].id,handlewayname:ret[0].text,item_detail_id:ret[0].id}
					);
				}
			}
		);

		return;
	}
,
	//作者：小小四代目
	//创建时间：2017-02-15 17:37:30
	//描述：
	chooseItem:function(){
		// 得到表单的值 
		data = FORM.getFormValue(
			"data_itemShow"
		);
		// 得到当前选中行的行号 
		index = GRID.getCurrentRowIndex(
			"EditGridItem"
		);
		// 对表格指定的行设置数据 
		EDITGRID.setCellData(
			"EditGridItem",
			index,
			"data_item",
			data
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2017-01-06 16:47:25
	//描述：
	delShareItem:function(){
		// 得到当前选中行（多行）的数据 
		Data = GRID.getCurrentRowsData(
			"EditGridItem"
		);
		if(Data.length>0){
			var id;
			var id1=null;
			if(Data.length==1){
				id="'"+Data[0].service_item_id+"'";
			}
			else{
			for( var i=0;i<Data.length;i++){
				id1="'"+Data[i].service_item_id+"',"+id1;
			}
			id=id1.substring(0,id1.length-5);
			}
			// 调用服务器组件方法 
			SERVER.call(
				{
					component:"com.sunsheen.hkbdp.hkdshare.serviceconfig.service.DelRes",
					method:"DelItem",
					data:[id],
					callBack:function(ret){
						if(ret.get("retcode")==1){
							// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
							MSG.tip(
								ret.get("retmsg")
							);
							// 得到表单的值 
							service_id = FORM.getFormValue(
								"service_id"
							);
							// 重新加载表格的数据,重新指定url 
							GRID.reload(
								"EditGridItem",
								"./data/GridData.svt?sqlid=Item.shareServiceItemSelect",
								{id:service_id}
							);
						}else{
							// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
							MSG.tip(
								ret.get("retmsg")
							);
						}
					}
				}
			);
		}else{
			// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
			MSG.tip(
				"请选择要删除的数据"
			);
		}

		return;
	}
,
	//作者：wugz
	//创建时间：2014-08-03 16:54:01
	//描述：
	onDlgExit:function(){
		// 关闭对话框 
		DIALOG.close();

		return;
	}
,
	//作者：wugz
	//创建时间：2014-08-03 16:53:29
	//描述：
	onDlgOk:function(){
		var rows = [];

		// 得到当前行选中的数据 
		rowData = GRID.getCurrentRowData(
			"GridHandle"
		);
		rowData["id"] = rowData["item_handle_id"];
		rowData["text"] = rowData["useway"];
		rows[0] = rowData;
		// 关闭对话框，并且在返回父窗口时通过参数retData传递给父窗口参数 
		DIALOG.close(
			rows
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2017-01-06 14:31:59
	//描述：
	onSure:function(){
		// 得到当前选中行（多行）的数据 
		Data = GRID.getCurrentRowsData(
			"GridItem"
		);
		if(Data.length > 0){
			var data={};
			data.service_id=param.service_id;
			//for(var i=0;i<Data.length;i++){
				//data.id=Data[i].comrescatalogid;
			//}
			// 调用服务器组件方法 
			SERVER.call(
				{
					component:"com.sunsheen.hkbdp.hkdshare.serviceconfig.service.SaveDetail",
					method:"insertItem",
					data:[{data:Data},param.service_id],
					callBack:function(ret){
						if(ret.get("retcode")==1){
							// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
							MSG.tip(
								ret.get("retmsg")
							);
							// 关闭对话框 
							DIALOG.close();
						}else{
							// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
							MSG.tip(
								ret.get("retmsg")
							);
						}
					}
				}
			);
		}else{
			// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
			MSG.tip(
				"请选择数据"
			);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2017-01-06 10:52:41
	//描述：
	onready:function(){
		// 在子窗口中获取父窗口传入的参数 
		param = DIALOG.getParameter();
		// 通过参数加载表格的数据 
		GRID.reloadWithData(
			"GridItem",
			param
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2017-02-10 16:26:58
	//描述：
	reloadItem:function(){
		// 得到表单的值 
		service_id = FORM.getFormValue(
			"service_id"
		);
		// 调用sql语句返回Map 
		SERVER.getList(
			{
				sqlid:"DataTree.queryResByAut2",
				data:{id:service_id},
				callBack:function(ret1){
					var len;
					var rescata1="";
					var rescata2="";
					var json="";
					var rescatalen1="";
					var rescatalen2="";
					len=ret1.length;
					var type1=0;
					var type2=0;
					
					for(var i=0;i<ret1.length;i++){
						var map=ret1[i];
						json=BASE.convertMapToJson(map);
						if(json.type==2){
						rescatalen2=rescatalen2+"'"+json.rescatalogid+"',";
						type2++;
						}
						else{
						//paramArray[i] = json.rescatalogid;
						rescatalen1=rescatalen1+"'"+json.rescatalogid+"',";
						type1++;
						}
					}
					rescata1=rescatalen1.substring(0,rescatalen1.length-1);
					rescata2=rescatalen2.substring(0,rescatalen2.length-1);
					//rescata1=rescatalen1.substring(1,rescatalen1.length-1);
					//rescata1 = rescata1+"";
					
					//var paramJson = {rescatacode:rescata1,length:len}
					if(type2>0&&type1==0){
						// 清空原combo的数据，重新加载url，重载下拉列表数据 
						COMBO.reload(
							"data_itemShow",
							"./data/ComboData.svt?sqlid=DataCheck.SameItem2",
							{rescatacode:rescata2,length:len}
						);
					}else if(type2>0&&type1>0){
						// 清空原combo的数据，重新加载url，重载下拉列表数据 
						COMBO.reload(
							"data_itemShow",
							"./data/ComboData.svt?sqlid=DataCheck.SameAllItem",
							{rescatacode:rescata1,length:len,rescatacode2:rescata2}
						);
					}else{
						// 清空原combo的数据，重新加载url，重载下拉列表数据 
						COMBO.reload(
							"data_itemShow",
							"./data/ComboData.svt?component=com.sunsheen.hearken.common.commondb.reloadCombo.C_com_pageDataListServ",
							{rescatacode:rescata1,length:len,type:"getShareDataItemList"}
						);
					}
				}
			}
		);

		return;
	}
,
	//作者：小小四代目
	//创建时间：2017-01-19 10:58:44
	//描述：
	resetSelect:function(){
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"dataitemcode",
			""
		);
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"dataitemname",
			""
		);

		return;
	}
,
	//作者：小小四代目
	//创建时间：2017-01-19 10:58:16
	//描述：
	selectGrid:function(){
		// 得到表单的值 
		dataitemcode = FORM.getFormValue(
			"dataitemcode"
		);
		// 得到表单的值 
		dataitemname = FORM.getFormValue(
			"dataitemname"
		);
		// 通过参数加载表格的数据 
		GRID.reloadWithData(
			"GridItem",
			{dataitemcode:dataitemcode,dataitemname:dataitemname}
		);

		return;
	}
,
}
