
  /**
文件事件定义面板JS文件.
@SS 2016.1.21 
*/
JFUI.ns("FileEventPan");
FileEventPan = JFUI.extend(JFUI.Viewport, 
{
    constructor : function (a)
    {  
        JFUI.applyIf(this, a);             
      
        FileEventPan.superclass.constructor.call(this, 
        {
            id:"FileEventPan",  modal : true, 
           
            layout : "fit", items : [this.fileEventUI()],
            listeners:{
			    	hide:function(){
			    		
			    	},
			    	render:function(){	
			    		if(this){
			    			if(this.condition=='size'){
	                			this.panel[0].show();
	                			this.panel[1].hide();
	                		}
	                		else if(this.condition=='age'){
	                			this.panel[1].show();
	                			this.panel[0].hide();
	                		}
	                		else{                       			
	                			this.panel[0].hide();
	                			this.panel[1].hide();
	                		}			
			    		}
			    						
					},
			    	scope:this
		    }
        });
    },
     
    fileEventUI:function(){ 
    	 This = this;
    	
    	 var form =  new JFUI.form.FormPanel({ 
    		
    		 id:"fileevent",
    		 labelAlign: 'center', 
    		 frame:true, 
    		 fileUpload: true,    		
    		 items: [{
    			 		bodyStyle: {
    			 			padding:'10px 0px',	          
    			 		},
    			 		layout:'column',
    			 		border:false,
           
    			 		items:[{
    			 			columnWidth:.74,
    			 			layout: 'form',
    			 			border:false,
    			 			labelSeparator:'：',
    			 			items:[
    			 			       {	
    			 			    	   xtype: 'textfield', //文件路径用户手动输入
    			 			    	   fieldLabel: '文件名', 
    			 			    	   anchor:'90%',
    			 			    	   value:This?This.filePath:"",
    			 			    	   allowBlank: false	
    			 			       }    
   			 			       ]
    			 		},{
    			 			 columnWidth:.2,
    			             layout: 'form',
    			             labelWidth:0,
    			             labelSeparator:'',    			            
    			             hideLabels:true,    			             
    			             border:false,
    			             items: [{    			            	
    			            	 xtype:'checkbox', 
    			            	 boxLabel: '是否一直检测',		                 			              
    			            	 checked:This?This.checkbox:This.checkbox
    			             }]

    			 		},{
    			 			bodyStyle: {
    			 				padding:'15px 0px',	          
    			 			},
    			 			labelSeparator:'：',
    			 			columnWidth:1,
    			 			layout: 'form',
    			 			border:false,
    			 			items:[{               	                      	
    			 					xtype:'combo',
    			 					store: new JFUI.data.SimpleStore(
                                           {
                                                 fields: ["retrunValue", "displayText"],
                                                  data: [['exist','存在'],['inexistence','不存在'],['arrive','到达'],['age','生存期'],['size','大小']]
                                             }),
                                        valueField :"retrunValue",
                                        displayField: "displayText",
                                        mode: 'local',
                                        forceSelection: true,
                                        blankText:'请选择',
                                        emptyText:'请选择',
                                        hiddenName:'condition',
                                        editable: false,
                                        triggerAction: 'all',
                                        allowBlank:false,
                                        fieldLabel:'条件',                                     
                                        anchor:'90%',
                                        listeners:{
                                        	scope:this,
                                        	select:function(combo,record,index){                                       	
                                        		if(record.data.retrunValue=='size'){
                                        			this.panel[0].show();
                                        			this.panel[1].hide();
                                        		}
                                        		else if(record.data.retrunValue=='age'){
                                        			this.panel[1].show();
                                        			this.panel[0].hide();
                                        		}
                                        		else{                       			
                                        			this.panel[0].hide();
                                        			this.panel[1].hide();
                                        		}
                         		
                                        	},
				    			 			afterRender:function(combo){
				                        		
				                        		if(This.condition){
				                        			combo.setValue(This.condition);
				                        		}
				                        		else{
				                        			combo.setValue("请选择");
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
        		 paddingBottom:'15px',
        		 marginLeft:'105px'
	              },
        	    layout:'column',
        	    anchor:'90%',
        	    items: [{        	    	
        	      
        	    	width:150,
                    labelSeparator:' ',
        	        items:[{                   	                      	
                        xtype:'combo',
                        store: new JFUI.data.SimpleStore(
                                          {
                                                fields: ["retrunValue", "displayText"],
                                                data: [['greader','大于'],['equalThan','大于等于'],['equal','等于'],['equalLess','小于等于'],['less','小于'],['unequal','不等于']]
                                            }),
                         valueField :"retrunValue",
                         displayField: "displayText",
                         mode: 'local',
                         forceSelection: true,
                         hiddenName:'compareSize',
                         editable: false,
                         triggerAction: 'all',
                         allowBlank:false,     
                         name: 'compareSize',
                         value:This?This.compareSize:"",
                         listeners:{
                        	 
                         }
                        }]
        	    },{
        	    	xtype:'panel',
        	    	html:"&nbsp;&nbsp;",       	    	
        	    	width:30
        	    },{
                    labelSeparator:' ',                   
                    style:'text-align:center',
        	    	xtype:'numberfield',
        	    	value:This?This.size:"",
        	    	width: 68
        	      
        	    },{
        	    	xtype:'panel',
        	    	html:"&nbsp;&nbsp;",        	    	
        	    	width:30
        	    },{
                    labelSeparator:' ',        	       
                   width:130,
        	        items:[{                  	                     	
                        xtype:'combo',
                        store: new JFUI.data.SimpleStore(
                                          {
                                                fields: ["retrunValue", "displayText"],
                                                data: [['btyes','字节'],['kbtyes','千字节'],['mbtyes','兆']]
                                            }),

                          valueField :"retrunValue",
                          displayField: "displayText",
                          mode: 'local',
                          forceSelection: true,
                          hiddenName:'byte',
                          editable: false,
                          triggerAction: 'all',
                          allowBlank:false,  
                          value:This?This.sizeType:"",
                          name: 'byte'                       
                        	}]
        	    }]
        	});
         panle[1]=new JFUI.Panel({
        	 bodyStyle: {
        		 paddingBottom:'15px',
        		 marginLeft:'105px'
	              },
        	    layout:'column',        	    
        	    items: [{
                    labelSeparator:' ',
    	    		width:160,        	        
        	        items:[{                   	                     	
                        xtype:'combo',
                        store: new JFUI.data.SimpleStore(
                                          {
                                                fields: ["retrunValue", "displayText"],
                                                data: [['greader','大于'],['equalThan','大于等于'],['equal','等于'],['equalLess','小于等于'],['less','小于'],['unequal','不等于']]
                                            }),
                          valueField :"retrunValue",
                          displayField: "displayText",
                          mode: 'local',
                          forceSelection: true,
                          hiddenName:'compareAge',
                          editable: false,
                          triggerAction: 'all',
                          allowBlank:false,
                          value:This?This.compareAge:"",

                          name: 'compareAge'                        
                        	}]        	        
        	    	},{
        	    		xtype:'panel',
        	    		html:"&nbsp;&nbsp;&nbsp;",
        	    		width:60
        	    	},{
        	    		xtype:'numberfield',
        	    		width:120,
        	    		value:This?This.ageMinutes:"",
        	    		style:'text-align:center'
        	    	},{
        	    		width:40,
        	    		html:'<span style="position:relative;top:1px;padding-left:8px">分钟</span>'
        	    	}]
        		});
         		panle[2]=new JFUI.form.TextArea({
         			id:'description',
         			labelSeparator:'：',
         			fieldLabel:'描述',
         			 anchor:'90%',         			
         			layout:"fit",
         			value:This?This.description:"",
         			style:'height:120px'         			
         		})      
         		return panle;
        },
         buttons: [{ 
        		text: '确定',
            	scope:this,        		
            	handler:function(){
            			
        				var form1= form.getForm().getEl();//得到表单元素
        				
        					if(form1.dom['0'].value&&form1.dom['2'].value!="请选择"){        						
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
        						
        						function closeWind(A){
        							  var B = getWindowId();
        					           var C = top.TOPWIN.$$(B);
        					           C.close(A)        							
        						}   
        						var condition=form1.dom['2'].value;
        						
        						if(condition=="size"){
        							closeWind([{key:"data",name:"文件事件参数",value:"{'filePath':'"+form1.dom['0'].value+
        								"','checkbox':'"+form1.dom['1'].checked+
                    					"','condition':'"+form1.dom['2'].value+
                    					"','compareSize':'"+form1.dom['5'].previousElementSibling.value+
                    					"','size':'"+form1.dom['6'].value+
                    					"','sizeType':'"+form1.dom['8'].previousElementSibling.value+
                    					"','description':'"+form1.dom['12'].value+
                    				"'}"}]);
        						}
        						else if(condition=="age"){
        							closeWind([{key:"data",name:"文件事件参数",value:"{'filePath':'"+form1.dom['0'].value+
        								"','checkbox':'"+form1.dom['1'].checked+
                    					"','condition':'"+form1.dom['2'].value+
                    					"','compareAge':'"+form1.dom['10'].previousElementSibling.value+                    				
                    					"','ageMinutes':'"+form1.dom['11'].value+
                    					"','description':'"+form1.dom['12'].value+
                    				"'}"}]);
        						}
        						else{
        							closeWind([{key:"data",name:"文件事件参数",value:"{'filePath':'"+form1.dom['0'].value+
        								"','checkbox':'"+form1.dom['1'].checked+
                    					"','condition':'"+form1.dom['2'].value+
                    					"','description':'"+form1.dom['12'].value+
                    				"'}"}]);
        						}
        						
        					}
        					else{
        						tip("请输入文件或者选择条件");
        					}		        				
        			}       		
        		
        },{
        	text: '取消',
        	scope:this,
        	handler:function(){
        		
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
			
				function closeWind(A){
					  var B = getWindowId();
			           var C = top.TOPWIN.$$(B);
			           C.close(A)        							
					}
				closeWind();
        	}
        }] 
    }); 
    	 this.panel=form.showUi();    	 
        	form.add(this.panel[0]).hide(); 	
        	form.add(this.panel[1]).hide(); 
        	form.add(this.panel[2]); 
    	 form.doLayout();
    	return form;
    }, 
});
