var HKBDP_HKDI_StructureDataIn_structureDIConfigPage_querySqlConfig_querySqlConfigPageDetail = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：51052
	//创建时间：2018-08-30 19:47:36
	//描述：
	init:function(){
		// 在子窗口中获取父窗口传入的参数 
		datas = DIALOG.getParameter();
		// 调用sql语句返回Map（带参数） 
		SERVER.getMapWithParam(
			{
				sqlid:"SDIConfigMgrSql.getSDIConfigByCID",
				data:{config_id:datas.in_config_id},
				callBack:function(ret1){
					// 调用该构件将传入的Map对象转换成Json 
					json = BASE.convertMapToJson(
						ret1
					);
					if(json.file_fileds == null||json.file_fileds == "0"){
						json.file_fileds = "不使用";
					}else{
						json.file_fileds = "使用";
					}
					// 设置表单中所有表单项的值 
					FORM.setFormValues(
						"formpDsZ",
						json
					);
					// 设置表单中所有表单项都启用或禁用 
					FORM.setDisabled(
						"formpDsZ",
						true
					);
					// 重新加载表格的数据,重新指定url 
					GRID.reload(
						"EditGridAM5L",
						"./data/GridData.svt?sqlid=SDIConfigMgrSql.getFieldMapping",
						{in_db_config_id:datas.in_config_id}
					);
					//节点 Name[结束] Type[End] External属性为空
				}
			}
		);

		return;
	}
,
}
