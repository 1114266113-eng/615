var HKBDP_HKDA_AC_unclassifiedManage = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：14064
	//创建时间：2018-11-13 17:32:00
	//描述：
	onReady:function(){
		// 禁用和启用表单项 
		FORM.setFieldDisabled(
			"typeList",
			true
		);

		return;
	}
,
	//作者：14064
	//创建时间：2018-11-14 10:11:59
	//描述：
	query:function(){
		var start1 = "";
		var end1 = "";
		var sname1 = "";

		// 得到表单的值 
		sname1 = FORM.getFormValue(
			"sname"
		);
		// 得到表单的值 
		start1 = FORM.getFormValue(
			"start"
		);
		// 得到表单的值 
		end1 = FORM.getFormValue(
			"end"
		);
		var start=$format.date(start1, 'Y-m-d H:i:s');
		var end=$format.date(end1, 'Y-m-d H:i:s');
		var data = new Object();
		data.sname = sname1;
		data.start = start;
		data.end = end;
		console.log(data);
		// 重新加载表格的数据,重新指定url 
		GRID.reload(
			"gridTypeList",
			"./data/UnclassifyAlgorithmQueryServlet.svt",
			data
		);
		// 重置表单 
		FORM.reset(
			"formType"
		);

		return;
	}
,
	//作者：14064
	//创建时间：2018-11-13 17:19:06
	//描述：
	refresh:function(){
		// 刷新当前框架 
		TOPBAR.refresh();

		return;
	}
,
	//作者：14064
	//创建时间：2018-11-14 11:59:23
	//描述：
	reset:function(){
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"sname",
			""
		);
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"start",
			""
		);
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"end",
			""
		);
		// 重新加载表格的数据,重新指定url 
		GRID.reload(
			"gridTypeList",
			"./data/UnclassifyAlgorithmServlet.svt"
		);

		return;
	}
,
	//作者：14064
	//创建时间：2018-08-23 15:27:33
	//描述：
	rowClick:function(grid,rowIndex,e){
		var rowData = "";

		// 得到当前行选中的数据 
		rowData = GRID.getCurrentRowData(
			"gridTypeList"
		);
		// 设置表单中所有表单项的值 
		FORM.setFormValues(
			"formType",
			rowData
		);
		// 禁用和启用表单项 
		FORM.setFieldDisabled(
			"typeList",
			false
		);

		return;
	}
,
	//作者：14064
	//创建时间：2018-08-23 15:26:15
	//描述：
	save:function(){
		var isValid = "";
		var formData = "";
		var ret = "";

		// 验证id为formId的表单的输入是否合法 
		isValid = FORM.valid(
			"formType"
		);
		if(isValid){
			// 根据传入的表单名，取得该表单所有的值 
			formData = FORM.getFormDataMapping(
				"formType"
			);
			// 调用服务器组件方法 
			SERVER.call(
				{
					component:"com.sunsheen.jfids.hkac.controller.ClassfyManagment",
					method:"addToClassify",
					data:formData,
					callBack:function(ret){
						console.log(ret);
						console.log(ret.code);
						if(ret.code == 200){
							// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
							MSG.tip(
								ret.msg
							);
							// 重新加载表格的数据 
							GRID.reload(
								"gridTypeList"
							);
							// 重置表单 
							FORM.reset(
								"formType"
							);
							// 禁用和启用表单项 
							FORM.setFieldDisabled(
								"typeList",
								true
							);
						}else{
							// 调用该构件弹出警告信息提示框 
							MSG.alert(
								ret.msg
							);
						}
					}
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择要添加到的类型"
			);
		}

		return;
	}
,
}
