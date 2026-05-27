var HKBDG_MetadataManager_MetaAudit_metaAudit = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：Administrator
	//创建时间：2018-05-14 17:26:23
	//描述：
	QAInfo:function(){
		// 得到当前行选中的数据 
		data = GRID.getCurrentRowData(
			"audit"
		);
		if(data.state=="通过"){
		}else{
			// 打开一个浮动的子窗口,传递JSON 
			DIALOG.show(
				{
					url:"HKBDG/MetadataManager/MetaAudit/QualityInspectionErrordetails.xhtml",
					window:window,
					width:1200,
					height:1000,
					iconCls:"",
					title:"质检详情",
					data:data,
					maximizable:true,
					minimizable:true
				}
			);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2018-05-14 17:33:39
	//描述：
	QualityInspectionErrordetails:function(){
		// 在子窗口中获取父窗口传入的参数 
		data = DIALOG.getParameter();
		// 重新加载表格的数据,重新指定url 
		GRID.reload(
			"error",
			"./data/GridData.svt?sqlid=MetadataQAError.metadataQaErrorSelect",
			data
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2018-05-09 11:57:05
	//描述：
	audit:function(){
		// 得到当前行选中的数据 
		data = GRID.getCurrentRowData(
			"audit"
		);
		// 调用服务器组件方法 
		SERVER.call(
			{
				component:"com.sunsheen.jfids.bigdata.govern.metadata.acquisition.MetaAcquisitionManager",
				method:"qualityAssessment",
				data:[data],
				callBack:function(ret1,ret2,ret3,ret4,ret5){
					if(ret1.get("code") == "200"){
						// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
						MSG.tip(
							ret1.get("msg") 
						);
						// 重新加载表格的数据 
						GRID.reload(
							"audit"
						);
					}else{
						//显示带有一段消息和一个确认按钮的警告框
						window.alert(
							ret1.get("msg") 
						);
					}
					//节点 Name[结束] Type[End] External属性为空
				}
			}
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2018-05-09 14:17:05
	//描述：
	delMetaData:function(){
		// 得到当前选中行（多行）的数据 
		rules = GRID.getCurrentRowsData(
			"audit"
		);
		if(rules.length>0){
			//显示带有一段消息以及确认按钮和取消按钮的对话框
			flag = window.confirm(
				"确认删除选中项"
			);
			if(flag){
				// 调用服务器组件方法 
				SERVER.call(
					{
						component:"com.sunsheen.jfids.bigdata.govern.metadata.audit.MetaAuditManager",
						method:"del",
						data:[rules],
						callBack:function(ret1,ret2,ret3,ret4,ret5){
							if(ret1.get("code") == "200"){
								// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
								MSG.tip(
									ret1.get("msg") 
								);
								// 重新加载表格的数据 
								GRID.reload(
									"audit"
								);
							}else{
								//显示带有一段消息和一个确认按钮的警告框
								window.alert(
									ret1.get("msg") 
								);
							}
							//节点 Name[结束] Type[End] External属性为空
						}
					}
				);
			}
		}else{
			// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
			MSG.tip(
				"请选择要删除的数据"
			);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2018-05-10 14:42:31
	//描述：
	getBatchList:function(node,e){
		// 得到结点的所有数据 
		datas = TREE.getNodeDatas(
			node
		);
		if(node.isLeaf){
			if(datas.belongto != 'root'){
			datas.batch_id = datas.id
			}else{
			datas.metadata_acquisition_id = datas.id
			}
			// 重新加载表格的数据,重新指定url 
			GRID.reload(
				"audit",
				"./data/GridData.svt?sqlid=MetaDataAudit.metadataAuditSelect",
				datas
			);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2018-05-09 15:23:32
	//描述：
	putStorage:function(){
		// 得到当前行选中的数据 
		audit = GRID.getCurrentRowData(
			"audit"
		);
		if(audit.standard_state=='0'){
			//显示带有一段消息和一个确认按钮的警告框
			window.alert(
				"质检未通过，不能入库"
			);
		}else{
			// 调用服务器组件方法 
			SERVER.call(
				{
					component:"com.sunsheen.jfids.bigdata.govern.metadata.audit.MetaAuditManager",
					method:"putStorage",
					data:[audit],
					callBack:function(ret1,ret2,ret3,ret4,ret5){
						if(ret1.get("code") == "200"){
							// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
							MSG.tip(
								ret1.get("msg") 
							);
							// 重新加载表格的数据 
							GRID.reload(
								"audit"
							);
						}else{
							//显示带有一段消息和一个确认按钮的警告框
							window.alert(
								ret1.get("msg") 
							);
						}
						//节点 Name[结束] Type[End] External属性为空
					}
				}
			);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2018-05-09 14:53:00
	//描述：
	query:function(){
		// 用表单里所有的表单项的值的过滤表格 
		GRID.queryLoadWithForm(
			"audit",
			"audit_form"
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2018-05-09 14:38:20
	//描述：
	saveMetaData:function(){
		// 遍历表格获得可直接进行数据库操作的结果集供DAO.save使用 
		metadata_audit = EDITGRID.getModifiedRowForSave(
			"audit",
			"metadata_audit"
		);
		
		metadata_audit = metadata_audit.map(function(mapping) {
			mapping.data['field_type'] = '`' + mapping.data['field_type'] + '`';
			return mapping;
		})
		// 调用后台数据库"保存"方法，可以在同一事务中分别执行新增、修改、删除 
		DAO.save(
			metadata_audit,
			function(ret1){
				if(ret1.get("retcode") == "1"){
					// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
					MSG.tip(
						ret1.get("retmsg") 
					);
					// 重新加载表格的数据 
					GRID.reload(
						"audit"
					);
				}else{
					//显示带有一段消息和一个确认按钮的警告框
					window.alert(
						ret1.get("retmsg") 
					);
				}
				//节点 Name[结束] Type[End] External属性为空
			}
		);

		return;
	}
,
}
