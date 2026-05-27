var HKBDP_HKDA_DA_dataAnalysis_partDelay = {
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
}
