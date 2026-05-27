var HKBDP_HKFrame_Common_CommonPage_CommBack = {
	//global variables ---------------------
	//end ----------------------------------

	//作者：Administrator
	//创建时间：2015-06-18 15:09:54
	//描述：
	commBack:function(ret,girdids,formids,closeflag){
		if(ret.get('retcode') == '1'){
			// 调用该构件将从系统顶部的中间弹出一个自上而下滑动的提示框 
			MSG.tip(
				ret.get('retmsg')
			);
			if(girdids && girdids.length > 0){
				for(var i = 0;i < girdids.length ; i++){
					GRID.reload(girdids[i]);
				}
			}
			if(formids && formids.length >0 ){
				for(var i = 0;i<formids.length;i++){
					FORM.reset(formids[i])
				}
			}
			// 顶部工具条按钮取消操作 
			TOPBAR.cancel();
			if(closeflag ){
				// 关闭对话框 
				DIALOG.close();
			}
		}else{
			// 调用该构件弹出错误信息提示框 
			MSG.error(
				ret.get('retmsg') 
			);
		}

		return;
	}
,
}
