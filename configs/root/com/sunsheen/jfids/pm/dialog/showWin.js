/**
 * Created by zhou on 2016/4/26.
 */
var DIALOG={
		data:null,
		div:document.createElement("div"),
        show:function(data){
        	if(data.callback){//当回调函数存在时
        		 this.callback=data.callback;
        	}
        	
            this.data=data.data;//得到要传递的数据
            document.getElementsByTagName("body")[0].appendChild(this.html(data));
            document.getElementById("closeWin").onclick=this.closeWin//关闭窗口
            document.getElementById("test-win").style.display="block";
            document.getElementById("mask-win").style.display="block";
            this.drag("test-win")//
          
        },
        callback:function(){//关闭窗口的回调函数

        },
        closeWin:function(data){//        	
            //console.log(data)
            if(data.type=="click"){//屏蔽本身的click事件关闭窗口不传值
            	window.parent.DIALOG.callback()
            }else{
            	window.parent.DIALOG.callback(data);//给回调函数传参并执行  data为子页面传递过来的参数
                
            }
            window.parent.DIALOG.div.innerHTML='';//清空div
        },
        getParameter:function(){//传给子页面的参数
        	return window.parent.DIALOG.data;
        },
        trim:function(str){
            var reg=/\s+$|^\s+/g;
            return str?str.replace(reg,''):'';
        },
        html:function(data){//生成html
      
           this. div.innerHTML='<div class="mask-win" id="mask-win"></div>  <div class="window " id="test-win" style="width:'+data.width+'px;height:'+data.height+'px;margin:-'+data.height/2+'px 0px 0px -'+data.width/2+'px">'
                +'<div class="head-win"><span class="title-win">'+data.title+'</span><span class="close-win" id="closeWin"></span></div>'
                +'<div class="form-panel" style="width:'+(data.width-10)+'px;  height:'+(data.height-36)+'px;">'
                +'<iframe name="iframe-page" src="'+data.url+'" width="100%" height="100%"  frameborder="0" id="iframe-page"></iframe>'
                +'</div> </div>';

            return this.div;
        },
    drag:function(id){//拖拽
        var o=document.getElementById(id);
        var timer=null;
        o.onselectstart = function()
        {
            return(false);
        };
        o.onmousedown = function() {
            var  e =arguments[0]||window.event;
            var x=e.layerX||e.offsetX;
            var y=e.layerY||e.offsetY;

            x=x-document.body.scrollLeft;
            y=y-document.body.scrollTop;
            timer=setTimeout(function(){//增加定时器去除onmousedown跟onmousemove的影响
                document.onmousemove = function()
                {
                    var e=arguments[0]||window.event;
                    o.style.left=(e.clientX-x+o.offsetWidth/2)+"px";//去掉margin的影响
                    o.style.top=(e.clientY-y+o.offsetHeight/2)+"px";
                    o.style.cursor="pointer";
                };
            },80);
            document.onmouseup=function()
            {
                clearTimeout(timer);
                document.onmousemove=null;
            };
        };

    }
}
