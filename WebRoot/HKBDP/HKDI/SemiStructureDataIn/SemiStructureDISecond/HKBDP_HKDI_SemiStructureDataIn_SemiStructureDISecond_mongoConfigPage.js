var HKBDP_HKDI_SemiStructureDataIn_SemiStructureDISecond_mongoConfigPage = {
	//作者：51052
	//创建时间：2019-01-24 11:06:00
	//描述：
	reload:function(){
		// 在子窗口中获取父窗口传入的参数 
		param = DIALOG.getParameter();
		if(param){
			// 调用sql语句返回Map 
			SERVER.getMap(
				{
					sqlid:"SSDIConfigMgrSql.getMongoConfigById",
					data:{configid:param.configid},
					callBack:function(ret){
						// 调用该构件将传入的Map对象转换成Json 
						ret = BASE.convertMapToJson(
							ret
						);
						// 设置表单中所有表单项的值 
						FORM.setFormValues(
							"formQFEJ",
							ret
						);
						// 设置表单中所有表单项都启用或禁用 
						FORM.setDisabled(
							"formQFEJ",
							true
						);
						//节点 Name[结束] Type[End] External属性为空
					}
				}
			);
			// 通过参数加载表格的数据 
			GRID.reloadWithData(
				"GridFp22",
				{configid:param.configid}
			);
		}

		return;
	}
,
}
