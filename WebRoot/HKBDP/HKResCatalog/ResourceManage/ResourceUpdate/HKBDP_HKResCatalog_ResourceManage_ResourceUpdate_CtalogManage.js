$import("ui/jfui/ext/uuid.js");
$import("HKBDP/HKFrame/Common/CommonPage/HKBDP_HKFrame_Common_CommonPage_CommonUtils.js");
$import("HKBDP/HKFrame/Common/CommonLog/HKBDP_HKFrame_Common_CommonLog_LogControl.js");
var HKBDP_HKResCatalog_ResourceManage_ResourceUpdate_CtalogManage = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：admin
	//创建时间：2016-06-28 09:53:12
	//描述：
	reset:function(){
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"catalogtype",
			""
		);
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"rescataname",
			""
		);

		return;
	}
,
	//作者：admin
	//创建时间：2016-05-03 16:56:13
	//描述：
	saveTypeChoose:function(){
		// 得到表单的值 
		catalogtype = FORM.getFormValue(
			"catalogtype"
		);
		if(catalogtype=="08"){
			var save_type="08";
			catalogtype="";
		}
		// 通过参数加载表格的数据 
		GRID.reloadWithData(
			"Gridcatalog",
			{save_type:save_type,catalogtype:catalogtype}
		);

		return;
	}
,
	//作者：admin
	//创建时间：2016-06-27 17:42:56
	//描述：
	search:function(){
		var connect_id = window.connect_id;
		// 得到表单的值 
		depart = FORM.getFormValue(
			"depart"
		);
		// 得到表单的值 
		catalogtype = FORM.getFormValue(
			"catalogtype"
		);
		// 得到表单的值 
		rescataname = FORM.getFormValue(
			"rescataname"
		);
		// 合并两个JSON的值，覆盖目标对象中的属性 
		json = JSONUTIL.apply(
			{depart:depart,catalogtype:catalogtype},
			{rescataname:rescataname}
		);
		// 返回下拉框的显示值 
		depart = FORM.getComboText(
			"depart"
		);
		if(depart!=null&&depart!=""){
		}else{
			// 新增JSON键值对 
			json = JSONUTIL.put(
				json,
				"depid",
				""
			);
		}
		if(json.catalogtype=="08"){
			// 新增JSON键值对 
			json = JSONUTIL.put(
				json,
				"save_type",
				"08"
			);
			json.catalogtype="";
		}
		// 新增JSON键值对 
		json = JSONUTIL.put(
			json,
			"connect_id",
			connect_id
		);
		// 通过参数加载表格的数据 
		GRID.reloadWithData(
			"Gridcatalog",
			json
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-05-04 15:37:16
	//描述：
	submitCatalogUpdate:function(){
		// 得到当前行选中的数据 
		jso = GRID.getCurrentRowData(
			"Gridcatalog"
		);
		if(jso){
			// 调用sql语句返回Map 
			SERVER.getMap(
				{
					sqlid:"ComRescatalogRecord.queryConByFId",
					data:jso,
					callBack:function(map){
						// 调用该构件将传入的Map对象转换成Json 
						json = BASE.convertMapToJson(
							map
						);
						if(json.con>0){
							// 调用该构件弹出确认信息提示框 
							MSG.confirm(
								"确认注册当前选择的资源目录？",
								function(ret1){
									if(ret1=='yes'){
										// 合并两个JSON的值，覆盖目标对象中的属性 
										par = JSONUTIL.apply(
											{rescataid:jso.f_id},
											{comrescatalogid:jso.f_id}
										);
										HKBDP_HKFrame_Common_CommonPage_CommonUtils.saveMultiBean(
											[{formData:par, sqlId:"ComRescatalogRecord.updateStateOfCatalogUpdate"}],
											[],
											{},
											function(ret){
												if(ret.get("retcode")=='1'){
													HKBDP_HKFrame_Common_CommonLog_LogControl.saveLog(
														"update",
														"资源目录管理",
														"提交注册了一条资源目录："+par.rescatacode,
														"com_rescatalog_record",
														par.comrescatalogid,
														"成功"
													);
													// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
													MSG.tip(
														"提交成功！"
													);
													// 重新加载表格的数据 
													GRID.reload(
														"Gridcatalog"
													);
												}else{
													HKBDP_HKFrame_Common_CommonLog_LogControl.saveLog(
														"update",
														"资源目录管理",
														"提交注册了一条资源目录："+par.rescatacode,
														"com_rescatalog_record",
														par.comrescatalogid,
														"失败"
													);
													// 调用该构件弹出错误信息提示框 
													MSG.error(
														"注册失败！"
													);
												}
												//节点 Name[结束] Type[End] External属性为空
											}
										);
									}
									//节点 Name[结束] Type[End] External属性为空
								}
							);
						}else{
							// 调用该构件弹出警告信息提示框 
							MSG.alert(
								"当前资料集未做修改，无需重新注册!"
							);
						}
						//节点 Name[结束] Type[End] External属性为空
					}
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择需要注册的资料集！"
			);
		}

		return;
	}
,
	//作者：admin
	//创建时间：2016-05-28 11:25:02
	//描述：
	update:function(){
		// 得到当前行选中的数据 
		gridData = GRID.getCurrentRowData(
			"Gridcatalog"
		);
		if(gridData!=null&&gridData!=""){
			if(gridData.f_id!=null&&gridData.f_id!=""){
				// 打开一个浮动的子窗口,传递JSON 
				DIALOG.show(
					{
						url:"HKBDP/HKResCatalog/ResourceManage/Resource/catalogManage.xhtml",
						window:window,
						width:1200,
						height:680,
						iconCls:"\"\"",
						title:"资源目录设置",
						data:{comrescatalogid:gridData.f_id,mode:"update",f_id:gridData.comrescatalogid,flag:"update",save_type:gridData.save_type,tableSchema:gridData.tabletype,tabletype:gridData.tabletype},
						maximizable:1,
						minimizable:1,
						callBack:function(ret1){
							// 重新加载表格的数据 
							GRID.reload(
								"Gridcatalog"
							);
						}
					}
				);
			}else{
				// 新增JSON键值对 
				gridData = JSONUTIL.put(
					gridData,
					"f_id",
					gridData.comrescatalogid
				);
				// 随机生成指定长度的随机字符串（16进制） 
				uuid = STRINGUTIL.uuid(
					"32",
					"16"
				);
				// 新增JSON键值对 
				gridData = JSONUTIL.put(
					gridData,
					"comrescatalogid",
					uuid
				);
				// 新增JSON键值对 
				gridData = JSONUTIL.put(
					gridData,
					"state",
					"35"
				);
				dy = HKBDP_HKFrame_Common_CommonPage_CommonUtils.assembleDynamicPara(
					"1",
					"com.sunsheen.hkbp.rs.catalog.update.SaveTypeRel.save",
					"java",
					gridData
				);
				HKBDP_HKFrame_Common_CommonPage_CommonUtils.saveMultiBean(
					[{formData:gridData,beanName:"com.sunsheen.hkbp.rs.inner.common.entity.com_rescatalog_record",mode:"insert"}],
					[],
					dy,
					function(ret5){
						HKBDP_HKFrame_Common_CommonLog_LogControl.saveLog(
							"update",
							"资源目录管理",
							"更新了一条资源目录："+gridData.rescatacode,
							"com_rescatalog",
							gridData.comrescatalogid,
							"成功"
						);
						// 打开一个浮动的子窗口,传递JSON 
						DIALOG.show(
							{
								url:"HKBDP/HKResCatalog/ResourceManage/Resource/catalogManage.xhtml",
								window:window,
								width:1200,
								height:680,
								iconCls:"\"\"",
								title:"资料目录设置",
								data:{comrescatalogid:uuid,mode:"update",f_id:gridData.f_id,flag:"update",save_type:gridData.save_type,tableSchema:gridData.tabletype,tabletype:gridData.tabletype},
								maximizable:1,
								minimizable:1,
								callBack:function(ret1){
									// 重新加载表格的数据 
									GRID.reload(
										"Gridcatalog"
									);
								}
							}
						);
					}
				);
			}
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择需要修改的数据行！"
			);
		}

		return;
	}
,
}
