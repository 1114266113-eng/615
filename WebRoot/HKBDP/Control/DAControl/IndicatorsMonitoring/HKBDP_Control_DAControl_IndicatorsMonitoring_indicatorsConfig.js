$import("HKBDP/HKFrame/Common/CommonPage/HKBDP_HKFrame_Common_CommonPage_CommonUtils.js");
var HKBDP_Control_DAControl_IndicatorsMonitoring_indicatorsConfig = {
	//作者：51052
	//创建时间：2019-03-20 16:20:33
	//描述：
	refresh:function(){
		// 刷新当前框架 
		TOPBAR.refresh();

		return;
	}
,
	//作者：51052
	//创建时间：2019-03-20 14:49:49
	//描述：
	save:function(){
		// 调用sql语句返回List 
		SERVER.getList(
			{
				sqlid:"IndicatorsMonitoring.getChickedCata",
				data:{},
				callBack:function(checkdDatas){
					// 得到树当前所有已经勾选结点的数据数组 
					pageChecked = TREE.getCheckedDatas(
						"tree7B0S"
					);
					var insertArray = new Array();
					var deleteArray = new Array();
					
					var checkdDatasArray = new Array();
					var pageCheckedArray = new Array();
							
					
					if(pageChecked.length == 0){//若页面上不选中任何一个
						if(checkdDatas.length == 0){//表中并没有数据	->什么都不做
							MSG.alert("无效操作。。。");
							return;
						}else{//->	全部删除
							for(var i = 0;i<checkdDatas.length;i++){
								deleteArray.push(checkdDatas[i].get('codeid'));
							}
						}
					}else{//页面上有选择
						if(checkdDatas.length == 0){//表中并没有数据	->全部新增
							for(var i = 0;i<pageChecked.length;i++){
								insertArray.push(pageChecked[i].id);
							}
						}else{//做对比
							for(var i = 0;i<checkdDatas.length;i++){
								checkdDatasArray.push(checkdDatas[i].get('codeid'));
							}
							for(var i = 0;i<pageChecked.length;i++){
								pageCheckedArray.push(pageChecked[i].id);
							}
							checkdDatasArray.sort();
							pageCheckedArray.sort();
							
							//数据对比-------------------------------------------------------------
							for (var c =0;c< pageCheckedArray.length;c++){
							    var index = checkdDatasArray.indexOf(pageCheckedArray[c]);
							    if (index < 0 ){//表中没有该数据
							        insertArray.push(pageCheckedArray[c]);
							    } else if(index == 0){ //刚好相对的数据
							        checkdDatasArray.shift();
							    } else{
							        deleteArray = deleteArray.concat(pageCheckedArray.slice(0,index));
							        checkdDatasArray.splice(0,index+1);
							    }
							}
							if(checkdDatasArray.length>0){
							    deleteArray = deleteArray.concat(checkdDatasArray);
							}
							//数据对比-------------------------------------------------------------
							
						}
					}
					//组装bean
					var beanArray = new Array();
					for(var i =0;i<insertArray.length;i++){
						var formData = { 'codeid' : insertArray[i] };
						var bean = {'formData':formData,'beanName':'com.sunsheen.jfids.control.tool.indicators_catatype','mode':'insert'}
						beanArray.push(bean);
					}
					for(var i =0;i<deleteArray.length;i++){
						var formData = { 'codeid' : deleteArray[i] };
						var bean = {'formData':formData,'beanName':'com.sunsheen.jfids.control.tool.indicators_catatype','mode':'del'}
						beanArray.push(bean);
					}
					HKBDP_HKFrame_Common_CommonPage_CommonUtils.saveMultiBean(
						beanArray,
						[],
						{},
						function(ret){
							if(ret.get("retcode")=="1"){
								// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
								MSG.tip(
									ret.get("retmsg")
								);
								// 刷新当前框架 
								TOPBAR.refresh();
							}else{
								// 调用该构件弹出错误信息提示框 
								MSG.error(
									ret.get("retmsg")
								);
							}
						}
					);
					//节点 Name[结束] Type[End] External属性为空
				}
			}
		);

		return;
	}
,
}
