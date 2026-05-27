$import("HKBDP/HKFrame/Common/CommonLogic/HKBDP_HKFrame_Common_CommonLogic_Form.js");
$import("HKBDP/HKDH/DataHandlerComponent/HKBDP_HKDH_DataHandlerComponent_Common.js");
$import("HKBDP/HKFrame/Common/CommonLogic/HKBDP_HKFrame_Common_CommonLogic_Grid.js");
var HKBDP_HKDH_DataHandlerComponent_Common = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：jcq-pc
	//创建时间：2016-01-22 17:15:09
	//描述：
	CommonRead_FormAndGrid:function(){
		HKBDP_HKDH_DataHandlerComponent_Common.FormAndGridLoad(
			"grid",
			"form"
		);

		return;
	}
,
	//作者：jcq-pc
	//创建时间：2016-02-19 17:07:28
	//描述：
	CommonReady_Form:function(){
		HKBDP_HKDH_DataHandlerComponent_Common.FormLoad(
			"form"
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-02-21 14:35:42
	//描述：
	CommonReady_Grid:function(){
		HKBDP_HKDH_DataHandlerComponent_Common.GridLoad(
			"grid"
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-02-21 15:39:34
	//描述：
	CommonSave_FormAndGrid:function(){
		// 验证id为formId的表单的输入是否合法 
		data = FORM.valid(
			"form"
		);
		if(data==true){
			HKBDP_HKDH_DataHandlerComponent_Common.FormAndGridSave(
				"grid",
				"form",
				"base",
				"fields"
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"表单未填写完整"
			);
		}

		return;
	}
,
	//作者：jcq-pc
	//创建时间：2016-02-19 16:18:15
	//描述：
	CommonSave_From:function(){
		// 验证id为formId的表单的输入是否合法 
		data = FORM.valid(
			"form"
		);
		if(data==true){
			HKBDP_HKDH_DataHandlerComponent_Common.FormSave(
				"form",
				"base"
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"表单未填写完整"
			);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-02-21 14:14:41
	//描述：
	CommonSave_Grid:function(){
		// 得到本页表格中所有的数据 
		datas = GRID.getDatas(
			"grid"
		);
		var len = datas.length;
		var j = 0;
		jsonArray = [];
		for (; j < len; j++) {
		    var temp = datas[j];
		    var attr = {};
		    for (var key in temp) {
		        var index = key.indexOf('$');
		        if (index == 0 || key == 'id') continue;
		        attr[key] = temp[key];
		    }
		    jsonArray.push(attr);
		}
		var temp=[];
		var grid={};
		grid.name='fields';
		grid.attribute=jsonArray;
		temp.push(grid);
		// 关闭对话框，并且在返回父窗口时通过参数retData传递给父窗口参数 
				DIALOG.close(
					temp
				);

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-02-21 14:14:41
	//描述：
	CommonSave_Grids:function(gridIds){
		//添加多个表格数据
		var gridArray = gridIds.split(",");
		var temp1=[];
		for(var gindex = 0;gindex<gridArray.length;gindex++){
			var datas = GRID.getDatas(gridArray[gindex]);
			
			var len = datas.length;
			var j = 0;
			jsonArray = [];
			for (; j < len; j++) {
			    var temp = datas[j];
			    var attr = {};
			    for (var key in temp) {
			        var index = key.indexOf('$');
			        if (index == 0 || key == 'id') continue;
			        attr[key] = temp[key];
			    }
			    jsonArray.push(attr);
			}
			
			var grid={};
			grid.name='fields'+gindex;
			grid.attribute=jsonArray;
			temp1.push(grid);
			// 关闭对话框，并且在返回父窗口时通过参数retData传递给父窗口参数 
			
		}
		DIALOG.close(
			temp1
		);

		return;
	}
,
	//作者：jcq-pc
	//创建时间：2016-02-18 10:15:10
	//描述：
	FormAndGridLoad:function(gridId,formId){
		// 在子窗口中获取父窗口传入的参数 
		params = DIALOG.getParameter();
		if (!params || params.length != 2) return;
var gridJson = params[0].attribute;
var formJson = params[1].attribute;
		HKBDP_HKFrame_Common_CommonLogic_Form.setDatasFromJsonArray(
			"formId",
			formJson
		);
		HKBDP_HKFrame_Common_CommonLogic_Grid.setDatasFromJsonArray(
			"gridId",
			gridJson
		);

		return;
	}
,
	//作者：jcq-pc
	//创建时间：2016-01-22 13:59:57
	//描述：
	FormAndGridSave:function(gridId,formId,formAttr,gridAttr){
		gridJson = HKBDP_HKFrame_Common_CommonLogic_Grid.getDatasAsJsonArray(
			"gridId"
		);
		formJson = HKBDP_HKFrame_Common_CommonLogic_Form.getDatasAsJsonArray(
			"formId"
		);
		var temp=[];
		var grid={};
		grid.name=gridAttr;
		grid.attribute=gridJson;
		var form={};
		form.name=formAttr;
		form.attribute=formJson;
		temp.push(grid);
		temp.push(form);
		// 关闭对话框，并且在返回父窗口时通过参数retData传递给父窗口参数 
		DIALOG.close(
			temp
		);

		return;
	}
,
	//作者：jcq-pc
	//创建时间：2016-02-19 16:26:29
	//描述：
	FormLoad:function(formId){
		// 在子窗口中获取父窗口传入的参数 
		params = DIALOG.getParameter();
		if (!params || params.length != 1) return;
var formJson = params[0].attribute;
		HKBDP_HKFrame_Common_CommonLogic_Form.setDatasFromJsonArray(
			"formId",
			formJson
		);

		return;
	}
,
	//作者：jcq-pc
	//创建时间：2016-02-19 16:05:56
	//描述：
	FormSave:function(formId,formAttr){
		formJson = HKBDP_HKFrame_Common_CommonLogic_Form.getDatasAsJsonArray(
			"formId"
		);
		var temp=[];
		var form={};
		form.name=formAttr;
		form.attribute=formJson;
		temp.push(form);
		// 关闭对话框，并且在返回父窗口时通过参数retData传递给父窗口参数 
		DIALOG.close(
			temp
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-02-21 14:11:41
	//描述：
	GridLoad:function(gridId){
		// 在子窗口中获取父窗口传入的参数 
		params = DIALOG.getParameter();
		if (!params || params.length != 1) return; 
		var gridJson = params[0].attribute;
		HKBDP_HKFrame_Common_CommonLogic_Grid.setDatasFromJsonArray(
			gridId,
			gridJson
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-02-21 14:09:09
	//描述：
	GridSave:function(gridId,gridAttr){
		gridJson = HKBDP_HKFrame_Common_CommonLogic_Grid.getDatasAsJsonArray(
			"gridId"
		);
		console.info(gridJson)
		var temp=[];
		var grid={};
		grid.name=gridAttr;
		grid.attribute=gridJson;
		temp.push(grid);
		
		console.info(temp)
		// 关闭对话框，并且在返回父窗口时通过参数retData传递给父窗口参数 
		DIALOG.close(
			temp
		);

		return;
	}
,
	//作者：jcq-pc
	//创建时间：2016-01-24 11:16:44
	//描述：
	addRow:function(){
		// 在表格中插入空行 
		GRID.insertRow(
			"grid",
			null,
			"LAST"
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-02-29 11:13:13
	//描述：
	delRow:function(){
		// 得到当前选中的对象 
		rol = GRID.getSelections(
			"grid"
		);
		if(rol!=""){
			//显示带有一段消息以及确认按钮和取消按钮的对话框
			bool = window.confirm(
				"确认删除吗？"
			);
			if(bool==true){
				// 删除表格当前选中的行 
				GRID.removeSelectedRow(
					"grid"
				);
			}
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"没有选中行"
			);
		}

		return;
	}
,
	//作者：51052
	//创建时间：2018-06-20 17:27:03
	//描述：
	getSourceDataParams:function(params){
		var sourceDataParams;
		var tdata = params._$HEARKEN_NODES$_;
		var sourceDataId = "";
		//遍历 tdata.$nodeData
		$.each(tdata.$nodeData,function(n,value){
			if(tdata.getItemInfo(n,"node").type=="custom"){
				if(tdata.getItemInfo(n,"node").config.classname == "com.sunsheen.jfids.bigdata.dhcomp.tableinput.DIDataInComponent"){
					sourceDataId = n;
				}
			}
		});
		sourceDataParams = tdata.getItemInfo(sourceDataId,"node").config.params;

		return sourceDataParams;
	}
,
	//作者：Administrator
	//创建时间：2016-02-29 11:19:55
	//描述：
	moveDown:function(){
		// 得到当前选中行的行号 
		row = GRID.getCurrentRowIndex(
			"grid"
		);
		if(row!=-1){
			// 得到本页表格中所有的数据 
			arr = GRID.getDatas(
				"grid"
			);
			if(arr.length!=row+1){
				// 得到当前行选中的数据 
				data = GRID.getCurrentRowData(
					"grid"
				);
				// 通过行号删除表格行 
				GRID.removeRow(
					"grid",
					row
				);
				// 在表格中插入新行并初始化值 
				GRID.insertRow(
					"grid",
					data,
					row+1
				);
			}
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-02-29 11:22:15
	//描述：
	moveUp:function(){
		// 得到当前选中行的行号 
		row = GRID.getCurrentRowIndex(
			"grid"
		);
		if(row!=0&&row!=-1){
			// 得到当前行选中的数据 
			data = GRID.getCurrentRowData(
				"grid"
			);
			// 通过行号删除表格行 
			GRID.removeRow(
				"grid",
				row
			);
			// 在表格中插入新行并初始化值 
			GRID.insertRow(
				"grid",
				data,
				row-1
			);
		}

		return;
	}
,
}
