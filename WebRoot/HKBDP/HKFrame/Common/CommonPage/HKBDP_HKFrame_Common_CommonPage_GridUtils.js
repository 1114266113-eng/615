var HKBDP_HKFrame_Common_CommonPage_GridUtils = {
	//作者：liaojie
	//创建时间：2015-05-14 11:03:55
	//描述：返回修改的指定行，指定列的数据
	getModifiedRowsCells:function(gridId,json){
		var retJsonArray;
		var grid=$$(gridId);  
		var jsonArr = grid.store.modified;
		//返回修改的指定行，指定列的数据
		var retjson=new Array();
		
		for (var i=0;i<jsonArr.length;i++)
		{
			var tempjson={};
					// 调用该构件将jsonObject转换成Js中的Map对象 
			var	jsonmap = BASE.convertJsonToMap(
					jsonArr[i].data
				);
		  for(var key in json)
		  {
		     var k=json[key];
		     tempjson[k] = jsonmap.get(k)
		  }
		  retjson.push(tempjson);
		}
		return retjson;

		return retJsonArray;
	}
,
	//作者：liaojie
	//创建时间：2015-05-14 11:03:55
	//描述：返回选择的指定行，指定列的数据
	getSelectedRowsCells:function(gridId,json){
		var retJsonArray;
		// 得到当前选中行（多行）的数据 
		jsonArr = GRID.getCurrentRowsData(
			gridId
		);
		//返回选择的指定行，指定列的数据
		var retjson=new Array();
		for (var i=0;i<jsonArr.length;i++)
		{
			var tempjson={};
		  for(var key in json)
		  {
		     var k=json[key];
		     tempjson[k] = jsonArr[i][json[key]]
		  }
		  retjson.push(tempjson);
		}
		return retjson;

		return retJsonArray;
	}
,
	//作者：Administrator
	//创建时间：2015-06-17 00:12:25
	//描述：
	setGridRowColor:function(rowData,field,ruleJson){
		var retColor;
		var rowmap = BASE.convertJsonToMap(
		rowData.data
		);
		var retColor="";
		for (var rule in ruleJson)
		 {
		    if (rowmap.get(field) == rule)
		    {
		        retColor=ruleJson[rule];
		
		    }
		
		}
		return retColor;

		return retColor;
	}
,
}
