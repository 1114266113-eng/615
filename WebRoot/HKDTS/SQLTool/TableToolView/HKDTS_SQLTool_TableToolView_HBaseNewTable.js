var HKDTS_SQLTool_TableToolView_HBaseNewTable = {
	//作者：51052
	//创建时间：2018-05-26 14:48:26
	//描述：
	addRow:function(){
		// 在表格的最后新增空行 
		EDITGRID.addRowAfter(
			"HBaseTableGrid",
			null
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-05-26 14:54:28
	//描述：
	createTable:function(){
		// 根据传入的表单名，取得该表单所有的值 
		formData = FORM.getFormDataMapping(
			"HBaseTableForm"
		);
		// 得到本页表格中所有的数据 
		gridData = GRID.getDatas(
			"HBaseTableGrid"
		);
		//检查输入项是否合法
		// 调用服务器组件方法 
		SERVER.call(
			{
				component:"com.sunsheen.jfids.bigdata.hkdts.tabletool.TableToolCall",
				method:"createTable",
				data:[{dbType:"hbase",tableName:formData.tableName,familys:gridData}],
				callBack:function(ret){
					if(ret.get("retcode")=="200"){
						// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
						MSG.tip(
							ret.get("retmsg")
						);
						// 关闭对话框 
						DIALOG.close();
					}else{
						// 调用该构件弹出警告信息提示框 
						MSG.alert(
							ret.get("retmsg")
						);
					}
				}
			}
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-05-26 14:49:41
	//描述：
	delRow:function(){
		// 得到当前行选中的数据 
		gridData = GRID.getCurrentRowData(
			"HBaseTableGrid"
		);
		if(gridData){
			// 调用该构件弹出确认信息提示框 
			MSG.confirm(
				"确定删除该条信息？",
				function(flag){
					if(flag == "yes"){
						// 在表格当前选中行进行删除，不保留modify的信息 
						EDITGRID.removeRow(
							"HBaseTableGrid"
						);
					}
					//节点 Name[结束] Type[End] External属性为空
				}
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
}
