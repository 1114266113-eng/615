var HKBDP_HKDShare_ServiceConfig_SaveLogAndClose = {
	//作者：admin
	//创建时间：2016-08-30 10:46:30
	//描述：
	saveLogandclose:function(type,modelName,describes,tableName,keyValue,state){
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
			}
		}
		// 调用服务器组件方法 
		SERVER.call(
			{
				component:"com.sunsheen.gbd.log.SysLog",
				method:"saveOpLog",
				data:[modelName,typecode,typetext,describes,tableName,keyValue,state],
				callBack:function(ret1){
					// 关闭对话框 
					DIALOG.close();
				}
			}
		);

		return;
	}
,
}
