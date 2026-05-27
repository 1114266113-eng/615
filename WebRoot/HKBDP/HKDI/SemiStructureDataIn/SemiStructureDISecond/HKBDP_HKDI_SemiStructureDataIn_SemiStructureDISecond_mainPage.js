$import("HKBDP/HKFrame/Common/CommonPage/HKBDP_HKFrame_Common_CommonPage_TreeUtils.js");
var HKBDP_HKDI_SemiStructureDataIn_SemiStructureDISecond_mainPage = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：10604
	//创建时间：2018-08-23 10:46:52
	//描述：
	clikcFIle:function(fileUploadObj,file){
		alert("file");

		return;
	}
,
	//作者：10604
	//创建时间：2018-08-20 20:08:33
	//描述：
	collectData:function(){
		// 打开一个浮动的子窗口 
		DIALOG.show(
			{
				url:"HKBDP/HKDI/SemiStructureDataIn/SemiStructureDISecond/ssdiMianConfigPage.xhtml",
				window:"window",
				width:800,
				height:700,
				title:"采集配置",
				callBack:function(ret1){
					// 重新加载表格的数据 
					GRID.reload(
						"grid"
					);
				}
			}
		);

		return;
	}
,
	//作者：10604
	//创建时间：2018-08-23 11:45:16
	//描述：
	del:function(){
		var grid = GRID.getCurrentRowData("grid");
		if(grid===null){
			MSG.alert("请选择删除的配置");
		}else{
			console.info(grid);
			if(grid.sch_id!="0"){
				MSG.alert("该配置已绑定定时任务，需要先移除定时任务！");
				return;
			}
			MSG.confirm(
					"确认删除",
					function(ret){
					 
						if(ret=="yes"){
							
								SERVER.call({
									component:"ssdi.second.SemiStructedDiController",
									method:"del",
									data:grid,
									callBack:function(ret){
										if(ret.get("retcode")==200){
											MSG.tip(ret.get("retmsg"));
											 GRID.reload("grid");
										}else{
											MSG.alert(ret.get("retmsg"));
										}
									}
								});
							}
						}
						
					
				);
		}

		return;
	}
,
	//作者：10604
	//创建时间：2018-08-23 10:36:14
	//描述：
	demo:function(){
		var data =FORM.getFormDataMapping("form");
		console.log(data);

		return;
	}
,
	//作者：10604
	//创建时间：2018-08-23 11:47:58
	//描述：
	execute:function(){
		var grid = GRID.getCurrentRowData("grid");
		if(grid===null){
			MSG.alert("请选择需要执行的配置");
		}else if(grid.state0!='0'){
			MSG.alert("该配置无法采集");
		}else{
		
		$.ajax({
		        type:"POST",                                  
		        url:"./data/SemiStructDataServlet.svt",                        
		      	data:grid,                     
		        cache:false,                                  
		        dataType:"json",                          
		        success:function(ret){                   
		         	if(ret.get("retcode")==200){
						MSG.tip(ret.get("retmsg"));
						GRID.reload("grid");
					}else{
						MSG.alert(ret.get("retmsg"));
						GRID.reload("grid");
					}
					var error = ret.get("error");
					console.log(error);
					if(error!=null&&error!="null"){
						window.location.href="./data/ErrorFileDownloadServlet.svt?file="+error;
					}
		        },    
		        error:function(ret){                     
		          //  alert('bad');
		        }
		    });
		  
		
		 /*
			SERVER.call({
				component:"ssdi.second.SemiStructedDiController",
				method:"execute",
				data:grid,
				callBack:function(ret){
					if(ret.get("retcode")==200){
						MSG.tip(ret.get("retmsg"));
						GRID.reload("grid");
					}else{
						MSG.alert(ret.get("retmsg"));
						GRID.reload("grid");
					}
					var error = ret.get("error");
					console.log(error);
					if(error!=null&&error!="null"){
						window.location.href="./data/ErrorFileDownloadServlet.svt?file="+error;
					}
				}
			});
			*/
			
			var index = GRID.getCurrentRowIndex("grid");
			console.log("index: " + index);
			grid.flag="采集中....";
			grid.state0=9;
			GRID.removeRow("grid",index);
			GRID.insertRow("grid",grid,index);
		}

		return;
	}
,
	//作者：10604
	//创建时间：2018-08-20 20:10:42
	//描述：
	listChange:function(){
		
		 
		var el = document.getElementsByClassName('x-shadow')[0];
		el.style.display="block";

		return;
	}
,
	//作者：10604
	//创建时间：2018-09-10 11:51:58
	//描述：
	mainPageReady:function(){
		HKBDP_HKFrame_Common_CommonPage_TreeUtils.searchDataOntree(
			"tree",
			"rescatanames"
		);

		return;
	}
,
	//作者：10604
	//创建时间：2018-08-20 21:06:17
	//描述：
	onReady:function(){
		setVisible('remote_name',false);
		$$("remote_name").allowBlank=true; 
		setVisible('source_id',false);
		$$("source_id").allowBlank=true; 
		setVisible('source_classid',false);
		$$("source_classid").allowBlank=true; 

		return;
	}
,
	//作者：10604
	//创建时间：2018-08-21 16:47:08
	//描述：
	query:function(){
		var data = FORM.getFormDataMapping("form");
		data.intable=null;
		GRID.reload("grid",
		"./data/GridData.svt?sqlid=SSDIQuery.listData",data);

		return;
	}
,
	//作者：10604
	//创建时间：2018-08-21 16:56:29
	//描述：
	refresh:function(){
		// 刷新当前框架 
		TOPBAR.refresh();

		return;
	}
,
	//作者：51052
	//创建时间：2019-01-24 10:30:03
	//描述：
	rowClick:function(grid,rowIndex,e){
		// 得到当前行选中的数据 
		grid = GRID.getCurrentRowData(
			"grid"
		);
		if(grid.inway == "mongodb"){
			$$("buttoniAV0").setVisible(false);
			$$("setTaskSch").setVisible(true);
			$$("runTaskSch").setVisible(true);
			$$("pauseTaskSch").setVisible(true);
			$$("resumeTaskSch").setVisible(true);
			$$("removeTaskSch").setVisible(true);
			
			$$("buttonitnJ").setVisible(true);
		}else{
			$$("buttoniAV0").setVisible(true);
			$$("setTaskSch").setVisible(false);
			$$("runTaskSch").setVisible(false);
			$$("pauseTaskSch").setVisible(false);
			$$("resumeTaskSch").setVisible(false);
			$$("removeTaskSch").setVisible(false);
			
			$$("buttonitnJ").setVisible(false);
		}

		return;
	}
,
	//作者：10604
	//创建时间：2018-08-21 09:52:17
	//描述：
	save:function(){
		if(FORM.valid("form")){
		var data = FORM.getFormDataMapping("form");
		var grids = GRID.getDatas("grid");
		SERVER.call({
				component:"ssdi.second.SemiStructedDiController",
				method:"save",
				data:{form:data,grid:grids},
				callBack:function(ret){
					if(ret.get("retcode")==200){
						MSG.tip(ret.get("retmsg"));
						window.parent.DIALOG.close();
					}else{
						MSG.alert(ret.get("retmsg"));
					}
				}
			});
		}else{
			MSG.alert("请完善表单")
		}

		return;
	}
,
	//作者：51052
	//创建时间：2019-01-24 10:36:57
	//描述：
	showConfig:function(){
		// 得到当前行选中的数据 
		grid = GRID.getCurrentRowData(
			"grid"
		);
		if(grid){
			if(grid.inway=="mongodb"){
				// 打开一个浮动的子窗口,传递JSON 
				DIALOG.show(
					{
						url:"HKBDP/HKDI/SemiStructureDataIn/SemiStructureDISecond/mongoConfigPage.xhtml",
						window:window,
						width:1000,
						height:600,
						iconCls:"\"\"",
						title:"配置查看",
						data:{configid:grid.configid},
						maximizable:true,
						minimizable:true
					}
				);
			}else{
				// 调用该构件弹出警告信息提示框 
				MSG.alert(
					"暂不支持该类型的查看！"
				);
			}
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请先选择一条配置！"
			);
		}

		return;
	}
,
	//作者：10604
	//创建时间：2018-09-10 15:47:33
	//描述：
	sourceSelect:function(grid,rowIndex,e){
		var data = GRID.getCurrentRowData("source_grid");
		var intable = data.dataclassname;
		GRID.reload("grid",
		"./data/GridData.svt?sqlid=SSDIQuery.listData",
		{intable:intable});

		return;
	}
,
	//作者：10604
	//创建时间：2018-09-10 11:56:21
	//描述：
	sourceTreeClick:function(node,e){
		if(node!=null){
		if(node.attributes.data.id!=null)
			var data = {rescatatypeid:node.attributes.data.id};
			GRID.reloadWithData("source_grid",data);
		}

		return;
	}
,
	//作者：10604
	//创建时间：2018-08-20 17:10:59
	//描述：
	upload:function(){
		var filter = new Array();
		var data = FORM.getFormValue("inway");
		if(data=="1"){
			filter[0]="xls";
			filter[1]="xlsx";
		}else if(data=="2"){
			filter[0]="csv";
		}else if(data=="3"){
			filter[0]="xml";
		}else{
			MSG.alert("请选择数据类型");
			return;
		}
		console.log(data+"-"+filter.toString());
		// 上传文件组件 
		FILE.fileUpload(
			{
				fileType:filter,
				saveType:"2",
				pathConfig:"DBCfg.uploadPath",
				callBack:function(ret){
					var localName = new Array();
					var remoteName = new Array();
					for(var i=0;i<ret.length;i++){
						console.log(ret[i]);
						localName[i]=ret[i].localName;
						remoteName[i] = ret[i].remoteName;
					}
					FORM.setFormValue("temp_file_address",localName[0]);
					FORM.setFormValue("remote_name",remoteName[0]);
					var data = FORM.getFormDataMapping("form");
					data["remote_name"] = remoteName[0];
					GRID.reloadWithData("grid",data);
					COMBO.reload("filterFieldgKJB","./data/FileComboServlet.svt",data);
					//FORM.setFormValue("temp_file_address",localName.join(","));
					//FORM.setFormValue("remote_name",remoteName.join(","));
				}
			}
		);

		return;
	}
,
}
