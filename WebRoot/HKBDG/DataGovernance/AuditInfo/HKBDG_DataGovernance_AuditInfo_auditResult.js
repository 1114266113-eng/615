var HKBDG_DataGovernance_AuditInfo_auditResult = {
	//作者：14902
	//创建时间：2018-10-10 10:32:10
	//描述：
	deleteAuditInfo:function(){
		// 得到当前选中行（多行）的数据 
		results = GRID.getCurrentRowsData(
			"auditInfoList"
		);
		if(results.length > 0){
			var audit_info_id = results[0]['audit_info_id']
			function callback() {
				GRID.reload('auditInfoList');
			}
			
			$.ajax({
			    type: "GET",
			    url: "./api/rest/audit/info/change",
			    cache: false,  //禁用缓存
			    data: {auditInfoId: audit_info_id},  //传入组装的参数
			    dataType: "json",
			    success: function (result) {
			        MSG.tip("删除成功");
			        callback();
			    },
			    error: function (error) {
			    	MSG.error("删除失败");
			    }
			});
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择一条记录"
			);
		}

		return;
	}
,
	//作者：14902
	//创建时间：2018-10-10 10:42:48
	//描述：
	refresh:function(){
		location.reload()

		return;
	}
,
	//作者：14902
	//创建时间：2018-10-29 11:34:54
	//描述：
	showAuditInfo:function(){
		// 得到当前选中行（多行）的数据 
		results = GRID.getCurrentRowsData(
			"auditInfoList"
		);
		// 打开一个浮动的子窗口,传递JSON 
		DIALOG.show(
			{
				url:"HKBDG/DataGovernance/AuditInfo/auditGraphical.xhtml",
				window:window,
				width:800,
				height:600,
				iconCls:"no",
				title:"异常记录数概览",
				data:results[0],
				maximizable:true,
				minimizable:true
			}
		);

		return;
	}
,
	//作者：14902
	//创建时间：2018-09-20 11:26:46
	//描述：
	showDiff:function(){
		// 得到当前选中行（多行）的数据 
		results = GRID.getCurrentRowsData(
			"auditInfoList"
		);
		var audit_state = results[0]["audit_state"]
		
		if (audit_state !== "成功") {
			MSG.error(audit_state)
			return
		}
		if(results.length > 0){
			var audit_info_id = results[0]['audit_info_id']
			function callback(columns) {
				DIALOG.show(
					{
						url: "HKBDG/DataGovernance/AuditInfo/diffTable.xhtml",
						window: window,
						width: 1024,
						height: 800,
						iconCls: "feafea",
						title: "差异记录",
						data: { audit_info_id: audit_info_id,
						columns: columns },
						maximizable: true,
						minimizable: false,
						callBack: function (ret1) {
							//节点 Name[自定义] Type[Custom] External属性为空
							//节点 Name[结束] Type[End] External属性为空
						}
					}
				);
			}
			
			$.ajax({
			    type: "GET",
			    url: "./api/rest/audit/info/diff/columns",
			    cache: false,  //禁用缓存
			    data: {auditInfoId: audit_info_id},  //传入组装的参数
			    dataType: "json",
			    success: function (result) {
			        if (result["columns"] != null) {
			        	callback(result["columns"])
			        } else {
			        	MSG.tip("没有差异记录")
			        }
			    }
			});
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择一条记录"
			);
		}

		return;
	}
,
}
