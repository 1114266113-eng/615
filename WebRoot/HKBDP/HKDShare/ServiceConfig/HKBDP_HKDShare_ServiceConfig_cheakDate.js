var HKBDP_HKDShare_ServiceConfig_cheakDate = {
	//作者：Administrator
	//创建时间：2016-02-23 10:51:39
	//描述：
	checkDate:function(){
		// 根据传入的表单名，取得该表单所有的值 
		json1 = FORM.getFormDataMapping(
			"dataForm"
		);
		// 调用sql语句返回Map 
		SERVER.getMap(
			{
				sqlid:"DateCheck.selectDate",
				data:{},
				callBack:function(ret){
					// 调用该构件将传入的Map对象转换成Json 
					json = BASE.convertMapToJson(
						ret
					);
					if(json1.enddate &&  json1.startdate>json1.enddate){
						// 调用该构件弹出警告信息提示框 
						MSG.alert(
							"开始时间不能大于结束时间！"
						);
						// 设置表单的值（带有表单验证） 
						FORM.setFormValue(
							"startdate",
							"\"\""
						);
					}else if(json1.startdate < json.nowdate){
						// 调用该构件弹出警告信息提示框 
						MSG.alert(
							"开始时间不能小于当前时间！"
						);
						// 设置表单的值（带有表单验证） 
						FORM.setFormValue(
							"startdate",
							"\"\""
						);
					}
				}
			}
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-02-23 11:13:27
	//描述：
	formDate:function(){
		// 根据传入的表单名，取得该表单所有的值 
		json1 = FORM.getFormDataMapping(
			"dataForm"
		);
		// 调用sql语句返回Map 
		SERVER.getMap(
			{
				sqlid:"DateCheck.selectDate",
				data:{},
				callBack:function(ret){
					// 调用该构件将传入的Map对象转换成Json 
					json = BASE.convertMapToJson(
						ret
					);
					if(json1.startdate &&  json1.enddate<json1.startdate){
						// 调用该构件弹出警告信息提示框 
						MSG.alert(
							"结束时间不能小于开始时间！"
						);
						// 设置表单的值（带有表单验证） 
						FORM.setFormValue(
							"enddate",
							"\"\""
						);
					}else if(json1.enddate < json.nowdate){
						// 调用该构件弹出警告信息提示框 
						MSG.alert(
							"结束时间不能小于当前时间！"
						);
						// 设置表单的值（带有表单验证） 
						FORM.setFormValue(
							"enddate",
							"\"\""
						);
					}
				}
			}
		);

		return;
	}
,
}
