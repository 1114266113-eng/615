var MANAGE = {
		PATHS : function() {
			
			var HKWF_ROOTPATH = null;
			
			if(typeof ROOTPATH == "undefined") {
				HKWF_ROOTPATH = PM_ROOTPATH;
			}else {
				HKWF_ROOTPATH = ROOTPATH
			}
			
			var basePath = "http://" + HKWF_ROOTPATH;
			var PM_PATH = basePath + "/com/sunsheen/jfids/pm";

			var paths = {
					ASSIGNEE_PATH : PM_PATH + "/workflow/manage/assigneeManage.xhtml",		// 节点办理人修改页面
					PARTICIPANT_PATH : PM_PATH + "/workflow/manage/participantManage.xhtml",		// 节点办理人修改页面
					COUNTERSIGN_PATH : PM_PATH + "/workflow/manage/countersignManage.xhtml",		// 节点办理人修改页面
					IMAGE_PATH : basePath + "/api/rest/pm/image/instance/"							// 流程图url
			}

			return paths;
		}(),
		treeClick : function(e) {
			
			// 不是叶子节点
			if(!e.leaf) {
				return;
			}
			
			var instanceId = e.attributes.data.id;
			var url = "./api/rest/workflow/task/processid/" + instanceId;
			
			// 加载数据表格
			GRID.reload(
					"GridTasks",
					url,
					{}
				); 
		},
		/**
		 * 根绝流程名称查询正在运行的流程数据
		 */
		queryByName : function (e) {
			
			var tree = $$(e.id);
			
			tree.loader.baseParams.processName = $("#processLikeName").val();
			
			tree.root.reload(function(e) {
				//$text.val(1);
			});
		},
		/**
		 * 双击数据列表显示委托人页面
		 */
		showParticipantPage : function(e) {
			var row = GRID.getCurrentRowData(
					"GridTasks"
				);
			
			// 根据节点类型来显示不同的详情页面
			var data = {};
			if(row.taskType == "单人任务") {
				data.url = MANAGE.PATHS.ASSIGNEE_PATH;
				data.width = 811;
				data.height = 510;
				data.title = "任务办理人修改";
			}else if(row.taskType == "多人任务") {
				data.url = MANAGE.PATHS.PARTICIPANT_PATH;
				data.width = 811;
				data.height = 520;
				data.title = "任务办理人修改";
			}else if(row.taskType == "会签任务") {
				data.url = MANAGE.PATHS.COUNTERSIGN_PATH;
				data.width = 811;
				data.height = 520;
				data.title = "任务会签修改";
			}else {
				return;
			}
			
			JGBUtils.show({
				url : data.url,
				window : window,
				width : data.width,
				height : data.height,
				iconCls : "app_fatcow_217_png",
				title : data.title,
				data : row,
				maximizable : false,
				minimizable : false
			});
		}


}