$import("HKBDP/HKResCatalog/ResourceManage/ResourcePublish/HKBDP_HKResCatalog_ResourceManage_ResourcePublish_CatalogPublish.js");
var HKBDP_HKResCatalog_ResourceManage_ResourcePublish_ChooseDBType = {
	//作者：sunsheen
	//创建时间：2017-10-10 15:55:53
	//描述：
	getDBTypeChoose:function(){
		// 在子窗口中获取父窗口传入的参数 
		gridData = DIALOG.getParameter();
		// 得到表单的值 
		choose = FORM.getFormValue(
			"DBTypeChoose"
		);
		if(choose==01){
			gridData.db_jrk='1';
		}else if(choose==02){
			gridData.db_share='1';
		}else if(choose==03){
			gridData.db_jrk='1';
			gridData.db_share='1';
		}
		HKBDP_HKResCatalog_ResourceManage_ResourcePublish_CatalogPublish.publishCatalogAndCreateTable();

		return;
	}
,
	//作者：admin
	//创建时间：2016-05-04 08:51:50
	//描述：
	publishCatalogshow:function(){
		// 得到当前行选中的数据 
		gridData = GRID.getCurrentRowData(
			"catalog"
		);
		if(gridData!=null&&gridData!=""){
			if(gridData.db_jrk!='0'&&gridData.db_share!='0'){
				HKBDP_HKResCatalog_ResourceManage_ResourcePublish_CatalogPublish.publishCatalogAndCreateTable();
			}else{
				// 打开一个浮动的子窗口,传递JSON 
				DIALOG.show(
					{
						url:"RS/ResourceManage/ResourcePublish/chooseDBType.xhtml",
						window:window,
						width:500,
						height:400,
						iconCls:"app_fatcow_042_png",
						title:"发布应用库选择",
						data:gridData,
						maximizable:true,
						minimizable:true,
						callBack:function(ret1){
							// 得到表单的值 
							depid = FORM.getFormValue(
								"depart"
							);
							// 通过参数加载表格的数据 
							GRID.reloadWithData(
								"catalog",
								{depid:depid}
							);
							//节点 Name[结束] Type[End] External属性为空
						}
					}
				);
			}
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择需要发布的资源目录！"
			);
		}

		return;
	}
,
}
