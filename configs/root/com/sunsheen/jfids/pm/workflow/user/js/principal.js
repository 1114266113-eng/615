var PRINCIPAL = {
		PATHS : function() {
			
			var HKWF_ROOTPATH = null;
			
			if(typeof ROOTPATH == "undefined") {
				HKWF_ROOTPATH = PM_ROOTPATH;
			}else {
				HKWF_ROOTPATH = ROOTPATH
			}
			
			var basePath = "http://" + HKWF_ROOTPATH;
			var PM_PATH = basePath + "/com/sunsheen/jfids/pm";
			var REST_WF_PATH = basePath + "/api/rest/workflow";	// 工作流基础路径

			var paths = {
					PRINCIPAL_UPDATE : REST_WF_PATH + "/manager/agent/update",		// 代理设置页面
					PRINCIPAL_ADD : REST_WF_PATH + "/manager/agent/add",		// 代理设置页面
					PRINCIPAL_DEL : REST_WF_PATH + "/manager/agent/delete"		// 代理设置页面
			}

			return paths;
		}(),
		data : {},
		// 更新表单操作,打开修改表单
		update : function() {
			// 禁用和启用表单项 
			FORM.setDisabled(
				"principalForm",
				false
			);
			$$("save").handler = PRINCIPAL.saveUpdate;
		},
		/**
		 * 保存修改
		 */
		saveUpdate : function() {
			var data = FORM.getFormDataMapping(
					"principalForm"
				);
			
			if(!data.id) {
				MSG.tip(
						"请选择被代理人数据."
					);
				return;
			}
			
			data.starttime = data.starttime.getTime();
			data.endtime = data.endtime.getTime();
			var parme = {
					url : PRINCIPAL.PATHS.PRINCIPAL_UPDATE,
					data : data,
					type : "PUT",
					success : function(ret) {
						
						// 修改成功,修改表单备份值data
						if(ret.ok) {
							data.starttime = JFUI.util.Format.date(new Date(data.starttime), "Y-m-d H:i:s");
							data.endtime = JFUI.util.Format.date(new Date(data.endtime), "Y-m-d H:i:s");
							PRINCIPAL.data = data;
						}
						MSG.tip(
								ret.msg
							);
						
						// 加载会签任务数据表格
						GRID.reload("principalGrid");
						
						PRINCIPAL.cancel();
					}
			}
			
			JGBUtils.ajax(parme);
		},
		/**
		 * 保存插入
		 */
		saveInsert : function() {
			var data = FORM.getFormDataMapping(
					"principalForm"
				);
			if(!data.agentfrom) {
				MSG.tip(
						"请填写代理数据."
					);
				return;
			}
			data.starttime = data.starttime == null ? 0 : data.starttime.getTime();
			data.endtime =  data.endtime == null ? 0 : data.endtime.getTime();
			var parme = {
					url : PRINCIPAL.PATHS.PRINCIPAL_ADD,
					data : data,
					type : "POST",
					success : function(ret) {
						
						// 修改成功,修改表单备份值data
						if(ret.ok) {
							data.starttime = JFUI.util.Format.date(new Date(data.starttime), "Y-m-d H:i:s");
							data.endtime = JFUI.util.Format.date(new Date(data.endtime), "Y-m-d H:i:s");
							PRINCIPAL.data = data;
						}
						MSG.tip(
								ret.msg
							);
						
						// 加载会签任务数据表格
						GRID.reload("principalGrid");
						
						PRINCIPAL.cancel();
					}
			}
			
			JGBUtils.ajax(parme);
		},
		// 重设表单值
		cancel : function(clear) {
			// 重置表单 
			FORM.reset(
				"principalForm"
			);
			
			// 设置表单中所有表单项的值 
			FORM.setFormValues(
				"principalForm",
				clear ? {}:PRINCIPAL.data
			);
			
			// 禁用和启用表单项 
			FORM.setDisabled(
				"principalForm",
				true
			);
			
		},
		/**
		 * 添加一个代理人
		 */
		addAgent : function() {
			PRINCIPAL.cancel(true);
			PRINCIPAL.update();
			$$("save").handler = PRINCIPAL.saveInsert;
		},
		/**
		 * 删除一个代理人
		 */
		delAgent : function() {
			var row = GRID.getCurrentRowData("principalGrid");
			console.log(row);
			var parme = {
					url : PRINCIPAL.PATHS.PRINCIPAL_DEL + "/" + row.id,
					type : "DELETE",
					success : function(ret) {
						
						// 修改成功,修改表单备份值data
						if(ret.ok) {
							PRINCIPAL.data = {};
						}
						MSG.tip(
								ret.msg
							);
						
						// 加载会签任务数据表格
						GRID.reload("principalGrid");
						
						PRINCIPAL.cancel();
					}
			}
			
			JGBUtils.ajax(parme);
		},
		
		/**
		 * 表格行单击事件
		 */
		rowClick : function() {
			// 得到当前行选中的数据 
			var row = GRID.getCurrentRowData(
				"principalGrid"
			);
			
			row.starttime = JFUI.util.Format.date(new Date(row.starttime), "Y-m-d H:i:s");
			row.endtime = JFUI.util.Format.date(new Date(row.endtime), "Y-m-d H:i:s");
			
			// 记录数据
			PRINCIPAL.data = row;
			
			// 设置表单中所有表单项的值 
			FORM.setFormValues(
				"principalForm",
				row
			);
		},
		/**
		 * 选择被代理人
		 */
		changeAgent : function() {
			var callback = function(e) {
				var participant = e[0];
				
				// 设置代理人
				FORM.setFormValue(
					"agentfrom",
					participant.participant
				);
				FORM.setFormValue(
					"agentfromname",
					participant.text
				);
			}
			
			// 选择办理人
			ParticipantSelector.getView({
				callback : callback
			}, true).show();
		}
}