$import("HKBDP/HKFrame/Common/CommonPage/HKBDP_HKFrame_Common_CommonPage_TreeUtils.js");
var HKBDP_HKResCatalog_ResSearch_changeCatalogType = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：51052
	//创建时间：2019-01-02 10:31:46
	//描述：
	chooseCata:function(node,e){
		GRID.removeAllRow("GridkJwO");
		if(!node.leaf){
			return;
		}
		var cataId = node.id;
		// 通过参数加载表格的数据 
		GRID.reloadWithData(
			"GridkJwO",
			{rescatatypeid:cataId}
		);

		return;
	}
,
	//作者：51052
	//创建时间：2019-01-02 10:17:58
	//描述：
	chooseSchema:function(){
		// 得到表单的值 
		catalog = FORM.getFormValue(
			"selectJ9Et"
		);
		// 重新指定数据源并加载树 
		TREE.reload(
			"treeAQMe",
			"./data/TreeData.svt?sqlid=Rscommon.getResTypeByRoot&type="+catalog
		);
		GRID.removeAllRow("GridkJwO");
		TOPWIN.FORM.setFormValue("catalogTypeName","");
		TOPWIN.FORM.setFormValue("catalogType","");

		return;
	}
,
	//作者：51052
	//创建时间：2019-01-02 11:24:46
	//描述：
	moveCatalogs:function(){
		//获取目标资源目录
		var catalogTypeId = TOPWIN.FORM.getFormValue("catalogType");
		//获取需要改变的资料集集合
		var catalogs = GRID.getCurrentRowsData("GridkJwO");
		//获取源资源目录
		var currentNode = TREE.getCurrentNode("treeAQMe");
		var sourceCatalogTypeId = currentNode.id;
		if(sourceCatalogTypeId == catalogTypeId){
			MSG.alert("该资料集已经在该资源目录下！");
			return;
		}
		if(catalogTypeId ==""){
			MSG.alert("请先选择目标资源目录！");
			return ;
		}else if(catalogs == ""){
			MSG.alert("请先选择需要改变的资料集！");
			return ;
		}
		//节点 Name[自定义] Type[Custom] External属性为空
		//组装配置数组
		var configArray = new Array();
		for(var ii = 0;ii<catalogs.length;ii++){
			configArray.push(catalogs[ii]);
		}
		//组装json格式
		var postJsonString = {
			reqType : "moveCatalogs",
			reqData : {
				catalogType : catalogTypeId,							//源数据库类型（可选值：ORACLE、MYSQL、POSTGRES、SQLSERVER）
				catalogList : configArray
			}
		};
		var postJson = JSON.stringify(postJsonString);
		var myMask = new JFUI.LoadMask(JFUI.getBody(), {
			msg    : "正在执行,请等待...",//你要写成Loading...也可以
			msgCls : 'z-index:10000;'
		});
		myMask.show();
		//修改cron表达式
		$.ajax({
		    type: "POST",
		    url: "./RSCommonServlet.svt",
		    contentType: 'application/json',
		    data:postJson,
		    dataType: "text",
		    success: function(data, textStatus, jqXHR) {
		    	myMask.hide();
		        //var obj = data;
		        var obj = JSON.parse(data);
		        if(obj.retCode=="500"){
		        	showExceptionMsg(obj)
		        	
		        }else{
		        	MSG.tip(obj.retMsg);
		        	//刷新框架
		        	TOPBAR.refresh();
		        }
		        
		    }
		});
		function showExceptionMsg(retJson){
			retJson.retmsg = retJson.retMsg;
			DIALOG.show({
				url:"HKBDP/HKFrame/Common/CommonPage/MessagePage/messagePage.xhtml",
				window:window,
				width:800,
				height:600,
				iconCls:"\"\"",
				title:"\"结果信息\"",
					data:retJson,
					maximizable:true,
					minimizable:true,
					callBack:function(ret1){
					}
				}
			);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-05-03 15:23:52
	//描述：
	onready:function(){
		HKBDP_HKFrame_Common_CommonPage_TreeUtils.searchDataOntree(
			"treeAQMe",
			"rescatanames"
		);

		return;
	}
,
	//作者：admin
	//创建时间：2016-05-13 09:12:40
	//描述：
	showCatalogType:function(){
		// 得到表单的值 
		tableSchema = FORM.getFormValue(
			"selectJ9Et"
		);
		if(tableSchema=="A"){
			tableSchema = "public";
		}else if(tableSchema=="B"){
			tableSchema = "dw";
		}else if(tableSchema=="C"){
			tableSchema = "dm";
		}
		// 打开一个浮动的子窗口,传递JSON 
		DIALOG.show(
			{
				url:"HKBDP/HKResCatalog/ResourceManage/Resource/catalogTypeChoose.xhtml",
				window:window,
				width:800,
				height:600,
				iconCls:"\"\"",
				title:"资源分类选择",
				data:{id:'0',tableSchema:tableSchema},
				maximizable:1,
				minimizable:1,
				callBack:function(gridDatas){
					TOPWIN.FORM.setFormValue("catalogTypeName",gridDatas[0].typename);
					TOPWIN.FORM.setFormValue("catalogType",gridDatas[0].id);
				}
			}
		);

		return;
	}
,
	//作者：51052
	//创建时间：2019-01-02 10:37:46
	//描述：
	showMovePage:function(){
		// 打开一个浮动的子窗口,传递JSON 
		DIALOG.show(
			{
				url:"HKBDP/HKResCatalog/ResSearch/changeCatalogType.xhtml",
				window:window,
				width:1340,
				height:800,
				iconCls:"\"\"",
				title:"移动资料集",
				data:{},
				maximizable:1,
				minimizable:1,
				callBack:function(ret1){
					// 刷新当前框架 
					TOPBAR.refresh();
				}
			}
		);

		return;
	}
,
	//作者：wangx
	//创建时间：2025-07-09 14:51:42
	//描述：
	showTraceability:function(){
		// 得到树当前选中结点的对象 
		treeData = TREE.getCurrentNode(
			"treeAQMe"
		);
		var data = treeData.attributes.data
		console.log("treeData",data);
		if(treeData!=undefined&&data.flag=="table"){
			var url = 'HKBDP/HKResCatalog/ResSearch/traceability.html?dataId='+treeData.id
			console.log("url",url);
			// 打开一个浮动的子窗口 
			DIALOG.show(
				{
					url:url,
					window:"window",
					width:800,
					height:600,
					title:"溯源分析",
					callBack:function(ret1){
					}
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择需要溯源的资料集"
			);
		}

		return;
	}
,
}
