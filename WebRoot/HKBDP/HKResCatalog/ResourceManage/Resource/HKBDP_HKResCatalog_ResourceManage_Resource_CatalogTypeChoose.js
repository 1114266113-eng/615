$import("HKBDP/HKResCatalog/ResourceManage/Resource/HKBDP_HKResCatalog_ResourceManage_Resource_CatalogTypeChoose.js");
$import("HKBDP/HKFrame/Common/CommonPage/HKBDP_HKFrame_Common_CommonPage_CommonUtils.js");
$import("HKBDP/HKFrame/Common/CommonPage/HKBDP_HKFrame_Common_CommonPage_TreeUtils.js");
var HKBDP_HKResCatalog_ResourceManage_Resource_CatalogTypeChoose = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：admin
	//创建时间：2016-05-12 16:13:41
	//描述：
	add:function(theTreeNode){
		theTreeNode = (theTreeNode==null? theTreeNode : theTreeNode);
		// 得到结点的所有数据 
		treeData = TREE.getNodeDatas(
			this.node
		);
		if(treeData){
			if(!theTreeNode.leaf){//若不是叶子节点
				return;
			}
			// 合并三个JSON的值，覆盖目标对象中的属性 
			json = JSONUTIL.apply(
				{rootcode:"Z",roottext:"主题分类"},
				{typename:treeData.text,id:treeData.id},
				{typecode:treeData.code,mode:"insert"}
			);
			// 得到本页表格中所有的数据 
			gridData = GRID.getDatas(
				"Gridxgvj"
			);
			if(gridData.length>0){
				var flag="no";
				for(var i=0; i<gridData.length; i++){
					
					var s = "Z"
					if(gridData[i]&&gridData[i].rootcode==s){
					flag="yes";
					}
				}
				if(flag=="yes"){
					// 调用该构件弹出警告信息提示框 
					MSG.alert(
						"只能选一个分类！"
					);
				}else{
					// 在表格中插入新行并初始化值 
					GRID.insertRow(
						"Gridxgvj",
						json,
						1
					);
				}
			}else{
				// 在表格中插入新行并初始化值 
				GRID.insertRow(
					"Gridxgvj",
					json,
					1
				);
			}
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请选择需要添加的资源分类信息！"
			);
		}

		return;
	}
,
	//作者：admin
	//创建时间：2016-05-13 09:15:47
	//描述：
	colse:function(){
		// 得到本页表格中所有的数据 
		gridDatas = GRID.getDatas(
			"Gridxgvj"
		);
		if(gridDatas.length==0){
			MSG.alert("请先选择！");
			return;
		}
		// 关闭对话框，并且在返回父窗口时通过参数retData传递给父窗口参数 
		DIALOG.close(
			gridDatas
		);

		return;
	}
,
	//作者：admin
	//创建时间：2016-05-16 16:03:44
	//描述：
	onready:function(){
		// 在子窗口中获取父窗口传入的参数 
		json = DIALOG.getParameter();
		var the_tableSchema = json.tableSchema;
		var sqlURL = "./data/TreeData.svt?sqlid=ResTypeControls.queryTreeListBy";
		if(the_tableSchema == "ods"){
			sqlURL = sqlURL+"ODS";
		}else if(the_tableSchema == "dw"){
			sqlURL = sqlURL+"DW";
		}else if(the_tableSchema == "dm"){
			sqlURL = sqlURL+"DM";
		}
		// 重新指定数据源并加载树 
		TREE.reload(
			"treePGsV",
			sqlURL
		);
		HKBDP_HKFrame_Common_CommonPage_TreeUtils.searchDataOntree(
			"treePGsV",
			"rescatanames"
		);
		// 通过参数加载表格的数据 
		GRID.reloadWithData(
			"Gridxgvj",
			json
		);

		return;
	}
,
	//作者：admin
	//创建时间：2016-05-13 09:10:47
	//描述：
	remove:function(){
		// 在子窗口中获取父窗口传入的参数 
		jso = DIALOG.getParameter();
		// 得到当前行选中的数据 
		gridData = GRID.getCurrentRowData(
			"Gridxgvj"
		);
		if(gridData&&gridData.mode&&gridData.mode=="old"){
			// 合并两个JSON的值，覆盖目标对象中的属性 
			jso = JSONUTIL.apply(
				{comrescatalogid:jso.id},
				{id:gridData.id}
			);
			HKBDP_HKFrame_Common_CommonPage_CommonUtils.saveMultiBean(
				[{formData:jso,sqlId:"ComCataTypeRelRecord.delRelOnCatalogAndCatalogType"}],
				[],
				{},
				function(ret){
					// 删除表格当前选中的行 
					GRID.removeSelectedRow(
						"Gridxgvj"
					);
					//节点 Name[结束] Type[End] External属性为空
				}
			);
		}else{
			// 删除表格当前选中的行 
			GRID.removeSelectedRow(
				"Gridxgvj"
			);
		}

		return;
	}
,
	//作者：Administrator
	//创建时间：2016-06-13 16:52:43
	//描述：
	treeClick:function(node,e){
		this.node=node
		HKBDP_HKResCatalog_ResourceManage_Resource_CatalogTypeChoose.add(
			node
		);

		return;
	}
,
}
