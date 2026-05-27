$import("HKBDP/HKFrame/Common/CommonPage/HKBDP_HKFrame_Common_CommonPage_CommonUtils.js");
var HKBDP_HKFrame_Common_CommonPage_CardLayoutUtils = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：Administrator
	//创建时间：2015-03-09 12:40:18
	//描述：
	KeyDownToQuery:function(keys,formID,gridID){
		if(keys.keyCode=="13"){
			// 根据传入的表单名，取得该表单所有的值 
			formData = FORM.getFormDataMapping(
				formID
			);
			// 通过参数加载表格的数据 
			GRID.reloadWithData(
				gridID,
				formData
			);
		}

		return;
	}
,
	//作者：yang
	//创建时间：2014-04-11 17:52:56
	//描述：功能：配置Tab方式的增、改、查看事件
	//描述：参数：mode：insert/update/look(增/删/查看)
	//描述：buttonArr:Tab页初始禁用按钮ID组paramArr:表单和面板数据组合数组，
	//描述：每个元素为一个组合json对象(示例:{panelId:"gf",formId:"fom"})
	curlPageData:function(mode,gridId,sqlId,tabPanelId,buttonArr,paramArr,initData,fileUploadArr){
		var jsonData;
		var datas = [];
		var dataArr = [];
		var jsonData = "";

		if(mode=="update"||mode=="look"){
			// 得到当前行的行号 
			rowindex = GRID.getCurrentRowIndex(
				gridId
			);
			if(rowindex>=0){
				// 得到本页表格中所有的数据 
				gridData = GRID.getDatas(
					gridId
				);
				datas[1] = [];
				datas[1] = gridData;
				datas[0] = {index:rowindex,status:mode,sqlid:sqlId,tabPanelId:tabPanelId};
				datas[2] = [];
				datas[3] = [];
				datas[2] = buttonArr;
				datas[3] = paramArr;
				jsonData = datas;
				datas[4] = [];
				datas[4] = fileUploadArr;
			}else{
				// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
				MSG.tip(
					"请先选择需要处理的数据!"
				);
			}
		}else{
			datas[1] = [];
			datas[0] = {status:mode,sqlid:sqlId,tabPanelId:tabPanelId,initData:initData};
			datas[2] = [];
			datas[3] = [];
			datas[2] = buttonArr;
			datas[3] = paramArr;
			jsonData = datas;
		}

		return jsonData;
	}
,
	//作者：yang
	//创建时间：2014-03-17 17:41:54
	//描述：功能:实现表单数据插入、修改操作
	//描述：参数：dynamicJson：额外组装动态调用路径 
	//描述：datas：需要进行数据库操作数据
	//描述：model：操作方式，insert/update(插入/修改) 
	//描述：beanName：bean全路径（含包路径）
	dataOperate:function(datas,beanName,dynamicJson,callback){
		var jsonMap = "";

		// 调用该构件将jsonObject转换成Js中的Map对象 
		jsonMap = BASE.convertJsonToMap(
			dynamicJson
		);
		if(jsonMap!=null){
			if(jsonMap.size()==0){
				HKBDP_HKFrame_Common_CommonPage_CommonUtils.saveFormData(
					datas,
					beanName,
					statujson.status,
					dynamicJson,
					callback
				);
			}else{
				HKBDP_HKFrame_Common_CommonPage_CommonUtils.dynamicInvokedSimple(
					datas,
					dynamicJson,
					callback
				);
			}
		}else{
		}

		return;
	}
,
	//作者：yang
	//创建时间：2014-03-17 10:22:40
	//描述：
	onReadyTabPage:function(){
		var bcid = "";
		var dataDao = {};
		var file_relation_id = "";
		var fileData = {};
		var myfileId = "";

		// 在子窗口中获取父窗口传入的参数 
		dataDao = DIALOG.getParameter();
		baseJson = dataDao[1];
		dataJson = dataDao;
		fileData = dataDao[4];
		if(dataJson[0].status=="insert"){
			statujson = dataJson[0];
			for(var i=0; i<dataJson[2].length; i++){
				// 设置顶部工具条的按钮是否可用 
				TOPBAR.setTopButtonDisabled(
					dataJson[2][i],
					true
				);
			}
			for(var i=0; i<dataJson[3].length; i++){
				// 设置表单中所有表单项的值 
				FORM.setFormValues(
					dataJson[3][i].formId,
					dataJson[0].initData
				);
			}
		}else{
			var baseData = dataJson[1];
var index = dataJson[0].index;
statujson = dataJson[0];
indecount = index;
$$(dataJson[0].tabPanelId).addListener('tabchange', function(tabPanel, tab) {
    for(var i=0; i<dataJson[3].length;i++){
	  
	    if(dataJson[0].status == "look"){
	    	FORM.setDisabled(
						dataJson[3][i].formId,
						true
					);
	    }
    }
});
			for(var i=0; i<dataJson[2].length; i++){
				// 设置顶部工具条的按钮是否可用 
				TOPBAR.setTopButtonDisabled(
					dataJson[2][i],
					true
				);
			}
			if(dataJson[0].status == "look"){
				for(var i=0; i<dataJson[3].length; i++){
					// 设置表单中所有表单项都启用或禁用 
					FORM.setDisabled(
						dataJson[3][i].formId,
						true
					);
				}
			}
		}
		// 调用sql语句返回Map（带参数） 
		SERVER.getMapWithParam(
			{
				sqlid:dataJson[0].sqlid,
				data:baseData[Number(dataJson[0].index)],
				callBack:function(ret1){
					// 调用该构件将传入的Map对象转换成Json 
					datas = BASE.convertMapToJson(
						ret1
					);
					lonedata = datas;
					for(var i=0; i<dataJson[3].length; i++){
						// 设置表单中所有表单项的值 
						FORM.setFormValues(
							dataJson[3][i].formId,
							datas
						);
					}
					for(var j=0; j<dataJson[4].length; j++){
						// 通过key获得JSON对应的值 
						file_relation_id = JSONUTIL.get(
							datas,
							dataJson[4][j].relationId
						);
						myfileId = dataJson[4][j].fileId;
					}
				}
			}
		);

		return;
	}
,
	//作者：yang
	//创建时间：2014-03-17 11:13:52
	//描述：参数：mode（head/up/down/tail/(首页/上页/下页/尾页)
	//描述：electSqlId：查询数据的sqlMap ID（sql中一个传入条件参数为表主键ID）
	//描述：formIdArr：tab弹出页面中的表单Id 参数格式（第一个参数：TabPanel的ID，之后依次为各个tab页中表单ID的数组）
	pagedeal:function(mode){
		if(mode=="head"){
			if(Number(indecount)-1<0||Number(indecount)==0){
				// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
				MSG.tip(
					"当前已是首页!"
				);
			}else{
				indecount = 0;
				// 调用sql语句返回Map（带参数） 
				SERVER.getMapWithParam(
					{
						sqlid:dataJson[0].sqlid,
						data:baseJson[Number(indecount)],
						callBack:function(ret1){
							// 调用该构件将传入的Map对象转换成Json 
							datas = BASE.convertMapToJson(
								ret1
							);
							lonedata = datas;
							for(var i=0; i<dataJson[3].length; i++){
								// 设置表单中所有表单项的值 
								FORM.setFormValues(
									dataJson[3][i].formId,
									datas
								);
							}
						}
					}
				);
			}
		}else if(mode=="up"){
			if(Number(indecount)-1<0||Number(indecount)==0){
				// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
				MSG.tip(
					"当前信息已是第一条"
				);
			}else{
				indecount = Number(indecount)-1;
				// 调用sql语句返回Map（带参数） 
				SERVER.getMapWithParam(
					{
						sqlid:dataJson[0].sqlid,
						data:baseJson[Number(indecount)],
						callBack:function(ret1){
							// 调用该构件将传入的Map对象转换成Json 
							datas = BASE.convertMapToJson(
								ret1
							);
							lonedata = datas;
							for(var i=0; i<dataJson[3].length; i++){
								// 设置表单中所有表单项的值 
								FORM.setFormValues(
									dataJson[3][i].formId,
									datas
								);
							}
						}
					}
				);
			}
		}else if(mode=="down"){
			if(Number(indecount)+1==baseJson.length||Number(indecount)==baseJson.length-1){
				// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
				MSG.tip(
					"当前信息已是最后一条！"
				);
			}else{
				indecount = Number(indecount)+1;
				// 调用sql语句返回Map（带参数） 
				SERVER.getMapWithParam(
					{
						sqlid:dataJson[0].sqlid,
						data:baseJson[Number(indecount)],
						callBack:function(ret1){
							// 调用该构件将传入的Map对象转换成Json 
							datas = BASE.convertMapToJson(
								ret1
							);
							lonedata = datas;
							for(var i=0; i<dataJson[3].length; i++){
								// 设置表单中所有表单项的值 
								FORM.setFormValues(
									dataJson[3][i].formId,
									datas
								);
							}
						}
					}
				);
			}
		}else if(mode=="tail"){
			if(Number(indecount)+1==baseJson.length||Number(indecount)==baseJson.length-1){
				// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
				MSG.tip(
					"当前已是末叶！"
				);
			}else{
				indecount = baseJson.length-1;
				// 调用sql语句返回Map（带参数） 
				SERVER.getMapWithParam(
					{
						sqlid:dataJson[0].sqlid,
						data:baseJson[Number(indecount)],
						callBack:function(ret1){
							// 调用该构件将传入的Map对象转换成Json 
							datas = BASE.convertMapToJson(
								ret1
							);
							lonedata = datas;
							for(var i=0; i<dataJson[3].length; i++){
								// 设置表单中所有表单项的值 
								FORM.setFormValues(
									dataJson[3][i].formId,
									datas
								);
							}
						}
					}
				);
			}
		}else{
			//关闭对话框 
			DIALOG.close();
		}

		return;
	}
,
}

// 生成直接调用语句
HKBDP_HKFrame_Common_CommonPage_CardLayoutUtils.dataOperate();
