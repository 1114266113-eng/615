var ExpressionEditor={
		getView:function(obj){
			/* 窗口obj回调函数*/
			var treePanel=this.initTree(obj);
			var window=new JFUI.Window({			
			       width: 620,height: 450,title: "连接配置窗口", resizable : false,
			       items:new JFUI.Panel({
			    	   layout: "border", width: 620,height: 450,border:false,
			    	   items:[{
			    		   region: "west", width: 222,border:false,
			    	       items:new JFUI.TabPanel({
			    	    	   width:222,
			    	    	   border:false,
			    	    	   activeTab:0, 
			    	    	   items:treePanel
			    	       })
			    	   },{
			    		   region: "center",
			    		   layout:"auto",
			    		   border:false,
			    		   xtype:"form",
			    		   margins:"0 0 0 0",
			               tbar: [{ enableToggle: false,text: ">",id: "greater",cls:"expr_btn",handler:this.clickBtn},
			                      { enableToggle: false,text: ">=",id: "greaterOrEquel",cls:"expr_btn",handler:this.clickBtn},
			                      { enableToggle: false,text: "==",id: "equel",cls:"expr_btn",handler:this.clickBtn},
			                      { enableToggle: false,text: "!=",id: "notEquel",cls:"expr_btn",handler:this.clickBtn},
			                      { enableToggle: false,text: "<",id: "less",cls:"expr_btn",handler:this.clickBtn},
			                      { enableToggle: false,text: "<=",id: "lessOrEquel",cls:"expr_btn",handler:this.clickBtn},
			                      '-',
			                      { enableToggle: false,text: "+",id: "add",cls:"expr_btn",handler:this.clickBtn},
			                      { enableToggle: false,text: "-",id: "subtract",cls:"expr_btn",handler:this.clickBtn},
			                      { enableToggle: false,text: "*",id: "multiply",cls:"expr_btn",handler:this.clickBtn},
			                      { enableToggle: false,text: "/",id: "division",cls:"expr_btn",handler:this.clickBtn},
			                      '-',
			                      { enableToggle: false,text: "||",id: "or",cls:"expr_btn",handler:this.clickBtn},
			                      { enableToggle: false,text: "&&",id: "and",cls:"expr_btn",handler:this.clickBtn},
			                      '-',
			                      { enableToggle: false,text: "=",id: "evaluation",cls:"expr_btn",handler:this.clickBtn},
			                      { enableToggle: false,text: ";",id: "semicolon",cls:"expr_btn",handler:this.clickBtn},
			                      { enableToggle: false,text: "?",id: "question",cls:"expr_btn",handler:this.clickBtn},
			                      { enableToggle: false,text: ":",id: "colon",cls:"expr_btn",handler:this.clickBtn},
			                      '-',
			                      { enableToggle: false,text: "(",id: "leftBrackets",cls:"expr_btn",handler:this.clickBtn},
			                      { enableToggle: false,text: ")",id: "rightBrackets",cls:"expr_btn",handler:this.clickBtn},
			                      ],
			                 items:[
			    		            {         	                      
			    		               xtype:"textarea",fieldLabel:"",id:"expressionTextArea",height: 450,width:383,
			    		               name:"expressionTextArea",allowBlank:true,blankText: "表单不允许为空！",value:obj.expression					           
			    		            }			    		         
			    		         ]
			    	   }]
			       }),
			buttons:[{text:"确定",handler:function(){
				if(obj.callback){
					var expressionValue=JFUI.getCmp("expressionTextArea").getValue();
					obj.callback(expressionValue);
					window.close();
				}
			}},{text:"取消",handler:function(){
				window.close();
			}}]
			});
			
			window.show();
	},	
   initTree:function(obj){
	   	   environmentTreePanel = new JFUI.tree.TreePanel({
		   id : "environmentPanel",autoScroll:true, split : true, collapsible : true,title:"环境变量",
		   border:false,height: 450,collapsed:false, expanded: true,
		   loader : new JFUI.tree.TreeLoader({
			   url:"http://"+ROOTPATH+"/com/sunsheen/jfids/pm/workflow/config/js/environment.json",
		   }),root : new JFUI.tree.AsyncTreeNode({
			   expanded : true
		   }), rootVisible : false,
		   listeners : {
               "click" : this.clickNode,
			   scope:this
           	}		   
	   });
	   	contextTreePanel = new JFUI.tree.TreePanel({
			   id : "contextTree",autoScroll:true, split : true, collapsible : true,title:"上下文变量",border:false,height: 450,
			   loader : new JFUI.tree.TreeLoader({
				   url:"http://"+ROOTPATH+"/com/sunsheen/jfids/pm/workflow/config/js/context.json",
			   }),root : new JFUI.tree.AsyncTreeNode({
				   expanded : true
			   }), rootVisible : false,
			   listeners : {
	              "click" : this.clickNode,
				   scope:this
	           	}		   
		   }); 
	   	
	   	processTreePanel = new JFUI.tree.TreePanel({
			   id : "processTree",autoScroll:true,split : true, collapsible : true,title:"流程变量",border:false,height: 450,
			   loader : new JFUI.tree.TreeLoader(),root : new JFUI.tree.AsyncTreeNode(obj.variables), rootVisible : false,
			   listeners : {
	               "click" : this.clickNode,
				   scope:this
	           	}		   
		   });
	   return [environmentTreePanel,contextTreePanel,processTreePanel];
   },
   clickBtn:function(e){
	   var o = JFUI.getDom("expressionTextArea");   
	   $(o).insertContent(e.text);
   },
   clickNode:function(e){
	   var o = JFUI.getDom("expressionTextArea");   
	   $(o).insertContent(e.text);
   }
}


$(function() {
    /*  在textarea处插入文本--Start */
    (function($) {
        $.fn.extend({
            insertContent: function(myValue, t) {
                var $t = $(this)[0];
                if (document.selection) { // ie
                    this.focus();
                    var sel = document.selection.createRange();
                    sel.text = myValue;
                    this.focus();
                    sel.moveStart('character', -l);
                    var wee = sel.text.length;
                    if (arguments.length == 2) {
                        var l = $t.value.length;
                        sel.moveEnd("character", wee + t);
                        t <= 0 ? sel.moveStart("character", wee - 2 * t -
                            myValue.length) : sel.moveStart(
                            "character", wee - t - myValue.length);
                        sel.select();
                    }
                } else if ($t.selectionStart ||
                    $t.selectionStart == '0') {
                    var startPos = $t.selectionStart;
                    var endPos = $t.selectionEnd;
                    var scrollTop = $t.scrollTop;
                    $t.value = $t.value.substring(0, startPos) +
                        myValue +
                        $t.value.substring(endPos,
                            $t.value.length);
                    this.focus();
                    $t.selectionStart = startPos + myValue.length;
                    $t.selectionEnd = startPos + myValue.length;
                    $t.scrollTop = scrollTop;
                    if (arguments.length == 2) {
                        $t.setSelectionRange(startPos - t,
                            $t.selectionEnd + t);
                        this.focus();
                    }
                } else {
                    this.value += myValue;
                    this.focus();
                }
            }
        })
    })(jQuery);
});
