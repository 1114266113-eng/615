var PARTICIPANT_MANAGE = {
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
					UPDATA_MANAGE_TASK_PATH : REST_WF_PATH + "/task/manageTask",	// 表单更新
					ADD_PARTICIPANT : REST_WF_PATH + "/task/participant", // 追加参与者
					DEL_PARTICIPANT : REST_WF_PATH + "/task/participant" // 清除参与者
			}

			return paths;
		}(),
		
		// 表单备份数据
		data : {},
		
		// 更新表单操作,打开修改表单
		update : function() {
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
					url : PARTICIPANT_MANAGE.PATHS.UPDATA_MANAGE_TASK_PATH,
					data : data,
					type : "PUT",
					success : function(ret) {
						
						// 修改成功,修改表单备份值data
						if(ret.ok) {
							PARTICIPANT_MANAGE.data = data;
						}
						MSG.tip(
								ret.msg
							);
						
						PARTICIPANT_MANAGE.cancel();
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
				PARTICIPANT_MANAGE.data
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
		},
		// 修改参与者
		updateParticipant : function(e) {
			var row = GRID.getCurrentRowData("participantGrid");

			var callback = function(e) {

				var parme = {};

				row.participant = e[0].participant;
				row.participantName = e[0].text;
				parme.url = PARTICIPANT_MANAGE.PATHS.UPDATE_PARTICIPANT;
				parme.data = row;
				parme.type = "PUT";
				parme.success = function(result) {

					MSG.tip(result.msg);

					if (result.ok) {

						// 加载grid数据
						GRID.reload("participantGrid");
					}

				};

				// 根据用户ID查询数据库，然后再设置用户
				PARTICIPANT_MANAGE.excuteUpdate(parme);

			}
			// 选择办理人
			ParticipantSelector.getView({
				callback : callback
			}, true).show();

		},
		// 添加参与者
		addParticipant : function() {

			var callback = function(e) {
				var parme = {};

				var taskid = PARTICIPANT_MANAGE.data.id;
				parme.url = PARTICIPANT_MANAGE.PATHS.ADD_PARTICIPANT;
				parme.data = {
					participant : e[0].participant,
					participantName : e[0].text,
					type : e[0].type,
					taskid : taskid
				};
				parme.type = "POST";
				parme.success = function(result) {

					MSG.tip(result.msg);

					GRID.reload("participantGrid");

				};

				PARTICIPANT_MANAGE.excuteUpdate(parme);

			}

			// 选择办理人
			ParticipantSelector.getView({
				callback : callback
			}, true).show();

		},
		delParticipant : function() {
			var row = GRID.getCurrentRowData("participantGrid");
			var parme = {};
			
			parme.url = PARTICIPANT_MANAGE.PATHS.DEL_PARTICIPANT + "/" + row.id;
			parme.type = "DELETE";
			parme.success = function(result) {

				MSG.tip(result.msg);

				GRID.reload("participantGrid");

			};

			PARTICIPANT_MANAGE.excuteUpdate(parme);

		},
		excuteUpdate : function(data) {

			JGBUtils.ajax(data);
		}
}