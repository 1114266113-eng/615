
  /**
文件事件定义面板JS文件.
@SS 2016.1.21 
*/
JFUI.ns("ProcessConfigWindow");

//外面传进来的数据格式的初始值
//var intJson = {
//		oneData : 2, //表示当前单选按钮组中第几个(从1开始)单选按钮被选中
//		twoData : 1,
//		nowUsed : [//用户所选数据
//		           {name:'作业[A4]',key:'A4'}
//		          ],
//		canUse : [//用户备选数据	
//		          {name:'作业[J1]',key:'J1'},
//		          {name:'作业数组[A1]',key:'A1'},
//		          {name:'作业数组[A2]',key:'A2'},
//		          {name:'作业数组[A3]',key:'A3'}
//		         ]
//		}

ProcessConfigWindow = JFUI.extend(JFUI.Window, {
    constructor : function (a){ 
    	this.intJson = a;
    	this.canUse = [];//用户备选数据	
    	this.nowUsed = [];//用户所选数据
    	this.positionKey = {};
    	//console.log(this.canUse);
    	this.remove;
    	this.readyObj(a,this);
        JFUI.applyIf(this, a);             
        ProcessConfigWindow.superclass.constructor.call(this, {
            id:"ProcessConfigWindow",  
            iconCls:"app_application_view_columns_png",
            modal : true, 
            title:"流完成属性",
            height:600,
            width:420,
            border:false,
            layout : "fit", 
            items : [
                     this.jobDefineUI()
            ],
            listeners:{
			    	hide:function(){
			    		//debugger;
			    	},
			    	scope:this
		    }
        });
    },
    
    readyObj:function(intJson,target){
    	//-----解析数据分别将intJson中的canUse、nowUsed属性下的name值放入两个数组
		
		for(var i = 0; i < intJson.canUse.length ; i++){
			target.canUse[i] = [intJson.canUse[i].name];
		}
		for(var i = 0; i < intJson.nowUsed.length ; i++){
			target.nowUsed[i] = [intJson.nowUsed[i].name];
		}
		
		//-----将name与key 一一对应放入positionKey对象，便于后面提交时取name对应的key值
		
		for(var i = 0 ;i < intJson.canUse.length ; i++){
			var name = intJson.canUse[i].name;
			target.positionKey[name] = intJson.canUse[i].key;
		}
		for(var i = 0 ;i < intJson.nowUsed.length ; i++){
			var name = intJson.nowUsed[i].name;
			target.positionKey[name] = intJson.nowUsed[i].key;
		}
		
		//-----添加和删除功能函数
		constructor.remove = function(startGrid,endGrid,data){
			//console.log(data[0].json);
			
			if(startGrid.id == "execution"){
				
				var dataIndex = target.canUse.indexOf(data[0].json);
				target.canUse.splice(dataIndex,1);
				target.nowUsed[target.nowUsed.length] = data[0].json;
			}else{
				var dataIndex = target.nowUsed.indexOf(data[0].json);
				target.nowUsed.splice(dataIndex,1);
				target.canUse[target.canUse.length] = data[0].json;
			}
		
			startGrid.store.reload();//重新刷新表格
			endGrid.store.reload();
			
		}
    },
    
    jobDefineUI:function(){ 	
    	 var form =  new JFUI.form.FormPanel({ 		
    		 frame:true,
    	     width:330,
    	     layout:"form",
    	     labelWidth:30,
    	     labelAlign:"left",
    	     items:[
    	       {
    	         xtype:"panel",
    	         id:"radioPanelOne",
    	         //layout:"fit",
    	         fieldLabel:' ',
    	         labelSeparator:' ',
    	         isFormField:true,
    	         border:false,
    	         items:[
						{
							xtype:"panel",
							height:30,
							html:"取决于流状态当...："
						},{
    	               //columnWidth:.5,
    	               xtype:"radio",
    	               height:30,
    	               checked:this.intJson.oneData == 1?true:false,
    	               boxLabel:"所有工作成功完成或任意工作条目失败",
    	               name:"one",
    	               //inputValue
    	                },{
    	               //columnWidth:.5,
    	               xtype:"radio",
    	               height:30,
    	               checked:this.intJson.oneData == 2?true:false,
    	               boxLabel:"所有选择的工作条目结束",
    	               name:"one"
    	                },{
    	    	       //columnWidth:.5,
    	    	  
    	    	       xtype:"radio",
    	    	       height:40,
    	    	       checked:this.intJson.oneData == 3?true:false,
    	    	       boxLabel:"任意选择的工作条目结束",
    	    	       name:"one"
    	                }
    	         ]
    	       },{
					xtype:"panel",
					height:20,
					isFormField:true,
					labelSeparator:' ',
					html:"节点选择"
				},{
    	    	 xtype:"panel",
    	    	 width:320,
      	         layout:"column",
    	    	 height:230,
      	         fieldLabel:' ',
      	         labelSeparator:' ',
      	         isFormField:true,
      	         items:[
						{
							//垂直中间大面板中的左边位置的面板
							width:108,
							height:200,		
		    	            layout:'fit',       
		    	            items: [{
		    	            	
		        	            layout:'fit', 
		        	            items: [{
		        	                xtype:'grid',
		        	                id:'execution',
		        	                layout:'fit',
		        	                border:true,
		        	                width:108,
		        	                store: new JFUI.data.Store({  
		        	                    proxy: new JFUI.data.MemoryProxy(this.canUse),  
		        	                    reader: new JFUI.data.ArrayReader({}, [  
		        	                        {name: 'name'},          
		        	                    ]),  
		        	                	autoLoad:true,//加载数据
		        	                	key:["name"]//必须要key
		        	                }),
		        	                cm: new JFUI.grid.ColumnModel([{ //表头 
		        	                    header: '可选的',  
		        	                    dataIndex: 'name',  
		        	                    width:106
		        	                }]),
		        	                listeners:{  
		            	                afteredit: function(e){         	            	
		            	                    var value = e.value;        	                   
		            	                    var columnName = e.record.data.name.replace(/\s/g,""); 
		            	                      	                
		            	                }     
		            	            }      
		        	            }
		        	            ]  
		    	            }
		    	            ]	
						},{
							//垂直中间大面板中的居中位置的小面板，两个小按钮
							//title:' ',
							width:100,
							height:100,
							layout:'fit',
							style:'padding:0 0 0 10px',
							items:[{
								xtype:'button',
								text:"添加>",
								handler:function(){
									var startGrid = JFUI.getCmp('execution'); 
									var endGrid = JFUI.getCmp('nowUsed');
									var record = startGrid.getSelectionModel().getSelections();
									if(record[0]){
										constructor.remove(startGrid,endGrid,record);
									}else{
										var listen = new top.MSG.tip("请选择你要移入的数据！")
									}
								}
							},{
								xtype:'panel',
								layout:'fit',
								height:20
							},{
								xtype:'button',	
								text:"删除<",
								handler:function(){
									var startGrid = JFUI.getCmp('nowUsed'); 
									var endGrid = JFUI.getCmp('execution');
									var record = startGrid.getSelectionModel().getSelections();
									if(record[0]){
										constructor.remove(startGrid,endGrid,record);
									}else{
										var listen = new top.MSG.tip("请选择你要移除的数据！")
									}
								}
								
							}]
							
						},{
							//垂直中间大面板中的右边位置的面板
							width:108,
							height:200,
							border:1,
		    	            layout:'fit',
							items: [{
		    	            	//title:'可选的',
		        	            layout:'fit',
		        	            
		        	            items: [{
		        	                xtype:'grid',
		        	                id:'nowUsed',
		        	                layout:'fit',
		        	                border:false,
		        	                width:108,
		        	                store: new JFUI.data.Store({  
		        	                    proxy: new JFUI.data.MemoryProxy(this.nowUsed),  
		        	                    reader: new JFUI.data.ArrayReader({}, [  
		        	                        {name: 'name'},  
		        	            
		        	                          
		        	                    ]),  
		        	                	autoLoad:true,//加载数据
		        	                	key:["name"]//必须要key
		        	                }),
		        	                cm: new JFUI.grid.ColumnModel([{ //表头 
		        	                    header: '所选的',  
		        	                    dataIndex: 'name',
		        	                    width:106
		        	                }]),
		        	                listeners:{  
		            	                afteredit: function(e){         	            	
		            	                    var value = e.value;        	                   
		            	                    var columnName = e.record.data.name.replace(/\s/g,""); 
		            	                    
		            	                
		            	                }     
		            	            }      
		        	            }
		        	            ]  
		    	            }
		    	            ]
						}
				 ]
      	               
    	       },{
    	         xtype:"panel",
    	         id:"radioPanelTwo",
    	         //layout:"fit",
    	         fieldLabel:' ',
    	         labelSeparator:' ',
    	         isFormField:true,
    	         items:[
    	                {
    	                	xtype:"panel",
    	                	height:30,
    	                	html:"流状态确定后："
    	                },{
    	               //columnWidth:.5,
    	               xtype:"radio",
    	               height:30,
    	               checked:this.intJson.twoData == 1?true:false,
    	               boxLabel:"完成进展中的任意工作并停止运行流",
    	               name:"two",
    	               //inputValue
    	                },{
    	               //columnWidth:.5,
    	               xtype:"radio",
    	               height:30,
    	               checked:this.intJson.twoData == 2?true:false,
    	               boxLabel:"立刻改变流状态并继续运行流",
    	               name:"two"
    	                },{
    	    	       //columnWidth:.5,
    	    	  
    	    	       xtype:"radio",
    	    	       height:30,
    	    	       checked:this.intJson.twoData == 3?true:false,
    	    	       boxLabel:"继续运行流，仅在流完成后改变流状态",
    	    	       name:"two"
    	                }
    	         ]
    	       }
    	     ],
    		 buttons: [
    		    { 
    		    	text: '确定',
    		    	scope:this,        		
    		    	handler:function(){   
    		    		
    		    		var json = {};//用于存储返回值
    		    		
    		    		//获取radio选中的索引值函数
    		    		function getIndex(radioPanelId){

    		    			var Radios = JFUI.getCmp(radioPanelId).items;
    		    			for(var i = 0; i < Radios.length; i++){
    		    				 if(Radios.items[i].xtype == "radio" && Radios.items[i].checked){
    		    					 return i;
    		    				 }
    		    			}		
    		    		}
    		    		
    		    		json.oneData = getIndex("radioPanelOne");
    		    		json.twoData = getIndex("radioPanelTwo");
    		    		json.canUse = [];
    		    		json.nowUsed = [];
    		    		
    		    		for(var i = 0; i < this.canUse.length ; i++){
    		    			var searchName = this.canUse[i][0];
    		    			json.canUse[i] = { name:searchName , key:this.positionKey[searchName]};
	                  	}
    		    		for(var i = 0; i < this.nowUsed.length ; i++){
    		    			var searchName = this.nowUsed[i][0];
    		    			json.nowUsed[i] = { name:searchName , key:this.positionKey[searchName]};
	                  	}
    		    		
                  	    this.callback.call(this,json);		
            			//console.log(json);//提交，传回去的数据
            			this.close();
            			
            						
    		    	}   		
        		},
        		{
        			text: '取消',
        			scope:this,
        			handler:function(){
        				//var C = top.TOPWIN.$$(this.id);
        				this.close() 
        			}
        		}
        	  ] 
    	 }); 	 	 	
    	return form;
    }, 
});



