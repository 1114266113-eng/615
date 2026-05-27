var HKBDG_MetadataManager_MetaBatch_metaBatch = {
	//作者：Administrator
	//创建时间：2018-04-26 09:13:42
	//描述：
	ruleRowClick:function(){
		// 得到当前行选中的数据 
		rule = GRID.getCurrentRowData(
			"metadata_acquisition"
		);
		// 重新加载表格的数据,重新指定url 
		GRID.reload(
			"metadata_acquisition_batch",
			"./data/GridData.svt?sqlid=MetaDataAcquisitionBatch.metadataAcquisitionBatchSelect",
			rule
		);

		return;
	}
,
}
