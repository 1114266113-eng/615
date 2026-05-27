$import("ui/jfui/ext/uuid.js");
$import("HKBDP/HKFrame/Common/CommonPage/HKBDP_HKFrame_Common_CommonPage_CommonUtils.js");
var HKBDP_HKResCatalog_ResourceManage_Resource_itemAddBySource = {
	//作者：51052
	//创建时间：2018-09-10 17:14:32
	//描述：
	chooseDBType:function(){
		// 得到表单的值 
		database_type = FORM.getFormValue(
			"database_type"
		);
		// 清空原combo的数据，重新加载url，重载下拉列表数据 
		COMBO.reload(
			"source_connect_id",
			"./data/ComboData.svt?sqlid=DBConnect.dbList",
			{database_type:database_type}
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-07-03 14:30:56
	//描述：
	chooseSourceConnect:function(){
		// 得到表单的值 
		data = FORM.getFormValue(
			"sourceTableConnect"
		);
		// 清空原combo的数据，重新加载url，重载下拉列表数据 
		COMBO.reload(
			"sourceTable",
			"./data/ComboData.svt?component=com.sunsheen.hearken.common.commondb.reloadCombo.C_com_pageDataListServ",
			{type:"getTablesList",connect_id:data}
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-07-03 14:33:05
	//描述：
	chooseSourceTable:function(){
		if(FORM.getFormValue("sourceTableConnect")==""){
			return;
		}
		// 得到表单的值 
		source_connect_id = FORM.getFormValue(
			"sourceTableConnect"
		);
		// 调用sql语句返回List,可匿名调用 
		SERVER.getList$(
			{
				sqlid:"ConnectionMgr.getConnMsgById",
				data:{connect_id:source_connect_id},
				callBack:function(ret1){
					// 调用该构件将传入的Map对象转换成Json 
					json = BASE.convertMapToJson(
						ret1[0]
					);
					// 得到表单的值 
					dbTableId = FORM.getFormValue(
						"sourceTable"
					);
					// 新增JSON键值对 
					json = JSONUTIL.put(
						json,
						"dbTableId",
						dbTableId
					);
					// 调用服务器组件方法 
					SERVER.call(
						{
							component:"com.sunsheen.hearken.common.commondb.CommonDBUtils",
							method:"getDatas",
							data:json,
							callBack:function(ret1,ret2,ret3,ret4,ret5){
								
								var sourceData = BASE.convertMapToJson(ret1[0]).resultInfo;
								//先清空表格
								GRID.removeAllRow("itemsGrid");
								//向表格中填值
								for(var n = 0 ; n < sourceData.length;n++){
									var retRowData = BASE.convertMapToJson(sourceData[n]);
									//console.log(retRowData) 
									var name_items = retRowData['name_item'].toLowerCase();
									var length="0";
									if(retRowData['datatype'].toLowerCase()=="date"){
										length = "0";
									}else{
										length = retRowData['length']+"";
									}
									//----------18-10-19 处理number类型的精度问题
									if(retRowData['datatype'].toLowerCase()=="number"){
										if(retRowData['columnPrecision']==0){//若该number的Precision为0 ，说明没有精度，即不设置长度和精度
											length = "";
											retRowData['columnScale'] = "";
										}else{
											length = retRowData['columnPrecision']+"";
										}
									}
									//若遇到int 和 integer，直接转换为number
									if(retRowData['datatype'].toLowerCase()=="int"||retRowData['datatype'].toLowerCase()=="integer"){
										retRowData['datatype'] = "number";
									}
									//若长度遇到.，则直接去掉点
									if(length.indexOf(".")>0){
										//length = length.substring(length.indexOf(".")-1,length.length());
										length = length.substring(0,length.indexOf("."));
									}
									var datatype = retRowData['datatype'].toLowerCase();
									var name_cn = retRowData['remarks'];
									var columnScale = retRowData['columnScale'];
									//-----------------------------------
									var gridDatas = {name_item:name_items,name:name_cn,name_en:name_items,length:length,datatype:datatype,columnScale:columnScale};
									
									GRID.insertRow("itemsGrid",gridDatas,"LAST");	
								}
							}
						}
					);
					//节点 Name[结束] Type[End] External属性为空
				}
			}
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-09-10 17:19:14
	//描述：
	onready:function(){
		// 清空原combo的数据，重新加载url，重载下拉列表数据 
		COMBO.reload(
			"source_connect_id",
			"./data/ComboData.svt?sqlid=DBConnect.dbList",
			{database_type:"ORACLE"}
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-07-03 15:20:51
	//描述：
	saveChooseBySource:function(){
		// 在子窗口中获取父窗口传入的参数 
		rescataid = DIALOG.getParameter();
		// 得到当前选中行（多行）的数据 
		gridData = GRID.getCurrentRowsData(
			"itemsGrid"
		);
		if(gridData[0]){
			var dataArray = [];
			for (var i = 0; i < gridData.length; i++) {
				var oneData = {};
				JSONUTIL.put(gridData[i],"rescataid",rescataid.comrescatalogid);
				JSONUTIL.put(gridData[i],"dataitemid",STRINGUTIL.uuid("32","16"));
				JSONUTIL.put(gridData[i],"name",gridData[i].name,gridData[i]);
				JSONUTIL.put(gridData[i],"name_en",gridData[i].name_en,gridData[i]);
				JSONUTIL.put(gridData[i],"name_item",gridData[i].name_item,gridData[i]);
				//--------将元数据的其他信息也写进来
				//此处组装数据类型
				if(gridData[i].datatype == "number"||gridData[i].datatype == "numeric"||gridData[i].datatype == "decimal"){
					if(gridData[i].length!=""){
						if(gridData[i].columnScale!=""){
							gridData[i].datatype +="("+gridData[i].length+","+gridData[i].columnScale+")";
						}else{
							gridData[i].datatype +="("+gridData[i].length+")";
						}
					}
				}
				JSONUTIL.put(gridData[i],"datatype",gridData[i].datatype,gridData[i]);
				JSONUTIL.put(gridData[i],"data_item_type","",gridData[i]);
				JSONUTIL.put(gridData[i],"data_item_type2","",gridData[i]);
				JSONUTIL.put(gridData[i],"length",gridData[i].length,gridData[i]);
				JSONUTIL.put(gridData[i],"state","30",gridData[i]);
				JSONUTIL.put(gridData[i],"statetext","已发布",gridData[i]);
				JSONUTIL.put(gridData[i],"data_item_memo","",gridData[i]);
				
				JSONUTIL.put(gridData[i],"sequence",i+1,gridData[i]);
				oneData.formData=gridData[i];
				oneData.beanName="com.sunsheen.hkbp.rs.inner.common.entity.com_class_item_rel";				  
				oneData.mode="insert";
				dataArray[i]=oneData;
				}
			HKBDP_HKFrame_Common_CommonPage_CommonUtils.saveMultiBean(
				dataArray,
				[],
				{},
				function(ret1){
					if(ret1.get("retcode")=="1"){
						// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
						MSG.tip(
							ret1.get("retmsg")
						);
						// 关闭对话框 
						DIALOG.close();
						// 随机生成指定长度的随机字符串（16进制） 
						eeeee = STRINGUTIL.uuid(
							"32",
							"16"
						);
					}else{
						// 调用该构件弹出错误信息提示框 
						MSG.error(
							ret1.get("retmsg")
						);
					}
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择数据"
			);
		}

		return;
	}
,
}
