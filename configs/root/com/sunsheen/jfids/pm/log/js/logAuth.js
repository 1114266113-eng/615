
var logAuth = {
	response:null,
	 trim:function(str){
	    	//去前后空字符
				var reg=/\s+$|^\s+/g;
				return str.replace(reg,'');
	    },
	onready:function(d){//初始化加载 打开页面是否拥有权限
		var json={};
		var arr=d.split(",")
    	for(var i=0;i<arr.length;i++){
    		var data=arr[i].split(":");
    		json[this.trim(data[0])]=this.trim(data[1]);
    	}
    
		SERVER.getMap({sqlid:"Loge.tsUserRoleSelect",data:json,
				callBack:function(ret1){
				
				logAuth.response=ret1.elements[0].value;//得到权限
				//console.log(logAuth.response);
			}})
    	
	},
	
	refrech:function(){
		// 重新加载树 
		TREE.reload(
			"EditTree8W8b"
		);

		return;
	},
	excuteSql:function(ret,data){//如果表中不存在则插入数据 存在则修改数据
		
		for(var i=1;i<5;i++){
			data["checkbox"+i]=data["checkbox"+i]?data["checkbox"+i].toString():'0';
		}
		var jsonArr=[]
		if(ret){
			jsonArr.push({sqlid:"Loge.pmLogEmpAuthUpdate",data:data})
		}else{
		
			jsonArr.push({sqlid:"Loge.pmLogEmpAuthInsert",data:data})
		}
		DAO.saveJson(jsonArr,function(ret){
			tip("修改权限成功");
			logAuth.refrech();
			
		})
	},
	update:function(){
		
		if(logAuth.response=='admin'||logAuth.response=='sysadmin'){
			var treeData = null;
			
			// 得到结点所有的数据 
			
			treeData = TREE.getCurrentNodeDatas(
				"EditTree8W8b"
			);
			//console.log(treeData)
			if(treeData){
				SERVER.getMap({
					sqlid:"Loge.pmLogEmpAuthSelect",
					data:treeData,
					callBack:function(ret1){
						treeData = TREE.getCurrentNodeDatas(
								"EditTree8W8b"
							);
						
							logAuth.excuteSql(ret1,treeData);	//执行权限修改											
					}
				})
			}else{
				tip("请选中一个用户")
			}
			
		
		}else{
			JFUI.Msg.alert('权限不足', '对不起,你没有此权限');
		}
	
		return;
	}
,
}

