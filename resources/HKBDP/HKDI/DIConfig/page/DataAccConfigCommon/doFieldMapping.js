var doFieldMappping = {
	sourceDatas:{}	,
	onReady:function(){
			// 在子窗口中获取父窗口传入的参数
			doFieldMappping.json = DIALOG.getParameter();
			doFieldMappping.doGetSourData();
	},
	///得到源数据表的字段名信息
	doGetSourData: function () {
		SERVER.call(
			{
				component:"com.sunsheen.hearken.common.commondb.CommonDBUtils",
				method:"getDatas",
				data:[doFieldMappping.json],
				callBack:function(data){
					doFieldMappping.sourceData = BASE.convertMapToJson(data[0]).resultInfo;
					doFieldMappping.getClassItems();
				}
			}
		);
	},
	//得到资料集对应的元数据
	getClassItems: function () {
		SERVER.getList$({
			data: [{
				sqlid: "ClassConfig.classItem",
				id:doFieldMappping.json.classId
			}],
			callBack: function (ret) {
				if(ret.length > 0){
					doFieldMappping.targetData = ret;
					doFieldMappping.doJudgeData();
				}else{
					MSG.tip("该资料集没有对应的元数据！")
				}

			}
		})
	},
	//得到资料集对应的表 暂时不用该方法了  不需要查询出该资料集表的全部字段信息
	doGetClassId: function () {
		SERVER.getList$({
			data: [{
				sqlid: "Config.getComResId",
				id:doFieldMappping.json.classId
			}],
			callBack: function (ret) {
				doFieldMappping.classTableId = ret[0].get("dataclassid").toUpperCase();		// 得到资料集对应的表名 即目的表名
				doFieldMappping.doGetTargetTableInfo();
			}
		})
	},
	//获得目的表字段信息 暂时不用该方法了
	doGetTargetTableInfo:function(){
		SERVER.getList$({
			data: [{
				sqlid: "ConfigFieldMapping.fieldMapping", 		 	// 得到目的数据表的字段信息   并且该表存在不同的 oracle数据表
				id:doFieldMappping.classTableId,	     				//要确保表明全大写
			}],
			callBack: function (ret) {
				doFieldMappping.targetData = ret;

			    if(ret.length>0){
					doFieldMappping.doJudgeData();
				}else{
					MSG.tip("没有该资料集对应的目的表！");
				}

			}
		})
	}
	,
	//新增时判断该任务是否存在了源和目的表对应关系了 ,在进入该字段映射前进行了判断
	doJudgeData: function () {
		SERVER.getList$({
			data:[{
				sqlid:"DBMapping.dbMappingData",
				config_id:doFieldMappping.json.config_id,
			}],
			callBack: function (retdata) {
				doFieldMappping.mappingDatas = retdata;
				doFieldMappping.doAddDropData(doFieldMappping.sourceData);						//向源字段下拉列表添加数据
				if(doFieldMappping.mappingDatas.length > 0){
					doFieldMappping.doAddMappingDatas();
				}else{
					doFieldMappping.doSourceToTarget(doFieldMappping.targetData);					//向可编辑表格添加数据
				}
			}
		})
	}
	,
	doAddMappingDatas: function () {
		var mappings = doFieldMappping.mappingDatas
		for(var n = 0;n< mappings.length;n++){
			var rowDatas = BASE.convertMapToJson(mappings[n]);
			var rowdata = {
				fieldmapping_id:rowDatas['fieldmapping_id'],
				sourcefield:rowDatas['sourcefield'],
				sourcefieldname:rowDatas['sourcefieldname'],
				sourcefieldtype:rowDatas['sourcefieldtype'],
				sourcelength:rowDatas['sourcelength'],
				targetfield:rowDatas['targetfield'],
				targetfieldname:rowDatas['targetfieldname'],
				targetfieldtype:rowDatas['targetfieldtype'],
				targetfieldlength:rowDatas['targetfieldlength'],
			}
			EDITGRID.addRowBefore("EditGrid",{
				"fieldmapping_id":rowdata.fieldmapping_id,"targetfieldname":rowdata.targetfieldname,"targetfield":rowdata.targetfield,"targetfieldtype":rowdata.targetfieldtype,"targetfieldlength":rowdata.targetfieldlength,
				"sourcefieldname":rowdata.sourcefieldname,"sourcefield":rowdata.sourcefield,"sourcefieldtype":rowdata.sourcefieldtype,"sourcelength":rowdata.sourcelength
			});
		}
	}
	,
	//向源字段下拉列表添加数据 并且组装数据
	doAddDropData: function (sourceData) {
		var dropDatas = [];
		for(var n = 0 ; n < sourceData.length;n++){
			var retRowData = BASE.convertMapToJson(sourceData[n]);
			//console.log(retRowData)
			var name_items = retRowData['name_item'].toLowerCase();
			var length = retRowData['length'];
			var datatype = retRowData['datatype'].toLowerCase();
			var name_cn = retRowData['remarks'];
			dropDatas.push({
				code:name_items,
				text:name_items,
			});
			doFieldMappping.sourceDatas[name_items] = {
				name:name_items,length:length,datatype:datatype,name_cn:name_cn
			}
		}
		doFieldMappping.addDropDownData("selectDbQx",dropDatas);		//添加源下拉值
	}
	,
	//处理源字段和目标字段的对应关系
	doSourceToTarget: function (targetData) {
		var _this = this,sourceData = _this.sourceDatas;
		for(var n = 0;n< targetData.length;n++){
			var targetItems = BASE.convertMapToJson(targetData[n]);
			var rowDatas = {};
			for(var k in sourceData){
				if(targetItems['name'].toLowerCase() == sourceData[k]['name'].toLowerCase() ){
					rowDatas = {
						targetfieldname:targetItems['name_cn'],
						targetfield:targetItems['name'].toLowerCase(),
						targetfieldtype:targetItems['datatype'].toLowerCase(),
						targetfieldlength:targetItems['length'],

						sourcefieldname:sourceData[k]['name_cn'],
						sourcefield:sourceData[k]['name'].toLowerCase(),
						sourcefieldtype:sourceData[k]['datatype'].toLowerCase(),
						sourcelength:sourceData[k]['length'],

						fieldmapping_id:doFieldMappping.getUUID(32),
					}
					break;
				}else{
					rowDatas = {
						targetfieldname:targetItems['name_cn'],
						targetfield:targetItems['name'].toLowerCase(),
						targetfieldtype:targetItems['datatype'].toLowerCase(),
						targetfieldlength:targetItems['length'],
						fieldmapping_id:doFieldMappping.getUUID(32),
					}

				}
			}
			EDITGRID.addRow("EditGrid",0,rowDatas);
		}
	}
	,

	changeField: function (e) {
		var index  = doFieldMappping.index;
		//console.log(index);
		EDITGRID.setCellData("EditGrid", index, "sourcefieldname", doFieldMappping.sourceDatas[e.value]['name_cn']);
		EDITGRID.setCellData("EditGrid", index, "sourcefieldtype", doFieldMappping.sourceDatas[e.value]['datatype']);
		EDITGRID.setCellData("EditGrid", index, "sourcelength", doFieldMappping.sourceDatas[e.value]['length']);
	}
	,
	rowClick:function(e){
		doFieldMappping.index = e.selModel.last;
	}
	,
	addDropDownData:function(dropid,data){
		var selectInfo = JFUI.getCmp(dropid);
		var store=new JFUI.data.SimpleStore({
			fields: [{
				name: 'code',
				mapping: 'code'
			},{
				name: 'text',
				mapping: 'text'
			}],
			data:data
		});
		selectInfo.bindStore(store,false);
	}
	,
	//添加行数据
	addRowData: function () {
		EDITGRID.addRowBefore("EditGrid",{"mappingId":doFieldMappping.getUUID(32) });
	}
	,
	//移出行数据
	removeRowData: function () {
		var rowData = GRID.getCurrentRowData("EditGrid");
		if(rowData != null && typeof(rowData) != undefined){
			MSG.confirm("确定删除该行数据？", function (ret) {
				if(ret == 'yes'){
					EDITGRID.removeRow("EditGrid");
				}
			})
		}else{
			MSG.alert("请选择要删除的数据行!");
		}
		
	}
	,
	getGridDataToSave:function(){
		var bool = EDITGRID.isValid("EditGrid");
		if(bool){
			doFieldMappping.datas = GRID.getDatas("EditGrid");
			doFieldMappping.datas.forEach(function(item,i){
				item['config_id'] = doFieldMappping.json.config_id;		//向每条数据添加任务id
			})
			console.info(doFieldMappping.json);
			SERVER.call({
				component:"com.sunsheen.hkbp.di.common.FieldMapping",
				method:"deletemappings",
				data:doFieldMappping.json,
				callBack:function(ret){
					SERVER.call(
						{
							component:"com.sunsheen.hkbp.di.common.FieldMapping",
							method:"addmappings",
							data:[doFieldMappping.datas],
							callBack:function(ret){
								MSG.tip( ret.get("retmsg") );
								DIALOG.close();
							}
						}
					);
				}
			})


		}else{
			MSG.tip("必填项不能为空！")
		}

	},
	closeMapping: function () {
		DIALOG.close({isSuccess:"0"});
	}
	,
	getUUID: function (len) {
		len = len || 32;
		var $chars = 'qwertyuiopasdfghjklzxcvbnmQWERTYUIOPASDFGHJKLZXCVBNM0123456789';    /****默认去掉了容易混淆的字符oOLl,9gq,Vv,Uu,I1****/
		var maxPos = $chars.length;
		var pwd = '';
		for (i = 0; i < len; i++) {
			pwd += $chars.charAt(Math.floor(Math.random() * maxPos));
		}
		return pwd;
	}
}