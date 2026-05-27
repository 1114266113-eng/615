/**
 * 要使用扩展功能，需要把本文件名改成:PM_EXT.js或者新建一个PM_EXT.js命名的文件。
 * 有问题联系:xiao.hui@sunsheen.cn
 */

PM_EXT={
		/**
		 * 流程图加载完毕会调用这个函数。
		 * 参数:流程图的SVG对象
		 */
		ON_READY:function(svg){
			//$("#processContainer").html("<text id=\"processImageTime\" text-anchor=\"middle\" x=\"5\" y=\"111\" style=\"cursor:text;font-size:1.6em;font-weight:bold;font-style:italic;fill:#90333E;\">这是自定义文字.</text>");
		},
		/**
		 * 流程图右键菜单。
		 * 返回的json键值对中,key代表菜单项的键，应该在所有的菜单项中唯一，其key对应的值如果为
		 *   :一个function，这表示点击该菜单项要执行的方法，该方法的参数为右键点击的对象(可能为节点或者流程图对象)。可以覆盖已经存在的key，表示替代原有的功能。
		 *   :一个boolean值,表示可以显示(true)或者隐藏(false)菜单项。系统有默认的菜单项有:redo-重新提交;next-往下流转;pause-暂停;active-激活;cancel-终止;stateOk-设为完成;zoomin-放大流图;zoom-原始大小;zoomout-缩小流图;refresh-刷新;openDef-打开定义;download-导出流图;login-登录;logout-退出;
		 *   :为大写的关键字DISABLE_ON_INSTANCE_DELETE时,其值为一个字符串数组,内容为菜单的key值，表示当作业流被取消后，不显示哪些菜单项。
		 */
		MENU:function(){
			return {
				"sshlogin":function(n){
				    var data = $(n);
				    console.log(data);
					//alert(data.attr('jobid'));
				    //该变量为瞬时变量，不会持久化。
				    //PM.redo(data.attr('jobid'),{AAA:123,CCC:"这是中文参数",BBB:'this is character'});
				},
				"redo":false,
				"next":function(n){
					alert(2333);
				},
				DISABLE_ON_INSTANCE_DELETE:["redo","pause","next"]
			}
		}(),
		/**
		 * 流程在运行时，节点执行过程中会调用该方法。需要注意的是，一个节点重开始执行到执行完成会调用三次该方法。
		 * 可以利用其参数获取节点的运行状态:
		 * 参数结构为
		 *{
		
				id:"2dbd7d7217cc4ee3ae0de8c38143eb35"
				nodeKey:"HKFlow_node_1"
				nodeType:"task"
				state:2,//1-正在运行,2-正常完成，20-异常结束
				data:{}//data值为后台向前台传出的自定义参数。有时不存在该字段。
		  }
		 * 
		 */
		CALLBACK_JOB_INVOKE:function(t){
			//debugger;
			//alert("AAA");
	    },
	    /**
	     * 双击流程图节点时会调用该方法。
	     * 参数为双击的节点对象。
	     */
	    EVENT_DBLCLICK_JOB_NODE:function(node){
	    	alert();
	    },
	    /**
	     * 单击流程图节点时会调用该方法。
	     * 参数为单击击的节点对象。
	     */
	    EVENT_CLICK_JOB_NODE:function(node){
	    	var nodekey = node.attr("nodekey");
	    	window.parent;
	    	debugger;
	    },
	    //鼠标右键菜单事件
        EVENT_CONTEXT_MENU:function(menu){
			//debugger;
			//$('#pause', menu).remove();
		}
      
}