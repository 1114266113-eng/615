$import("ui/jfui/ext/uuid.js");
var HKDTS_SQLTool_SqlToolView_DataOut_DataOut = {
	//作者：51052
	//创建时间：2018-07-30 15:36:11
	//描述：
	doOut:function(){
		//检查是否是查询语句，若不是，则不能做相关操作！！！
		var sql = FORM.getFormValue("sqltext");
		if(sql.substring(0,6).toLowerCase()!="select"){
			MSG.alert("查询语句不规范！必须以select开头！");
			return;
		}
		// 随机生成指定长度的随机字符串（16进制） 
		configId = STRINGUTIL.uuid(
			"32",
			"16"
		);
		var myMask = new JFUI.LoadMask(JFUI.getBody(), {
			msg    : "正在查询数据,请等待...",//你要写成Loading...也可以
			msgCls : 'z-index:10000;'
		});
		myMask.show();
		var sqltext ="<![CDATA["+ FORM.getFormValue("sqltext")+"]]>";
		var connid = FORM.getFormValue("source_connect_id");
		$.ajax({
		    type: "POST",
		    url: "./data/DataOutServlet.svt",
		    data: {
		        "sqltext": encodeURI(sqltext),
		        "connid":connid,
		        "configId":configId
		    },
		    dataType: "text",
		    success: function(data, textStatus, jqXHR) {
				
				//判断是否有异常
				
		        var obj = JSON.parse(data);
		        if(obj.code=="500"){
		        	MSG.error(obj.msg.substring(obj.msg.indexOf("Caused by: "),obj.msg.indexOf("Caused by: ")+100));
		        	myMask.hide();
		        	return;
		        }else{
		        	var backConfigId = obj.data;
		        	FILE.fileDownload(
					{
						pathConfig:"DataOut.csvPath",
						serverFileName:backConfigId+".zip",
						localFileName:backConfigId+".zip",
						zipClientName:backConfigId
					}
					);
					
		        }
				myMask.hide();
		
		    }
		});

		return;
	}
,
}
