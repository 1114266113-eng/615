var HKDTS_SQLTool_SqlToolView_TableCopyFromDIToDW = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：51052
	//创建时间：2018-05-23 16:05:24
	//描述：
	doCopy:function(){

		return;
	}
,
	//作者：51052
	//创建时间：2018-05-23 15:45:56
	//描述：
	onready:function(){
		// 清空原combo的数据，重新加载url，重载下拉列表数据 
		COMBO.reload(
			"tableName",
			"./data/ComboData.svt?component=com.sunsheen.hearken.common.commondb.reloadCombo.C_com_pageDataListServ",
			{type:"greenplumDITablesList"}
		);

		return;
	}
,
}
