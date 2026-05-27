//获取从父窗口传入的参数
function getDialogData(){
	function getWindowId() {
        try {
            var A = window.frameElement;
            if (A) {
                var D = A.id;
                var B = D.substring(0, D.lastIndexOf("_"));
                 
                return B
            }
        } catch (C) {}
        return null 
	 }
	window.JFUI=window.parent.JFUI;
	var winId = getWindowId();
	var Win = JFUI?JFUI.getCmp(winId):null;
	return Win?Win.data:null; 
}

//初始化编辑器
function initPD(data){
	if(!data){
		data = getDialogData(); 
	    if(!(data.id))return;
	}
  //-------
  HKPM.clearData();
	HKPM.$dbid = data.id;
	HKPM.$version = data.version;
	HKPM.$state = data.state;
	HKPM.$creator = data.creator;
	HKPM.$code = data.code;
	HKPM.$type = data.type;
	//console.log(row.content);
	var defJson = JSON.parse(data.content);
	HKPM.$definitionTextArea.val(JSON.stringify(defJson,false,4));
    HKPM.loadData(defJson);
}




$(document).ready(function(){

	JFUI.BLANK_IMAGE_URL=PM.PATHS.ROOTPATH+"/ui/jfui/resources/images/default/s.gif"; 
	//获取从父窗口传入的参数
    var data = getDialogData();
    if(data){
		compLibType = data.compLibType;
	    compLibCode = data.compLibCode;
    }else{
    	
    	data = {};
    	
    	//通过传入的id加载流程定义信息
    	function getQueryString(name) { 
    		var reg = new RegExp("(^|&)" + name + "=([^&]*)(&|$)", "i"); 
    		var r = window.location.search.substr(1).match(reg); 
    		if (r != null) return unescape(r[2]); return null; 
    		} 
    	var definitionId = getQueryString("id");
    	if(definitionId){
    		var url = PM.PATHS.DEFINITION+"/"+definitionId;
			$.ajax({
				type: 'get',
				url:url ,
				async: false,
				data:{} ,
				success:function(ret){
					data = ret.data;
				},
				error:function(ret){
					PM.tip(ret.msg,1);
				}
			});
    	}
    	//通过传入的id加载流程定义信息

    	
    	
    	compLibType="";
    	data.width=document.documentElement.clientWidth;
		data.height=document.documentElement.clientHeight;
    }
    //获取从父窗口传入的参数
    
    
    var nodes  = ["start","end","job","task","fork","join","or","subprocess","fileEvent","timeEvent","custom"];
    var nodeRemarks = {cursor:"选择指针(space)",	selector:"框选工具(G)",	direct:"转换连线(C)",
    				   start:"开始(S)",end:"结束(E)",job:"作业(J)","task":"人工任务(T)",fork:"分支(F)",join:"聚合(A)",or:"或(O)",subprocess:"子作业流(P)",fileEvent:"文件事件",timeEvent:"时间事件",custom:"自定义"
					  };
    //获取扩展的节点
    if(typeof(PM_EXT_EDITOR) != 'undefined' ){
    	 var extNode =  PM_EXT_EDITOR.NODE;
		 if(extNode){
			 //当covered设置为true将原有节点覆盖---开始           2018-4-20新添加
			 if(extNode.covered == true){
				 nodes=[];
				 nodeRemarks={};
			 }
			//当covered设置为true将原有节点覆盖---结束
			 for(var o in extNode){  
				  var extN = extNode[o];
				  var type = (typeof extN);
				  if(type == 'string'){
					  nodes.push(o);
					  nodeRemarks[o]=extN;
				  }
			 }
		 }
    }
    //获取扩展的节点
    
    var isMon = false;
    if(typeof(isMonitor) != 'undefined' ){
    	isMon = isMonitor?true:false;
    }
    //创建流编辑器对象
    HKPM=$.createHKFlow($("#HKFlow"),{
		width:data.width-12,//990
		height:data.height-28,//599
		toolBtns:nodes,
		haveHead:true,
		headBtns:{"new":"新建","save":"保存","l_center":"左对齐","t_center":"上对齐","r_center":"右对齐","b_center":"下对齐",
			"l_EqDistance":"左右等间距","v_EqDistance":"上下等间距","undo":"返回","redo":"前进","checkAll":"选择所有","clearInfo":"清空"},//如果haveHead=true，则定义HEAD区的按钮 取消重新加载按钮:"reload",//2016.1.3取消打开按钮"open",
		haveTool:true,
		haveGroup:false,
		initLabelText:"作业流编辑器",
		useOperStack:true,
		compLibPath:PM.PATHS.LIBRARY+"?type="+(compLibType?compLibType:"")+"&code="+(compLibCode?compLibCode:"")
	});
	HKPM.setNodeRemarks(nodeRemarks);
	
	//---------------------以下为事件触发函数的具体实现-------------
	//点击保存按钮
	HKPM.onBtnSaveClick=function(){
	   if(isMon){
		   PM.tip("不能保存!");	
		   return;
	   }
	   var pdjson = HKPM.exportData();
	   //console.log(JSON.stringify(pdjson));
	   function isEmptyObject(obj) {
		    for ( var name in obj ) {
		        return false;
		    }
		    return true;
		}
		if(isEmptyObject(pdjson.nodes)){
		  alert("流程图为空!");
		  return;
		}
	    var data = {
	     id:HKPM.$dbid,
	     uniquekey:HKPM.$uniquekey,
	     name:HKPM.$name,
	     version:(parseInt(HKPM.$version?HKPM.$version:0)+1),
	     code:HKPM.$code?HKPM.$code:compLibCode,
	     type:HKPM.$type?HKPM.$type:compLibType,
	     content:JSON.stringify(pdjson),
	     state:1
	    };
	   
	   PM.savePD(data);
		//alert("将该字符串保存至数据库：\n"+JSON.stringify(HKFlow.exportData()));
	}
	//检查传入id值元素是否被选中 ， 选中则返回true 
	//HKPM.onItemFocus = function(id,type){
		//switch(type){
			//case 'node':	return ($("#"+id).hasClass("item_focus"));
			//case 'line':	return;
		//}
	//}
	//点击打开按钮
	HKPM.onBtnOpenClick=function(){
		//if(confirm("打开一个已经保存的流程？")!=true)return;
		//var data=$.ajax({url:"strategy.json",async:false});
		//HKFlow.loadData(JSON.parse(data.responseText));
		PM.openPDWin();
	}
	//点击刷新按钮
	HKPM.onFreshClick = function(){
	 HKPM.reinitSize(1800,800);
	}
	//点击新建按钮
	HKPM.onBtnNewClick=function(){
		HKPM.clearData();
		HKPM.clearText();
		HKPM.$dbid = null;
		HKPM.$max = 1;
		//HKPM.$config={completeStatus:1,completeCallback:2,selectedNodes:[]}
	}
	//视图切换事件
	HKPM.onTabClick = function(index){
		//文本tab被选中
		if(index=== 1){
			HKPM.$definitionTextArea.val(JSON.stringify(HKPM.exportData(),false,4));
		}
		//设计tab被选中
		if(index=== 0){
			HKPM.clearData();
			var nodeInfo = HKPM.$definitionTextArea.val() || '{'+
			    '"uniquekey": "newProcess_1",'+
			    '"name": "新建作业流_1",'+
			    '"initNum": 1,'+
			    '"nodes": {},'+
			    '"lines": {},'+
			    '"config": {'+
			        '"completeStatus": 1,'+
			        '"completeCallback": 2,'+
			        '"selectedNodes": []'+
			    '}'+
			'}';
			
			HKPM.loadData(JSON.parse(nodeInfo));
		}
	}
	//节点双击事件，用于弹出节点配置窗口
	HKPM.onNodeDblClick = function(dom){
		//alert(1111);
	   //debugger;
	   //alert(JSON.stringify(config));
		menu.propertySetting(dom);
	}
	
	//创建构件库树
	 $('#HKFlow_lib').simpleTree({ 
		autoclose: true, 
		animate:true,
		flow:HKPM
	}); 
	
	 
	 
	//---------------------下面是和右键菜单相关------------------
	//构件菜单项
	var menu =  {
         'propertySetting': function(t) {
         	
	         //作业流定义配置---------------
	           if(t.id==""&&!(t.tagName=="path")&&!(t.tagName=="polyline")){
	        	  
	        	   if(typeof(PM_EXT_EDITOR) != 'undefined' ){
	          		 if(PM_EXT_EDITOR.MENU&&PM_EXT_EDITOR.MENU.OVERRIDE_PROPERTY_FOR_PROCESS){
	          			 var s = PM_EXT_EDITOR.MENU.OVERRIDE_PROPERTY_FOR_PROCESS.call(this,HKPM);
	          			 if(!s){
	          				 return
	          			 }
	          		 }
	          	    }
	          	   //-----
	        	   
	        	   
	        	   var nodes = HKPM.$nodeData;
		           var ns = [];
		           var selectedNodes = HKPM.$config.selectedNodes;
		           for(var k in nodes){
		        	  var had  = false;
		         	  var key = nodes[k].key;
		         	  for(var i=0;i<selectedNodes.length;i++){
		         		  var snk = selectedNodes[i].key;
		         		  if(key && key==snk || k==snk){
		         			  had = true; 
		         		  }
		         	  }
		         	  
		         	  if(!key){
	         			 key = k; 
	         		  }
		         	  
		         	  if(!had){
		         	    ns.push({name:nodes[k].name,key:key});
		         	  }
		           }
	        	   
	         	  new ProcessConfigWindow(
	         			     {  
	         			    	//关闭窗口时执行的方法。带返回的数据
	         			    	callback:function(data){
	         			    		var param = {};
	         			    		if(data){
	         			    			param.completeStatus = data.oneData;
	         			    			param.completeCallback = data.twoData;
	         			    			param.selectedNodes = data.nowUsed;
	         			    		}
	         			    		HKPM.$config=param;
	         			    	}, 
	         				    oneData : HKPM.$config.completeStatus?HKPM.$config.completeStatus:1, //表示当前单选按钮组中第几个(从1开始)单选按钮被选中
	         				    twoData : HKPM.$config.completeCallback?HKPM.$config.completeCallback:2,
	         				    nowUsed : HKPM.$config.selectedNodes?HKPM.$config.selectedNodes:[],//用户所选数据
	         				    canUse : ns//
	         				  }	  
	         	  
	         	  ).show();
	         	  return false;
	           }
           
           
           
            //设置连线的配置------------------------
            if(t.tagName=="path" || t.tagName=="polyline"){
            	 var lineId = t.parentNode.id;
          	     var line =  HKPM.getItemInfo(lineId,'line');
          	    //-----
	            	 if(typeof(PM_EXT_EDITOR) != 'undefined' ){
	            		 if(PM_EXT_EDITOR.MENU&&PM_EXT_EDITOR.MENU.OVERRIDE_PROPERTY_FOR_LINE){
	            			 var s = PM_EXT_EDITOR.MENU.OVERRIDE_PROPERTY_FOR_LINE.call(this,line,HKPM);
	            			 if(!s){
	            				 return
	            			 }
	            		 }
	            	 }
            	 //-----
	            	  
	            	  var p = window.parent;
	            	  new LineConfigWindow({
	            		  callback:function(data){
	            			  if(data){
	   						   			HKPM.setExpression(lineId,JSON.stringify(data));
	   					       	}
	            	  	},
	            	  	initData:{expr:line.expr?JSON.parse(line.expr):null,name:line.name?line.name:"from "+line.from,variables:HKPM.$config.variables}
	            	  }).show();
	            	  
	            	  return false;
            }
            
            //以下为节点配置------------------------
			var node = HKPM.getItemInfo(t.id,'node');
			 //-----
	       	 if(typeof(PM_EXT_EDITOR) != 'undefined' ){
	       		 if(PM_EXT_EDITOR.MENU&&PM_EXT_EDITOR.MENU.OVERRIDE_PROPERTY_FOR_NODE){
	       			 var s = PM_EXT_EDITOR.MENU.OVERRIDE_PROPERTY_FOR_NODE.call(this,node,HKPM);
	       			 if(!s){
	       				 return
	       			 }
	       		 }
	       	 }
   	        //-----
            /*if(!((node.type=='task')||(node.type=='job')||(node.type=="fileEvent")||(node.type=="timeEvent"))){
              return false;
            }*/
           
			   HKPM.nodeId = t.id;
			   var cf = HKPM.getConfig(t.id);
				
			   if(node.type=="fileEvent"){
				   var filedata;
				  if(HKPM.getItemInfo(t.id,'node').hasOwnProperty("config")){
					  filedata=HKPM.getItemInfo(t.id,'node').config.params;
					  
				  }else{
					  filedata=[{name:"4"}]				  
				  }
				
				   cf={"dialog":{"url":"com/sunsheen/jfids/pm/event/file/index.xhtml",title:"文件事件配置窗口"},params:filedata};
			   }
			   if(node.type=="timeEvent"){
				   cf={"dialog":{"url":"com/sunsheen/jfids/pm/event/time/index.html",height:490,width:850,title:"时间事件配置窗口"},params:{content:cf?(cf.params[0].value):"* * * * * ? "}};
			   }

			   var nodeParams =  node.config?node.config.params:[];
			   if(cf&&cf.dialog){
			       var p = window.parent;
			     if(!p.DIALOG){
			    	 p=top;
			     }
				 
				 cf.params["_$HEARKEN_NODES$_"] = HKPM;
			     p.DIALOG.show({
				       	url:cf.dialog.url,
						window:window,
						width:cf.dialog.width?cf.dialog.width:600,
						height:cf.dialog.height?cf.dialog.height:400,
						iconCls:"app_application_view_columns_png",
						title:cf.dialog.title?cf.dialog.title:"参数配置窗口",
						data:cf.params,///{"param":"这是传入的参数"},
						callBack:function(data){
					       if(data){
						   	HKPM.setParams(HKPM.nodeId,data);
					       }
						},
						
						maximizable:false,
						minimizable:false
			       });
			       return false;
			   }else if(node.type=="job" && (!(node.config) || node.config&&!(node.config.classname)) ){//屏蔽右边树打开作业流定义窗口				   
				    var jobCon=HKPM.getItemInfo(t.id,'node').config;//获取节点配置
				    var sonData=jobConfigData;//获得配置的数据
					
				    	new JobConfigWindow({
					   	callback:function(data){
	            			 
	            			  if(data){
	            				  
	            					HKPM.setParams(HKPM.nodeId,data);
	   					       }
	            	  	  },
	            	  	  data:sonData,//给窗口传递值
	            	  	  jobCon:jobCon//节点信息
	            	    }
	            	  ).show(); 
	            	  
	            	   return false; 				   
			   //任务节点配置	   
			   }else if(node.type=="task"){
				   var taskConfig =  HKPM.getConfig(HKPM.nodeId);
				   TaskConfigWindow.getView({
					   callback:function(taskConfig,base){
						 //console.log(taskConfig);
						 node.description=base.desc;
						 node.mode=base.mode;
						 HKPM.setConfig(HKPM.nodeId,taskConfig);
					 }
				   },
				   taskConfig
				   ,
				   {
					   key:node.key?node.key:node.id,
				       name:node.name,			   
				       desc:node.description?node.description:"",
				       mode:node.mode	   
				   }
				   
				   );
			   }
			   else if(node.type=="subprocess"){
				   var node=HKPM.getNode(HKPM.nodeId);
				   var childid = node.id;
				   var childkey =node.reference;
				   var mode = node.mode;
				   subprocessesConfig ={
						  "id":childid,
						  "key":childkey,
						  "mode":mode
				   }
				   SubprocessesConfigWindow.getView({
					   callback:function(subprocessesConfig,base){						
							var nodedata= HKPM.$nodeData[HKPM.nodeId];
							 nodedata.id=subprocessesConfig.id;
							 nodedata.reference=subprocessesConfig.key;
							 nodedata.mode=subprocessesConfig.mode;
							 node.description=base.desc;
						 }
				   },
				   subprocessesConfig
				   ,
				   {
					   key:node.key?node.key:node.id,
				       name:node.name,			   
				       desc:node.description?node.description:""
				   });
			   }else{
				   var defaultConfig =  HKPM.getConfig(HKPM.nodeId);
				    DefaultConfigWindow.getView(function(defaultConfig){
				    	 HKPM.setConfig(HKPM.nodeId,defaultConfig);
				    },defaultConfig)
			   } 
			 
			   
         }
	        //设置作业流变量
	        ,
	        "variablesSetting":function(t){
		        PM.processVariablesSetting(
			        {
				        initData:HKPM.$config.variables,
				        nodeData:HKPM.$nodeData,
				        callback:function(data){
					        if(data){
					       	 	HKPM.$config.variables = data;
					        }
				        }
			        }
		        );
	        }

       }
	
   //添加上扩展的菜单项和构造禁用菜单项
	var disableMenu =[];
	var ON_SHOW_MENU;
    if(typeof(PM_EXT_EDITOR) != 'undefined' ){
		 var extMenu =  PM_EXT_EDITOR.MENU;
		 if(extMenu){
			 ON_SHOW_MENU  = extMenu.ON_SHOW;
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
	 
	
	//右键菜单//.HKFlow_work是整个设计面板
	$('.HKFlow_item,path,polyline,.HKFlow_work').contextMenu('processDefinitionMenu', 
     {    //菜单样式
	      menuStyle: {
	        border: '1px solid #95B8E7'
	      },
	      //菜单项样式
	      itemStyle: {
	        fontFamily : 'Microsoft Yahei',
	        color: '#000',
	        border: 'none',
	        padding: '1px'
	
	      },
	      //菜单项鼠标放在上面样式
	      itemHoverStyle: {
	        color: '#0E2D5F',
	        backgroundColor: '#95B8E7',
	        border: 'none'
	      },
          bindings: menu
          
	      //排除不需要右键菜单的节点
	      ,
	      onShowMenu: function(e, menu) {
	    	  //调用右键展示时要触发的函数
	    	  ON_SHOW_MENU?ON_SHOW_MENU.call(this,e,menu):null;
	    	  //移除被禁用了的菜单	  
	           for(var i=0;i<disableMenu.length;i++){
	        	   $('#'+disableMenu[i], menu).remove();
	           }
	          //提取针对不同目标的菜单项	  
        	  var menuItems = menu[0].children[0].children;
        	  var pMenu = [],nMenu = [],lMenu = [];
        	  $.each(menuItems,function(k,n){
        		  var t = $(n).attr("target");
        		  if(t=='P'){
        			  pMenu.push(n.id);
        		  }
        		  if(t=='N'){
        			  nMenu.push(n.id);
        		  }
        		  if(t=='L'){
        			  lMenu.push(n.id);
        		  }
        	  });
	    	  //--------------------------------------------------
	    	  	var node = e.srcElement || e.target;
				if(node.getAttribute("class")=="HKFlow_workArea"){
					//禁用不在作业流上出现的菜单项
					for(var i=0;i<nMenu.length;i++){
	          			$('#'+nMenu[i], menu).remove();
	          		}
					for(var i=0;i<nMenu.length;i++){
						$('#'+lMenu[i], menu).remove();
					}
					
					$("#componentAdding",menu).remove();
				}else if($(node).parents(".HKFlow_item")[0]){
					//禁用不在节点上的菜单项
					for(var i=0;i<pMenu.length;i++){
	          			$('#'+pMenu[i], menu).remove();
	          		}
					for(var i=0;i<nMenu.length;i++){
						$('#'+lMenu[i], menu).remove();
					}
					
					$("#componentsAdding",menu).remove();
					(HKPM.getItemInfo($(node).parents(".HKFlow_item").attr("id"),"node")).type == "subprocess" && $("#componentAdding",menu).remove();
					$("#variablesSetting",menu).remove();
				}else if(node.nodeName=="path"){
					//禁用不在节点上的菜单项
					for(var i=0;i<pMenu.length;i++){
	          			$('#'+pMenu[i], menu).remove();
	          		}
					//禁用不在作业流上出现的菜单项
					for(var i=0;i<nMenu.length;i++){
	          			$('#'+nMenu[i], menu).remove();
	          		}
					$("#componentAdding",menu).remove();
				}
				return menu;	
		   }
	      

    });
	
	//调用初始化方法
	if(data&&data.content){
		initPD(data);
	}
	
	//执行自定义的onload事件函数
	if(typeof(PM_EXT_EDITOR) != 'undefined' ){
		PM_EXT_EDITOR.ON_READY?PM_EXT_EDITOR.ON_READY($("svg")):null;
	}
});
