
var InterceptorWindow={	
	
	getView:function(callback,initdata,type){
		InterceptorWindow.callback=callback;
		this.type=type;
        var selectGridStore = new JFUI.data.Store(
        		{
        			 proxy : new JFUI.data.HttpProxy({
        	                url : "./api/rest/workflow/interceptor/search" 
        	            }),
                    reader : new JFUI.data.JsonReader(
                    {
                        root : "content", id : "interceptorName", fields : [
                       "interceptorName","classPath"]
                    }), remoteSort : true             
                });
        
        var resultGridStore = new JFUI.data.Store(
        		{
                    reader : new JFUI.data.JsonReader(
                    {
                        root : "results", id : "return", fields : [
                       "interceptorName","classPath"]
                    }), remoteSort : true
                });
        
        var columnModel = new JFUI.grid.ColumnModel(
                {
                    columns : [new JFUI.grid.CheckboxSelectionModel(), new JFUI.grid.RowNumberer(),
                       {
                        header : "名称", dataIndex : "interceptorName", width : .25                          
                    },{
                        header : "类全限定名", dataIndex : "classPath",width : .75  
                    }
                    ], defaults : {
                        sortable : true, menuDisabled : true
                    }              
                });
        var cModel = new JFUI.grid.ColumnModel(
                {
                    columns : [new JFUI.grid.CheckboxSelectionModel(), new JFUI.grid.RowNumberer(),
                       {
                        header : "名称", dataIndex : "interceptorName",                           
                    },
                    ], defaults : {
                        sortable : true, menuDisabled : true, width : 120
                    }              
                });
		this.interceptorGrid =new JFUI.grid.EditorGridPanel({
	    	autoScroll : true, id : "interceptorGrid", autoWidth : true, height:332,columnWidth : .68,title:"查找结果",
	        store : selectGridStore, shim : true, loadMask : true, cm : columnModel, sm : new JFUI.grid.CheckboxSelectionModel(),viewConfig: {
	            forceFit: true
	        }
		})  
		
		this.resultGrid =new JFUI.grid.EditorGridPanel({
	    	autoScroll : true, id : "reulstGrid", autoWidth : true, height:332,columnWidth : .26,title:"筛选结果",
	        store : resultGridStore, shim : true, loadMask : true, cm : cModel, sm : new JFUI.grid.CheckboxSelectionModel(),viewConfig: {
	            forceFit: true
	        }
		}) 
		this.window=new JFUI.Window({
			 width:700,height:450, modal:true,resizable : false,renderTo:JFUI.getBody(),title:"拦截器选择窗口",
			 items:new JFUI.FormPanel({
				 width:"100%",height:"100%",layout:"auto",frame:false,border:false,keys: {
					    key: JFUI.EventObject.ENTER, 
					    fn: this.search,
					    scope: this
					},
				 items:[{
					 xtype:"panel",layout:"column",width:"100%",border:false,
					 items:[{
						 xtype:"textfield",id:"interceptorName",width:"80%",margins:"15 25 15 0",
						 emptyText:"请输入......",enableKeyEvent:true
					 },{
						 xtype:"button",text:"查找",margins:"15 0 0 0",iconCls : "app_magnifier_png",scope : this,handler:this.search
					 }]
				    },{
				    xtype:"panel",layout:"column",width:"100%",border:false,
				    items:[
				    this.interceptorGrid,{
				    	columnWidth: .06,xtype:"panel",frame : true,height:"335",margins:"0 2 0 2",
				    	items : [
							{xtype:"panel",height:100}, 
							{
								xtype:"button",iconCls : "arrow_arrow_right_png", text : "", scope : this, handler : this.addAll
							},
							{xtype:"panel",height:70},
							{
								xtype:"button",iconCls : "arrow_arrow_left_png", text : "", scope : this, handler : this.removeAll
							}]
				    	},this.resultGrid]
				    }
				]
			 }),
		 buttons:[{text:"确定",handler:this.submit},{text:"取消",handler:function(){
			 InterceptorWindow.window.close();
		 }}]
		})
		if(initdata && initdata.length!=0){
			this.init(initdata);
		}
		this.window.show();
	 },
   submit:function(){
	   var c = InterceptorWindow.resultGrid;
	   var h = c.getStore();
	   var returnData=[];
       for (var b = 0; b < h.getCount(); b++) {
    	    var data= h.getAt(b).data;
            returnData.push({"name":data.interceptorName,"key":data.classPath,"type":"java"})         
        }
       InterceptorWindow.callback.call(this.scope,returnData);
       InterceptorWindow.window.close();
   },
   init:function(initdata){
	   
	   var returnData=[];
       for (var b = 0; b < initdata.length; b++) {
    	   var p = new JFUI.data.Record({  
    		   interceptorName:initdata[b].name,
    		   classPath:initdata[b].key,
 	         });
    	   this.resultGrid.stopEditing(); 
   		 var store=this.resultGrid.getStore();	            		 
   		 store.insert(store.getCount() , p);    
        }   
   },	
  clickGrid : function(grid,rowIndex){
	  var  returndata=[];
	  var data=grid.store.getAt(rowIndex).data;
	  returndata.push({"interceptorName":data.interceptorName,"classPath":data.classPath});
	  this.callback.call(returnData);
	  this.InterceptorWindow.close();
  },
  addAll :function(){
	  var g = this.interceptorGrid;
      var a = this.resultGrid;
      var h = a.getStore();
      var m = g.getSelectionModel().getSelections();
      for (var c = 0; c < m.length; c++)
      {
          var d = m[c].data.interceptorName;
          var k = m[c].data.classPath;
          var f = false;
          for (var b = 0; b < h.getCount(); b++) {
             //打算选择到右边的数据和右边的数据进行对比，如果存在就不添加进去了。比较的条件为相同数据类型下，比较ID（即两个条件）。
              if (h.getAt(b).data.interceptorName == d&&(h.getAt(b).data.classPath==k)) {
                  f = true;
                  break;
              }
          }
          if (!f) {
              var l = {
            		  interceptorName : d, classPath : k
              };
              var e = new h.recordType(l);
              a.stopEditing();
              h.add(e);
          }
      }
  },
  removeAll: function(){
	  var c = this.resultGrid;
      var d = c.getSelectionModel().getSelections();
      var a = c.getStore();
      for (var b = 0; b < d.length; b++) {
          c.stopEditing();
          a.remove(d[b]);
          if(this.removeDate){
           this.removeDate.call(this,d[b].data);
          }
      }
      c.getView().refresh();
  },
  search : function ()
  {   
  	var interceptorname = JFUI.getCmp('interceptorName').getValue();
      var b = this.interceptorGrid;
   
  	var store = b.getStore();
  	store.baseParams = {
  			interceptorName   : interceptorname,
  			interceptorType   :  this.type,
      };
      store.proxy.conn.url = "./api/rest/workflow/interceptor/search";
      store.reload();
  }
}