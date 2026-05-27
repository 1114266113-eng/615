$import("ui/jfui/ext/uuid.js");
$import("HKBDP/HKFrame/Common/CommonPage/HKBDP_HKFrame_Common_CommonPage_CommonUtils.js");
$import("HKBDP/HKDShare/ServiceConfig/HKBDP_HKDShare_ServiceConfig_ServiceInfo.js");
$import("HKBDP/HKDShare/ServiceConfig/HKBDP_HKDShare_ServiceConfig_SaveLogAndClose.js");
var HKBDP_HKDShare_ServiceConfig_ServiceInfo = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：Administrator
	//创建时间：2016-12-20 09:51:00
	//描述：
	addDataset:function(){
		// 根据传入的表单名，取得该表单所有的值 
		Data = FORM.getFormDataMapping(
			"dataForm"
		);
		// 打开一个浮动的子窗口,传递JSON 
		DIALOG.show(
			{
				url:"HKBDP/HKDShare/ServiceConfig/DataTree.xhtml",
				window:window,
				width:1000,
				height:800,
				iconCls:"\"\"",
				title:"资料集",
				data:Data,
				maximizable:1,
				minimizable:1,
				callBack:function(ret1){
					// 重新加载表格的数据 
					GRID.reload(
						"GridRes"
					);
				}
			}
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-12-20 09:30:47
	//描述：
	addDoc:function(){
		// 打开一个浮动的子窗口,传递JSON 
		DIALOG.show(
			{
				url:"MeteoManage/WebService/ServiceConfig/DocInfo.xhtml",
				window:window,
				width:1000,
				height:800,
				iconCls:"\"\"",
				title:"文件系统",
				data:{},
				maximizable:1,
				minimizable:1,
				callBack:function(ret1){
				}
			}
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-12-20 09:22:00
	//描述：
	addService:function(){
		// 打开一个浮动的子窗口,传递JSON 
		DIALOG.show(
			{
				url:"WebService/ServiceConfig/serviceType.xhtml",
				window:window,
				width:400,
				height:300,
				iconCls:"\"\"",
				title:"接口分类",
				data:{},
				maximizable:1,
				minimizable:1,
				callBack:function(ret1){
					// 重新加载表格的数据 
					GRID.reload(
						"GridttKx"
					);
				}
			}
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2017-01-17 15:15:36
	//描述：
	check:function(){
		// 得到当前选中行（多行）的数据 
		Data = GRID.getCurrentRowsData(
			"Gridservice"
		);
		if(Data.length>0){
			for(var i=0;i<Data.length;i++){
				if(Data[i].state!='00'){
					Data.remove(Data[i].service_id);
				}
			}
			// 调用服务器组件方法 
			SERVER.call(
				{
					component:"com.sunsheen.hkbdp.hkdshare.serviceconfig.check.CheckService",
					method:"IsServiceNullCheck",
					data:{data:Data},
					callBack:function(ret){
						if(ret.get("retcode") == "1"){
							// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
							MSG.tip(
								ret.get("retmsg")
							);
							// 重新加载表格的数据 
							GRID.reload(
								"Gridservice"
							);
						}else{
							// 打开一个浮动的子窗口,传递JSON 
							DIALOG.show(
								{
									url:"HKBDP/HKDShare/ServiceConfig/DownCheck.xhtml",
									window:window,
									width:600,
									height:400,
									iconCls:"\"\"",
									title:"检查结果",
									data:ret,
									maximizable:1,
									minimizable:1
								}
							);
						}
					}
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择接口服务！"
			);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-12-20 09:47:02
	//描述：
	close:function(){
		// 关闭对话框 
		DIALOG.close();

		return;
	}
,
	//作者：小小四代目
	//创建时间：2017-01-09 15:17:57
	//描述：
	copyService:function(){
		// 得到当前选中行（多行）的数据 
		gridData = GRID.getCurrentRowsData(
			"Gridservice"
		);
		if(gridData&&gridData.length==1){
			var address=window.location.href;
			var hostport=document.location.origin;
			var webserurl=hostport+"/HKBDST/WebServicePub?wsdl";
			var resturl=hostport+"/HKBDST/api/rest/RestPub";
			// 新增JSON键值对 
			gridData[0] = JSONUTIL.put(
				gridData[0],
				"webserurl",
				webserurl
			);
			// 新增JSON键值对 
			gridData[0] = JSONUTIL.put(
				gridData[0],
				"resturl",
				resturl
			);
			// 调用服务器组件方法 
			SERVER.call(
				{
					component:"com.sunsheen.hkbdp.hkdshare.serviceconfig.service.CopyService",
					method:"copyone",
					data:gridData,
					callBack:function(ret){
						if(ret.get("retcode")==1){
							// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
							MSG.tip(
								ret.get("retmsg")
							);
							// 重新加载表格的数据 
							GRID.reload(
								"Gridservice"
							);
						}else{
							// 调用该构件弹出警告信息提示框 
							MSG.alert(
								ret.get("retmsg")
							);
						}
					}
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择一条服务进行复制"
			);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2017-01-06 16:47:25
	//描述：
	delRes:function(){
		// 得到当前选中行（多行）的数据 
		Data = GRID.getCurrentRowsData(
			"GridRes"
		);
		if(Data.length>0){
			var id;
			var id1=null;
			if(Data.length==1){
				id="'"+Data[0].rescatalog_detail_id+"'";
			}
			else{
			for( var i=0;i<Data.length;i++){
				id1="'"+Data[i].rescatalog_detail_id+"',"+id1;
			}
			id=id1.substring(0,id1.length-5);
			}
			// 调用服务器组件方法 
			SERVER.call(
				{
					component:"com.sunsheen.hkbdp.hkdshare.serviceconfig.service.DelRes",
					method:"DelDetail",
					data:[id],
					callBack:function(ret){
						if(ret.get("retcode")==1){
							// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
							MSG.tip(
								ret.get("retmsg")
							);
							// 得到表单的值 
							service_id = FORM.getFormValue(
								"service_id"
							);
							// 重新加载表格的数据,重新指定url 
							GRID.reload(
								"GridRes",
								"./data/GridData.svt?sqlid=DataTree.queryResByAut",
								{id:service_id}
							);
						}else{
							// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
							MSG.tip(
								ret.get("retmsg")
							);
						}
					}
				}
			);
		}else{
			// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
			MSG.tip(
				"请选择要删除的数据"
			);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2017-01-10 14:39:55
	//描述：
	delService:function(){
		// 得到当前选中行（多行）的数据 
		gridData = GRID.getCurrentRowsData(
			"Gridservice"
		);
		if(gridData&&gridData.length==1){
			if(gridData[0].state=='11'){
				// 调用该构件弹出警告信息提示框 
				MSG.alert(
					"接口已发布，请勿删除！"
				);
			}else{
				// 调用该构件弹出确认信息提示框 
				MSG.confirm(
					"是否删除？",
					function(ret1){
						if(ret1=='yes'){
							var paramData = {};
							paramData.service_id=gridData[0].service_id;
							// 调用服务器组件方法 
							SERVER.call(
								{
									component:"com.sunsheen.hkbdp.hkdshare.serviceconfig.service.DelService",
									method:"deleteData",
									data:paramData,
									callBack:function(ret){
										if(ret.get("retcode") == "1"){
											// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
											MSG.tip(
												ret.get("retmsg")
											);
											// 重新加载表格的数据 
											GRID.reload(
												"Gridservice"
											);
											// 顶部工具条按钮取消操作 
											TOPBAR.cancel();
										}else{
											// 调用该构件弹出警告信息提示框 
											MSG.alert(
												ret.get("retmsg")
											);
										}
									}
								}
							);
						}
					}
				);
			}
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择一条数据！"
			);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-10-31 09:56:38
	//描述：
	downLoadHdfs:function(){
		// 得到当前行选中的数据 
		gridData = GRID.getCurrentRowData(
			"GridttKx"
		);
		if(gridData){
			// 调用sql语句返回Map 
			SERVER.getMap(
				{
					sqlid:"ServiceDocs.selectByServiceID",
					data:{service_id:gridData.service_id},
					callBack:function(ret1){
						// 调用该构件将传入的Map对象转换成Json 
						json = BASE.convertMapToJson(
							ret1
						);
						var jsons=json.doc_local_path+json.doc_local_name;
						//js获取项目根路径，如： http://localhost:8083/uimcardprj
						function getRootPath(){
						    //获取当前网址，如： http://localhost:8083/uimcardprj/share/meun.jsp
						    var curWwwPath=window.document.location.href;
						    //获取主机地址之后的目录，如： uimcardprj/share/meun.jsp
						    var pathName=window.document.location.pathname;
						    var pos=curWwwPath.indexOf(pathName);
						    //获取主机地址，如： http://localhost:8083
						    var localhostPaht=curWwwPath.substring(0,pos);
						    //获取带"/"的项目名，如：/uimcardprj
						    var projectName=pathName.substring(0,pathName.substr(1).indexOf('/')+1);
						    return(localhostPaht+projectName);
						}
						window.open(getRootPath() + "/data/downloadShareHDFSfile.svt?pathArray=" + jsons +"&nameArray=" +json.doc_server_name);
					}
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择数据"
			);
		}

		return;
	}
,
	//作者：goldenflash
	//创建时间：2017-06-06 15:56:15
	//描述：
	enterquery:function(){
		if(event.keyCode == JFUI.EventObject.ENTER){
			HKBDP_HKDShare_ServiceConfig_ServiceInfo.selectGrid();
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2017-01-10 10:41:42
	//描述：
	getRow:function(){
		// 得到当前行选中的数据 
		Data = GRID.getCurrentRowData(
			"Gridservice"
		);
		// 重新加载表格的数据,重新指定url 
		GRID.reload(
			"Gridres",
			"./data/GridData.svt?sqlid=ServiceInfo.queryResById",
			{id:Data.service_id}
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-12-20 09:30:47
	//描述：
	next:function(node){
		var nodeValues = {};

		// 得到结点所有的数据 
		nodeValues = TREE.getCurrentNodeDatas(
			"GridTreeType"
		);
		if(typeof(nodeValues) !="undefined" && nodeValues!=null && nodeValues !=""){
			//nodeValues.flag=='add';
			// 打开一个浮动的子窗口,传递JSON 
			DIALOG.show(
				{
					url:"HKBDP/HKDShare/ServiceConfig/ServiceInfo.xhtml",
					window:window,
					width:1300,
					height:680,
					iconCls:"\"\"",
					title:"单数据集",
					data:nodeValues,
					maximizable:1,
					minimizable:1,
					callBack:function(ret1){
						// 重新加载表格的数据 
						GRID.reload(
							"Gridservice"
						);
					}
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择分类"
			);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-12-20 09:30:47
	//描述：
	nextFile:function(node){
		var nodeValues = {};

		// 得到结点所有的数据 
		nodeValues = TREE.getCurrentNodeDatas(
			"GridTreeType"
		);
		if(typeof(nodeValues) !="undefined" && nodeValues!=null && nodeValues !=""){
			//nodeValues.flag=='add';
			// 打开一个浮动的子窗口,传递JSON 
			DIALOG.show(
				{
					url:"MeteoManage/WebService/ServiceConfig/FileInfo.xhtml",
					window:window,
					width:1300,
					height:680,
					iconCls:"\"\"",
					title:"文件访问",
					data:nodeValues,
					maximizable:1,
					minimizable:1,
					callBack:function(ret1){
						// 重新加载表格的数据 
						GRID.reload(
							"Gridservice"
						);
					}
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择分类"
			);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2017-01-06 10:09:25
	//描述：
	onready:function(node){
		var nodeValues = "";

		// 在子窗口中获取父窗口传入的参数 
		param = DIALOG.getParameter();
		if(param.flag!='update'){
			// 随机生成指定长度的随机字符串（16进制） 
			aut = STRINGUTIL.uuid(
				"16",
				"16"
			);
			// 设置表单的值（带有表单验证） 
			FORM.setFormValue(
				"service_id",
				aut
			);
			// 设置表单的值（带有表单验证） 
			FORM.setFormValue(
				"service_type",
				param.code
			);
			// 设置表单的值（带有表单验证） 
			FORM.setFormValue(
				"service_typename",
				param.text
			);
			// 设置表单的值（带有表单验证） 
			FORM.setFormValue(
				"serviceway_name",
				"单数据集"
			);
			// 设置表单的值（带有表单验证） 
			FORM.setFormValue(
				"serviceway",
				"theonly"
			);
			// 设置表单的值（带有表单验证） 
			FORM.setFormValue(
				"type_id",
				param.code
			);
			var myDate = new Date();
			var year=myDate.getFullYear(); 
			var month=myDate.getMonth()+1;
			var day=myDate.getDate(); 
			var hour=myDate.getHours();
			var minutes=myDate.getMinutes(); 
			var seconds=myDate.getSeconds();
			var nowDate=year+"-"+month+"-"+day+" "+hour+":"+minutes+":"+seconds;
			var lastDate="2099-12-31 23:59:59";
			// 设置表单的值（带有表单验证） 
			FORM.setFormValue(
				"startdate",
				nowDate
			);
			// 设置表单的值（带有表单验证） 
			FORM.setFormValue(
				"enddate",
				lastDate
			);
			// 重新加载表格的数据,重新指定url 
			GRID.reload(
				"GridRes",
				"./data/GridData.svt?sqlid=DataTree.queryResByAut",
				{id:aut}
			);
			// 重新加载表格的数据,重新指定url 
			GRID.reload(
				"EditGridItem",
				"./data/GridData.svt?sqlid=Item.shareServiceItemSelect",
				{id:aut}
			);
		}else{
			// 设置表单中所有表单项的值 
			FORM.setFormValues(
				"dataForm",
				param
			);
			// 设置表单的值（带有表单验证） 
			FORM.setFormValue(
				"type_id",
				param.type_id
			);
			// 禁用和启用表单项 
			FORM.setFieldDisabled(
				"servicecode",
				true
			);
			// 禁用和启用表单项 
			FORM.setFieldDisabled(
				"apply_type",
				true
			);
			// 重新加载表格的数据,重新指定url 
			GRID.reload(
				"GridRes",
				"./data/GridData.svt?sqlid=DataTree.queryResByAut",
				{id:param.service_id}
			);
			// 重新加载表格的数据,重新指定url 
			GRID.reload(
				"EditGridItem",
				"./data/GridData.svt?sqlid=Item.shareServiceItemSelect",
				{id:param.service_id}
			);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-12-20 09:22:10
	//描述：
	openItem:function(){
		// 根据传入的表单名，取得该表单所有的值 
		Data = FORM.getFormDataMapping(
			"dataForm"
		);
		if(Data.apply_type !=null && Data.apply_type !=""){
			// 打开一个浮动的子窗口,传递JSON 
			DIALOG.show(
				{
					url:"HKBDP/HKDShare/ServiceConfig/chooseItem.xhtml",
					window:window,
					width:1000,
					height:800,
					iconCls:"app_application_form_edit_png",
					title:"参数",
					data:Data,
					maximizable:true,
					minimizable:true,
					callBack:function(ret1){
						// 重新加载表格的数据 
						GRID.reload(
							"EditGridItem"
						);
					}
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请先选择服务类型"
			);
		}

		return;
	}
,
	//作者：小小四代目
	//创建时间：2017-01-19 10:58:44
	//描述：
	resetSelect:function(){
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"servicecode",
			""
		);
		// 设置表单的值（带有表单验证） 
		FORM.setFormValue(
			"servicename",
			""
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2017-01-09 16:24:05
	//描述：
	saveService:function(){
		// 根据传入的表单名，取得该表单所有的值 
		Data = FORM.getFormDataMapping(
			"dataForm"
		);
		// 验证id为formId的表单的输入是否合法 
		istrue = FORM.valid(
			"dataForm"
		);
		if(istrue==true){
			var tt=null;
			if(Data.flag=='update'){
				tt="update";
				Data.state='00';
			}
			else{
				tt="insert";
			}
			// 得到本页表格中所有的数据 
			allItems = GRID.getDatas(
				"EditGridItem"
			);
			// 返回可编辑表格中当前被修改的单元格的JSON集合 
			ItemData = EDITGRID.getModifiedData(
				"EditGridItem"
			);
			for (var i = 0; i < allItems.length; i++) {
				if (allItems[i].$MODE == null) {
					var id = {service_item_id:allItems[i].service_item_id};
					id["$MODE"] = "update";
					id["seq"] = i + 1;
					ItemData[allItems[i].service_item_id] = id;
				}
				if (allItems[i].$MODE == "insert") {
					ItemData[allItems[i].service_item_id].seq = i + 1;
				}
			}
			// 验证表格中的表单输入是否合法 
			editisvalid = EDITGRID.isValid(
				"EditGridItem"
			);
			if(editisvalid==true){
				var address=window.location.href;
				var hostport=document.location.origin;
				var webserurl=hostport+"/HKBDST/WebServicePub?wsdl";
				var resturl=hostport+"/HKBDST/api/rest/RestPub";
				// 新增JSON键值对 
				Data = JSONUTIL.put(
					Data,
					"webserurl",
					webserurl
				);
				// 新增JSON键值对 
				Data = JSONUTIL.put(
					Data,
					"resturl",
					resturl
				);
				dy = HKBDP_HKFrame_Common_CommonPage_CommonUtils.assembleDynamicPara(
					"0",
					"com.sunsheen.hkbdp.hkdshare.serviceconfig.service.ServiceWord.createServiceWord",
					"java",
					Data
				);
				HKBDP_HKFrame_Common_CommonPage_CommonUtils.saveFormDataAndEditGrid(
					Data,
					"com.sunsheen.hkbdp.hkdshare.serviceconfig.service.share_service",
					tt,
					ItemData,
					"com.sunsheen.hkbdp.hkdshare.serviceconfig.service.share_service_item",
					dy,
					"service_id",
					function(ret){
						// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
						MSG.tip(
							ret.get("retmsg")
						);
						var tt=null;
						if(Data.flag=='update'){
							tt="update";
							Data.state='00';
						}
						else{
							tt="insert";
						}
						HKBDP_HKDShare_ServiceConfig_SaveLogAndClose.saveLogandclose(
							tt,
							"单数据集服务接口配置",
							"配置了一条单数据集服务接口："+Data.servicecode,
							"share_service",
							Data.service_id,
							"成功"
						);
					}
				);
			}else{
				//显示带有一段消息和一个确认按钮的警告框
				window.alert(
					"数据不全！"
				);
			}
		}else{
			// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
			MSG.tip(
				"表单验证失败"
			);
		}

		return;
	}
,
	//作者：小小四代目
	//创建时间：2017-01-19 10:58:16
	//描述：
	selectGrid:function(){
		// 得到表单的值 
		servicecode = FORM.getFormValue(
			"servicecode"
		);
		// 得到表单的值 
		servicename = FORM.getFormValue(
			"servicename"
		);
		// 通过参数加载表格的数据 
		GRID.reloadWithData(
			"Gridservice",
			{servicecode:servicecode,servicename:servicename}
		);

		return;
	}
,
	//作者：Administrator
	//创建时间：2015-04-30 09:55:55
	//描述：
	treeClick:function(node){
		var treeData = 0;

		if(node.attributes.data!=undefined){
			treeData = node.attributes.data;
			// 通过参数加载表格的数据 
			GRID.reloadWithData(
				"Gridservice",
				{code:treeData.code}
			);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-12-20 09:51:00
	//描述：
	updateDataset:function(){
		// 得到当前选中的对象 
		Data = GRID.getSelections(
			"Gridservice"
		);
		if(Data.length=='1'){
			if(Data[0].data.state !="11"){
				// 打开一个浮动的子窗口,传递JSON 
				DIALOG.show(
					{
						url:"WebService/ServiceConfig/DataTree.xhtml",
						window:window,
						width:1000,
						height:800,
						iconCls:"\"\"",
						title:"资料集",
						data:Data[0].data,
						maximizable:1,
						minimizable:1,
						callBack:function(ret1){
							// 重新加载表格的数据 
							GRID.reload(
								"Gridres"
							);
						}
					}
				);
			}else{
				//显示带有一段消息和一个确认按钮的警告框
				window.alert(
					"已发布的接口不能再关联资料集!"
				);
			}
		}else{
			//显示带有一段消息和一个确认按钮的警告框
			window.alert(
				"请选择一条服务信息进行资料集的关联"
			);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2017-01-10 11:15:49
	//描述：
	updateService:function(){
		// 得到当前选中行（多行）的数据 
		gridData = GRID.getCurrentRowsData(
			"Gridservice"
		);
		if(gridData&&gridData.length==1){
			if(gridData[0].state=='11'){
				// 调用该构件弹出警告信息提示框 
				MSG.alert(
					"接口已发布，请勿修改！"
				);
			}else{
				gridData[0].flag='update';
				if(gridData[0].serviceway=="thefile"){
					// 打开一个浮动的子窗口,传递JSON 
					DIALOG.show(
						{
							url:"HKBDP/HKDShare/ServiceConfig/FileInfo.xhtml",
							window:window,
							width:1300,
							height:680,
							iconCls:"\"\"",
							title:"文件访问",
							data:gridData[0],
							maximizable:1,
							minimizable:1,
							callBack:function(ret1){
								// 重新加载表格的数据 
								GRID.reload(
									"Gridservice"
								);
							}
						}
					);
				}else{
					// 打开一个浮动的子窗口,传递JSON 
					DIALOG.show(
						{
							url:"HKBDP/HKDShare/ServiceConfig/ServiceInfo.xhtml",
							window:window,
							width:1300,
							height:680,
							iconCls:"\"\"",
							title:"单数据集",
							data:gridData[0],
							maximizable:1,
							minimizable:1,
							callBack:function(ret1){
								// 重新加载表格的数据 
								GRID.reload(
									"Gridservice"
								);
							}
						}
					);
				}
			}
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择一条服务！"
			);
		}

		return;
	}
,
	//作者：小小四代目
	//创建时间：2017-01-09 15:17:57
	//描述：
	uploadDoc:function(){
		// 得到当前行选中的数据 
		gridData = GRID.getCurrentRowData(
			"Gridservice"
		);
		if(gridData){
			// 调用服务器组件方法 
			SERVER.call(
				{
					component:"com.sunsheen.cn.service.ServiceWord",
					method:"createServiceWord",
					data:gridData,
					callBack:function(ret){
						if(ret.get("retcode")==1){
							// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
							MSG.tip(
								ret.get("retmsg")
							);
							// 重新加载表格的数据 
							GRID.reload(
								"Gridservice"
							);
						}else{
							// 调用该构件弹出警告信息提示框 
							MSG.alert(
								ret.get("retmsg")
							);
						}
					}
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择一条服务进行复制"
			);
		}

		return;
	}
,
}
