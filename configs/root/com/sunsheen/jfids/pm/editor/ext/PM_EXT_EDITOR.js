/**
 * 通过该类可以扩展流编辑器的菜单项和节点类型。
 * mail:xiao.hui@sunsheen.cn
 */
PM_EXT_EDITOR={
		//页面加载完毕时间
		ON_READY:function(svg){
			//alert(svg);
		},
		//扩展的节点
		/*已有节点：start:"开始(S)",end:"结束(E)",job:"作业(J)","task":"人工任务(T)",fork:"分支(F)",join:"聚合(A)",
		or:"或(O)",subprocess:"子作业流(P)",fileEvent:"文件事件",timeEvent:"时间事件",custom:"自定义"*/
		NODE:{
//		   "network":"网络",
		   "start":"开始(S)",
		   "end":"结束(E)",
		   "custom":"自定义",
		   "fork":"分支(F)",
		   "join":"聚合(A)",
		   "covered":true
		},
		//扩展的菜单
		MENU:{
			"showJobDetail":function(n){
				debugger;
			    var node = HKPM.getItemInfo(n.id,'node');
			    var nodetype = node.type;
			    if("task"!=nodetype){
			    	return;
			    }else{
			    	alert(node.name);
			    }
			},
			/**
			 * 右键菜单显示时触发
			 */
			ON_SHOW:function(e,m){
			 	//var node = e.srcElement || e.target;
				//$('#showProcessDefinitionWin', m).remove();
				//debugger;
			},
			/**
			 * 如果返回true,则执行默认的作业流属性配置
			 */
			OVERRIDE_PROPERTY_FOR_PROCESS:function(p){
		    	return true;
		    },
		    /**
			 * 如果返回true,则执行默认的节点属性配置
			 */
		    OVERRIDE_PROPERTY_FOR_NODE:function(n,p){
		    	return true;
		    },
		    /**
			 * 如果返回true,则执行默认的连线属性配置
			 */
		    OVERRIDE_PROPERTY_FOR_LINE:function(l,p){
		    	return true;
		    }
		}
}