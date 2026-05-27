var HKBDP_HKDH_DataHandler_DHManage = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：l
	//创建时间：2016-06-23 14:52:02
	//描述：
	setTime:function(){
		// 得到当前行选中的数据 
		data = GRID.getCurrentRowData(
			"GridZcxy"
		);
		//console.info(data);
		if(data&&data.tstate=="00"){
			// 打开一个浮动的子窗口,传递JSON 
			DIALOG.show(
				{
					url:"HKBDP/HKDH/DataHandler/SchTask/addJobInfo.xhtml?type=handler",
					window:window,
					width:800,
					height:400,
					iconCls:"app_application_key_png",
					title:"数据处理调度任务",
					data:data,
					maximizable:true,
					minimizable:true,
					callBack:function(ret1){
						// 重新加载表格的数据 
						GRID.reload(
							"GridZcxy"
						);
					}
				}
			);
		}else if(data&&(data.tstate=="01"||data.tstate=="02")){
			// 打开一个浮动的子窗口,传递JSON 
			DIALOG.show(
				{
					url:"HKBDP/HKDH/DataHandler/SchTask/updateJobInfo.xhtml?type=handler",
					window:window,
					width:800,
					height:400,
					iconCls:"app_application_key_png",
					title:"数据处理调度任务配置",
					data:data,
					maximizable:true,
					minimizable:true,
					callBack:function(ret1){
						// 重新加载表格的数据 
						GRID.reload(
							"GridZcxy"
						);
					}
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请先选择流程！"
			);
		}

		return;
	}
,
}
