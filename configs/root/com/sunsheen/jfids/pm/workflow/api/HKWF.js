var HKWF = {

	version : "1.0",
	// url路径统一设置 HKWF.PATHS.
	PATHS : function() {
		
		var HKWF_ROOTPATH = null;
		
		if(typeof ROOTPATH == "undefined") {
			HKWF_ROOTPATH = PM_ROOTPATH;
		}else {
			HKWF_ROOTPATH = ROOTPATH
		}
		
		var basePath = ".";			// 项目基础路径  "http://" + HKWF_ROOTPATH;
		var PM_PATH = basePath + "/com/sunsheen/jfids/pm";	// PM页面资源路径
		var REST_PM_PATH = basePath + "/api/rest/pm";		// PM接口路径
		var REST_WF_PATH = basePath + "/api/rest/workflow";	// 工作流基础路径

		var paths = {
			REST_PM_PATH : REST_PM_PATH,
			REST_WF_PATH : REST_WF_PATH,
			
			// PM rest接口
			INSTANCE : REST_PM_PATH + "/instance",	// 启动流程
			
			// WF instanc rest接口
			
			// WF job rest接口
			TASK_FINISH : REST_WF_PATH + "/job/finish", // 任务完成
			TASK_FINISH_VARS : REST_WF_PATH + "/job/finish-vars", // 任务完成
			TASK_BACK_ROOT : REST_WF_PATH + "/job/root", // 任务回退到发起节点
			TASK_BACK : REST_WF_PATH + "/job/back", // 任务回退到上一节点
			TASK_FREE_JUMP : REST_WF_PATH + "/job/jump", // 自由跳转
			EXCEPTION_EXEC : REST_WF_PATH + "/job/exec/exception", // 异常任务重新提交任务
			GET_JOB_INSTANCE_JOBKEY : REST_WF_PATH + "/job/instance-jobKey", // 根据
			
			// WF task rest接口
			TASK_REPLACE : REST_WF_PATH + "/task/execute", // 任务操作:更改任务业务状态
			HISTORY_TASK : REST_WF_PATH + "/task/history/node", // 获取任务节点历史信息
			HISTORY_PROCESS : REST_WF_PATH + "/task/history/process", // 获取流程历史信息

			// web接口
			HISTORY_INFO : PM_PATH + "/workflow/task/historyInfo.xhtml"
		}

		return paths;
	}(),
	ajax : function(data) {
		$.ajax({
			url : data.url,
			type : data.type || "GET",
			async : data.async || true,
			contentType : data.contentType
					|| "application/x-www-form-urlencoded" + ";charset=utf-8",
			data : data.data || {},
			timeout : data.timeout || 60000,
			success : data.success,
			error : data.error || function(e, messagge) {
				if (messagge == null) {
				} else if (messagge == "timeout") {
					alert(HKWF.url + "请求超时")
				} else if (messagge == "error") {
					alert(e.responseText + "请求错误")
				} else if (messagge == "notmodified") {
					alert(HKWF.url + "notmodified")
				} else if (messagge == "parsererror") {
					alert(HKWF.url + "parsererror")
				}
			}
		});
	},

	// *****************************页面逻辑流方法********************************
	
	/**
	 * 使用key启动流程,并跳过发起节点
	 */
	startSkipProcess : function(name, key, vars, callback,before) {
		
		// 跳过发起节点
		var skip = 1;
		HKWF.startProcess(name, key, vars, callback,before,skip);
	},
	
	startProcess : function(name, key, vars, callback,before,skip) {
		var type;
		var data = {
			name : name,
			key : key
		}
		
		var e = {
				name : name,
				key : key,
				vars : vars
		}
		
		// 执行拦截方法
		if(!HKWF.interceptHandler(e,before)) {
			return;
		}
		
		// 添加参数
		if (((type = typeof vars) != "undefined") && (vars != null)) {
			if (type == "object") {
				vars = JSON.stringify(vars);
			}

			data.vars = vars;
		}
		
		// 添加skip参数
		if(((type = typeof skip) != "undefined") && (skip != null)) {
			data.skip = skip;
		}

		var wrapData = {};
		HKWF.ajax({
			url : HKWF.PATHS.INSTANCE,
			type : "POST",
			data : data,
			success : function(e) {
				if (typeof callback == "function") {
					wrapData.state = "success";
					wrapData.data = e;
					callback.call(this, wrapData)
				}
			},
			error : function(e) {
				if (typeof callback == "function") {
					wrapData.state = "error";
					wrapData.data = e;
					callback.call(this, wrapData)
				}
			}
		})
	},
	/**
	 * 根据流程实例id重新发起流程(模拟)
	 */
	redoProcess : function(instanceId, vars, callback,before) {
		var data = {};
		var url = this.PATHS.TASK_FINISH+"/instance/"+instanceId;
		var wrapData = {};
		var e = {
				instanceId : instanceId,
				vars : vars
		}
		
		// 执行拦截方法
		if(!HKWF.interceptHandler(e,before)) {
			return;
		}
		
		if(vars) {
			if(typeof param == "string") {
				data.vars = vars;
			}else {
				data.vars = JSON.stringify(vars);
			}
		}
		
		HKWF.ajax({
			url : url,
			type : "POST",
			data : data,
			success : function(e) {
				if (typeof callback == "function") {
					wrapData.state = "success";
					wrapData.data = e;
					callback.call(this, wrapData)
				}
			},
			error : function(e) {
				if (typeof callback == "function") {
					wrapData.state = "error";
					wrapData.data = e;
					callback.call(this, wrapData)
				}
			}
		})
	},
	
	/**
	 * 完成任务(已完成)
	 */
	finishTask : function(taskId,param, callback,before) {
		var wrapData = {};
		//console.log(taskId);
		//console.log(param);
		
		var e = {
				taskId : taskId,
				param : param
		}
		
		// 执行拦截方法
		if(!HKWF.interceptHandler(e,before)) {
			return;
		}
		
		HKWF.ajax({
			url : HKWF.PATHS.TASK_FINISH + "/" + taskId,
			type : "POST",
			data : param,
			success : function(e) {
				if (typeof callback == "function") {
					wrapData.state = "success";
					wrapData.data = e;
					callback.call(this, wrapData)
				}
			},
			error : function(e) {
				if (typeof callback == "function") {
					wrapData.state = "error";
					wrapData.data = e;
					callback.call(this, wrapData)
				}
			}
		})
	},
	/**
	 * 完成任务:根据参数完成任务
	 */
	finishTaskVars : function(taskId,comment,execResult,vars, callback,before) {
		var data = {
				comment : comment,
				decisionResult : execResult || 0
		};
		
		if(vars) {
			data.vars = JSON.stringify(vars);
		}
		HKWF.finishTask(taskId,data,callback,before);
		
	},
	
	/**
	 * 完成任务(已完成):只传递备注信息
	 */
	finishTaskComment : function(taskId,comment,execResult, callback,before) {
		HKWF.finishTaskVars(taskId,comment,execResult,null, callback,before);
	},

	/**
	 * 回退流程到发起人(已完成)
	 */
	taskBackRoot : function(taskId,comment, callback,before) {
		var wrapData = {};
		
		var e = {
				taskId : taskId,
				comment : comment
		}
		
		// 执行拦截方法
		if(!HKWF.interceptHandler(e,before)) {
			return;
		}
		
		HKWF.ajax({
			url : HKWF.PATHS.TASK_BACK_ROOT + "/" + taskId,
			type : "POST",
			data : {
				comment : comment
			},
			success : function(e) {
				if (typeof callback == "function") {
					wrapData.state = "success";
					wrapData.data = e;
					callback.call(this, wrapData)
				}
			},
			error : function(e) {
				if (typeof callback == "function") {
					wrapData.state = "error";
					wrapData.data = e;
					callback.call(this, wrapData)
				}
			}
		})
	},
	/**
	 * 回退流程到发起人(已完成)
	 */
	taskBackRootVars : function(taskId,comment,vars, callback,before) {
		var wrapData = {};
		
		var e = {
				taskId : taskId,
				comment : comment,
				vars : vars
		}
		
		// 执行拦截方法
		if(!HKWF.interceptHandler(e,before)) {
			return;
		}
		
		HKWF.ajax({
			url : HKWF.PATHS.TASK_BACK_ROOT + "/" + taskId,
			type : "POST",
			data : {
				comment : comment,
				vars : JSON.stringify(vars)
			},
			success : function(e) {
				if (typeof callback == "function") {
					wrapData.state = "success";
					wrapData.data = e;
					callback.call(this, wrapData)
				}
			},
			error : function(e) {
				if (typeof callback == "function") {
					wrapData.state = "error";
					wrapData.data = e;
					callback.call(this, wrapData)
				}
			}
		})
	},

	/**
	 * 回退流程到上一级处理节点(已完成)
	 */
	taskBack : function(taskId,comment, callback,before) {
		var wrapData = {};
		
		var e = {
				taskId : taskId,
				comment : comment
		}
		// 执行拦截方法
		if(!HKWF.interceptHandler(e,before)) {
			return;
		}
		
		HKWF.ajax({
			url : HKWF.PATHS.TASK_BACK + "/" + taskId,
			type : "POST",
			data : {
				comment : comment
			},
			success : function(e) {
				if (typeof callback == "function") {
					wrapData.state = "success";
					wrapData.data = e;
					callback.call(this, wrapData)
				}
			},
			error : function(e) {
				if (typeof callback == "function") {
					wrapData.state = "error";
					wrapData.data = e;
					callback.call(this, wrapData)
				}
			}
		})
	},
	/**
	 * 回退流程到上一级处理节点(已完成)
	 */
	taskBackVars : function(taskId,comment,vars, callback,before) {
		var wrapData = {};
		
		var e = {
				taskId : taskId,
				comment : comment
		}
		// 执行拦截方法
		if(!HKWF.interceptHandler(e,before)) {
			return;
		}
		
		HKWF.ajax({
			url : HKWF.PATHS.TASK_BACK + "/" + taskId,
			type : "POST",
			data : {
				comment : comment,
				vars : JSON.stringify(vars)
			},
			success : function(e) {
				if (typeof callback == "function") {
					wrapData.state = "success";
					wrapData.data = e;
					callback.call(this, wrapData)
				}
			},
			error : function(e) {
				if (typeof callback == "function") {
					wrapData.state = "error";
					wrapData.data = e;
					callback.call(this, wrapData)
				}
			}
		})
	},
	/**
	 * 自由跳转(未处理)
	 */
	freeJumpTask : function() {
		var urlSuffix = "/" + id + "/destination" + "/" + targetNote;
		var id = wfTaskInfo.currentNodeInfo("id");
		
		if (!id) {
			return;
		}

		var data = {
			comment : "回退任务到上一节点"
		}

		HKWF.ajax({
			url : HKWF.PATHS.TASK_FREE_JUMP + urlSuffix,
			type : "POST",
			data : data,
			success : function(retData) {
				TOPBAR.refresh();
			}
		})
	},
	/**
	 * 任务代办(已处理) operation: 2:回收 4:拒绝 6:转确认 8:任务代办 12:任务协办 14:任务重做
	 */
	taskHandle : function(taskId,operation,participant, callback,before) {
		var wrapData = {};
		participant = participant || [];
		
		var e = {
				taskId : taskId,
				operation : operation,
				participant : participant
		}
		
		// 执行拦截方法
		if(!HKWF.interceptHandler(e,before)) {
			return;
		}
		HKWF.ajax({
			url : HKWF.PATHS.TASK_REPLACE + "/" + taskId + "/" + operation,
			type : "PUT",
			data : {
				participants : JSON.stringify(participant)
			},
			success : function(e) {
				if (typeof callback == "function") {
					wrapData.state = "success";
					wrapData.data = e;
					callback.call(this, wrapData)
				}
			},
			error : function(e) {
				if (typeof callback == "function") {
					wrapData.state = "error";
					wrapData.data = e;
					callback.call(this, wrapData)
				}
			}
		})
	},
	// 任务收回2
	taskRecover : function(taskId, callback,before) {
		HKWF.taskHandle(taskId,2,null, callback,before);
	},
	// 任务拒绝4
	taskReject : function(taskId, callback,before) {
		HKWF.taskHandle(taskId,4,null, callback,before);
	},
	// 任务6:转确认 
	taskComplete : function(taskId, callback,before) {
		HKWF.taskHandle(taskId,6,null, callback,before);
	},
	// 任务8:任务代办
	taskReplace : function(taskId,participant, callback,before) {
		HKWF.taskHandle(taskId,8,participant, callback,before);
	},
	// 任务 12:任务协办
	taskAssist : function(taskId,participant, callback,before) {
		HKWF.taskHandle(taskId,12,participant, callback,before);
	},
	// 任务 14:任务重做
	taskRedo : function(taskId, callback,before) {
		HKWF.taskHandle(taskId,14,null, callback,before);
	},
	
	/**
	 * 显示流程图(已处理) instanceId
	 */
	showProcessImage : function(parame,before) {
		
		if(typeof parame == "string") {
			parame = {
					instanceId : parame
			}
		}
		
		var e = {
				instanceId : parame.instanceId
		}
		
		// 执行拦截方法
		if(!HKWF.interceptHandler(e,before)) {
			return;
		}
		
		if (!parame.instanceId) {
			alert("流程Id不存在");
			return;
		}

		HKWF.show({
			url : HKWF.PATHS.REST_PM_PATH + "/image/instance/" + parame.instanceId + "/svg",
			window : parame.window || window,
			width : parame.width || "1000",
			height : parame.height || 550,
			iconCls : parame.iconCls || "app_fatcow_217_png",
			title : parame.title || "流程图窗口",
			data : parame.data || {},
			maximizable : false,
			minimizable : false
		});
	},
	
	/**
	 * 得到流程历史信息
	 */
	historyProcessInfo : function(instanceId, callback,before) {
		url = HKWF.PATHS.HISTORY_PROCESS + "/" + instanceId + "/0";
		var wrapData = {};
		
		var e = {
				instanceId : instanceId
		}
		
		// 执行拦截方法
		if(!HKWF.interceptHandler(e,before)) {
			return;
		}
		
		HKWF.ajax({
			url : url,
			type : "GET",
			success : function(e) {
				if (typeof callback == "function") {
					wrapData.state = "success";
					wrapData.data = e;
					callback.call(this, wrapData);
				}
			},
			error : function(e) {
				if (typeof callback == "function") {
					wrapData.state = "error";
					wrapData.data = e;
					callback.call(this, wrapData)
				}
			}
		});
	},
	/**
	 * 得到任务节点历史信息
	 */
	historyTaskInfo : function(instanceId,nodeKey, callback,before) {
		var wrapData = {};
		var url = HKWF.PATHS.HISTORY_TASK + "/" + instanceId + "/" + nodeKey;
		
		var e = {
				instanceId : instanceId,
				nodeKey : nodeKey
		}
		
		// 执行拦截方法
		if(!HKWF.interceptHandler(e,before)) {
			return;
		}
		
		HKWF.ajax({
			url : url,
			type : "GET",
			success : function(e) {
				if (typeof callback == "function") {
					wrapData.state = "success";
					wrapData.data = e;
					callback.call(this, wrapData);
				}
			},
			error : function(e) {
				if (typeof callback == "function") {
					wrapData.state = "error";
					wrapData.data = e;
					callback.call(this, wrapData)
				}
			}
		});
	},
	/**
	 * 根据流程实例和节点key获取当前登录人正在运行的此节点任务
	 */
	getTaskByInstanceAndNodeKey : function(instanceId,nodeKey,callback,before) {
		var url = HKWF.PATHS.REST_WF_PATH + "/task/" + instanceId + "/" + nodeKey;
		
		var e = {
			instanceId : instanceId,
			nodeKey : nodeKey
		}
		// 执行拦截方法
		if(!HKWF.interceptHandler(e,before)) {
			return;
		}
		HKWF.ajax({
			url : url,
			type : "GET",
			success : function(e) {
				if (typeof callback == "function") {
					callback.call(this, e);
				}
			},
			error : function(e) {
				if (typeof callback == "function") {
					callback.call(this, e)
				}
			}
		});
	},
	getJobByInstanceAndJobKey : function(instanceId,nodeKey,callback,before) {
		var url = HKWF.PATHS.GET_JOB_INSTANCE_JOBKEY + "/" + instanceId + "/" + nodeKey;
		
		var e = {
			instanceId : instanceId,
			nodeKey : nodeKey
		}
		// 执行拦截方法
		if(!HKWF.interceptHandler(e,before)) {
			return;
		}
		HKWF.ajax({
			url : url,
			type : "GET",
			success : function(e) {
				if (typeof callback == "function") {
					callback.call(this, e);
				}
			},
			error : function(e) {
				if (typeof callback == "function") {
					callback.call(this, e)
				}
			}
		});
	},

	// **********************************非逻辑流方法*************************************
	/**
	 * 显示历史审批信息
	 */
	showHistoryProcess : function(e) {
		
		var instanceid = e.attr("instanceid");
		var nodekey = e.attr("nodekey");
		
		HKWF.show({
			url : HKWF.PATHS.HISTORY_INFO,
			window : window.parent,
			width : 900,
			height : 400,
			iconCls : "app_fatcow_217_png",
			title : "流程历史信息",
			data : {
				instanceid : instanceid,
				nodekey : nodekey
			},
			maximizable : false,
			minimizable : false
		});

	},
	
	/**
	 * 异常任务节点重新提交执行
	 */
	exceptionBeginSumbit : function(data,callback) {
		var wrapData = {};
		HKWF.ajax({
			url : HKWF.PATHS.EXCEPTION_EXEC + "/" + data.jobId,
			data : {},
			type : "post",
			success : function(e) {
				if (typeof callback == "function") {
					wrapData.state = "success";
					wrapData.data = e;
					callback.call(this, wrapData);
				}
			}
		});
	},
	
	//*************************************共享方法区**************************************
	/**
	 * 方法执行前拦截方法,返回false表示拦截失败
	 */
	interceptHandler : function(e,before) {
		if (typeof before == "function") {
			var ret = before(e);

			console.log(ret);
			if (typeof ret == "boolean" && !ret) {
				MSG.tip("按钮拦截失败");
				return false;
			}
		}
		
		return true;
	},
	
	/**
	 * 作用域为当前window下,打开一个子窗口
	 */
	show : function(C) {
		var A = top.StringUtil.autoid20();
		if (C.url.indexOf("?") > 0) {
			C.url += "&_extdialog=true&_r=" + Math.random()
		} else {
			C.url += "?_extdialog=true&_r=" + Math.random()
		}

		var parentWin = C.window || top;
		var dialog = new parentWin.JFUI.Window(
				{
					id : A,
					parentWin : parentWin, // 此属性暂时没有作用
					data : C.data,
					layout : "border",
					width : C.width,
					height : C.height,
					minHeight : 100,
					minWidth : 100,
					closeAction : "close",
					plain : true,
					iconCls : C.iconCls ? C.iconCls : "m_msgwin",
					title : C.title,
					modal : true,
					draggable : C.draggable == false ? false : true,
					resizable : C.resizable ? true : false,
					maximizable : C.maximizable ? true : false,
					minimizable : C.minimizable ? true : false,
					shim : false,
					animCollapse : false,
					constrainHeader : true,
					minimize : function(F) {
						var D = this.viewData;
						if (D) {
							this.tbar.dom.style.display = "";
							this.setSize(D.width, D.height);
							this.setPosition(D.pos[0], D.pos[1]);
							delete this.viewData
						} else {
							this.tbar.dom.style.display = "none";
							var E = this.getSize();
							var G = this.getPosition();
							this.setWidth(255);
							this.setHeight(30);
							this.setPosition(0, 0);
							this.viewData = JFUI.apply({
								pos : G
							}, E)
						}
					},
					items : [ {
						region : "center",
						border : false,
						html : "<iframe id='"
								+ A
								+ "_iframe' width='100%' height='100%' frameborder='0' src='"
								+ C.url + "'></iframe>"
					} ],
					listeners : {
						hide : function() {
							C.callBack ? C.callBack(this.closeParam) : ""
						},
						beforeclose : function() {
							return C.beforeClose ? C
									.beforeClose(this.closeParam) : true
						}
					}
				});
		dialog.show();
	},
	// 调用传入window的子窗口数据接口
	getWindowInterfaceInfo : function(winId, methodName) {

		var data = {};
		var curWindow = null;

		if (winId) {
			curWindow = document.getElementById(winId);
		} else {
			curWindow = window.frameElement.contentWindow;
		}

		if (methodName) {
			if (JFUI.isIE) {
				if (curWindow[methodName]) {
					data = curWindow[methodName]();
				} else {
					// alert(methodName + ":调用方法不存在");
					data.error = "调用的方法不存在";
				}
			} else {
				if (curWindow.contentWindow[methodName]) {
					data = curWindow.contentWindow[methodName]();
				} else {
					// alert(methodName + ":调用方法不存在");
					data.error = "调用的方法不存在";
				}
			}
		} else {
			if (JFUI.isIE) {
				if (curWindow.HKWF_TASK_FINISH_BEFORE) {
					data = curWindow.HKWF_TASK_FINISH_BEFORE();
				} else {
					// alert("子窗口未实现:HKWF_TASK_FINISH_BEFORE方法");
					data.error = "子窗口未实现:HKWF_TASK_FINISH_BEFORE方法";
				}
			} else {
				if (curWindow.contentWindow.HKWF_TASK_FINISH_BEFORE) {
					data = curWindow.contentWindow.HKWF_TASK_FINISH_BEFORE();
				} else {
					// alert("子窗口未实现:HKWF_TASK_FINISH_BEFORE方法");
					data.error = "子窗口未实现:HKWF_TASK_FINISH_BEFORE方法";
				}
			}
		}
   
		if(data.vars){
			data.vars=JSON.stringify(data.vars);
		}
		
		return data;
	}

}

function $$(id) {
	return JFUI.getCmp(id);
}