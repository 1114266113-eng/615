var HKBDP_HKFrame_Common_CommonLogic_JsonArray = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：commy
	//创建时间：2016-01-25 11:31:48
	//描述：
	addAttribute:function(jsonArray,fieldName,fieldValue){
		var field = {
			name : fieldName,
			attribute : fieldValue
		}
		jsonArray.push(field);

		return;
	}
,
	//作者：commy
	//创建时间：2016-01-25 11:45:26
	//描述：
	getAttribute:function(jsonArray,attrName){
		var attrValue;
		for (var field in jsonArray) {
			if (jsonArray[field].name == attrName)
				return jsonArray[field].attribute;
		}

		return attrValue;
	}
,
}
