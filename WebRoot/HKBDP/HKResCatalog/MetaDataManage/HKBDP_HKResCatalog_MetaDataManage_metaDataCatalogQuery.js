$import("HKBDP/HKFrame/Common/CommonPage/HKBDP_HKFrame_Common_CommonPage_TreeUtils.js");
var HKBDP_HKResCatalog_MetaDataManage_metaDataCatalogQuery = {
	//作者：Administrator
	//创建时间：2016-10-21 16:54:31
	//描述：
	chooseItem:function(grid,rowIndex,e){
		// 得到当前行选中的数据 
		data = GRID.getCurrentRowData(
			"GridItem"
		);
		if(data){
			// 打开一个浮动的子窗口,传递JSON 
			DIALOG.show(
				{
					url:"HKBDP/HKResCatalog/MetaDataManage/metaDataDetails.xhtml",
					window:window,
					width:1000,
					height:400,
					iconCls:"app_eye_png",
					title:"元数据详情",
					data:data,
					maximizable:true,
					minimizable:true,
					callBack:function(ret1){
					}
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择元数据项"
			);
		}

		return;
	}
,
	//作者：admin
	//创建时间：2016-05-13 16:34:36
	//描述：
	detail:function(){
		// 得到当前行选中的数据 
		gridData = GRID.getCurrentRowData(
			"Gridcatalog"
		);
		if(gridData!=null&&gridData!=""){
			// 打开一个浮动的子窗口,传递JSON 
			DIALOG.show(
				{
					url:"HKBDP/HKResCatalog/ResourceManage/ResourceCheck/catalogDataDetail.xhtml",
					window:window,
					width:1200,
					height:900,
					iconCls:"\"\"",
					title:"资料集信息",
					data:gridData,
					maximizable:1,
					minimizable:1
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择需要查看的资料集！"
			);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-05-03 15:23:52
	//描述：
	onready:function(){
		HKBDP_HKFrame_Common_CommonPage_TreeUtils.searchDataOntree(
			"tree2uJ5",
			"textfieldV1hb"
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-10-21 16:53:39
	//描述：
	onreadyItem:function(){
		// 在子窗口中获取父窗口传入的参数 
		data = DIALOG.getParameter();
		// 设置表单中所有表单项都启用或禁用 
		FORM.setDisabled(
			"formItem",
			true
		);
		// 设置表单中所有表单项的值 
		FORM.setFormValues(
			"formItem",
			data
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-10-21 16:48:16
	//描述：
	rowClick:function(grid,rowIndex,e){
		// 得到当前行选中的数据 
		data = GRID.getCurrentRowData(
			"GridItem"
		);
		// 通过参数加载表格的数据 
		GRID.reloadWithData(
			"Gridcatalog",
			{comdataitemid:data.comdataitemid}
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
				"GridItem",
				{id:treeData.id}
			);
		}

		return;
	}
,
}
