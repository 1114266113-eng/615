var HKBDP_HKDShare_ServiceConfig_Througth = {
	//作者：Administrator
	//创建时间：2016-12-20 09:22:10
	//描述：
	addData:function(){
		// 打开一个浮动的子窗口,传递JSON 
		DIALOG.show(
			{
				url:"WebService/ServiceConfig/ManaShare/catalogtype.xhtml",
				window:window,
				width:900,
				height:700,
				iconCls:"app_application_form_edit_png",
				title:"选择资料集",
				data:{},
				maximizable:true,
				minimizable:true,
				callBack:function(ret1){
				}
			}
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-12-20 09:22:10
	//描述：
	chooseData:function(){
		// 打开一个浮动的子窗口,传递JSON 
		DIALOG.show(
			{
				url:"WebService/ServiceConfig/ManaShare/chooseData.xhtml",
				window:window,
				width:700,
				height:500,
				iconCls:"app_application_form_edit_png",
				title:"数据源",
				data:{},
				maximizable:true,
				minimizable:true,
				callBack:function(ret1){
				}
			}
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-12-20 09:20:48
	//描述：
	close:function(){
		// 关闭对话框 
		DIALOG.close();

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-12-24 16:34:40
	//描述：
	onready:function(){
		// 重新加载表格的数据 
		GRID.reload(
			"GridttKx"
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-12-20 09:22:10
	//描述：
	openData:function(){
		// 在子窗口中获取父窗口传入的参数 
		param = DIALOG.getParameter();
		// 新增JSON键值对 
		param = JSONUTIL.put(
			param,
			"mode",
			"insert"
		);
		// 打开一个浮动的子窗口,传递JSON 
		DIALOG.show(
			{
				url:"WebService/ServiceConfig/ManaShare/DataManage.xhtml",
				window:window,
				width:1000,
				height:800,
				iconCls:"app_application_form_edit_png",
				title:"数据源",
				data:param,
				maximizable:true,
				minimizable:true,
				callBack:function(ret){
					// 清空原combo的数据，重新加载url，重载下拉列表数据 
					COMBO.reload(
						"service_catalog_id",
						"./data/ComboData.svt?sqlid=WebServiceInfo.selectResInId",
						{id:ret}
					);
				}
			}
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-12-20 09:22:10
	//描述：
	openItem:function(){
		// 打开一个浮动的子窗口,传递JSON 
		DIALOG.show(
			{
				url:"MeteoManage/WebService/ServiceConfig/ManaShare/chooseItem.xhtml",
				window:window,
				width:1000,
				height:800,
				iconCls:"app_application_form_edit_png",
				title:"参数",
				data:{},
				maximizable:true,
				minimizable:true,
				callBack:function(ret1){
				}
			}
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-12-20 09:22:10
	//描述：
	showData:function(){
		// 得到当前行选中的数据 
		gridData = GRID.getCurrentRowData(
			"GridGK0l"
		);
		if(gridData){
			// 打开一个浮动的子窗口,传递JSON 
			DIALOG.show(
				{
					url:"WebService/ServiceConfig/ManaShare/DataDetail.xhtml",
					window:window,
					width:1000,
					height:800,
					iconCls:"app_application_form_edit_png",
					title:"数据源",
					data:gridData,
					maximizable:true,
					minimizable:true,
					callBack:function(ret1){
					}
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择一条数据源！"
			);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-12-20 09:22:10
	//描述：
	showManage:function(){
		// 打开一个浮动的子窗口,传递JSON 
		DIALOG.show(
			{
				url:"MeteoManage/WebService/ServiceConfig/ManaShare/AddService.xhtml",
				window:window,
				width:1000,
				height:800,
				iconCls:"app_application_form_edit_png",
				title:"服务接口配置",
				data:{},
				maximizable:true,
				minimizable:true,
				callBack:function(ret1){
				}
			}
		);

		return;
	}
,
}
