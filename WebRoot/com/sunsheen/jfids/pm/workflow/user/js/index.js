var PM_USER = {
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
					AGENT_MANAGE_PATH : PM_PATH + "/workflow/user/agentManage.xhtml",		// 代理设置页面
					PRINCIPAL_MANAGE_PATH : PM_PATH + "/workflow/user/principalManage.xhtml",		// 代理设置页面
					COUNTERSIGN_MANAGE_PATH : PM_PATH + "/workflow/user/countersignManage.xhtml"		// 代理设置页面
			}

			return paths;
		}(),
		
		/**
		 * 代理设置
		 */
		agentClick : function() {
			/*var row = GRID.getCurrentRowData(
					"GridTasks"
				);*/
			var data = {
					
			}
			data.url = PM_USER.PATHS.AGENT_MANAGE_PATH;
			data.width = 811;
			data.height = 462;
			data.title = "代理设置";
			JGBUtils.show({
				url : data.url,
				window : window,
				width : data.width,
				height : data.height,
				iconCls : "app_fatcow_217_png",
				title : data.title,
				data : {},
				maximizable : false,
				minimizable : false
			});
		},
		/**
		 * 被代理设置
		 */
		principalClick : function() {
			/*var row = GRID.getCurrentRowData(
					"GridTasks"
				);*/
			var data = {
					
			}
			data.url = PM_USER.PATHS.PRINCIPAL_MANAGE_PATH;
			data.width = 811;
			data.height = 462;
			data.title = "被代理设置";
			JGBUtils.show({
				url : data.url,
				window : window,
				width : data.width,
				height : data.height,
				iconCls : "app_fatcow_217_png",
				title : data.title,
				data : {},
				maximizable : false,
				minimizable : false
			});
		},
		/**
		 * 任务会签设置
		 */
		countersignClick : function() {
			/*var row = GRID.getCurrentRowData(
					"GridTasks"
				);*/
			var data = {
					
			}
			data.url = PM_USER.PATHS.COUNTERSIGN_MANAGE_PATH;
			data.width = 811;
			data.height = 783;
			data.title = "任务会签设置";
			JGBUtils.show({
				url : data.url,
				window : window,
				width : data.width,
				height : data.height,
				iconCls : "app_fatcow_217_png",
				title : data.title,
				data : {},
				maximizable : false,
				minimizable : false
			});
		}
}