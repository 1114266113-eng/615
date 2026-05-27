var HKBDP_HKDH_DataHandler_DataHandlerManager = {
	//作者：51052
	//创建时间：2018-05-22 14:25:18
	//描述：
	delPM:function(){
		// 得到当前行选中的数据 
		gridData = GRID.getCurrentRowData(
			"GridZcxy"
		);
		this.gridPMData = gridData;
		_this = this;
		if(_this.gridPMData){
			// 调用该构件弹出确认信息提示框 
			MSG.confirm(
				"确认删除该流程？",
				function(ret1){
					if(ret1=="yes"){
						// 调用sql语句返回Map（带参数） 
						SERVER.getMapWithParam(
							{
								sqlid:"Pm_process_definition.pmIsHasSch",
								data:{id:_this.gridPMData.id},
								callBack:function(ret2){
									
									var result = ret2.get("sch_config_id");
									if(result==""||result=="null"||result=="NULL"||result==null){
										// 调用服务器组件方法 
										SERVER.call(
											{
												component:"com.sunsheen.jfids.bigdata.datahandler.DataHandlerMgr",
												method:"delDHConfig",
												data:{flow_config_id:_this.gridPMData.id},
												callBack:function(ret1){
													if(ret1.get("retcode")=="200"){
														//删除PM
														$.ajax({
														     type: 'DELETE',
														     url: _this.PATHS.DEFINITION+"/"+_this.gridPMData.id,
														     data:{} ,
														     success:function(ret){
														     	MSG.tip(ret.msg);
																GRID.reload("GridZcxy");
														     },
														     error:function(ret){
														    	 MSG.tip('作业流删除失败!',1);
														     }
														});
													}else{
														// 调用该构件弹出警告信息提示框 
														MSG.alert(
															ret1.get("retmsg")
														);
													}
													//节点 Name[结束] Type[End] External属性为空
												}
											}
										);
									}else{
										// 调用该构件弹出警告信息提示框 
										MSG.alert(
											"该流程已绑定定时任务！不能删除！"
										);
									}
									//节点 Name[结束] Type[End] External属性为空
								}
							}
						);
					}
					//节点 Name[结束] Type[End] External属性为空
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请先选择一个处理流程！"
			);
		}

		return;
	}
,
	//作者：51052
	//创建时间：2018-05-22 19:28:18
	//描述：
	onready:function(){
		function getRootPath() {
		    var pathName = window.location.pathname.substring(1);
		    var webName = pathName == '' ? '' : pathName.substring(0, pathName.indexOf('/'));
		    if (webName == "") {
		        return window.location.host;
		    }
		    else {
		        return window.location.host + '/' + webName;
		    }
		}
		
		var ROOTPATH = getRootPath();			
		
		//this.basePath = (window.ROOTPATH ? window.ROOTPATH: (window.parent.ROOTPATH ? window.parent.ROOTPATH: ".")); //getRootPath();
		this.basePath =ROOTPATH;
		if (this.basePath.charAt(this.basePath.length - 1) == '/') {
		    this.prefix = this.basePath + "api/rest/pm";
		} else {
		    //统一管理rest API 路径
		    this.prefix = this.basePath + "/api/rest/pm";
		}
		this.prefix = window.location.protocol + '//' + this.prefix;
		var PATHSJson = {
			RESTROOT:this.prefix,
		    BASEPATH: this.basePath,
		    ROOTPATH: window.location.protocol + '//' + this.basePath,
		    DEFINITION: this.prefix + '/definition',
		    INSTANCE: this.prefix + '/instance',
		    IMAGE: this.prefix + '/image',
		    JOB: this.prefix + '/job',
		    LIBRARY: this.prefix + '/library',
		    MONITOR: this.prefix + '/monitor',
		    LOG: this.prefix + '/log',
		    SYSTEM: this.prefix + '/system'
		
		}
		this.PATHS = PATHSJson;
		return PATHSJson;

		return;
	}
,
	//作者：51052
	//创建时间：2018-06-15 09:14:52
	//描述：
	refresh:function(){
		// 刷新当前框架 
		TOPBAR.refresh();

		return;
	}
,
	//作者：51052
	//创建时间：2018-06-15 09:24:01
	//描述：
	rowClick:function(grid,rowIndex,e){
		// 得到当前选中行的单元格的数据 
		schState = GRID.getCurrentRowCellData(
			"GridZcxy",
			"tstate"
		);
		if(schState=="00"){
			//$$("runTaskSch").setVisible(false);//立即执行按钮
			//$$("pauseTaskSch").setVisible(false);//暂停定时任务
			//$$("resumeTaskSch").setVisible(false);//恢复定时任务
			//$$("removeTaskSch").setVisible(false);//移除定时任务
			
			TOPBAR.setTopButtonDisabled("runTaskSch",true);
			TOPBAR.setTopButtonDisabled("pauseTaskSch",true);
			TOPBAR.setTopButtonDisabled("resumeTaskSch",true);
			TOPBAR.setTopButtonDisabled("removeTaskSch",true);
		}else if(schState=="01"){
			
			
			TOPBAR.setTopButtonDisabled("runTaskSch",false);
			TOPBAR.setTopButtonDisabled("pauseTaskSch",false);
			TOPBAR.setTopButtonDisabled("resumeTaskSch",true);
			TOPBAR.setTopButtonDisabled("removeTaskSch",false);
		}else if(schState=="02"){
			
			
			TOPBAR.setTopButtonDisabled("runTaskSch",false);
			TOPBAR.setTopButtonDisabled("pauseTaskSch",true);
			TOPBAR.setTopButtonDisabled("resumeTaskSch",false);
			TOPBAR.setTopButtonDisabled("removeTaskSch",false);
		}else{
			
			
			TOPBAR.setTopButtonDisabled("runTaskSch",true);
			TOPBAR.setTopButtonDisabled("pauseTaskSch",true);
			TOPBAR.setTopButtonDisabled("resumeTaskSch",true);
			TOPBAR.setTopButtonDisabled("removeTaskSch",true);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2018-05-17 10:24:29
	//描述：
	showPM:function(){
		// 得到树当前选中结点的对象 
		treeData = TREE.getCurrentNode(
			"tree7o3C"
		);
		if(treeData){
			if(treeData.leaf){
				var paramJson = {
					compLibCode:"dataHandler,"+treeData.id,
					compLibType:"hkdh"
				}
				// 打开一个浮动的子窗口,传递JSON 
				DIALOG.show(
					{
						url:this.PATHS.DEFINITION+"/editor",
						window:window,
						width:1200,
						height:800,
						iconCls:"",
						title:"数据处理流程编辑",
						data:paramJson,
						maximizable:true,
						minimizable:true,
						callBack:function(ret1){
							// 重新加载表格的数据 
							GRID.reload(
								"GridZcxy"
							);
						}
					}
				);
			}else{
				// 调用该构件弹出警告信息提示框 
				MSG.alert(
					"请选择一个具体的分类！"
				);
			}
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请先选择一个分类！"
			);
		}

		return;
	}
,
	//作者：51052
	//创建时间：2018-05-22 09:02:10
	//描述：
	startPM:function(){
		// 得到当前行选中的数据 
		gridData = GRID.getCurrentRowData(
			"GridZcxy"
		);
		
		$.ajax({
		     type: 'POST',
		     url: this.PATHS.INSTANCE,
		     data:{processId:gridData.id} ,
		     success:function(ret){
		    	 MSG.tip('作业流发起成功!');
		    		
		     },
		     error:function(ret){
		    	 MSG.tip('作业流发起失败!');
		     }
		});

		return;
	}
,
	//作者：51052
	//创建时间：2018-05-21 12:50:36
	//描述：
	treeClick:function(node,e){
		// 得到结点的所有数据 
		treeData = TREE.getNodeDatas(
			node
		);
		// 通过参数加载表格的数据 
		GRID.reloadWithData(
			"GridZcxy",
			{typeid:treeData.id}
		);

		return;
	}
,
	//作者：51052
	//创建时间：2018-05-21 11:44:18
	//描述：
	updatePM:function(){
		// 得到当前行选中的数据 
		gridData = GRID.getCurrentRowData(
			"GridZcxy"
		);
		if(gridData){
			var data = gridData;
			data.compLibCode = gridData.code;
			data.compLibType = "hkdh";
			// 打开一个浮动的子窗口,传递JSON 
			DIALOG.show(
				{
					url:this.PATHS.DEFINITION+"/editor?isMonitor=false",
					window:window,
					width:1200,
					height:800,
					iconCls:"\"\"",
					title:"数据处理流程编辑",
					data:data,
					maximizable:true,
					minimizable:true,
					callBack:function(ret1){
						// 重新加载表格的数据 
						GRID.reload(
							"GridZcxy"
						);
					}
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请先选择一个处理流程！"
			);
		}

		return;
	}
,
}
