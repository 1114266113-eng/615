var logQuery = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：zhou
	//创建时间：2016-02-23 15:09:01
	//描述：
	
	response:{},
	trim:function(str){
    	//去前后空字符
			var reg=/\s+$|^\s+/g;
			return str.replace(reg,'');
    },
	onready:function(d){//========ajax请求返回所以得权限
		
	    var json={};
		var arr=d.split(",")
    	for(var i=0;i<arr.length;i++){
    		var data=arr[i].split(":");
    		json[this.trim(data[0])]=this.trim(data[1]);
    	}
		//console.log(json)
		SERVER.getMap({sqlid:"Logq.pmLogAuthSelect",data:json,
				callBack:function(ret1){
			
				for(var i=0;i<ret1.elements.length;i++){
					logQuery.response[ret1.elements[i].key]=ret1.elements[i].value
				}
			//	console.log(logQuery.response)
				
			}})
		
	},
	logQuery:function(){
		var form = "";
		var grid = "";
		var data = "";
		var gridData = "";

		var i=$("#tabpanel ul>li[class*=active]").index();
		form="form"+i;
		grid="Grid"+i;
	//	console.log(logQuery.response)
		var index=logQuery.response["checkbox"+(i+1)];					
		//=================
		// 根据传入的表单名，取得该表单所有的值 
		//1代表拥有查看的权限
		if(index==1){
			data = FORM.getFormDataMapping(
					form
				);
				var json={};
				if(data["startDate"+i]&&data["startDate"+i]!=""){
					data["startDate"+i]=data["startDate"+i].format("Y-m-d H:i:s");
				}
				if(data["endDate"+i]&&data["endDate"+i]!=""){
					data["endDate"+i]=data["endDate"+i].format("Y-m-d H:i:s");
				}
				json["type"]=i;
				json["startDate"]=data["startDate"+i];
				json["endDate"]=data["endDate"+i];
				json["level"]=data["level"+i];
				json["content"]=data["key"+i];
				json["name"]=data["name"+i];
				// 重新加载表格的数据,重新指定url 
				GRID.reload(
					grid,
					"./data/GridData.svt?sqlid=Logq.pmLogQuery",
					json
				);
		}
		
		else {
			JFUI.Msg.alert('权限不足', '对不起,你没有查看此日志的权限');
		}
		return;
	}

}
