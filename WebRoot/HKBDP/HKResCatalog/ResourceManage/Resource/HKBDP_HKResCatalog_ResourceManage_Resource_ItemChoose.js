$import("HKBDP/HKFrame/Common/CommonPage/HKBDP_HKFrame_Common_CommonPage_CommonUtils.js");
$import("HKBDP/HKFrame/Common/CommonPage/HKBDP_HKFrame_Common_CommonPage_CardLayoutUtils.js");
$import("HKBDP/HKFrame/Common/CommonPage/HKBDP_HKFrame_Common_CommonPage_CommBack.js");
var HKBDP_HKResCatalog_ResourceManage_Resource_ItemChoose = {
	//作者：Administrator
	//创建时间：2016-01-30 15:30:49
	//描述：
	choose:function(){
		// 得到本页表格中所有的数据 
		gridData = GRID.getDatas(
			"EditGrideo6f"
		);
		// 在子窗口中获取父窗口传入的参数 
		paData = DIALOG.getParameter();
		// 验证表格中的表单输入是否合法 
		valid = EDITGRID.isValid(
			"EditGrideo6f"
		);
		if(gridData[0] && valid){
			var dataArray = [];
			for (var i = 0; i < gridData.length; i++) {
				var oneData = {};
				//console.info(gridData[i]);
				JSONUTIL.put(gridData[i],"rescataid",gridData[i].rescataid,gridData[i]);
				JSONUTIL.put(gridData[i],"dataitemid",gridData[i].dataitemid,gridData[i]);
				JSONUTIL.put(gridData[i],"name",gridData[i].name,gridData[i]);
				JSONUTIL.put(gridData[i],"name_en",gridData[i].name_en,gridData[i]);
				JSONUTIL.put(gridData[i],"name_item",gridData[i].name_item,gridData[i]);
				//--------将元数据的其他信息也写进来
				JSONUTIL.put(gridData[i],"datatype",gridData[i].datatype,gridData[i]);
				JSONUTIL.put(gridData[i],"data_item_type",gridData[i].data_item_type,gridData[i]);
				JSONUTIL.put(gridData[i],"data_item_type2",gridData[i].data_item_type2,gridData[i]);
				var length = gridData[i].length+"";
				if(length.indexOf(".")>0){
					length = length.substring(0,length.indexOf("."));
				}
				JSONUTIL.put(gridData[i],"length",length,gridData[i]);
				JSONUTIL.put(gridData[i],"state",gridData[i].state,gridData[i]);
				JSONUTIL.put(gridData[i],"statetext",gridData[i].statetext,gridData[i]);
				JSONUTIL.put(gridData[i],"data_item_memo",gridData[i].data_item_memo,gridData[i]);
				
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
					HKBDP_HKFrame_Common_CommonPage_CommBack.commBack(
						ret1,
						["GridvHCg"],
						[],
						false
					);
					// 关闭对话框 
					DIALOG.close();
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
	//作者：Administrator
	//创建时间：2016-10-21 17:14:28
	//描述：
	delRow:function(){
		// 得到当前行选中的数据 
		data = GRID.getCurrentRowData(
			"EditGrideo6f"
		);
		if(data && data!=""){
			// 在表格当前选中行进行删除，不保留modify的信息 
			EDITGRID.removeRow(
				"EditGrideo6f"
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请先选择数据"
			);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-06-24 16:08:13
	//描述：
	keyToQuery:function(e,keys){
		HKBDP_HKFrame_Common_CommonPage_CardLayoutUtils.KeyDownToQuery(
			keys,
			"formsODb",
			"GridvHCg"
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-10-20 15:54:11
	//描述：
	onready:function(){
		// 在子窗口中获取父窗口传入的参数 
		data = DIALOG.getParameter();
		// 通过参数加载表格的数据 
		GRID.reloadWithData(
			"GridvHCg",
			{rescataid:data.comrescatalogid}
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-01-30 15:29:07
	//描述：
	reset:function(){
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"comdataitemid",
			""
		);
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"dataitemname",
			""
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-10-20 15:25:45
	//描述：
	rowClick:function(grid,rowIndex,e){
		// 得到当前行选中的数据 
		data = GRID.getCurrentRowData(
			"GridvHCg"
		);
		// 在子窗口中获取父窗口传入的参数 
		datas = DIALOG.getParameter();
		// 得到本页表格中所有的数据 
		griddata = GRID.getDatas(
			"EditGrideo6f"
		);
		var valid =00;
		for(var i = 0 ;i <griddata.length ; i ++)
		{
			if(griddata[i].dataitemid==data.comdataitemid){
			valid=11;
			}
			
		}
		//判断长度
		if(data.length==0&&data.datatype.indexOf(",")!=-1){
			data.length = data.datatype.substring(data.datatype.indexOf("(")+1,data.datatype.indexOf(","));
		}
		if(valid==11){
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请勿重复选择元数据"
			);
		}else{
			// 在表格的最后新增带数据的行 
			EDITGRID.addRowAfter(
				"EditGrideo6f",
				{name:data.name,dataitemid:data.comdataitemid,name_item:data.name_item,datatype:data.datatype.toLowerCase(),rescataid:datas.comrescatalogid,name_en:data.name_en,data_item_type:data.data_item_type,data_item_type2:data.data_item_type2,length:data.length,state:data.state,statetext:data.statetext,data_item_memo:data.memo}
			);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-01-30 15:27:57
	//描述：
	search:function(){
		// 得到表单的值 
		name_en = FORM.getFormValue(
			"name_en"
		);
		// 得到表单的值 
		dataitemname = FORM.getFormValue(
			"name"
		);
		// 合并两个JSON的值，覆盖目标对象中的属性 
		data = JSONUTIL.apply(
			{name_en:name_en},
			{dataitemname:dataitemname}
		);
		// 删除表格所有行 
		GRID.removeAllRow(
			"GridvHCg"
		);
		// 通过参数加载表格的数据 
		GRID.reloadWithData(
			"GridvHCg",
			data
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2015-04-30 09:55:55
	//描述：
	treeClick:function(node){
		var treeData = 0;

		if(node.attributes.data!=undefined){
			treeData = node.attributes.data;
			// 通过参数加载表格的数据 
			GRID.reloadWithData(
				"GridvHCg",
				{id:treeData.id}
			);
		}else{
			// 在子窗口中获取父窗口传入的参数 
			data = DIALOG.getParameter();
			// 通过参数加载表格的数据 
			GRID.reloadWithData(
				"GridvHCg",
				{id:"",rescataid:data.comrescatalogid}
			);
		}

		return;
	}
,
}
