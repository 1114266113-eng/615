
var FlowSelectorWindow={	
	
	getView:function(callback,type){
		if(typeof(callback) == 'function')  this.callBack=callback;
		if(type) this.type=type;
		InterceptorWindow.callback=callback;
		var singleCheckbox =new JFUI.grid.CheckboxSelectionModel({
            singleSelect : true
        });
        var selectGridStore = new JFUI.data.Store(
        		{
        			 proxy : new JFUI.data.HttpProxy({
        	                url : "./data/GridData.svt?sqlid=ProcessDefinition.getAllProcessDefinition&amp;type=${param.type}" 
        	            }),
                    reader : new JFUI.data.JsonReader(
                    {
                        root : "data", id : "uniquekey", fields : [
                       "type","uniquekey","name","state","creator"]
                    }), remoteSort : true,autoLoad:true         
                });
        
        var columnModel = new JFUI.grid.ColumnModel(
                {
                    columns : [singleCheckbox, new JFUI.grid.RowNumberer(),{
                        header : "ID", dataIndex : "id", width : .2                          
                    },{
                        header : "名称", dataIndex : "name", width : .2                          
                    },{
                        header : "类型", dataIndex : "type",width : .2  
                    },{
                        header : "KEY", dataIndex : "uniquekey",width : .2  
                    },{
                    	 header : "版本", dataIndex : "version",width : .1  
                    },{
                    	 header : "是否可用", dataIndex : "state",width : .13,renderer : function(p, q, o){return p==1?'是':'否';}  
                    },{
                    	 header : "创建者", dataIndex : "creator",width : .2  
                    }
                    ], defaults : {
                        sortable : true, menuDisabled : true
                    }              
                });
		this.grid =new JFUI.grid.EditorGridPanel({
	    	autoScroll : true, id : "interceptorGrid", autoWidth : true, height:332,columnWidth : .68,title:"作业流",
	        store : selectGridStore, shim : true, loadMask : true, cm : columnModel, sm : singleCheckbox,viewConfig: {
	            forceFit: true
	        },
            bbar : new JFUI.PagingToolbar({
    			store:selectGridStore,
                displayInfo:true,
                displayMsg:'{0}-{1}/{2}',
    			emptyMsg:'{0}-{1}/{2}',
    			query:true,
    			pageSize:12,
    			nextText:'下一页',
    			beforePageText:'页',
    			lastText:'最后一页',
    			afterPageText:'/ {0}',
    			refreshText:'刷新',
    			firstText:'第一页',
    			prevText:'前一页'
    		   })
		})  
		
		this.window=new JFUI.Window({
			 width:700,height:450, modal:true,resizable : false,renderTo:JFUI.getBody(),title:"子作业流选择",
			 items:new JFUI.FormPanel({
				 width:"100%",height:"100%",layout:"form",frame:false,border:false,keys: {
					    key: JFUI.EventObject.ENTER, 
					    fn: this.search,
					    scope: this
					},
				 items:[{
					 xtype:"panel",layout:"column",width:"100%",border:false,
					 items:[{
						 xtype:"textfield",id:"content",width:"80%",margins:"15 25 15 10",
						 emptyText:"请输入名称......",enableKeyEvent:true
					 },{
						 xtype:"button",text:"查找",margins:"15 0 0 0",iconCls : "app_magnifier_png",scope : this,handler:this.search
					 }]
				    },			    
				    this.grid
			    ]
			 }),
		 buttons:[
		          {
		        	  text:"确定",scope : this,handler:this.submit
		          },
		          {
	        		  text:"取消",handler:function(){
	        		  FlowSelectorWindow.window.close();
		        		 }
		          }
		        ]
		});
		var This=this;
		this.grid.on("rowdblclick",function (grid,rowIndex){
			var store=grid.getStore();
			data=store.getAt(rowIndex);
			var key=data.json.uniquekey;
			var  id=data.json.id;
			if(This.callBack){
				if(This.type=='key') This.callBack.call(This.scope,key);
				else This.callBack.call(This.scope,id);
			}
			FlowSelectorWindow.window.close();
		});
		this.window.show();
	 },
  search : function ()
  {   
  	var flowName = JFUI.getCmp('content').getValue();
    var b = this.grid;
  	var store = b.getStore();
  	store.baseParams = {
  		flowName   : flowName,
      };
      store.proxy.conn.url = "./api/rest/workflow/process/search";
      store.reload();
  },
	submit: function(){
		var g = this.grid;
		var seletion= g.getSelectionModel().getSelected();
		var key=seletion.data.uniquekey;
		var id=seletion.data.id;
		if(this.callBack){
			if(this.type=='key') this.callBack.call(this.scope,key);
			else this.callBack.call(this.scope,id);
		}
		FlowSelectorWindow.window.close();
	} 
}