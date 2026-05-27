var HKBDP_HKDA_DA_componentPage_spark__sql_init_init = {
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
		var databaseConnect = "";
		var connectJson = "";

		// 得到表单的值 
		connect_id = FORM.getFormValue(
			"databaseConnect"
		);
		// 调用sql语句返回Map（带参数） 
		SERVER.getMapWithParam(
			{
				sqlid:"DatabaseConnect.connectInformation",
				data:{connect_id:connect_id},
				callBack:function(ret){
					// 调用该构件将传入的Map对象转换成Json 
					connectJson = BASE.convertMapToJson(
						ret
					);
					var connectInfo={}
					if(connectJson.database_type=="POSTGRESQL"){
						connectInfo.jdbcUrl="jdbc:postgresql://"+connectJson.db_server_ip+":"+connectJson.db_server_port+"/"+connectJson.database_name
					}
					else if(connectJson.database_type=="MYSQL"){
						connectInfo.jdbcUrl="jdbc:mysql://"+connectJson.db_server_ip+":"+connectJson.db_server_port+"/"+connectJson.database_name
					}
					else if(connectJson.database_type=="ORACLE"){
						connectInfo.jdbcUrl="jdbc:oracle:thin:@//"+connectJson.db_server_ip+":"+connectJson.db_server_port+"/"+connectJson.database_name
					}
					connectInfo.user=connectJson.db_username
					connectInfo.password=connectJson.db_password
					connectInfo.databaseConnect=connectJson.connect_name
					// 设置表单中所有表单项的值 
					FORM.setFormValues(
						"spark_sql_init",
						connectInfo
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
			"spark_sql_init"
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
			"spark_sql_init",
			data
		);

		return;
	}
,
}
