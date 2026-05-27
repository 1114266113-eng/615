var HKBDP_HKDI_DIConfig_DataAccConfigCommon_FieldMapping = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：huangjunquan
	//创建时间：2017-03-03 16:21:36
	//描述：
	addRowData:function(){
		// 在表格的最前新增空行 
		EDITGRID.addRowBefore(
			"EditGrid",
			null
		);

		return;
	}
,
	//作者：huangjunquan
	//创建时间：2017-03-03 16:31:26
	//描述：
	removeRowData:function(){
		// 在表格当前选中行进行删除，不保留modify的信息 
		EDITGRID.removeRow(
			"EditGrid"
		);

		return;
	}
,
}
