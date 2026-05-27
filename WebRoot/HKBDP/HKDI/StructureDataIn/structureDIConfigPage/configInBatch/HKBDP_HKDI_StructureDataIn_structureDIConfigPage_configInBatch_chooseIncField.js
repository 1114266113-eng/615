var HKBDP_HKDI_StructureDataIn_structureDIConfigPage_configInBatch_chooseIncField = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：51052
	//创建时间：2018-09-30 11:39:17
	//描述：
	onready:function(){
		// 在子窗口中获取父窗口传入的参数 
		pData = DIALOG.getParameter();
		//根据源表获取时间类型字段
		var url = "./data/ComboData.svt?component=com.sunsheen.hearken.common.commondb.reloadCombo.C_com_pageDataListServ";
		
		$.ajax({
		    type: "POST",
		    url: url,
		    //contentType: 'application/json',
		    data:{
		    	type:"getFieldsList",
		    	dbTableId : pData.source_table_name,
		    	connect_id : pData.connect_id
		    },
		    dataType: "text",
		    success: function(data, textStatus, jqXHR) {
		    	if(data==null||data==""||data=="[]"){
		    		//MSG.alert("没有查询到对应的时间类型字段！");
		    		var retNulldata = {flag:"0"};
		    		DIALOG.close(retNulldata);
		    	}
		        var obj = JSON.parse(data);
		        initGridData(obj);
		        
		    }
		});
		function initGridData(datas){
			for(var i = 0;i<datas.length;i++){
				var gridJson = {}
				gridJson=JSONUTIL.put(gridJson,"code",datas[i].code);
				gridJson=JSONUTIL.put(gridJson,"text",datas[i].text);
			
				GRID.insertRow("sourceFields",gridJson,"LAST");
			}
		}

		return;
	}
,
	//作者：51052
	//创建时间：2018-09-30 14:17:19
	//描述：
	rowDoubleClick:function(grid,rowIndex,e){
		// 得到当前行选中的数据 
		rowData = GRID.getCurrentRowData(
			"sourceFields"
		);
		// 关闭对话框，并且在返回父窗口时通过参数retData传递给父窗口参数 
		DIALOG.close(
			rowData
		);

		return;
	}
,
}
