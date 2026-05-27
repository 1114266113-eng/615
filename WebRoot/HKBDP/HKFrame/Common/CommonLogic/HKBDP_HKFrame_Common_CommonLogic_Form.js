var HKBDP_HKFrame_Common_CommonLogic_Form = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：chen
	//创建时间：2016-01-22 15:42:53
	//描述：
	getDatasAsJsonArray:function(formId){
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
	//作者：chen
	//创建时间：2016-01-22 16:07:44
	//描述：
	setDatasFromJsonArray:function(formId,attrsjson){
		formjson = {};
if (!attrsjson) return;
for (var i = 0; i < attrsjson.length; i++) {
//console.info(attrsjson[i]);
    var attrjson = attrsjson[i]
    if(attrjson.name){
		formjson[attrjson.name] = attrjson.value;
	}else if(attrjson.dataclassid){
		formjson["dataclassid"] = attrjson.dataclassid;
	}  
}
		// 设置表单中所有表单项的值 
		FORM.setFormValues(
			formId,
			formjson
		);

		return;
	}
,
}
