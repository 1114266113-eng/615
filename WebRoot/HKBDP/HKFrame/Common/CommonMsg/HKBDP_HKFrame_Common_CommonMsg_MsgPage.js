$import("HKBDP/HKFrame/Common/CommonPage/HKBDP_HKFrame_Common_CommonPage_CommonUtils.js");
var HKBDP_HKFrame_Common_CommonMsg_MsgPage = {
	//作者：51052
	//创建时间：2019-03-14 11:30:38
	//描述：
	deleteRow:function(){
		// 得到当前选中行的单元格的数据 
		id = GRID.getCurrentRowCellData(
			"Grid1ucY",
			"id"
		);
		if(id!=null&&id!=""){
			// 调用该构件弹出确认信息提示框 
			MSG.confirm(
				"确认删除？",
				function(ret1){
					if(ret1 == "yes"){
						HKBDP_HKFrame_Common_CommonPage_CommonUtils.saveMultiBean(
							[{formData:{id:id},beanName:'com.sunsheen.hearken.common.commonmsg.system_question_solution',mode:"del"}],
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
					}
					//节点 Name[结束] Type[End] External属性为空
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请先选择一条数据"
			);
		}

		return;
	}
,
	//作者：51052
	//创建时间：2019-03-13 17:54:30
	//描述：
	insertQuestion:function(){
		// 打开一个浮动的子窗口,传递JSON 
		DIALOG.show(
			{
				url:"HKBDP/HKFrame/Common/CommonMsg/detailPage.xhtml",
				window:window,
				width:1000,
				height:700,
				iconCls:"\"\"",
				title:"问题新增",
				data:{flag:"insert"},
				maximizable:true,
				minimizable:true,
				callBack:function(ret1){
					// 刷新当前框架 
					TOPBAR.refresh();
				}
			}
		);

		return;
	}
,
	//作者：51052
	//创建时间：2019-03-14 11:13:48
	//描述：
	query:function(){
		// 根据传入的表单名，取得该表单所有的值 
		formData = FORM.getFormDataMapping(
			"formxcP0"
		);
		// 通过参数加载表格的数据 
		GRID.reloadWithData(
			"Grid1ucY",
			formData
		);

		return;
	}
,
	//作者：51052
	//创建时间：2019-03-13 19:32:22
	//描述：
	refresh:function(){
		// 刷新当前框架 
		TOPBAR.refresh();

		return;
	}
,
	//作者：51052
	//创建时间：2019-03-14 11:12:50
	//描述：
	reset:function(){
		// 重置表单 
		FORM.reset(
			"formxcP0"
		);

		return;
	}
,
	//作者：51052
	//创建时间：2019-03-14 09:26:33
	//描述：
	rowDoubleClick:function(grid,rowIndex,e){
		// 得到当前选中行的单元格的数据 
		data = GRID.getCurrentRowCellData(
			"Grid1ucY",
			"id"
		);
		// 打开一个浮动的子窗口,传递JSON 
		DIALOG.show(
			{
				url:"HKBDP/HKFrame/Common/CommonMsg/detailPage.xhtml",
				window:window,
				width:1000,
				height:700,
				iconCls:"\"\"",
				title:"问题明细",
				data:{flag:"detail",id:data},
				maximizable:true,
				minimizable:true
			}
		);

		return;
	}
,
	//作者：51052
	//创建时间：2019-03-14 10:15:33
	//描述：
	update:function(){
		// 得到当前选中行的单元格的数据 
		id = GRID.getCurrentRowCellData(
			"Grid1ucY",
			"id"
		);
		if(id!=null&&id!=""){
			// 打开一个浮动的子窗口,传递JSON 
			DIALOG.show(
				{
					url:"HKBDP/HKFrame/Common/CommonMsg/detailPage.xhtml",
					window:window,
					width:1000,
					height:700,
					iconCls:"\"\"",
					title:"问题修改",
					data:{id:id,flag:"update"},
					maximizable:true,
					minimizable:true,
					callBack:function(ret1){
						// 刷新当前框架 
						TOPBAR.refresh();
					}
				}
			);
		}else{
			// 调用该构件弹出警告信息提示框 
			MSG.alert(
				"请先选择一条数据！"
			);
		}

		return;
	}
,
}
