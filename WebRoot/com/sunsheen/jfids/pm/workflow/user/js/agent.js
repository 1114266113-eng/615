var AGENT = {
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
					AGENT_UPDATE : REST_WF_PATH + "/manager/agent/update",		// 代理设置页面
					AGENT_ADD : REST_WF_PATH + "/manager/agent/add",		// 代理设置页面
					AGENT_DEL : REST_WF_PATH + "/manager/agent/delete"		// 代理设置页面
			}

			return paths;
		}(),
		data : {},
		// 更新表单操作,打开修改表单
		update : function() {
			// 禁用和启用表单项 
			FORM.setDisabled(
				"agentForm",
				false
			);
			$$("save").handler = AGENT.saveUpdate;
		},
		/**
		 * 保存修改
		 */
		saveUpdate : function() {
			var data = FORM.getFormDataMapping(
					"agentForm"
				);
			
			if(!data.id) {
				MSG.tip(
						"请选择代理数据."
					);
				return;
			}
			
			data.starttime = data.starttime.getTime();
			data.endtime = data.endtime.getTime();
			var parme = {
					url : AGENT.PATHS.AGENT_UPDATE,
					data : data,
					type : "PUT",
					success : function(ret) {
						
						// 修改成功,修改表单备份值data
						if(ret.ok) {
							data.starttime = JFUI.util.Format.date(new Date(data.starttime), "Y-m-d H:i:s");
							data.endtime = JFUI.util.Format.date(new Date(data.endtime), "Y-m-d H:i:s");
							AGENT.data = data;
						}
						MSG.tip(
								ret.msg
							);
						
						// 加载会签任务数据表格
						GRID.reload("agentGrid");
						
						AGENT.cancel();
					}
			}
			
			JGBUtils.ajax(parme);
		},
		/**
		 * 保存插入
		 */
		saveInsert : function() {
			var data = FORM.getFormDataMapping(
					"agentForm"
				);
			if(!data.agentto) {
				MSG.tip(
						"请填写代理数据."
					);
				return;
			}
			data.starttime = data.starttime == null ? 0 : data.starttime.getTime();
			data.endtime =  data.endtime == null ? 0 : data.endtime.getTime();
			var parme = {
					url : AGENT.PATHS.AGENT_ADD,
					data : data,
					type : "POST",
					success : function(ret) {
						
						// 修改成功,修改表单备份值data
						if(ret.ok) {
							data.starttime = JFUI.util.Format.date(new Date(data.starttime), "Y-m-d H:i:s");
							data.endtime = JFUI.util.Format.date(new Date(data.endtime), "Y-m-d H:i:s");
							AGENT.data = data;
						}
						MSG.tip(
								ret.msg
							);
						
						// 加载会签任务数据表格
						GRID.reload("agentGrid");
						
						AGENT.cancel();
					}
			}
			
			JGBUtils.ajax(parme);
		},
		// 重设表单值
		cancel : function(clear) {
			// 重置表单 
			FORM.reset(
				"agentForm"
			);
			
			// 设置表单中所有表单项的值 
			FORM.setFormValues(
				"agentForm",
				clear ? {}:AGENT.data
			);
			
			// 禁用和启用表单项 
			FORM.setDisabled(
				"agentForm",
				true
			);
			
		},
		/**
		 * 添加一个代理人
		 */
		addAgent : function() {
			AGENT.cancel(true);
			AGENT.update();
			$$("save").handler = AGENT.saveInsert;
		},
		/**
		 * 删除一个代理人
		 */
		delAgent : function() {
			var row = GRID.getCurrentRowData("agentGrid");
			console.log(row);
			var parme = {
					url : AGENT.PATHS.AGENT_DEL + "/" + row.id,
					type : "DELETE",
					success : function(ret) {
						
						// 修改成功,修改表单备份值data
						if(ret.ok) {
							AGENT.data = {};
						}
						MSG.tip(
								ret.msg
							);
						
						// 加载会签任务数据表格
						GRID.reload("agentGrid");
						
						AGENT.cancel();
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
				"agentGrid"
			);
			
			row.starttime = JFUI.util.Format.date(new Date(row.starttime), "Y-m-d H:i:s");
			row.endtime = JFUI.util.Format.date(new Date(row.endtime), "Y-m-d H:i:s");
			
			// 记录数据
			AGENT.data = row;
			
			// 设置表单中所有表单项的值 
			FORM.setFormValues(
				"agentForm",
				row
			);
		},
		/**
		 * 选择代理人
		 */
		changeAgent : function() {
			var callback = function(e) {
				var participant = e[0];
				
				// 设置代理人
				FORM.setFormValue(
					"agentto",
					participant.participant
				);
				FORM.setFormValue(
					"agenttoname",
					participant.text
				);
			}
			
			// 选择办理人
			ParticipantSelector.getView({
				callback : callback
			}, true).show();
		}
}