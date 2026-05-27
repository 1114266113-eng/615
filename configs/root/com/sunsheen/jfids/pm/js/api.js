/**
提示层
*/
this.vtip = function() {    
    this.xOffset = -10; // x distance from mouse
    this.yOffset = 10; // y distance from mouse       
    $(".vtip").unbind().hover(    
        function(e) {
            this.t = this.attributes.nodename.value;
            this.title = ''; 
            this.top = (e.pageY + yOffset); this.left = (e.pageX + xOffset);
            
            $('body').append( '<p id="vtip"><img id="vtipArrow" />' + this.t + '</p>' );
                        
            $('p#vtip').css("top", this.top+"px").css("left", this.left+"px").fadeIn("slow");
            
        },
        function() {
            this.title = this.t;
            $("p#vtip").fadeOut("slow").remove();
        }
    ).mousemove(
        function(e) {
            this.top = (e.pageY + yOffset);
            this.left = (e.pageX + xOffset);
                         
            $("p#vtip").css("top", this.top+"px").css("left", this.left+"px");
        }
    );            
    
};

document.oncontextmenu=function(){return false;}

function contextMenu(){
	//默认的菜单项
	 var menu ={
	                'redo': function(t) {
		              var data = $(t);
		              PM.menu_redo({defId:data.attr('defid'),instanceId:data.attr('instanceid'),jobId:data.attr('jobid'),jobKey:data.attr('nodekey'),nodeName:data.attr('nodename'),nodeType:data.attr('nodetype'),jobState:data.attr('jobstate'),nodeAble:data.attr('nodeable')},t);
		              return false;
		            },
		            'alone': function(t) {
		            	var data = $(t);
		            	PM.menu_alone({defId:data.attr('defid'),instanceId:data.attr('instanceid'),jobId:data.attr('jobid'),jobKey:data.attr('nodekey'),nodeName:data.attr('nodename'),nodeType:data.attr('nodetype'),jobState:data.attr('jobstate'),nodeAble:data.attr('nodeable')},t);
		            	return false;
		            },
		            'next': function(t) {
		               var data = $(t);
		               PM.menu_next({defId:data.attr('defid'),instanceId:data.attr('instanceid'),jobId:data.attr('jobid'),jobKey:data.attr('nodekey'),nodeName:data.attr('nodename'),nodeType:data.attr('nodetype'),jobState:data.attr('jobstate'),nodeAble:data.attr('nodeable')},t);
		               return false;
		            },
		            'pause': function(t) {
		               var data = $(t);
		               PM.menu_pause({defId:data.attr('defid'),instanceId:data.attr('instanceid'),jobId:data.attr('jobid'),jobKey:data.attr('nodekey'),nodeName:data.attr('nodename'),nodeType:data.attr('nodetype'),jobState:data.attr('jobstate'),nodeAble:data.attr('nodeable')},t);
		               return false;
		            },
		            'active': function(t) {
		              var data = $(t);
		              PM.menu_active({defId:data.attr('defid'),instanceId:data.attr('instanceid'),jobId:data.attr('jobid'),jobKey:data.attr('nodekey'),nodeName:data.attr('nodename'),nodeType:data.attr('nodetype'),jobState:data.attr('jobstate'),nodeAble:data.attr('nodeable')},t);
		              return false;
		            },
		            'cancel': function(t) {
		              var data = $(t);
		              PM.menu_cancel({defId:data.attr('defid'),instanceId:data.attr('instanceid'),jobId:data.attr('jobid'),jobKey:data.attr('nodekey'),nodeName:data.attr('nodename'),nodeType:data.attr('nodetype'),jobState:data.attr('jobstate'),nodeAble:data.attr('nodeable')},t);
		              return false;
		            },
		            'stateOk':function(t){
		            	  var data = $(t);
			              PM.menu_stateOk({defId:data.attr('defid'),instanceId:data.attr('instanceid'),jobId:data.attr('jobid'),jobKey:data.attr('nodekey'),nodeName:data.attr('nodename'),nodeType:data.attr('nodetype'),jobState:data.attr('jobstate'),nodeAble:data.attr('nodeable')},t);
			              return false;
		            },
		            //放大
		            'zoomin':function(t){
		            	//debugger;
		            	var svg = $(t);
		            	var width = svg.attr("width");
		            	var height = svg.attr("height");
		            	
		            	svg.attr("width",parseInt(width*1.2));
		            	svg.attr("height",parseInt(height*1.2));
		            	
		            },
		            //缩小
		            'zoomout':function(t){
		            	var svg = $(t);
		            	var width = svg.attr("width");
		            	var height = svg.attr("height");
		            	
		            	svg.attr("width",parseInt(width*0.8));
		            	svg.attr("height",parseInt(height*0.8));
		            },
		            //恢复原始大小
		            'zoom':function(t){
		            	var svg = $(t);
		            	var width = svg.attr("w");
		            	var height = svg.attr("h");
		            	
		            	svg.attr("width",parseInt(width));
		            	svg.attr("height",parseInt(height));
		            },
		            'openDef': function(t) {
		              var data = $(t);
		              PM.menu_openDef({defId:data.attr('defid'),instanceId:data.attr('instanceid'),jobId:data.attr('jobid'),jobKey:data.attr('nodekey'),nodeName:data.attr('nodename'),nodeType:data.attr('nodetype')},t);
		              return false;
		            },
		            'login': function(t) {
		            	jQuery.getScript(PM.PATHS.ROOTPATH+"/com/sunsheen/jfids/pm/login/login.js",function(data, status, jqxhr){
		            		LOGIN.showWin(function(un,pwd){
		            			$.ajax({
		            				url:PM.PATHS.SYSTEM+"/login",
		            				type:"post",//默认get
		            				async:false,//是否异步 false为同步	
		            				data:{"account":un,"password":pwd},
		            				//dataType:"text",//返回数据格式
		            				success:function(data,dataStatus){
		            					LOGIN.closeWin();
		            					window.location.reload();//刷新网页框架
		            					//PM.tip("登录系统成功!");
		            			    },
		  							error:function(data,dataStatus){
										PM.tip("登录系统失败!");
									}
		            				});
		            			
		            		});
		            	});
		                return false;
		            },
		            'logout': function(t) {
		            	$.ajax({
          				url:PM.PATHS.SYSTEM+"/logout",
          				type:"post",//默认get
          				async:false,//是否异步 false为同步	
          				data:{},
          				success:function(data,dataStatus){
          					window.location.reload();//刷新网页框架
          					//PM.tip("退出系统成功!");
          				},
							error:function(data,dataStatus){
								PM.tip("退出系统失败!");
							}	
          			});
		            	return false;
		            },
		            'download': function(t) {
		            	var data = $(t);
		            	PM.menu_download({defId:data.attr('defid'),instanceId:data.attr('instanceid'),jobId:data.attr('jobid'),jobKey:data.attr('nodekey'),nodeName:data.attr('nodename'),nodeType:data.attr('nodetype')},t);
		                return false;
		            },
		            'refresh':function(t,e){
		            	window.location.reload(true); 
		            }
		          }
	 //添加上扩展的菜单项和构造禁用菜单项
	var disableMenu =[];
    if(typeof(PM_EXT) != 'undefined' ){
		 var extMenu =  PM_EXT.MENU;
		 if(extMenu){
			 for(var o in extMenu){  
				  var extM = extMenu[o];
				  var type = (typeof extM);
				  if(type == 'function' ){
					  menu[o]=extM;
				  }else{
					  if(!extM && type=='boolean' ){
						  delete menu[o];
						  disableMenu.push(o);
					  }
				  }
			 }
		 }
 	 }
	 
	 $('.processNodeWrapper,#processImageWrapper').contextMenu('processMonitorMenu', 
		     {    //菜单样式
			      menuStyle: {
			        border: '1px solid #95B8E7'
			      },
			      //菜单项样式
			      itemStyle: {
			        fontFamily : 'Microsoft Yahei',
			        color: '#000',
			        border: 'none',
			        fontSize:'12px',
			        padding: '1px'
			
			      },
			      //菜单项鼠标放在上面样式
			      itemHoverStyle: {
			        color: '#0E2D5F',
			        backgroundColor: '#95B8E7',
			        border: 'none'
			      },
		          bindings: menu
		          ,
		          onShowMenu: function(e, menu) {
		        	  //运行右键菜单事件
		        	  if(typeof(PM_EXT) != 'undefined' ){
				    		PM_EXT.EVENT_CONTEXT_MENU?PM_EXT.EVENT_CONTEXT_MENU(e,menu):null;
				      }
		        	  
		        	  if(SVG&&SVG.attr("state")==3){
		        		  if(typeof(PM_EXT) != 'undefined' ){
		        			  var disN = PM_EXT.MENU.DISABLE_ON_INSTANCE_DELETE;
		        			  if(disN){
		        				  for(var i=0;i<disN.length;i++){
		        					  $('#'+disN[i], menu).remove();
		        				  }
		        			  }
		        		  }
		        	  }
		        	  
			          //提取针对不同目标的菜单项	  
		        	  var menuItems = menu[0].children[0].children;
		        	  var pMenu = [],nMenu = [];
		        	  $.each(menuItems,function(k,n){
		        		  var t = $(n).attr("target");
		        		  if(t=='P'){
		        			  pMenu.push(n.id);
		        		  }
		        		  if(t=='N'){
		        			  nMenu.push(n.id);
		        		  }
		        	  });
			        	  
			           //移除被禁用了的菜单	  
			           for(var i=0;i<disableMenu.length;i++){
			        	   $('#'+disableMenu[i], menu).remove();
			           }	  
			        	  
			          	var node = e.srcElement||e.target;
			          	
			          	//屏蔽在作业流上不出现的菜单项
			          	if(node.nodeName== 'svg'){
			          		$('#next', menu).remove();
			          		$('#alone', menu).remove();
			          		for(var i=0;i<nMenu.length;i++){
			          			$('#'+nMenu[i], menu).remove();
			          		}
			          	}
			          	
			          	
			          	//屏蔽在节点上不出现的菜单项
				        if (node.nodeName== 'IMG' || node.nodeName=='image'|| node.nodeName=='use') {
				        	
				        	for(var i=0;i<pMenu.length;i++){
			          			$('#'+pMenu[i], menu).remove();
			          		}
				        	
				           $('#zoomin', menu).remove();
				           $('#zoomout', menu).remove();
				           $('#zoom', menu).remove();
				           var type = $(node).attr("nodetype");
				           
				           if(type=='task'){//type!='job'&&type!='timeEvent'
				        	   $('#pause', menu).remove();
				        	   $('#active', menu).remove();
				        	   $('#cancel', menu).remove();
				           }
				        }
				        
				       
				        
			        
			        return menu;
			      }

		    });
	
	
	
}
//用于在平台里面动态添加dom结构时触发。core.js里面调用。
/*PM_CALLBACK= function(){
    vtip();
	contextMenu();
}*/

	
PM.onDblClickInsImageNode=function(defId,instanceId,id,key,name,type){
	if(!id){
		return;
	}
	jQuery.getScript(PM.PATHS.ROOTPATH+"/com/sunsheen/jfids/pm/node/nodeInfo.js",function(data, status, jqxhr){
		$.ajax({
			//url:PM.PATHS.JOB+"/instance/"+instanceId+"/key/"+key+"/detail?web_framework=extjs",
			url:PM.PATHS.JOB+"/"+id+"/detail?web_framework=extjs",
			type:"get",//默认get
			async:false,//是否异步 false为同步		
			//dataType:"text",//返回数据格式
			success:function(data,dataStatus){	
				//debugger;
				var sd=[];
				if(!data.type){
					sd=[{name:"作业名",id:"jobname",value:data['jobname']?data['jobname']:""},
					      {name:"作业ID",id:"processId",value:data['jobid']?data['jobid']:""},
					      {name:"资源调度ID",id:"bizId",value:data['bizid']?data['bizid']:""},
					      {name:"操作者",id:"operator",value:data['operator']?data['operator']:""},
					      {name:"命令",id:"command",value:data['command']?data['command']:""},
					      {name:"状态",id:"state",value:data['state']?data['state']:""},
					      {name:"退出码",id:"exitCode",value:data['exitcode']?data['exitcode']:""},
					      {name:"CPU使用",id:"cpuUsage",value:data['cputime']?data['cputime']:""},
					      {name:"内存消耗(M)",id:"memoryUsage",value:data['memory']?data['memory']:""},
					      {name:"提交时间",id:"submitTime",value:data['submittime']?data['submittime']:""},
					      {name:"开始时间",id:"createTime",value:data['createtime']?data['createtime']:""},
					      {name:"完成时间",id:"finishTime",value:data['finishtime']?data['finishtime']:""},
					      {name:"执行主机",id:"exechosts",value:data['exechosts']?data['exechosts']:""}
					      ]
				}else{
					sd=[{name:"作业名",id:"jobname",value:data['jobName']?data['jobName']:""},
					      {name:"作业ID",id:"processId",value:data['id']?data['id']:""},
					      {name:"操作者",id:"operator",value:data['operator']?data['operator']:""},
					      {name:"状态",id:"state",value:data['state']?(data['state']==2?"正常运行":(data['state']==1?"正在运行":"运行失败")):""},
					      {name:"开始时间",id:"createTime",value:data['createTime']?data['createTime']:""},
					      {name:"完成时间",id:"finishTime",value:data['finishTime']?data['finishTime']:""}
					      ]
				}
				
				NODE.showWin("节点运行信息",sd)
			},
			error:function(data,dataStatus){
				PM.tip("获取作业运行信息失败!",1);
			}
			
		});
	});
			
	return;
}

//用于存储旋转节点的定时执行句柄
window.runningNode = {};

/**
 * 将正在执行的节点加上旋转动画效果
 */
function renderRunningNode(node){
	 if(!node){
		 var runningNodes = $(".running");
		 for (var i = 0; i < runningNodes.length; i++) {
			(function(e){
				var node = $(runningNodes[e]);
				runningNode[node.attr("nodekey")] = setInterval(rnWapper(node), 80);
			 })(i)
		 }
	 }else{
		 var rnode = node.attr("class");//  node.hasClass("running")
		 if(rnode&&rnode.indexOf("running")==-1){
			 runningNode[node.attr("nodekey")] =  window.setInterval(rnWapper(node), 80);
		 }
	 }

     function rnWapper(_rn) {
         var rn = $(_rn);
         var i = 0;
         ///console.log("AAAAA"+i);
         var x = parseInt(rn.attr("x"));
         var y = parseInt(rn.attr("y"));
         var cx = x + 16;//24
         var cy = y + 16;//24
         //alert(cx+":"+cy)
         return function() {
        	 //console.log("bbb"+i);
        	 //rn.attr("transform", "rotate(" + (i * 10) +  ")");
        	 rn.attr("transform", "rotate(" + (i * 10) + " " + cx + "," + cy + ")");
        	 //rn.attr("transform", "translate("+(-cx/(2*i))+","+(-cy/(2*i))+") scale("+(i/10)+")");
             if (i == 36) {
                 i = 0;
             }
             i++;
         }
     }
}
/**
 * 用于取消运行节点的选择操作
 * @param node
 */
function cancelRunningNode(node){
	var nk = node.attr("nodekey");
	var lock = runningNode[nk];
	if(lock){
		window.clearInterval(lock);
	}
}

/**
 * WebSocket启用。用于动态刷新节点流转过程。
 */
function WS_MONITOR(){
	
	    SVG = $("svg");
	    var instanceid = SVG.attr("instanceid");
	
	
	   if(instanceid){
		    var websocket = null;
		    var i=0;
		    //判断当前浏览器是否支持WebSocket
		    if ('WebSocket' in window) {
		        websocket = new WebSocket("ws://"+PM.PATHS.BASEPATH+"/websocket/"+instanceid+"/PM_JOB_CODE");
		    } else {
		        //alert('Not support websocket')
		    }
		    
		    if(!websocket){
		    	return;
		    }

		    //连接发生错误的回调方法
		    websocket.onerror = function() {
		    	//PM.tip("WebSocket推送作业执行信息失败!",1);
		    };

		    //连接成功建立的回调方法
		    websocket.onopen = function(event) {
		        
		    }

		    //接收到消息的回调方法
		    websocket.onmessage = function(rep) {
		    	//window.location.reload(true); 
		    	var nodeData = JSON.parse(rep.data);
		    	if(typeof(PM_EXT) != 'undefined' ){
		    		PM_EXT.CALLBACK_JOB_INVOKE?PM_EXT.CALLBACK_JOB_INVOKE(nodeData):null;
		    	}
		    	
		    	
		    	//debugger;
		    	var state = nodeData.state;
		    	var able = nodeData.able;
		    	var line_state = able?state:(0xFFF|able);
		    	var id = nodeData.id;
		    	var use = $("use[nodekey="+nodeData.nodeKey+"]");
		    	if(use.length==0){
		    		use = $("path[nodekey="+nodeData.nodeKey+"]");
		    	}
		    	
		    	use.attr("jobid",id);
		    	use.attr("jobstate",state);
		    	
		    	var text = use.next();
		    	
		    	var line = null;
		    	if( nodeData.nodeType=="join" || nodeData.nodeType=="or"){
		    		if(nodeData.data){
		    			line = use.parent().parent().find("polyline[from="+nodeData.data.src_nodekey+"]");
		    			line_state = nodeData.data.src_nodestate;
		    		}else{
		    			line_state =-1;
		    		}
		    	}else{
		    		line = use.parent().parent().find("polyline[to="+nodeData.nodeKey+"]");
		    	}
		    	
		    	
		    	
		    	
		    	line?line.attr("marker-end","url(#arrow"+line_state+")"):null;
		    	
		    	if(state!=1){
		    		cancelRunningNode(use);
		    	}
		    	if(able==1){
			    	//节点状态处理
			    	if(state==2){
			    		use.attr("class","end_ok");
			    		text.attr("class","end_ok");
			    	}else if(state==1){
			    		renderRunningNode(use);
			    		use.attr("class","running");
			    		text.attr("class","running");
			    		//if(able==0){
			    		//	use.attr("class","suspend");
			    		//	text.attr("class","suspend");
			    		//}
			    	}else if(state==100){
			    		use.attr("class","running_exp");
			    		text.attr("class","running_exp");
			    		line?line.attr("class","line_running_exp"):null;
			    	}else if(state==20){
			    		use.attr("class","end_exp");
			    		text.attr("class","end_exp");
			    		line?line.attr("class","line_end_exp"):null;
			    	}else if(state==10){
			    		use.attr("class","pending");
			    		text.attr("class","pending");
			    		line?line.attr("class","line_pending"):null;
			    	}else if(state==16){
			    		use.attr("class","suspend");
			    		text.attr("class","suspend");
			    		line?line.attr("class","line_suspend"):null;
			    	}else{
			    		use.attr("class","init");
			    		text.attr("class","init");
			    		line?line.attr("class","line_init"):null;
			    	}
		    	}else{
		    		use.attr("class","disable");
		    		text.attr("class","disable");
		    		line?line.attr("class","line_disable"):null;
		    	}
		    	
		    	if(able==1){
			    	//连线状态处理
			    	if(line_state==2){
		    			line?line.attr("class","line_end_ok"):null;
		    		}else if(line_state==1){
		    			line?line.attr("class","line_running"):null;
			    		if(able==0){
			    			line?line.attr("class","line_suspend"):null;
			    		}
		    		}else if(line_state==100){
			    		line?line.attr("class","line_running_exp"):null;
			    	}else if(line_state==20){
			    		line?line.attr("class","line_end_exp"):null;
			    	}else if(line_state==10){
			    		line?line.attr("class","line_pending"):null;
			    	}else if(line_state==16){
			    		line?line.attr("class","line_suspend"):null;
			    	}else{
			    		line?line.attr("class","line_init"):null;
			    	}
		    	}else{
		    		line?line.attr("class","line_disable"):null;
		    	}
		    }

		    //连接关闭的回调方法
		    websocket.onclose = function() {
		      
		    }

		    //监听窗口关闭事件，当窗口关闭时，主动去关闭websocket连接，防止连接还没断开就关闭窗口，server端会抛异常。
		    window.onbeforeunload = function() {
		        websocket.close();
		    }
	   }
	 
	   
}


jQuery(document).ready(function($){
	//启用浮动提示层
	vtip();
	//启用右键菜单
	contextMenu();
	
	
	//向流程图节点绑定双击事件
	$(".processNodeWrapper").bind(
		{
			"dblclick":function(e){
				var data = $(e.target);
				if(typeof(PM_EXT) != 'undefined' && PM_EXT.EVENT_DBLCLICK_JOB_NODE){
					
					// JGB_添加-->阻止task事件触发时冒泡触发流程图事件
		    		e.stopPropagation();
		    		if(!PM_EXT.EVENT_DBLCLICK_JOB_NODE(data)){
		    			return;
		    		}
		    	}
				PM.onDblClickInsImageNode(data.attr("defid"),data.attr("instanceid"),data.attr("jobid"),data.attr("nodekey"),data.attr("nodename"),data.attr("nodetype"));
		    },
		    "click":function(e){
		    	var data = $(e.target);
		    	PM.calliframeFN(data);//调用跨域
		    	if(typeof(PM_EXT) != 'undefined' ){
		    		PM_EXT.EVENT_CLICK_JOB_NODE?PM_EXT.EVENT_CLICK_JOB_NODE(data):null;
		    	}
		    }
		}
	
	);
	
	// 向流程图SVG绑定双击事件
	$("#processImageWrapper").bind(
			{
				"dblclick" : function(e) {
					var data = $(e.target);
					if(typeof(PM_EXT) != 'undefined' && PM_EXT.IMAGE_DBLCLICK_PROCESS){
			    		if(!PM_EXT.IMAGE_DBLCLICK_PROCESS(data)){
			    			return;
			    		}
			    	}
				}
			}
	);
	//将正在执行的节点加上旋转动画效果
	renderRunningNode();
	//开启后台推送节点状态信息到前端
	WS_MONITOR();
	//执行自定义的onload事件函数
	if(typeof(PM_EXT) != 'undefined' ){
		PM_EXT.ON_READY?PM_EXT.ON_READY(SVG):null;
	}
	
}) 


