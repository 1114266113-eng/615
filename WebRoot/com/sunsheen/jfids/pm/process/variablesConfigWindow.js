/**
作业流变量配置窗口
@SS 2016.09.11 
@mail xiao.hui@sunsheen.cn
*/
JFUI.ns("VariablesConfigWindow");
VariablesConfigWindow = JFUI.extend(JFUI.Window, 
{
    constructor : function (p)
    {  
        JFUI.applyIf(this, p);
        this.initUI();
        VariablesConfigWindow.superclass.constructor.call(this, 
        {
            id:"VariablesConfigWindow",title :"流变量配置窗口", width : 500, height:300, maximizable : true, modal : true, 
            layout : "fit", items : [this.gridPanel],
            listeners:{
			    	hide:function(e){
			    	   
			    	},
			    	scope:this
		    }
        });
    },
    initUI : function (){
    	   //构造初始化数据
    	   this.initDataTemp = [];
    	   for(key in this.initData){
    		   this.initDataTemp.push([key,this.initData[key]]);
    	   }
    	   //向下拉列表赋值
    	   this.comboDataTemp = [];
    	   for(key in this.nodeData){
    		   var node = this.nodeData[key];
    		   if(node.key){
    			   key = node.key;
    		   }
    		   this.comboDataTemp.push([node.name,key]);
    	   }
    	   
    	   
    	   /*
           this.initDataTemp = [
        	                ["KeyNode","是否关键节点"],
        	                ['Hold',"Run on hosts"]
	                       ];
           this.comboDataTemp = [
        	                  ['2','2'],['3','3'],['5','5'],['6','6'],['11','11'],['12','12']
        	                 ];
        	                 */
    	
    	
         this.gridPanel = this.defPanel(this.initDataTemp,this.comboDataTemp);
        
    },
    defPanel:function(initData,comboData){
    	
    	//------toolbar--------
    	this.toolbar = new JFUI.Toolbar({
    	   	layout:"form",
	    		border:false,
	    		style:'padding:2px',
	    		items:[   	    			
	    		  {xtype:'label',text:"请输入变量个数:",style:'margin:0,0,0,10',width:100},
	    		  {xtype:'numberfield',width:30,style:'margin:3,0,0,0'},
	    		  {text:"增加",iconCls : "ctrl_add_png",
	    		   scope:this,
	    		   handler:function(e){
	    			    				
	    				var num=this.editorgrid.topToolbar.items.items[1].el.value;   	    				
	    				num=num?num:1;  	    				
	    				var defRecordType =  this.editorgrid.store.recordType;//当前记录类型	    	           
	    				var intRecordCount = parseInt(this.editorgrid.store.getCount());//记录输入文件条数
	    				this.editorgrid.stopEditing(); 
    	                for(var i=1;i<=num;i++){
    	                	this.editorgrid.store.insert(
    	                			intRecordCount+i-1,  
    	                			new defRecordType({key:"Key"+(intRecordCount+i),value:''})
    	                	); 	    	            		    	            	            	    	                     	    	            	
    	                }
    	            this.editorgrid.startEditing(0, 0);
	    			}
	    		  },
	    		  {text:"删除",iconCls : "ctrl_delete_png",
	    			scope:this,
	    			handler:function(e){ 
	    				var store = this.editorgrid.store;
	    				var selModel = this.editorgrid.getSelectionModel(); 
	                    if (selModel.hasSelection()) { 
	                                var selections = selModel.getSelections(); 
	                                JFUI.each(selections, function(item) { 
	                                	store.remove(item); 
	                                }); 
	                    } 
	                    else { 
	                        JFUI.Msg.alert("错 误", "没有任何行被选中，无法进行删除操作！"); 
	                    } 
	    				
	    					  	    				
	    			}
	    		  },
	    		  '-',
	    		  '->',
	    		  {text:"确定",iconCls : "ctrl_accept_png",
		    			scope:this,
		    			handler:function(e){ 
		    				/*var varsData = {
			    			   "node1":"这是值.",
			    			   "node2":121212,
			    			   "node3":"ASASAS",
			    			   "node4":"1212."
			    			};*/
				    		var varsData ={};
				    	    var varItems = this.editorgrid.store.data.items;
				    		for(var i=0;i<varItems.length;i++){
				    			var varItem = varItems[i];
				    			var key =  varItem.data.key;
				    			var value =  varItem.data.value;
				    			if(key){
				    				varsData[key]=value;
				    			}
				    		}
				    	   
				    	   this.callback.call(this,varsData);
				    	   this.close();
		    			}
		    	   }
	    		 ]
       });
    	
    	//---------------
    	    this.number=false;//默认为文本框，不进行数字检查.
    	    var keyEditor =new JFUI.form.ComboBox({
    			store:new JFUI.data.SimpleStore(
    	                {
    	                    fields: [ "name","key"],
    	                     data: comboData?comboData:[]
    	                }),
    	        valueField :"key",
    	        displayField: "name",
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
    	    
    	    var valueEditor = new JFUI.form.TextField(
    	    {
    	        emptyText:"请输入值",
    	        listeners:{'change':function(obj,newVal,oldVal){
    	        },
    	          scope:this
    	        }
    	    });
    	  
    	    
    	  
    	   this.editorgrid= new JFUI.grid.EditorGridPanel(
    	    {
    	        title : "", id : "VariablesConfigGrid", border:false, region:"center",margins:"5 5 5 5", clicksToEdit : 1, 
    	        tbar:this.toolbar,
    	        store : new JFUI.data.Store({  
    	               proxy: new JFUI.data.MemoryProxy(initData),  
    	               reader: new JFUI.data.ArrayReader({}, [  
    	                   {name:'key'},
    	                   {name: 'value'}
    	               ]),  
    	           	autoLoad:true,//加载数据
    	           	key:["name","value","key","type"]//必须要key
    	           }),
    	           
    	        viewConfig: { forceFit:true },//宽度自适应
    	        sm:new JFUI.grid.CheckboxSelectionModel({singleSelect:false}),
    	        columns : [
    	                   new JFUI.grid.CheckboxSelectionModel({singleSelect:false}), //new JFUI.grid.RowNumberer(),
    	        {
    	            header : "键",   dataIndex : "key",   autoWidth:true, sortable : true,editor:keyEditor
    	        },
    	        {
    	            header : "值",   dataIndex : "value", autoWidth:true, sortable : true,editor:valueEditor
    	        }
    	        ]
    	    });
    	   
    	    return this.editorgrid;
    	
    	
    	
    	
    	
    	//---------------
    	
    	
    	
    }
});
