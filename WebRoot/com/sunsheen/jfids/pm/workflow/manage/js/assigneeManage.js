var ASSIGNEE_MANAGE = {
		PATHS : function() {
			
			var HKWF_ROOTPATH = null;
			
			if(typeof ROOTPATH == "undefined") {
				HKWF_ROOTPATH = PM_ROOTPATH;
			}else {
				HKWF_ROOTPATH = ROOTPATH
			}
			
			var basePath = "http://" + HKWF_ROOTPATH;
			var REST_WF_PATH = basePath + "/api/rest/workflow";	// 工作流基础路径

			var paths = {
					UPDATA_MANAGE_TASK_PATH : REST_WF_PATH + "/task/manageTask"	// 表单更新
			}

			return paths;
		}(),
		
		// 表单备份数据
		data : {},
		
		// 更新表单操作,打开修改表单
		update : function() {
			// 禁用和启用表单项 
			FORM.setFieldDisabled(
				"assigneeName",
				false
			);
			FORM.setFieldDisabled(
					"actionUrl",
					false
			);
			
		},
		// 保存当前修改的表单到数据库
		save : function() {
			var data = FORM.getFormDataMapping(
					"taskForm"
				);
			var parme = {
					url : ASSIGNEE_MANAGE.PATHS.UPDATA_MANAGE_TASK_PATH,
					data : data,
					type : "PUT",
					success : function(ret) {
						
						// 修改成功,修改表单备份值data
						if(ret.ok) {
							ASSIGNEE_MANAGE.data = data;
						}
						MSG.tip(
								ret.msg
							);
						
						ASSIGNEE_MANAGE.cancel();
					}
			}
			
			JGBUtils.ajax(parme);
		},
		// 重设表单值
		cancel : function() {
			// 重置表单 
			FORM.reset(
				"taskForm"
			);
			
			// 设置表单中所有表单项的值 
			FORM.setFormValues(
				"taskForm",
				ASSIGNEE_MANAGE.data
			);
			
			// 禁用和启用表单项 
			FORM.setDisabled(
				"taskForm",
				true
			);
			
		},
		// 选择办理人
		changeAssignee : function() {
			var callback = function(e) {
				var participant = e[0];
				
				// 设置表单的值（带有表单验证） 
				FORM.setFormValue(
					"assignee",
					participant.participant
				);
				FORM.setFormValue(
					"assigneeName",
					participant.text
				);
			}
			
			// 选择办理人
			ParticipantSelector.getView({
				callback : callback
			}, true).show();
		}
}