/**
 * Created by zhou on 2016/4/22.
 */
var NODE={
	    showWin:function(title,data){
	    	//console.log(data)
	    	if(!window.pm_win_show_able){//只执行一次
	    		var div=document.createElement("div");
	    		div.id="node-win";
	    		div.className="window";
	    		div.innerHTML=this.html(title,data);
	    		document.getElementsByTagName("body")[0].appendChild(div);	
	    		
	    		window.pm_win_show_able=true;
	    	}else{
	    		document.getElementById("node-win").innerHTML=this.html(title,data);
	    	}
    		document.getElementById("closeNodeWin").onclick=this.closeWin;	   		
	    	document.getElementById("node-win").style.display="block";
    		var offset=document.getElementById("node-win").offsetHeight ;//获取高度
    		document.getElementById("node-win").style.marginTop="-"+offset/2+"px";//设置居中
    		
    		this.drag("head-win","node-win");//拖拽
	    },
	    
	    
	    closeWin:function(){//关闭窗口
	    	// document.onmousemove=null;//清楚onmousem
	    	document.getElementById("node-win").style.display="none";
	    	document.getElementById("node-win").style.left="50%";//关闭窗口后恢复初始值
	    	document.getElementById("node-win").style.top="50%";
	    },
	    html:function(title,data){//生成html
	    			var string='<div class="head-win" id="head-win"><span class="head-icon-win"></span><span class="title-win">'+title+'</span><span class="close-win" id="closeNodeWin"></span></div>'
	    				+'<form class="form-panel padding-bottom-win" style="width:370px;  ">'
	    				for(var i=0;i<data.length;i++){
	    					string+='<p class="form-panel-p"><label>'+data[i].name+'：</label><input readonly="readonly"  type="text" id="'+data[i].id+'" value="'+data[i].value+'"></p>'
	    				}	    				
	    				string+='</form>';
	    	return string;
	    },
	    drag:function(head,node){//拖拽
	    	 var o=document.getElementById(head);//表头
	    	 var n=document.getElementById(node);//整个窗口
	    	 var timer=null;
	    	    o.onselectstart = function()
	    	    {
	    	        return(false);
	    	    };

	    	    o.onmousedown = function() {
	    	    	
	    		
	    	    	var  e =arguments[0]||window.event;
	    	        var x=e.offsetX;
	    	        var y=e.offsetY;
	    	       // console.log("x "+x)
	    	        x=x-document.body.scrollLeft;
	    	        y=y-document.body.scrollTop;
	    	        timer=setTimeout(function(){//增加定时器去除onmousedown跟onmousemove的影响
	    	        	document.onmousemove = function()
		    	        {	//console.log("o "+o.offsetWidth/2)
	    	        		
		    	            var e=arguments[0]||window.event;	
		    	      //  console.log("e "+e.clientX)
		    	      //  console.log(parseInt(e.clientX)-parseInt(x)+o.offsetWidth/2)
		    	            console.log(e.clientX)
		    	            console.log(x)
		    	            console.log(n.offsetWidth/2)
		    	            n.style.left=(e.clientX-x+n.offsetWidth/2)+"px";//去掉margin的影响
		    	            n.style.top=(e.clientY-y+n.offsetHeight/2)+"px";
		    	            o.style.cursor="pointer";
		    	        };
	    	        },80);
	    	        	    	       
	    	    };
	    	    document.onmouseup=function()
    	        {
	    	    	 clearTimeout(timer);
    	            document.onmousemove=null;
    	        };
	    }
}