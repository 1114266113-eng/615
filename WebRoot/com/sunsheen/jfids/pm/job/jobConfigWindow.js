
  /**
@SS 2016.1.21 
*/
JFUI.ns("JobConfigWindow");

function Comb(data,bool){//生成下拉列表  bool为true 是数字框 false为文本框
	this.number=bool;
	this.combox=new JFUI.form.ComboBox({
		store:new JFUI.data.SimpleStore(
                {
                    fields: [ "displayText","retrunValue"],
                     data: data?data:[]
                }),
        valueField :"displayText",
        displayField: "displayText",
        mode: 'local',
        forceSelection: true,    
        editable:true,
        triggerAction: 'all',
        enableKeyEvents:true,
        maxHeight:120,
        values:null,
        listeners:{
        	scope:this,
        	blur:function(e){
        		
        		e.value=e.lastQuery?e.lastQuery:e.values;
        		e.value=e.hasOwnProperty("lastQuery")&&e.hasOwnProperty("lastKey")?e.value:e.lastSelectionText;
        	
        		if(this.number&&e.value){
        			var i=0;
        			while(i<e.value.length){        				
        				if((e.value[i]<"0")||(e.value[i]>"9")){
        					e.value="";//判断输入的不是数字则为空并退出       					
        					break;
        				}
        				
        				i++;
        			}
        		}
        		e.values=null;
        	},        	
        	change:function(e,n,o){
        		e.values=n;
        	}
        }
      
	});
	return this.combox;
}
function editorGrid(arrData,title,type,width){//动态加载可编辑表格
	this.getLast=function(a){//得到最后一个方便添加
		
    	var count=a.store.data.items
        var  name=count[count.length-1].data.name;  
    		name=$.trim(name)//去除空格
        var lastNum=parseInt(name.slice(name.lastIndexOf(" ")));
    	
        name=name.slice(0,name.lastIndexOf(" ")+1)?name.slice(0,name.lastIndexOf(" ")):name;
        lastNum=lastNum?lastNum:0;
      
        return {name:name,lastNum:lastNum};
    };;
	this.editorgrid=new JFUI.grid.EditorGridPanel({
           layout:'fit',
           border:false,           
           height:148,
           width:(width-16),
           autoScroll:true,
           tbar:new JFUI.Toolbar({
        	   	layout:"form",
   	    		border:false,
   	    		style:'padding:2px',
   	    		items:[   	    			
   	    		{xtype:'label',text:"请输入"+title+"个数:",style:'margin:0,0,0,10',width:0.24*width},
   	    		  { xtype:'numberfield',width:0.16*width,style:'margin:3,0,0,0'
   	    	},{xtype:'panel',width:0.2*width,border:false},{text:"增加",iconCls : "ctrl_add_png",style:'margin-left:50px',
   	    		scope:this,
   	    		
   	    		handler:function(e){
   	    			    				
   	    				var num=this.editorgrid.topToolbar.items.items[1].el.value;   	    				
   	    				num=num?num:1;  	    				
   	    				var defRecordType =  this.editorgrid.store.recordType;//当前记录类型	    	           
   	    				var intRecordCount = parseInt(this.editorgrid.store.getCount());//记录输入文件条数
   	    				var last=this.getLast(this.editorgrid);
   	    				this.editorgrid.stopEditing(); 
	    	            for(var i=1;i<=num;i++){
	    	            	
	    	            	this.editorgrid.store.insert(intRecordCount+i-1,  
	    	                 new defRecordType({name:last.name+" "+(parseInt(last.lastNum)+i),value:'',key:last.name+(last.lastNum+i),type:type})
	    	                ); 	    	            		    	            	            	    	                     	    	            	
	    	              }
	    	            this.editorgrid.startEditing(0, 0);
   	    			}
   	    		},{text:"删除",iconCls : "ctrl_delete_png",style:'margin-left:10px',
   	    			scope:this,
   	    			handler:function(e){ 
   	    				var store=this.editorgrid.store;
   	    				
	    				 var selModel = this.editorgrid.getSelectionModel();
	    	                if (selModel.hasSelection()&&(store.data.items.length>1)) { 	    	                		    	                	
	    	            		var cell=selModel.getSelectedCell();
	    	            		store.remove(store.getAt(cell[0]))
	    	            	
	    	                } 
	    	                else if(store.data.items.length==1){
	    	                	JFUI.MessageBox.alert("警告", "最后一行不能删除！"); 
	    	                }
	    	                else { 
	    	                    JFUI.MessageBox.alert("警告", "没有任何行被选中，无法进行删除操作！"); 
	    	                } 	  	    				
   	    			}
   	    		}]
           }),
           store: new JFUI.data.Store({  
               proxy: new JFUI.data.MemoryProxy(arrData),  
               reader: new JFUI.data.ArrayReader({}, [  
                   {name: 'name'},  
                   {name: 'value'},
                   {name:'key'},
                   {name:'type'}
                   
                     
               ]),  
           	autoLoad:true,//加载数据
           	key:["name","value","key","type"]//必须要key
           }),
           cm: new JFUI.grid.ColumnModel([{ //表头 
               header: title+"参数",  
               dataIndex: 'name',
               enableColumnResize:false,
               enableColumnMove :false,
               width:0.34*width
             
           }, {  
               header: '参数值',  
               dataIndex: 'value', 
               enableColumnResize:false,
               enableColumnMove :false,
               width:0.5*width,
              
               editor:  new JFUI.form.TextField({  
                   
                   style:"background-color:white",
                   listeners:{
                   	scope:this,
                   	change:function(e,newvalue,old){
                   		                                     		                   		
                   	}
                   }                                        
               })                                        
           }]),
           listeners:{ 
           	
           }  
	})
	return this.editorgrid;
}
JobConfigWindow = JFUI.extend(JFUI.Window, 
{
    constructor : function (a)
    {  
        JFUI.applyIf(this, a);             
        this.analyData(this.data);//初始化解析数据
        JobConfigWindow.superclass.constructor.call(this, 
        {
            id:"JobConfigWindow",  modal : true, 
            width:this.width,
            height:this.height,
            title:"作业定义",
            layout : "fit", items : [this.jobDefineUI()],
            listeners:{
            	scope:this,
			    hide:function(){
			    		
			    },
			    resize:function(window,width,height){//窗口大小变化时
			    	
			    	if(this.flag){//设置可编辑列表的宽度
			    		JFUI.getCmp("execution").selModel.grid.colModel.setColumnWidth(0,0.34*width)
			    		JFUI.getCmp("execution").selModel.grid.colModel.setColumnWidth(1,0.5*width)
			    		var items=JFUI.getCmp("inoutfile").items.items;
			    		
			    		for(var i=0;i<items.length;i++){
			    				items[i].setWidth(width-16);
			    				items[i].colModel.setColumnWidth(0,0.34*width);
			    				items[i].colModel.setColumnWidth(1,0.5*width);	
			    				items[i].setHeight(148);
			    		}
			    	}
			    	
			    },
			    show:function(){
			    	this.flag=true;
			    },
			    beforerender :function(){//如果窗口大小发生变化在渲染之前恢复初始状态			    			    	
			    	this.width=500;
			    	this.height=400;			    	
			    }	
		    }
        });
    },
   width:500,
   height:400,
   flag:false,
   json:{},
   inintData:function(){
	  
	   var  items=[];	
	  
	   for(var k in this.json["type"]){		
		   if(k=="remove")   break;//@SS 2016.09.16 添加
		   items.push(new editorGrid(this.json["type"][k],k,this.json["type"][k][0][3],this.width));
	   }
	   //console.log(items)
	   return items;
   },
   analyData:function(sonData){//解析数据
	   var jobCon=this.jobCon;
	   var arrData=sonData.arrData;
		var jsonData={};
			jsonData["execution"]=[];
			jsonData["type"]=[];
			jsonData["comb"]={};
		var typeData={}
		
		for(var i=0;i<arrData.length;i++){
			if(arrData[i].type){
				if(!Array.prototype.isPrototypeOf(typeData[arrData[i].type])){
					typeData[arrData[i].type]=[]
				}//相同的type放入同一个数组
				typeData[arrData[i].type].push([arrData[i].name,arrData[i].value,arrData[i].key,arrData[i].type])
				//去重
			}else if(arrData[i].key=='RunCommand'){
				jsonData[arrData[i].key]=arrData[i].value;
			}else if(arrData[i].key=='Description'){
				jsonData[arrData[i].key]=arrData[i].value;
			}else{
				
				jsonData["execution"].push([arrData[i].name,arrData[i].value,arrData[i].key,arrData[i].comb]);
			}
			
		}
		jsonData["comb"]=sonData.comb;
		for(var k in typeData){							
			for(var m in sonData.name){								
				if(k==m){
					//把相同type的name值关联
					jsonData["type"][sonData.name[m]]=typeData[k];
				}	
			}							
		}
					
		//console.log(jsonData)
		if(jobCon){//给数据赋值
			
			 var len=jobCon.params;  						   						  						
			 for(var k in jsonData["type"]){
				jsonData["type"][k]=[]; //清除原先数据 保留了表格顺序
			 }
		
			if(len){
			for(var i=0;i<len.length;i++){
				   							
				if(len[i].type){
					for(var m in sonData.name){	
						
						if(len[i].type==m){  										
							if(!Array.prototype.isPrototypeOf(jsonData["type"][sonData.name[m]])){
							jsonData["type"][sonData.name[m]]=[];
						}//把相同type的name值关联并放入同一个数组 
							jsonData["type"][sonData.name[m]].push([len[i].name,len[i].value,len[i].key,len[i].type]);
						
						}
					}   								   								   								
				}else if(len[i].key=='RunCommand'){
					jsonData[len[i].key]=len[i].value;
				}else if(len[i].key=='Description'){
					jsonData[len[i].key]=len[i].value;
				}else{
					for(var j=0;j<jsonData["execution"].length;j++){
						var combData=jsonData["comb"][len[i].key];
						if(combData){
							for(var n=0;n<combData.length;n++){ 
								if(combData[n].indexOf(len[i].value)!=-1){
									len[i].value=combData[n][0];//反向解析  把实际值改为显示值
								}
					
							}
							
						}
						jsonData["execution"][j][1]=jsonData["execution"][j][2]==len[i].key?len[i].value:jsonData["execution"][j][1];
					}
				}
			}
			//把没有赋值的表格 赋值为初始表格
			for(var k in sonData.name){
				if(jsonData["type"][sonData.name[k]].length==0){
					jsonData["type"][sonData.name[k]]=typeData[k];
				}
			}
		}  
	}
		this.json=jsonData;
   },
    jobDefineUI:function(){ 
    	
    	 var tabpanel =  new JFUI.TabPanel({   		
    		 id:"job", 
    		 buttonAlign:"center",
    		 plain:true,
    	     activeTab: 0,
    	     height:235,
    	     activeItem: '0',
    	     autoScroll:true,
    	     id:"tabPanel",
    	     items:[{
    	            title:'一般',
    	            id:'gen',
    	            layout:'column',
    	            items:[{
    	            	columnWidth: 1,
    	            	xtype:'panel',
    	            	html:'  ',
            	    	border:false,
    	            	height:10
    	            },
   	                  {
            	    	xtype:'panel',
            	    	columnWidth: 1,
            	    	html:'<p style="margin-left:50px">应用程序参数(Command to Run):</p>', 
            	    	border:false,
            	    	
            	    	height:30
            	    },{
            	    	columnWidth: .1,
            	    	
            	    	xtype:'panel',
            	    	html:'  ',
            	    	border:false,
            	    	
            	    	height:226
            	    },
            	    {	columnWidth: .8,
    	            	xtype:"textarea",
    	            	id:'generally',  			         			
	 			    	layout:'fit',
	 			    	labelSeparator:' ',
	 			    	height:220,
	 			    	value:this.json["RunCommand"]?this.json["RunCommand"]:'',
	 			    	style:'margin-left:2px'
	 			    
    	            }]
    	        },{
    	           
    	            title:'执行环境',
    	            layout:'fit',
    	            columnWidth:1,
    	            items: [{
    	                xtype:'editorgrid',
    	              
    	                id:'execution',
    	                layout:'fit',
    	                border:false,
    	                store: new JFUI.data.Store({  		
    	                    proxy: new JFUI.data.MemoryProxy( this.json["execution"]),  
    	                    reader: new JFUI.data.ArrayReader({}, [  
    	                        {name: 'name'},  
    	                        {name: 'value'},
    	                        {name:'key'},
    	                        {name:'comb'}
    	                          
    	                    ]),  
    	                	autoLoad:true,//加载数据
    	                	key:["name","value","key","comb"]//必须要key
    	                }),
    	                cm: new JFUI.grid.ColumnModel([{ //表头 
    	                    header: '参数名称',  
    	                    dataIndex: 'name',  
    	                   width:0.36*this.width,
    	                
    	                }, {  
    	                    header: '参数值',  
    	                    dataIndex: 'value', 
    	                    width:0.5*this.width,
    	                 
    	                    editor:  new JFUI.form.TextField({                          
    	                        style:"background-color:white",
    	                    })
    	                }]),
    	                listeners:{ 
    	                	scope:this,
    	                	beforeedit: function(e){         	            	    	                   
    	                			var data=e.record.data;     	                			
    	                			//只能输入数字的条件
    	                			if(data.comb=="number"){
    	                				JFUI.getCmp("execution").initialConfig.cm.config[1].editor=new JFUI.grid.GridEditor( new Comb(this.json.comb[data.key],true));
    	                			}
    	                			else if(data.comb=="text"){
    	                				JFUI.getCmp("execution").initialConfig.cm.config[1].editor=new JFUI.grid.GridEditor( new Comb(this.json.comb[data.key],false));
    	                			}
    	                			else{
        	                			
        	                			JFUI.getCmp("execution").initialConfig.cm.config[1].editor=new JFUI.grid.GridEditor( new JFUI.form.TextField({                          
        	    	                        style:"background-color:white",
        	    	                    }));
        	                		}
        	                	
        	                }  
    	           
        	            }      
    	            }
    	            ]
    	            
    	        },{
    	        	title:"输入输出文件",
    	        	id:"inoutfile",
    	        	layout:'form',
    	        	height:40,
    	        	autoScroll :true,
    	            items:this.inintData()//动态加载输入输出文件中的表格
    	        	
    	        },{
    	            title:"异常处理"
    	        },{
    	        	title:"关于",
    	        	
    	            id:'des',
    	            layout:'column',
    	            items:[{
    	            	columnWidth: 1,
    	            	xtype:'panel',
    	            	html:'  ',
            	    	border:false,
    	            	height:10
    	            },
   	                  {
            	    	xtype:'panel',
            	    	columnWidth: 1,
            	    	html:'<p style="margin-left:50px">描述:</p>', 
            	    	border:false,
            	    	
            	    	height:30
            	    },{
            	    	columnWidth: .1,
            	    	
            	    	xtype:'panel',
            	    	html:'  ',
            	    	border:false,
            	    	
            	    	height:226
            	    },
            	    {	columnWidth: .8,
    	            	xtype:"textarea",
    	            	id:'description',  			         			
	 			    	layout:'fit',
	 			    	labelSeparator:' ',
	 			    	height:220,
	 			    	value:this.json["Description"]?this.json["Description"]:'',
	 			    	style:'margin-left:2px'
	 			    
    	            }]
    	        }],
    	  
    		   
	         buttons: [{ 
	        		text: '确定',
	            	scope:this,        		
	            	handler:function(){	            		
	            			var data=[];
	            			//得到执行环境里得实际值
	        				var execution=JFUI.getCmp("execution").initialConfig.store.data.items;	        				
	        					        		
	        				for(var i=0;i<execution.length;i++){
	        					
	        					if(execution[i].data.value){
	        						var a=this.json.comb[execution[i].data.key]//得到comb数据
	        							        						
	        						var json={};
	        						json["key"]=execution[i].data.key;
	        						json["name"]=execution[i].data.name;
	        						if(a){
	        							for(var j=0;j<a.length;j++){		        						
		        							//返回comb的value	
	        								//反向解析把显示值解析为真实值并返回数据
		        							execution[i].data.value=a[j].indexOf(execution[i].data.value)!=-1?a[j][1]:execution[i].data.value;		        							
		        						}
	        						}
	        						json["value"]=execution[i].data.value;
	        						
	        						data.push(json);
	        					}
	        				}
	        				var inout=JFUI.getCmp("inoutfile").initialConfig.items;//得到输入输出文件里得值
	        				
	        				for(var i=0;i<inout.length;i++){
	        					var len=inout[i].store.data.items;
	        					
	        					for(var j=0;j<len.length;j++){
	        						if(len[j].data.value){
	        							 var json={};
		        						json["key"]=len[j].data.key;
		        						json["name"]=len[j].data.name;
		        						json["value"]=len[j].data.value;
		        						json["type"]=len[j].data.type;
		        						data.push(json);
	        						}
	        						
	        					}
	        				}
	        				
	        				var generally=JFUI.getCmp("generally").getValue();//一般里得输入域的值
	        				if(generally){
	        					var gen={};
	        					gen["key"]="RunCommand";
	        					gen["name"]="应用程序参数";
	        					gen["value"]=generally;
	        					data.push(gen);
	        				}
	        				var discrip=JFUI.getCmp("description").getValue();//关于里得输入域的值
	        				if(discrip){
	        					var ds={};
	        					ds["key"]="Description";
	        					ds["name"]="描述";
	        					ds["value"]=discrip;
	        					data.push(ds);
	        				}
	        					        				
	        				this.callback.call(this,data);//关闭窗口传值
	 			           this.close() 
	        			}       		
	        		
	        },{
	        	text: '取消',
	        	scope:this,
	        	handler:function(){
	        		
	        		this.close();
	        	}
	        }] 
	    }); 
    	 	
	    	return tabpanel;
    }
});
