var HKBDP_HKDShare_ServiceConfig_DataTree = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：Administrator
	//创建时间：2017-01-06 14:31:59
	//描述：
	onSure:function(){
		// 得到当前选中行（多行）的数据 
		Data = GRID.getCurrentRowsData(
			"GridTree"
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
					method:"insertDetail",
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
		// 重新加载表格的数据,重新指定url 
		GRID.reload(
			"GridTree",
			"./data/GridData.svt?sqlid=DataTree.queryResByType",
			{id:param.type_id,service_id:param.service_id}
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2017-01-06 14:28:33
	//描述：
	refresh:function(){
		// 刷新当前框架 
		TOPBAR.refresh();

		return;
	}
,
}
