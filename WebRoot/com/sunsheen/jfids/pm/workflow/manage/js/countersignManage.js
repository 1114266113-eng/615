var COUNTERSIGN_MANAGE = {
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
					DEL_PARTICIPANT : REST_WF_PATH + "/task/participant", // 清除参与者
					UPDATE_TASKASSGIN : REST_WF_PATH + "/task/assignee", // 修改办理人
					GET_COUNTERSIGN : REST_WF_PATH + "/job/countersign", // 清除会签
					DEL_COUNTERSIGN : REST_WF_PATH + "/job/countersign", // 清除会签
					ADD_COUNTERSIGN : REST_WF_PATH + "/job/countersign" // 添加会签人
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
			if(!data.id) {
				MSG.tip(
						"请选择会签任务."
					);
				return;
			}
			var parme = {
					url : COUNTERSIGN_MANAGE.PATHS.UPDATA_MANAGE_TASK_PATH,
					data : data,
					type : "PUT",
					success : function(ret) {
						
						// 修改成功,修改表单备份值data
						if(ret.ok) {
							COUNTERSIGN_MANAGE.data = data;
						}
						MSG.tip(
								ret.msg
							);
						
						// 加载会签任务数据表格
						var jobid = $("#hidJobId").val();
						var countersignUrl = COUNTERSIGN_MANAGE.PATHS.GET_COUNTERSIGN + "/" + jobid;
						GRID.reload("countersignGrid", countersignUrl, {});
						
						COUNTERSIGN_MANAGE.cancel();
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
				COUNTERSIGN_MANAGE.data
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
		gridClick : function() {
			
			// 得到当前行选中的数据 
			var row = GRID.getCurrentRowData(
				"countersignGrid"
			);
			
			row.startTime = JFUI.util.Format.date(new Date(row.startTime), "Y-m-d H:i:s");
			if(row.type == 4) {
				row.typeName = "会签任务";
			}
			
			COUNTERSIGN_MANAGE.data = row;
			
			// 设置表单中所有表单项的值 
			FORM.setFormValues(
				"taskForm",
				row
			);
		},
		// 修改会签人
		updateCountersign : function(e) {
			var row = GRID.getCurrentRowData("countersignGrid");
			
			var callback = function(e) {
				var parme = {};

				var taskId = row.id;
				parme.url = COUNTERSIGN_MANAGE.PATHS.UPDATE_TASKASSGIN;
				parme.data = {
					id : e[0].participant,
					name : e[0].text,
					taskId : taskId
				};
				parme.type = "PUT";
				parme.success = function(result) {

					MSG.tip(result.msg);

					if (result.ok) {

						// 加载grid数据
						GRID.reload("countersignGrid");
					}

				};

				COUNTERSIGN_MANAGE.excuteUpdate(parme);

			}
			// 选择办理人
			ParticipantSelector.getView({
				callback : callback
			}, true).show();
			
		},
		// 添加会签人
		addCountersign : function() {
			
			var callback = function(e) {
				var parme = {};
				
				var jobId = $("#hidJobId").val();
				parme.url = COUNTERSIGN_MANAGE.PATHS.ADD_COUNTERSIGN;
				parme.data = {
						participant : e[0].participant,
						participantName : e[0].text,
						type : e[0].type,
						jobId : jobId
						
				};
				parme.type = "POST";
				parme.success = function(result) {
					
					MSG.tip(result.msg);
					
					GRID.reload("countersignGrid");
					
				};
				
				COUNTERSIGN_MANAGE.excuteUpdate(parme);
				
			}
			
			// 选择办理人
			ParticipantSelector.getView({
				callback : callback
			}, true).show();
			
		},
		// 删除会签人
		delCountersign : function() {
			var row = GRID.getCurrentRowData("countersignGrid");
			var parme = {};
			
			parme.url = COUNTERSIGN_MANAGE.PATHS.DEL_COUNTERSIGN + "/" + row.id;
			parme.type = "DELETE";
			parme.success = function(result) {
				
				MSG.tip(result.msg);
				
				GRID.reload("countersignGrid");
				
				COUNTERSIGN_MANAGE.data = {};
				COUNTERSIGN_MANAGE.cancel();
			};
			
			COUNTERSIGN_MANAGE.excuteUpdate(parme);
			
		},
		excuteUpdate : function(data) {

			JGBUtils.ajax(data);
		}
}