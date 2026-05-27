var TASK_COUNTERSIGN = {
		DESC : "用户设置会签规则js对象:com/sunsheen/jfids/pm/workflow/user/js/countersign.js",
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
					// 会签任务
					LOAD_TASK_COUNTERSIGNS : REST_WF_PATH + "/task/taskCountersigns",		// 获取会签任务
					
					// 会签规则
					TASK_STRATEGY : REST_WF_PATH + "/task/strategy",	// 保存或者修改,会签规则
					GET_TASK_STRATEGY : REST_WF_PATH + "/task/strategy",	// 获取会签规则
					
					// 任务会签(子会签任务)
					UPDATE_COUNTERSIGNS : REST_WF_PATH + "/task/assignee",		// 更新任务会签
					DEL_COUNTERSIGNS : REST_WF_PATH + "/task/delete",		// 删除任务会签
					ADD_COUNTERSIGNS : REST_WF_PATH + "/task/add"		// 添加任务会签
			}

			return paths;
		}(),
		CONSTANT : function (){
			
			return {
				// 策略
				NUMBER : "0",		// 按数量
				PERCENT : "2",	// 按百分比
				
				// 决策方式
				COMMON : "0", 	// 无
				PASS : "2",		// 通过
				REFUSE : "4" 		// 拒绝
			}
		}(),
		data : {},
		
		// 更新表单操作,打开表单
		update : function() {
			
			// 提示选择会签数据
			var ret = TASK_COUNTERSIGN.checkTip();
			if(ret == false) {
				return;
			}
			
			// 打开表单修改
			FORM.setFieldDisabled(
					"strategyForm",
					false
			);
			
			var rule = TASK_COUNTERSIGN.data.rule;
			if(rule == TASK_COUNTERSIGN.CONSTANT.NUMBER) {
				FORM.setFieldDisabled(
						"percentInput",
						true
				);
			}else if(rule == TASK_COUNTERSIGN.CONSTANT.PERCENT) {
				FORM.setFieldDisabled(
						"numberInput",
						true
				);
			}
			
		},
		/**
		 * 保存当前修改的表单到数据库(新增\更新)
		 */
		save : function() {
			
			var data = TASK_COUNTERSIGN.getFormData();
			if(data == false) {
				return;
			}
			
			// ajax请求参数设置
			var parme = {
					url : TASK_COUNTERSIGN.PATHS.TASK_STRATEGY,
					data : data,
					success : function(ret) {
						
						TREE.reload("taskCountersignTree");
						
						// 提示信息 
						MSG.tip(
								ret.msg
							);
						
						TASK_COUNTERSIGN.data = {
								id : "",
								rule : 4,
								method : 0
						}
						
						TASK_COUNTERSIGN.cancel();
						FORM.setFormValue("percentInput",0);
						FORM.setFormValue("numberInput",0);
					}
			};
			
			// 判断执行方式(新增\更新)
			if(data.id == null || data.id == "") {
				// 新增
				parme.type = "POST";
			}else {
				// 更新
				parme.type = "PUT";
			}
			
			TASK_COUNTERSIGN.excute(parme);
		},
		/**
		 * 重设表单值:恢复到备份值
		 */
		cancel : function() {
			TASK_COUNTERSIGN.setFormData(TASK_COUNTERSIGN.data);
			
			// 禁用和启用表单项 
			FORM.setDisabled(
				"strategyForm",
				true
			);
		},
		/**
		 * 获取表单数据返回(执行校验),返回false表示校验失败
		 */
		getFormData : function() {
			// 提示选择会签数据
			var row = TASK_COUNTERSIGN.checkTip();
			
			if(row == false) {
				return false;
			}
			// 决策值:默认全部完成
			var value = 4;
			
			// 决策方式
			var method = FORM.getRadioValue(
					"strategyMethod"
			);
			
			// 策略模式
			var rule = FORM.getRadioValue(
				"strategyRule"
			);
			
			// 根据单选按钮获取决策值
			switch(rule) {
			case TASK_COUNTERSIGN.CONSTANT.NUMBER : 
				value = FORM.getFormValue(
						"numberInput"
					);
				break;
			case TASK_COUNTERSIGN.CONSTANT.PERCENT : 
				value = FORM.getFormValue(
						"percentInput"
					);
				break;
			}
			
			// 校验失败
			if(!FORM.valid("strategyForm")) {
				MSG.tip(
						"请输入正确策略值"
					);
				return false;
			}
			
			// 封装策略数据
			var data = {
					taskid : row.id,
					rule : rule,
					method : method,
					rulevalue : value
			}
			data.id = FORM.getFormValue(
					"id"
			);
			
			return data;
		},
		/**
		 * 根据会签规则实体信息,设置表单值
		 */
		setFormData : function(data) {
			
			if(data == null) {
				return;
			}
			
			var rule = data.rule;
			FORM.setFormValue("id",data.id);
			FORM.setRadioValue("strategyForm","strategyRule",rule);
			
			// 设置value
			if(rule == TASK_COUNTERSIGN.CONSTANT.NUMBER) {
				FORM.setFormValue("numberInput",data.rulevalue);
			}else if(rule == TASK_COUNTERSIGN.CONSTANT.PERCENT) {
				FORM.setFormValue("percentInput",data.rulevalue);
			}
			
			// 设置method
			FORM.setRadioValue("strategyForm","strategyMethod",data.method);
			
		},
		/**
		 * 会签任务节点选择事件(tree)
		 */
		treeClick : function() {
			var count = 0;
			
			// 使用interval计时器来解决获取tree数据异步(延迟)的问题
			var interval = setInterval(function() {
				count++;
				// 得到结点所有的数据 
				var data = TREE.getCurrentNodeDatas(
					"taskCountersignTree"
				);
				if(data != null) {
					clearInterval(interval);
					
					// 加载任务会签表格数据
					var participantUrl = TASK_COUNTERSIGN.PATHS.LOAD_TASK_COUNTERSIGNS + "/" + data.id;
					GRID.reload("participantGrid", participantUrl, {});
					
					// 设置会签规则表单
					TASK_COUNTERSIGN.loadFormData(data.id);
				}
				if(count > 3) {
					clearInterval(interval);
					MSG.tip(
							"请再次选择会签任务"
						);
					return;
				}
			},100);
			
		},
		/**
		 * 加载表单任务会签规则
		 */
		loadFormData : function(taskId) {
			var parme = {};
			parme.url = TASK_COUNTERSIGN.PATHS.GET_TASK_STRATEGY + "/" + taskId;
			parme.type = "GET";
			parme.success = function(result) {

				if(result != null) {
					// 备份form数据
					TASK_COUNTERSIGN.data = result;
					
					// 根据得到的会签规则数据设置form数据
					TASK_COUNTERSIGN.setFormData(result);
				}

			};

			TASK_COUNTERSIGN.excute(parme);
		},
		/**
		 * 根据taskid修改办理人
		 */
		updateParticipant : function(e) {
			var row = GRID.getCurrentRowData("participantGrid");

			var callback = function(e) {

				var parme = {};

				row.taskId = row.id;
				row.id = e[0].participant;
				row.name = e[0].text;
				parme.url = TASK_COUNTERSIGN.PATHS.UPDATE_COUNTERSIGNS;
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
				TASK_COUNTERSIGN.excute(parme);

			}
			// 选择办理人
			ParticipantSelector.getView({
				callback : callback
			}, true).show();

		},
		/**
		 * 根据父会签任务信息新增一个任务会签
		 */
		addParticipant : function() {

			var callback = function(e) {
				var parme = {};

				var nodeData = TREE.getCurrentNodeDatas(
						"taskCountersignTree"
					);
				
				if(nodeData == null) {
					return;
				}
				
				var data = {
						assignee : e[0].participant,
						assigneeName : e[0].text
				}
				parme.url = TASK_COUNTERSIGN.PATHS.ADD_COUNTERSIGNS + "/" + nodeData.id;
				parme.data = data;
				parme.type = "POST";
				parme.success = function(result) {

					MSG.tip(result.msg);

					GRID.reload("participantGrid");

				};

				TASK_COUNTERSIGN.excute(parme);

			}

			// 选择办理人
			ParticipantSelector.getView({
				callback : callback
			}, true).show();

		},
		/**
		 * 删除一条任务会签记录
		 */
		delParticipant : function() {
			var row = GRID.getCurrentRowData("participantGrid");
			var parme = {};
			
			parme.url = TASK_COUNTERSIGN.PATHS.DEL_COUNTERSIGNS + "/" + row.id;
			parme.type = "DELETE";
			parme.success = function(result) {

				MSG.tip(result.msg);

				GRID.reload("participantGrid");

			};

			TASK_COUNTERSIGN.excute(parme);

		},
		excute : function(data) {

			JGBUtils.ajax(data);
		},
		
		
		// ***************分页***************
		
		pageSeting : function(curPage) {
			var pageTotle = $("#pageTotle").val();
			
			if(curPage <= 1) {
				// 上一页按钮不可用
				$$("buttonegLast").setDisabled(true);
				if(pageTotle != 1) {
					$$("buttonqzNext").setDisabled(false);
				}
			}else if(curPage >= pageTotle) {
				// 下一页不可用
				$$("buttonqzNext").setDisabled(true);
				if(pageTotle != 1) {
					$$("buttonegLast").setDisabled(false);
				}
			}else {
				$$("buttonegLast").setDisabled(false);
				$$("buttonqzNext").setDisabled(false);
				
			}
		},
		
		// 首页
		pageFirst : function() {
			var $tree = $$("taskCountersignTree");
			var $text = $("#currentPage");
			//var $jobName = $("#jobName");
			
			$tree.loader.baseParams.start = 1;
			$tree.loader.baseParams.limit = "5";
			//$tree.loader.baseParams.jobName = $jobName.val();
			
			$$("taskCountersignTree").root.reload(function(e) {
				$text.val(1);
			});
		},
		// 上一页
		pageLast : function() {
			var $tree = $$("taskCountersignTree");
			var $text = $("#currentPage");
			var queryPage = $text.val()-1;
			var $jobName = $("#jobName");
			if(queryPage <= 0) {
				return;
			}
			
			$tree.loader.baseParams.start = queryPage;
			$tree.loader.baseParams.limit = "5";
			$tree.loader.baseParams.jobName = $jobName.val();
			
			$$("taskCountersignTree").root.reload(function(e) {
				$text.val(queryPage);
			});
			
		},
		// 下一页
		pageNext : function() {
			var $tree = $$("taskCountersignTree");
			var $text = $("#currentPage");
			var queryPage = ($text.val()-0)+1;
			var $pageTotle = $("#pageTotle").val();
			//var $jobName = $("#jobName");
			
			if(queryPage > $pageTotle) {
				return;
			}
			$tree.loader.baseParams.start = queryPage;
			$tree.loader.baseParams.limit = "5";
			//$tree.loader.baseParams.jobName = $jobName.val();
			
			$$("taskCountersignTree").root.reload(function(e) {
				$text.val(queryPage);
			});
		},
		// 尾页
		pageTail : function() {
			var $tree = $$("taskCountersignTree");
			var $text = $("#currentPage");
			var $pageTotle = $("#pageTotle").val();
			//var $jobName = $("#jobName");
			
			$tree.loader.baseParams.start = $pageTotle || 1;
			$tree.loader.baseParams.limit = "5";
			//$tree.loader.baseParams.jobName = $jobName.val();
			
			$$("taskCountersignTree").root.reload(function(e) {
				$text.val($pageTotle);
			});
		},
		/**
		 * 策略百分比数字框校验, >100 设置为100, <0设置为0
		 */
		vaildPercent : function() {
			var failed = true;
			var data = $("#percentInput").val()-0;
			
			if(data > 100) {
				data = 100;
			}else if(data < 0) {
				data = 0;
			}else {
				failed = false;
			}
			
			if(failed) {
				FORM.setFormValue(
						"percentInput",
						data
					);
			}
		},
		/**
		 * 策略完成个数数字框校验,>任务会签数 设置为任务最大会签,<0设置为0
		 */
		vaildNumber : function() {
			
			var failed = true;
			var data = $("#numberInput").val()-0;
			
			var max = $$("gridPage").store.totalLength
			
			if(data > max) {
				data = max;
			}else if(data < 0) {
				data = 0;
			}else {
				failed = false;
			}
			
			if(failed) {
				FORM.setFormValue(
						"numberInput",
						data
				);
			}
		},
		/**
		 * 操作前校验信息
		 */
		checkTip : function() {
			// 得到结点所有的数据 
			var data = TREE.getCurrentNodeDatas(
				"taskCountersignTree"
			);
			if(data == null || data == "null") {
				MSG.tip(
						"请选择会签任务"
					);
				return false;
			}
			
			return data;
		}
}
