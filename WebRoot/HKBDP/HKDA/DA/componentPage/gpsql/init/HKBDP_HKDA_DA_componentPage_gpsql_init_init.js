var HKBDP_HKDA_DA_componentPage_gpsql_init_init = {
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
	//创建时间：2018-07-10 09:22:55
	//描述：
	getConnectInformation:function(){
		var databasegpConnect = "";
		var gpconnectJson = "";

		// 得到表单的值 
		gpconnect_id = FORM.getFormValue(
			"databasegpConnect"
		);
		// 调用sql语句返回Map（带参数） 
		SERVER.getMapWithParam(
			{
				sqlid:"DatabaseConnect.gpconnectInformation",
				data:{gpconnect_id:gpconnect_id},
				callBack:function(ret){
					// 调用该构件将传入的Map对象转换成Json 
					gpconnectJson = BASE.convertMapToJson(
						ret
					);
					var gpconnectInfo={}
					gpconnectInfo.user=gpconnectJson.db_username
					gpconnectInfo.password=gpconnectJson.db_password
					gpconnectInfo.host=gpconnectJson.db_server_ip
					gpconnectInfo.database=gpconnectJson.database_name
					gpconnectInfo.port=gpconnectJson.db_server_port
					gpconnectInfo.databasegpConnect=gpconnectJson.connect_name
					// 设置表单中所有表单项的值 
					FORM.setFormValues(
						"gpsql_init",
						gpconnectInfo
					);
				}
			}
		);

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
			"gpsql_init"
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
			"gpsql_init",
			data
		);

		return;
	}
,
}
