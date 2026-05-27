var HKBDP_HKFrame_Common_CommonLogic_Dialog = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：commy
	//创建时间：2016-01-22 14:41:44
	//描述：
	close:function(){
		// 关闭对话框 
		DIALOG.close();

		return;
	}
,
	//作者：chen
	//创建时间：2016-01-22 16:07:44
	//描述：
	jsonToParam:function(attrsjson){
		var formjson;
		formjson={};
		if(!attrsjson)
		return;
		for(var i=0;i<attrsjson.length;i++){
			var attrjson=attrsjson[i]
			formjson[attrjson.name]=attrjson.value;
		}

		return formjson;
	}
,
	//作者：chen
	//创建时间：2016-01-22 15:42:53
	//描述：
	paramToJson:function(formId){
		var jsonArray;
		// 根据传入的表单名，取得该表单所有的值 
		formdata = FORM.getFormDataMapping(
			formId
		);
		jsonArray=[]
		for(var key in formdata){
		  var attr={};
		  attr.name=key,
		  attr.value=formdata[key],
		  jsonArray.push(attr);
		}

		return jsonArray;
	}
,
}
