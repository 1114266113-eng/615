var HKBDP_HKDA_DA_componentPage_spark__sql_saveToTable_saveToTable = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：40366
	//创建时间：2018-04-24 10:45:15
	//描述：
	cancel:function(){
		// 关闭对话框 
		DIALOG.close();

		return;
	}
,
	//作者：40366
	//创建时间：2018-04-24 10:43:44
	//描述：
	save:function(){
		var data = "";

		// 根据传入的表单名，取得该表单所有的值 
		data = FORM.getFormDataMapping(
			"spark_sql_saveToTable"
		);
		var dataArray=new Array()
		for(var key in data){
			var ob={}
			ob.key=key
			ob.value=data[key]
			dataArray.push(ob)
		}
		// 关闭对话框，并且在返回父窗口时通过参数retData传递给父窗口参数 
		DIALOG.close(
			dataArray
		);

		return;
	}
,
	//作者：40366
	//创建时间：2018-04-24 11:28:22
	//描述：
	setFormValue:function(){
		var dataArray = "";

		// 在子窗口中获取父窗口传入的参数 
		dataArray = DIALOG.getParameter();
		var data={}
		for(var i=0;i<dataArray.length;i++){
			var key=dataArray[i].key
			var value=dataArray[i].value
			data[key]=value
		}
		// 设置表单中所有表单项的值 
		FORM.setFormValues(
			"spark_sql_saveToTable",
			data
		);

		return;
	}
,
}
