var HKBDP_HKDA_DA_algorithmCenter_ComponentConfiguration = {
	//global variables ---------------------
	isEdit:false,
	//end ----------------------------------

	//作者：14064
	//创建时间：2018-07-24 14:17:35
	//描述：
	cancel:function(){
		// 关闭对话框 
		DIALOG.close();

		return;
	}
,
	//作者：14064
	//创建时间：2018-07-24 20:34:28
	//描述：
	onReady:function(){
		var dataArray = "";

		// 在子窗口中获取父窗口传入的参数 
		dataArray = DIALOG.getParameter();
		var data={};
		
		for(var i=0;i<dataArray.length;i++){
			var key=dataArray[i].key;
			var value=dataArray[i].value;
			data[key]=value;
		}
		
		$$("usecase").setValue("<font color='red'>&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;使用场景：</font>"+data["usecase"],false);
		// 设置表单中所有表单项的值 
		FORM.setFormValues(
			"formComponentConiguration",
			data
		);

		return;
	}
,
	//作者：14064
	//创建时间：2018-07-25 16:38:29
	//描述：
	save:function(){
		var data = "";

		// 根据传入的表单名，取得该表单所有的值 
		data = FORM.getFormDataMapping(
			"formComponentConiguration"
		);
		var dataArray=new Array()
		var params;
		
		try {
		    // 转换为js对象
		    params = JSON.parse(data.params)
		    
		    if (data.required == null || data.required === '')
		    	data.required = "[]"
		    if (data.constraints == null || data.constraints === '')
		    	data.constraints = "{}"
		    
		    required = JSON.parse(data.required)
		    constraints = JSON.parse(data.constraints.replace("&gt;", ">"))
		
			keys = Object.keys(params)
			
			for (var i = 0; i < required.length; i++) {
				if (!(required[i] in params)) {
					MSG.error("必须指定参数 " + required[i])
					return
				}
			}
			
			
			Object.keys(constraints).map(function(k, i) {
				constraints[k] = constraints[k].map(function(funStr){
					return new Function("x", funStr)
				})
			})
			
			
			for (var i =0; i< keys.length; i++) {
				var key = keys[i]
		
				if (constraints[key] != null) {
					for (var j =0 ; j < constraints[key].length; j++) {
						var fun = constraints[key][j]
						var result = fun(params[key])
						if (typeof result=='string') {
							MSG.error(result)
							return
						}
					}
				}
				
			}
			
		} catch (e) {
			console.log(e)
			MSG.error("必须为合法的JSON格式")
			return
		}
		
		
		
		for (var key in data) {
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
}
