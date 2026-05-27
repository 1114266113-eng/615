var HKBDP_HKFrame_Common_CommonLogic_Grid = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：commy
	//创建时间：2016-01-25 10:36:40
	//描述：
	getDatasAsJsonArray:function(gridId){
		var jsonArray;
		// 得到本页表格中所有的数据 
		datas = GRID.getDatas(
			gridId
		);
		var len = datas.length;
var j = 0;
jsonArray = [];
for (; j < len; j++) {
    var temp = datas[j];
    var attr = {};
    for (var key in temp) {
        var index = key.indexOf('$');
        if (index == 0 || key == 'id') continue;
        attr[key] = temp[key];
    }
    jsonArray.push(attr);
}

		return jsonArray;
	}
,
	//作者：chen
	//创建时间：2016-01-22 16:07:44
	//描述：
	setDatasFromJsonArray:function(gridId,datas){
		//console.info("arr:" + ((datas && typeof datas === 'object' && Array == datas.constructor)));
if (!(datas && typeof datas === 'object')) return;
for (var i = 0; i < datas.length; ++i) {
    GRID.insertRow(gridId, datas[i], i);
}

		return;
	}
,
}
