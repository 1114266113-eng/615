$import("HKBDP/HKFrame/Common/CommonPage/HKBDP_HKFrame_Common_CommonPage_TreeUtils.js");
var HKBDP_HKDI_SemiStructureDataIn_ResourceCfg_TreeDir = {
	//作者：10604
	//创建时间：2018-09-01 11:51:44
	//描述：
	doubleclick:function(node,e){
		var node = TREE.getCurrentNodeDatas("treeAQMe");
		if(node==null){
			MGS.alert("请选择资料集");
		}else{
			if(node.flag!="table"){
				//MGS.alert("请选择资料集");
			}else{
				DIALOG.close(node);
			}
		}

		return;
	}
,
	//作者：10604
	//创建时间：2018-09-01 11:47:51
	//描述：
	onRedy:function(){
		HKBDP_HKFrame_Common_CommonPage_TreeUtils.searchDataOntree(
			"treeAQMe",
			"rescatanames"
		);

		return;
	}
,
}
