var HKBDP_HKFrame_Common_CommonLog_LogControl = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：admin
	//创建时间：2016-08-30 10:46:30
	//描述：
	saveLog:function(type,modelName,describes,tableName,keyValue,state){
		modelName = (modelName==null? TOPWIN.$$('mainPanel').activeTab.title : modelName);	//模块名称
		var typecode="";
		var typetext="";
		if(type!=null&&type!=""){
			if(type=="add"){
				typecode="0";
				typetext="插入";
			}else if(type=="insert"){
				typecode="0";
				typetext="新增";
			}else if(type=="update"){
				typecode="1";
				typetext="修改";
			}else if(type=="del"){
				typecode="2";
				typetext="删除";
			}else if(type=="query"){
				typecode="3";
				typetext="查询";
			}
		}
		if(state){
			// 调用服务器组件方法 
			SERVER.call(
				{
					component:"com.sunsheen.gbd.log.SysLog",
					method:"saveOpLog",
					data:[modelName,typecode,typetext,describes,tableName,keyValue,state],
					callBack:function(ret1,ret2,ret3,ret4,ret5){
					}
				}
			);
		}

		return;
	}
,
}

// 生成直接调用语句
HKBDP_HKFrame_Common_CommonLog_LogControl.saveLog();
