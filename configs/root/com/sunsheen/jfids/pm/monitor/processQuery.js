var process = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：zhou
	//创建时间：2016-03-17 09:37:41
	//描述：
	query:function(){
		var json = "";

		// 根据传入的表单名，取得该表单所有的值 
		json = FORM.getFormDataMapping(
			"formNiIk"
		);
		
		json.createtimes=json.createtimes?json.createtimes.format("Y-m-d H:i:s"):'';
		json.createtimee=json.createtimee?json.createtimee.format("Y-m-d H:i:s"):'';
		json.lastupdatetime=json.lastupdatetime?json.lastupdatetime.format("Y-m-d H:i:s"):'';
		json.lastupdate=json.lastupdate?json.lastupdate.format("Y-m-d H:i:s"):'';
		switch(json.state){
			case '初始化':json.state=0;break;
			case '正在运行':json.state=1;break;
			case '正在运行但发生异常':json.state=10;break;
			case '正常结束':json.state=2;break;
			case '异常结束':json.state=20;break;
			case '人工删除':json.state=3;break;
		}
		// 重新加载表格的数据,重新指定url 
		GRID.reload(
			"GrideOzu",
			"./data/GridData.svt?sqlid=Process.pmProcessInstanceSelect ",
			json
		);

		return;
	}
,
}
