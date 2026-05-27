JFUI = window.parent.JFUI;
  /**
文件事件定义面板JS文件.
@SS 2016.1.21 
*/
JFUI.ns("LineConfigWindow");
LineConfigWindow = JFUI.extend(JFUI.Window, 
{
    constructor : function (a)
    {  
        JFUI.applyIf(this, a);             
      
        LineConfigWindow.superclass.constructor.call(this, 
        {
            id:"LineConfigWindow",  modal : true, title:"连线配置窗口",
            height:300,width:400,
            border:false,
            iconCls:"app_application_view_columns_png",
            layout : "fit", items : [this.initUI()],
            listeners:{
			    	hide:function(){
			    		//debugger;
			    	},
			    	render:function(){
						var expr = this.initData.expr;
						if(expr){
							if(expr.eTime){
								this.panel[0].show();
							}else{
								this.panel[0].hide();
							}
						}
						
					},
			    	scope:this
		    }
        });
    },
       
    initUI:function(){
    	 This = this;
    	 var form =  new JFUI.form.FormPanel({ 
    		
    		 id:"jobConfigFormPanel",
    		 labelAlign: 'center', 
    		 frame:true, 
    		 fileUpload: true,    		
    		 items: [{
    			 		bodyStyle: {
    			 			padding:'10px 0px',	          
    			 		},
    			 		layout:'column',
    			 		border:false,
           
    			 		items:[
    			 		      {
    	    			 			columnWidth:1,
    	    			 			layout: 'form',
    	    			 			border:false,
    	    			 			labelSeparator:'：',
    	    			 			items:[
    	    			 			       {	
    	    			 			    	  html:'<p style="margin-left:29px">触发事件当：</p>'	
    	    			 			       }    
    	   			 			       ]
    	    			 		},
    			 		       {
    			 			columnWidth:1,
    			 			layout: 'form',
    			 			border:false,
    			 			labelSeparator:'：',
    			 			items:[
    			 			       {	
    			 			    	   xtype: 'textfield', //文件路径用户手动输入
    			 			    	   fieldLabel: '连线名',
    			 			    	   value:this.initData.name,
    			 			    	   anchor:'90%',
    			 			    	   readOnly:true
    			 			    	  
    			 			       }    
   			 			       ]
    			 		},{
    			 			bodyStyle: {
    			 				padding:'10px 0px',	          
    			 			},
    			 			labelSeparator:'：',
    			 			columnWidth:1,
    			 			layout: 'form',
    			 			border:false,
    			 			items:[
    			 			      {	
    			 			    	   id:"exprValue",
	   			 			    	   xtype: 'hidden', //hidden
	   			 			    	   value:this.initData.expr?this.initData.expr.eValue:""
	   			 			    	  // hidden:true
   			 			       	   },
    			 			       
    			 			       {
    			 				    id:"lineEventTypeCombo",
    			 					xtype:'combo',
    			 					store: new JFUI.data.SimpleStore(
                                           {
                                                 fields: ["retrunValue", "displayText"],
                                                  data: [['completedSuccessfully','成功完成'],['anyExit','以任意退出码结束'],['exitCodeEnd','以退出码结束'],['start','开始']
                                                  ,['runMore','运行多于'],['runLess','运行少于'],['timeLose','调度时间丢失'],['startFail','启动失败'],['expression','表达式']]
                                             }),
                                        valueField :"retrunValue",
                                        displayField: "displayText",
                                        mode: 'local',
                                        forceSelection: true,
                                        blankText:'请选择',
                                        emptyText:'请选择',
                                        hiddenName:'eventType',
                                        editable: false,
                                        triggerAction: 'all',
                                        allowBlank:false,
                                        fieldLabel:'事件类型',                                     
                                        anchor:'90%',
                                        listeners:{
                                        	scope:this,
                                        	select:function(combo,record,index){                                       	
                                        		if(record.data.retrunValue=='runMore'){
                                        			this.panel[0].show();
                                        			
                                        		}
                                        		else if(record.data.retrunValue=='runLess'){
                                        			
                                        			this.panel[0].show();
                                        		}
                                        		else if(record.data.retrunValue=='expression'){//表达式
                                        			var variables = this.initData.variables;
                                        			var tree = { 
                                        						text:'ROOT',    
                                        						expanded:true,
                                        						children:[]
                                        			           };
                                        			for(key in variables){
                                        				tree.children.push(
                                        					{    
	                                    	                    text :key, 
	                                    	                    leaf : true
                                    	                    }
                                        					);
                                        			}
                                        			/*
                                        			var vars = {    
                                        	                text:'我是根',    
                                        	                expanded:true,
                                        	                children:[{    
                                        	                    text : '01', 
                                        	                    expanded:true,
                                        	                    children : [    
                                        	                        { text : '01-01' , leaf : true },  
                                        	                        { text : '01-02' , leaf : true }    
                                        	                    ]    
                                        	                },{    
                                        	                    text :'02', 
                                        	                    expanded:true,
                                        	                    children : [    
                                        	                        { text : '02-01' , leaf : true },  
                                        	                        { text : '02-02' , leaf : true }  
                                        	                    ]  
                                        	                }]    
                                        	            }*/
                                        			
                                        			
                                        			ExpressionEditor.getView({
                                        				callback:function(expr){
                                        					//表达式回调设置
                                                			var exprVal = JFUI.getCmp("exprValue");
                                                    		if(exprVal){
                                                    	      exprVal.setValue(expr);
                                                    		}
                                        				},
                                        				expression:this.initData.expr?this.initData.expr.value:"",
                                        			    variables:tree
                                        			});
                                        			
                                        			
                                        		}
                                        		else{                       			
                                        			this.panel[0].hide();
                                        			
                                        		}
                         		
                                        	},
                                        	afterRender:function(combo){
                                        		var expr = this.initData.expr;
                                        		if(expr){
                                        			combo.setValue(expr.type);
                                        		}else{
                                        			combo.setValue("completedSuccessfully");
                                        		}
                                        		
                                        		
                                        	}
    			 			 
                                        }             
                                        
    			 			}]
    			 		}
    			 		]//
    		 }
         ],       
        showUi:function(){
        	var panle=[];
        	panle[0] = new JFUI.Panel({
        	 bodyStyle: {
        		 paddingBottom:'10px',
        		 marginLeft:'105px'
	              },
        	    layout:'column',
        	    anchor:'90%',
        	    items: [{
        	    	id:"etime",
                    labelSeparator:' ',                   
                    style:'text-align:center',
        	    	xtype:'textfield',
        	    	value:This.initData.expr?This.initData.expr.eTime:'',
        	    	width: 68
        	      
        	    },{
        	    	xtype:'panel',
        	    	html:"&nbsp;&nbsp;",        	    	
        	    	width:30
        	    },{
                    labelSeparator:' ',        	       
                   width:80,
        	        items:[{
        	        	id:"timeCombox",
                        xtype:'combo',
                        store: new JFUI.data.SimpleStore(
                                          {
                                                fields: ["retrunValue", "displayText"],
                                                data: [['day','天'],['hour','小时'],['minute','分钟'],['second','秒']]
                                            }),

                          valueField :"retrunValue",
                          displayField: "displayText",
                          mode: 'local',
                          forceSelection: true,
                          hiddenName:'emetric',
                          editable: false,
                          triggerAction: 'all',
                          allowBlank:false,
                          value:This.initData.expr?This.initData.expr.eMetric:'day',
                          name: 'emetric'                       
                        	}]
        	    }]
        	});
       
         		panle[1]=new JFUI.form.TextArea({
         			id:'description',
         			labelSeparator:'：',
         			fieldLabel:'描述',
         			anchor:'90%',         			
         			layout:"fit",
         			value:This.initData.expr?(This.initData.expr.description):"",
         			style:'height:100px'         			
         		});      
         		return panle;
        },
         buttons: [{ 
        		text: '确定',
            	scope:this,        		
            	handler:function(){
            		var lineEventTypeCombo = JFUI.getCmp("lineEventTypeCombo");
            		var letc = lineEventTypeCombo.getValue();
            		
            		var description = JFUI.getCmp("description");
            		var descV = description.getValue();
            		
            		var etime = JFUI.getCmp("etime");
            		var emetric = JFUI.getCmp("timeCombox");
            		var evalue,emvalue;
            		if(etime&&emetric){
            			 evalue = etime.getValue();
            			 emvalue = emetric.getValue();
            		}
            		
            		var exprVal = JFUI.getCmp("exprValue");
            		var exprValue;
            		if(exprVal){
            			exprValue = exprVal.getValue();
            		}
            		
            		this.callback.call(this,{type:letc,value:exprValue,eTime:evalue,eMetric:emvalue,description:descV});	
            		this.close();
        		}       		
        		
        },{
        	text: '取消',
        	scope:this,
        	handler:function(){
		         this.close() 
        	}
        }] 
    }); 
    	 this.panel=form.showUi();    	 
     	form.add(this.panel[0]).hide(); 	
     	form.add(this.panel[1]); 
     	 
     	form.doLayout();  	 	
    	return form;
    }
});
