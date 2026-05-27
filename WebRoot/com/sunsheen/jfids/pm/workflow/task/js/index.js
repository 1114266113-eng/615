var wfTaskInfo = {
	//global variables ---------------------
	
	/**
	 * 页面缓存池
	 */
	currentNode : "",	// 每次选择tree节点的时候备份当前选中节点
	currentButton : [],	// 备份代办按钮,提供清除操作
	
	/**
	 * 页面常量池
	 */
	SEPARATOR : "separator",	// 分隔符标示
	isInit : {	// 提供给页面加载时解决面板切换事件与tree加载事件冲突
		tree1 : {
			id : "tree1",	// 待领取
			isInit : true
		},
		tree2 : {
			id : "tree2",	// 正在运行
			isInit : true
		},
		tree3 : {
			id : "tree3",	// 已完成
			isInit : true
		},
		tree4 : {
			id : "tree4",	// 委托任务
			isInit : true
		}
	},
	// 当前js访问url
	PATHS : function() {
		var appPath = "http://" + ROOTPATH + "/";			// web根路径
		var restBasePath = "api/rest/pm"; 			// rest根路径
		var restPath = appPath + "api/rest/workflow"; 	// rest根路径
		
		var paths = {
				APP_PATH : appPath,	
				REST_BASE_PATH : restBasePath,
				TASK : restPath + "/task/",
				LOCK : restPath + "/task/lock/",
				UNLOCK : restPath + "/task/unlock/"
		}
		
		return paths;
	}(),
		
	//作者：lenovo
	//创建时间：2017-06-08 16:34:18
	//描述：note点击事件
	workItemSelect:function(node){
		// 添加按钮前先清除上一次添加的按钮
		this.removeButton();
		
		var data = node.attributes.data;
		
		// 事件触发节点为叶子节点
		if(data && node.leaf==true){
			this.currentNode = node;	// 当前节点
			this.currentNode.currentNodePath = node.getPath();	// 当前节点在tree中的路径
			
			// 创建按钮组数据
			var config = [];
			
			var filterArr = [];
			
			var activeTreeId = $$("tabpanelk7Ho").activeTab.id;
			
			// 正在
			if(activeTreeId == this.isInit.tree2.id) {
				// 运行tree面板Filter
				filterArr = ["回退到发起人","回退到上一节点",wfTaskInfo.SEPARATOR,"完成","代办","协办","回收","拒绝","转确认","重做","重新执行"];
			}else if(activeTreeId == this.isInit.tree4.id){
				config.push({id:"button08",text:"回收",iconCls:"wf_btn_recover",handler:wfTaskInfo.taskOperation,handlerName:"recover"});
			}
			
			// 未领取
			if(data.currentState == 0 && !data.assignee ) {
				filterArr = [wfTaskInfo.SEPARATOR,"锁定"];
			}else if(data.currentState == 0 && data.assignee) {
				// 已领取未办理
				filterArr.push("解锁");
			}
			
			// 过滤按钮数据
			config = config.concat(this.typeButtonCreate(data,filterArr));
			
			// 创建按钮
			this.creatButton(config,true);
			// 根据当前节点信息,设置右侧ifram的src
			document.getElementById("formPanel_iframe").src=this.PATHS.TASK + data.id+"/url";
			
		}else {
			wfTaskInfo.cleanBuffer();
			// 当前展开,则关闭
			if(node.isExpanded()) {
				node.collapse();
			}else {
				node.expand("false",true)
			}
			
		}

	},
	// 查看流程图
	showProcessInfo:function(){
		var instanceId = this.currentNodeInfo("instanceId");
		if(!instanceId) {
			return;
		}
		
		HKWF.showProcessImage({instanceId : instanceId});
	},
	
	// 面板切换,重新加载当前树
	treeChange : function(e) {
		var tempId = e.activeTab.id;
		
		wfTaskInfo.cleanBuffer();
		
		if(tempId) {
			if(this.isInit[tempId].isInit) {
				this.isInit[tempId].isInit = false;
				return;
			}
		}
		
		// 初始化分页状态暂时不需要
		/*if(tempId == "tree3") {
			var $tree = $$("tree3");
			$tree.loader.baseParams.start = 1;
			$tree.loader.baseParams.limit = "25";
			$tree.loader.baseParams.jobName = "";
			
			$("#jobDesc").val("");
			$("#jobName").val("");
			$("#currentPage").val(1);
		}*/
		
		TREE.reload(
				tempId
			);
	},
	// 添加按钮
	creatButton : function(config) {
		var toolbar = $$("Panelassb").topToolbar;
		var configArr = [];
		var separatorArr = [];
		
		// 遍历,解析出按钮和分隔符
		if(config && (config instanceof Array)) {
			for(var i = 0; i < config.length; i++) {
				var temp = config[i];
				
				// 分隔符添加
				if(temp == wfTaskInfo.SEPARATOR) {
					var separator = toolbar.addSeparator();
					separatorArr.push(separator);
				}else {
					// 按钮添加
					toolbar.addButton(temp);
					configArr.push(temp);
				}
			}
		}
		
		
		// 备份数据,提供给清除按钮使用
		this.currentButton = this.currentButton.concat(configArr);
		this.currentButton = this.currentButton.concat(separatorArr);
	},
	// 清除按钮
	removeButton : function() {
		var toolbar = $$("Panelassb").topToolbar;
		for(var i = 0; i < this.currentButton.length; i++) {
			var temp = this.currentButton[i];
			if(!temp.text) {
				temp.destroy();
			}else {
				toolbar.remove($$(temp.id));
			}
		}
	},
	// 清除备份信息
	cleanBuffer : function() {
		this.removeButton();
		this.currentNode = null;
	},
	taskOperation : function(e) {
		var data = {};
		var id = wfTaskInfo.currentNodeInfo("id");
		if(!id) {
			return;
		}
		
		data.handlerName = e.initialConfig.handlerName;
		data.id = id;
		data.treeId = wfTaskInfo.currentNode.ownerTree.id;
		data.nodePath = wfTaskInfo.currentNode.currentNodePath.split("/");
		
		// 根据hander参数选择不同方法执行
		switch(data.handlerName) {
			case "root": // 回退到流程发起
				wfTaskInfo.taskBackRoot(data);
				break;
			case "back": // 回退到上一节点
				wfTaskInfo.taskBack(data);
				break;
			case "lockTodo": // 任务锁定
				wfTaskInfo.lockTodo(data);
				break;
			case "unlockTodo": // 任务解锁
				wfTaskInfo.unlockTodo(data);
				break;
			case "finish": // 完成任务
				wfTaskInfo.finishTask(data);
				break;
			case "replace": // 任务代办
				data.operation = 8;
				wfTaskInfo.taskHandle(data);
				break;
			case "assist": // 任务协办
				data.operation = 12;
				wfTaskInfo.taskHandle(data);
				break;
			case "complete": // 转确认
				data.operation = 6;
				wfTaskInfo.taskToComplete(data);
				break;
			case "reject": // 拒绝
				data.operation = 4;
				wfTaskInfo.taskToComplete(data);
				break;
			case "redo": // 重做
				data.operation = 14;
				wfTaskInfo.taskToComplete(data);
				break;
			case "recover": // 回收
				data.operation = 2;
				wfTaskInfo.taskRecover(data);
				break;
			case "beginSumbit": // 重新提交任务
				
				data.jobId = wfTaskInfo.currentNodeInfo("jobId");
				wfTaskInfo.exceptionBeginSumbit(data);
				break;
			default : ;
		}
	},
	// 领取代办任务
	lockTodo : function(data) {
		if(!data) {
			return;
		}
		HKWF.ajax({
			url : wfTaskInfo.PATHS.LOCK + data.id,
			type : "PUT",
			data : {},
			success : function(retData) {
				MSG.tip(
						retData.msg
					);
				
				wfTaskInfo.currentNode.ownerTree.root.reload(function(e) {
					wfTaskInfo.treeStateRollBack(e,data.nodePath);
				});
				wfTaskInfo.cleanBuffer();
			}
		});
	},
	// 取消当前已领取代办任务
	unlockTodo : function(data) {
		if(!data) {
			return;
		}
		
		HKWF.ajax({
			url : wfTaskInfo.PATHS.UNLOCK + data.id,
			type : "PUT",
			data : {},
			success : function(retData) {
				MSG.tip(
						"已取消代办领取"
					);
				
				wfTaskInfo.currentNode.ownerTree.root.reload(function(e) {
					wfTaskInfo.treeStateRollBack(e,data.nodePath);
				});
				wfTaskInfo.cleanBuffer();
			}
		});
	},
	// 完成任务
	finishTask : function(parame) {
		parame.data = HKWF.getWindowInterfaceInfo("formPanel_iframe","HKWF_TASK_FINISH_BEFORE");
		var callback = function(e) {
			//console.log(e);
			if(e.state == "success") {
				MSG.tip(
						e.data.msg
					);
				
				// 刷新树,还原树展开状态,清除按钮
				wfTaskInfo.currentNode.ownerTree.root.reload(function(e) {
					wfTaskInfo.treeStateRollBack(e,parame.nodePath);
				});
				wfTaskInfo.cleanBuffer();
			}else if(e.state == "error") {
				var message = STRINGUTIL.convertToJson(e.data.responseText)
				alert(message.msg);
			}
		}
		//HKWF.finishTaskComment(parame.id,null,null, callback);
		HKWF.finishTask(parame.id,parame.data,callback);
	},
	// 任务回退到发起人
	taskBackRoot : function(parame) {
		parame.data = HKWF.getWindowInterfaceInfo("formPanel_iframe","HKWF_TASK_FINISH_BEFORE");
		var callback = function(e) {
			if(e.state == "success") {
				MSG.tip(
						e.data.msg
				);
				
				// 刷新树,还原树展开状态,清除按钮
				wfTaskInfo.currentNode.ownerTree.root.reload(function(e) {
					wfTaskInfo.treeStateRollBack(e,parame.nodePath);
				});
				wfTaskInfo.cleanBuffer();
			}else if(e.state == "error") {
				var message = STRINGUTIL.convertToJson(e.data.responseText)
				alert(message.msg);
			}
		}
		HKWF.taskBackRoot(parame.id,parame.data.comment,callback);
	},
	// 任务回退到上一节点
	taskBack : function(parame) {
		parame.data = HKWF.getWindowInterfaceInfo("formPanel_iframe","HKWF_TASK_FINISH_BEFORE");
		var callback = function(e) {
			if(e.state == "success") {
				MSG.tip(
						e.data.msg
				);
				
				// 刷新树,还原树展开状态,清除按钮
				wfTaskInfo.currentNode.ownerTree.root.reload(function(e) {
					wfTaskInfo.treeStateRollBack(e,parame.nodePath);
				});
				wfTaskInfo.cleanBuffer();
			}else if(e.state == "error") {
				var message = STRINGUTIL.convertToJson(e.data.responseText)
				alert(message.msg);
			}
			
		}
		HKWF.taskBack(parame.id,parame.data.comment,callback);
	},
	// 任务代办,协办,处理方法
	taskHandle : function(parame) {
		
		var callbackk = function(retData) {
			parame.data = retData;
			
			// 代办处理后回调
			var taskReplaceCallback = function(e) {
				if(e.state == "success") {
					MSG.tip(
							e.data.msg
					);
					
					// 刷新树,还原树展开状态,清除按钮
					wfTaskInfo.currentNode.ownerTree.root.reload(function(e) {
						wfTaskInfo.treeStateRollBack(e,parame.nodePath);
					});
					wfTaskInfo.cleanBuffer();
				}else if(e.state == "error") {
					var message = STRINGUTIL.convertToJson(e.data.responseText)
					alert(message.msg);
				}
			}
			
			// 任务代办,协办,根据operation控制
			// 8:代办	12:协办
			HKWF.taskHandle(parame.id,parame.operation,parame.data,taskReplaceCallback);
		}
		
		// 选择办理人
		ParticipantSelector.getView({callback:callbackk},true).show();
	},
	// 任务转确认
	taskToComplete : function(parame) {
		// 代办处理后回调
		var taskReplaceCallback = function(e) {
			if(e.state == "success") {
				MSG.tip(
						e.data.msg
				);
				
				// 刷新树,还原树展开状态,清除按钮
				wfTaskInfo.currentNode.ownerTree.root.reload(function(e) {
					wfTaskInfo.treeStateRollBack(e,parame.nodePath);
				});
				wfTaskInfo.cleanBuffer();
			}else if(e.state == "error") {
				var message = STRINGUTIL.convertToJson(e.data.responseText)
				alert(message.msg);
			}
		}
		
		// 任务转确认 operation:6
		HKWF.taskHandle(parame.id,parame.operation,null,taskReplaceCallback);
	},
	// 任务拒绝
	taskReject : function(parame) {
		// 代办处理后回调
		var taskReplaceCallback = function(e) {
			if(e.state == "success") {
				MSG.tip(
						e.data.msg
				);
				
				// 刷新树,还原树展开状态,清除按钮
				wfTaskInfo.currentNode.ownerTree.root.reload(function(e) {
					wfTaskInfo.treeStateRollBack(e,parame.nodePath);
				});
				wfTaskInfo.cleanBuffer();
			}else if(e.state == "error") {
				var message = STRINGUTIL.convertToJson(e.data.responseText)
				alert(message.msg);
			}
		}
		
		// 任务拒绝 operation:4
		HKWF.taskHandle(parame.id,parame.operation,null,taskReplaceCallback);
	},
	// 任务重做
	taskReject : function(parame) {
		// 代办处理后回调
		var taskReplaceCallback = function(e) {
			if(e.state == "success") {
				MSG.tip(
						e.data.msg
				);
				
				// 刷新树,还原树展开状态,清除按钮
				wfTaskInfo.currentNode.ownerTree.root.reload(function(e) {
					wfTaskInfo.treeStateRollBack(e,parame.nodePath);
				});
				wfTaskInfo.cleanBuffer();
			}else if(e.state == "error") {
				var message = STRINGUTIL.convertToJson(e.data.responseText)
				alert(message.msg);
			}
		}
		
		// 任务拒绝 operation:14
		HKWF.taskHandle(parame.id,parame.operation,null,taskReplaceCallback);
	},
	// 任务回收
	taskRecover : function(parame) {
		// 代办处理后回调
		var taskReplaceCallback = function(e) {
			if(e.state == "success") {
				MSG.tip(
						e.data.msg
				);
				
				// 刷新树,还原树展开状态,清除按钮
				wfTaskInfo.currentNode.ownerTree.root.reload(function(e) {
					wfTaskInfo.treeStateRollBack(e,parame.nodePath);
				});
				wfTaskInfo.cleanBuffer();
			}else if(e.state == "error") {
				var message = STRINGUTIL.convertToJson(e.data.responseText)
				alert(message.msg);
			}
		}
		
		// 任务回收 operation:2
		HKWF.taskHandle(parame.id,parame.operation,null,taskReplaceCallback);
	},
	// 重新执行
	exceptionBeginSumbit : function(parame) {
		
		var callback = function(e) {
			
			if(e.state == "success") {
				MSG.tip(
						e.data.msg
				);
				
				
				// 刷新树,还原树展开状态,清除按钮
				wfTaskInfo.currentNode.ownerTree.root.reload(function(e) {
					wfTaskInfo.treeStateRollBack(e,parame.nodePath);
				});
				wfTaskInfo.cleanBuffer();
			}else if(e.state == "error") {
				var message = STRINGUTIL.convertToJson(e.data.responseText)
				alert(message.msg);
			}
		}
		
		
		HKWF.exceptionBeginSumbit(parame,callback);
	},
	// 查询
	historyQuery : function() {
		var jobDesc = $("#jobDesc").val();
		$("#jobName").val(jobDesc);
		wfTaskInfo.pageFirst();
	},
	// 刷新
	refresh : function() {
		var $tree = $$("tree3");
		$tree.loader.baseParams.start = 1;
		$tree.loader.baseParams.limit = "25";
		$tree.loader.baseParams.jobName = "";
		
		$("#jobDesc").val("");
		$("#jobName").val("");
		$("#currentPage").val(1);
		
		TREE.reload(
				"tree3"
			);
	},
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
	// ***************分页***************
	// 首页
	pageFirst : function() {
		var $tree = $$("tree3");
		var $text = $("#currentPage");
		var $jobName = $("#jobName");
		
		$tree.loader.baseParams.start = 1;
		$tree.loader.baseParams.limit = "25";
		$tree.loader.baseParams.jobName = $jobName.val();
		
		$$("tree3").root.reload(function(e) {
			$text.val(1);
		});
		wfTaskInfo.cleanBuffer();
	},
	// 上一页
	pageLast : function() {
		var $tree = $$("tree3");
		var $text = $("#currentPage");
		var queryPage = $text.val()-1;
		var $jobName = $("#jobName");
		if(queryPage <= 0) {
			return;
		}
		
		$tree.loader.baseParams.start = queryPage;
		$tree.loader.baseParams.limit = "25";
		$tree.loader.baseParams.jobName = $jobName.val();
		
		$$("tree3").root.reload(function(e) {
			$text.val(queryPage);
		});
		wfTaskInfo.cleanBuffer();
		
	},
	// 下一页
	pageNext : function() {
		var $tree = $$("tree3");
		var $text = $("#currentPage");
		var queryPage = ($text.val()-0)+1;
		var $pageTotle = $("#pageTotle").val();
		var $jobName = $("#jobName");
		
		if(queryPage > $pageTotle) {
			return;
		}
		$tree.loader.baseParams.start = queryPage;
		$tree.loader.baseParams.limit = "25";
		$tree.loader.baseParams.jobName = $jobName.val();
		
		$$("tree3").root.reload(function(e) {
			$text.val(queryPage);
		});
		wfTaskInfo.cleanBuffer();
	},
	// 尾页
	pageTail : function() {
		var $tree = $$("tree3");
		var $text = $("#currentPage");
		var $pageTotle = $("#pageTotle").val();
		var $jobName = $("#jobName");
		
		$tree.loader.baseParams.start = $pageTotle || 1;
		$tree.loader.baseParams.limit = "25";
		$tree.loader.baseParams.jobName = $jobName.val();
		
		$$("tree3").root.reload(function(e) {
			$text.val($pageTotle);
		});
		wfTaskInfo.cleanBuffer();
	},
	
	// 设置或者获取当前选中节点信息
	currentNodeInfo : function(key,newValue) {
		var value;
		var data = wfTaskInfo.currentNode ? wfTaskInfo.currentNode.attributes.data : false;
		if(data) {
			value = data[key];
			if(newValue) {
				data[key] = newValue;
			}
		}else {
			alert("流程信息未选中");
			return false;
		}
		
		return value;
	},
	// 根据不同的类型添加不同的节点
	typeButtonCreate : function(data,filterArr) {
		var staticButtons = {
			"正常" : [	
			            {id:"button01",text:"回退到发起人",iconCls:"wf_btn_root",handler:wfTaskInfo.taskOperation,handlerName:"root"},
			            {id:"button02",text:"回退到上一节点",iconCls:"wf_btn_back",handler:wfTaskInfo.taskOperation,handlerName:"back"},
			            wfTaskInfo.SEPARATOR,
			            {id:"button03",text:"锁定",iconCls:"wf_btn_lock",handler:wfTaskInfo.taskOperation,handlerName:"lockTodo"},
			            {id:"button04",text:"解锁",iconCls:"wf_btn_unlock",handler:wfTaskInfo.taskOperation,handlerName:"unlockTodo"},
			            {id:"button05",text:"完成",iconCls:"wf_btn_finish",handler:wfTaskInfo.taskOperation,handlerName:"finish"},
			            {id:"button06",text:"代办",iconCls:"wf_btn_replace",handler:wfTaskInfo.taskOperation,handlerName:"replace"},
			            {id:"button07",text:"协办",iconCls:"wf_btn_assist",handler:wfTaskInfo.taskOperation,handlerName:"assist"}
			           ],
			"回收"	: [
						{id:"button01",text:"回退到发起人",iconCls:"wf_btn_root",handler:wfTaskInfo.taskOperation,handlerName:"root"},
						{id:"button02",text:"回退到上一节点",iconCls:"wf_btn_back",handler:wfTaskInfo.taskOperation,handlerName:"back"},
						wfTaskInfo.SEPARATOR,
						{id:"button03",text:"锁定",iconCls:"wf_btn_lock",handler:wfTaskInfo.taskOperation,handlerName:"lockTodo"},
						{id:"button04",text:"解锁",iconCls:"wf_btn_unlock",handler:wfTaskInfo.taskOperation,handlerName:"unlockTodo"},
			    	    {id:"button09",text:"完成",iconCls:"wf_btn_finish",handler:wfTaskInfo.taskOperation,handlerName:"finish"},
			            {id:"button10",text:"代办",iconCls:"wf_btn_replace",handler:wfTaskInfo.taskOperation,handlerName:"replace"},
			            {id:"button11",text:"协办",iconCls:"wf_btn_assist",handler:wfTaskInfo.taskOperation,handlerName:"assist"}
			           ],
			"拒绝"	: [
						{id:"button01",text:"回退到发起人",iconCls:"wf_btn_root",handler:wfTaskInfo.taskOperation,handlerName:"root"},
						{id:"button02",text:"回退到上一节点",iconCls:"wf_btn_back",handler:wfTaskInfo.taskOperation,handlerName:"back"},
						wfTaskInfo.SEPARATOR,
						{id:"button12",text:"完成",iconCls:"wf_btn_finish",handler:wfTaskInfo.taskOperation,handlerName:"finish"},
						{id:"button13",text:"代办",iconCls:"wf_btn_replace",handler:wfTaskInfo.taskOperation,handlerName:"replace"},
						{id:"button14",text:"协办",iconCls:"wf_btn_assist",handler:wfTaskInfo.taskOperation,handlerName:"assist"}
			    	   ],
	    	"待确认": [
						{id:"button01",text:"回退到发起人",iconCls:"wf_btn_root",handler:wfTaskInfo.taskOperation,handlerName:"root"},
						{id:"button02",text:"回退到上一节点",iconCls:"wf_btn_back",handler:wfTaskInfo.taskOperation,handlerName:"back"},
						wfTaskInfo.SEPARATOR,
						{id:"button15",text:"完成",iconCls:"wf_btn_finish",handler:wfTaskInfo.taskOperation,handlerName:"finish"},
						{id:"button16",text:"重做",iconCls:"wf_btn_redo",handler:wfTaskInfo.taskOperation,handlerName:"redo"}
	    	          ],
	    	"代办"	: [
						{id:"button01",text:"回退到发起人",iconCls:"wf_btn_root",handler:wfTaskInfo.taskOperation,handlerName:"root"},
						{id:"button02",text:"回退到上一节点",iconCls:"wf_btn_back",handler:wfTaskInfo.taskOperation,handlerName:"back"},
						wfTaskInfo.SEPARATOR,
						{id:"button17",text:"完成",iconCls:"wf_btn_finish",handler:wfTaskInfo.taskOperation,handlerName:"finish"},
						{id:"button18",text:"拒绝",iconCls:"wf_btn_reject",handler:wfTaskInfo.taskOperation,handlerName:"reject"}
	    	    	   ],
	    	"代理"	: [
	    	    	   ],
	    	"协办"	: [
						{id:"button19",text:"转确认",iconCls:"wf_btn_lock",handler:wfTaskInfo.taskOperation,handlerName:"complete"}
	    	    	   ],
	    	"重做"	: [
						{id:"button20",text:"转确认",iconCls:"wf_btn_lock",handler:wfTaskInfo.taskOperation,handlerName:"complete"}
	    	    	   ],
			"异常"	: [
			    	   {id:"button21",text:"重新执行",iconCls:"wf_btn_recover",handler:wfTaskInfo.taskOperation,handlerName:"beginSumbit"}
			    	   ]
		};
		
		var parentName = data.bizStateName;
		
		// 根据传入的过滤数组filterArr,选取需要显示的按钮(根据按钮text过滤)
		var configArr = [];
		filterArr = filterArr || [];
		
		for(var i = 0; i < filterArr.length; i++) {
			for(var j = 0; j < staticButtons[parentName].length; j++) {
				var temp = staticButtons[parentName][j];
				
				if(filterArr[i] == temp || filterArr[i] == temp.text) {
					configArr.push(temp);
				}
			}
		}
		
		return configArr;
	},
	// 通过当前节点备份数据,回到上一次状态
	treeStateRollBack : function(node,nodePath) {
		if(!(node && nodePath && (nodePath instanceof Array))) {
			return null;
		}
		
		if(nodePath[0] == "") {
			nodePath.shift();
		}
		
		if(node.isRoot && (nodePath[0] == "ROOT" || nodePath[0] == "root")) {
			nodePath.shift();
		}
		
		for(var i = 0; i < nodePath.length; i++) {
			// 展开当前节点,必须设置,才能够查找当前节点的子节点
			node.expand();
			node = node.findChild("id",nodePath[i]);
		}
		
		if(node) {
			
			// 设置当前节点为选中状态,并触发点击事件
			node.select();
			wfTaskInfo.workItemSelect(node);
		}
		return node;
	}
	
	
}
