var HKBDP_HKFrame_Common_CommonPage_CommonUtils = {
	//global variables ---------------------
	lonedata:"",
	filepath:"",
	//end ----------------------------------

	//作者：Len
	//创建时间：2014-03-27 14:55:32
	//描述：
	assembleDynamicPara:function(isBefore,logicPath,logicType,paramJson){
		var dynamicJson;
		var dynamicJson = {};

		// 新增JSON键值对 
		JSONUTIL.put(
			dynamicJson,
			"isBefore",
			isBefore
		);
		// 新增JSON键值对 
		JSONUTIL.put(
			dynamicJson,
			"logicPath",
			logicPath
		);
		// 新增JSON键值对 
		JSONUTIL.put(
			dynamicJson,
			"logicType",
			logicType
		);
		// 新增JSON键值对 
		JSONUTIL.put(
			dynamicJson,
			"paramJson",
			paramJson
		);

		return dynamicJson;
	}
,
	//作者：Administrator
	//创建时间：2015-06-18 15:09:54
	//描述：
	callBack:function(ret,girdids,formids,closeflag){
		if(ret.get('retcode') == '1'){
			// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
			MSG.tip(
				ret.get('retmsg')
			);
			if(girdids && girdids.length > 0){
				for(var i = 0;i < girdids.length ; i++){
					GRID.reload(girdids[i]);
				}
			}
			if(formids && formids.length >0 ){
				for(var i = 0;i<formids.length;i++){
					FORM.reset(formids[i])
				}
			}
			// 顶部工具条按钮取消操作 
			TOPBAR.cancel();
			if(closeflag ){
				// 关闭对话框 
				DIALOG.close();
			}
		}else{
			// 调用该构件弹出错误信息提示框 
			MSG.error(
				ret.get('retmsg') 
			);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2014-03-30 15:26:52
	//描述：
	dynamicInvokedSimple:function(datas,dynamicInvoke,callback){
		// 调用服务器组件方法 
		SERVER.call(
			{
				component:"com.sunsheen.hearken.common.logic.utils.CommonUtils",
				method:"dynamicInvokedSimple",
				data:[datas,dynamicInvoke],
				callBack:callback
			}
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2014-03-27 17:44:59
	//描述：
	saveEditorGrid:function(modifiedDatas,beanName,dynamicInvoke,callback){
		// 调用服务器组件方法 
		SERVER.call(
			{
				component:"com.sunsheen.hearken.common.logic.utils.CommonUtils",
				method:"saveEditorGrid",
				data:[modifiedDatas,beanName,dynamicInvoke],
				callBack:callback
			}
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2014-03-27 14:35:06
	//描述：
	saveFormData:function(formData,beanName,mode,dynamicInvoke,callback){
		// 调用服务器组件方法 
		SERVER.call(
			{
				component:"com.sunsheen.hearken.common.logic.utils.CommonUtils",
				method:"saveForm",
				data:[formData,beanName,mode,dynamicInvoke],
				callBack:callback
			}
		);

		return;
	}
,
	//作者：chen
	//创建时间：2014-06-29 18:23:02
	//描述：
	saveFormDataAndEditGrid:function(formdatas,formBeanName,mode,modifiedDatas,gridBeanName,dynamicInvoke,foreignKey,callback){
		// 调用服务器组件方法 
		SERVER.call(
			{
				component:"com.sunsheen.hearken.common.logic.utils.CommonUtils",
				method:"saveFormDataAndEditorGrid",
				data:[formdatas,formBeanName,mode,modifiedDatas,gridBeanName,dynamicInvoke,foreignKey],
				callBack:callback
			}
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2014-03-27 14:35:06
	//描述：
	saveMultiBean:function(formDatas,modifiedDatas,dynamicInvoke,callback){
		var beans = new Array();
		for (var i = 0; i < formDatas.length; i++) {
			var data = new Object();
			data.formData = formDatas[i].formData;
			data.javaBeanName = formDatas[i].beanName;
			data.mode = formDatas[i].mode;
			data.sqlIdValue = formDatas[i].sqlId;
			beans[i] = data;
		}
		var tables = new Array();
		for (var i = 0; i < modifiedDatas.length; i++) {
			var data = new Object();
			data.modifiedData = modifiedDatas[i].data;
			data.javaBeanName = modifiedDatas[i].beanName;
			tables[i] = data;
		}
		// 调用服务器组件方法 
		SERVER.call(
			{
				component:"com.sunsheen.hearken.common.logic.utils.CommonUtils",
				method:"saveMultiBean",
				data:[beans,tables,dynamicInvoke],
				callBack:callback
			}
		);

		return;
	}
,
}
