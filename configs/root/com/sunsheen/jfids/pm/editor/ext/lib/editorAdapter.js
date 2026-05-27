/**
 * 2016-03-01---huaicheng151201@163.com
 * 
 */

window.onload = function(){
	//***start---
	function svgBoxStyleAuto(){
		

		var width = document.documentElement.clientWidth,
		height = document.documentElement.clientHeight;
	
		HKPM.$bgDiv.css({"width":width+"px","height":height+"px"});//@SS new add
		HKPM.$bgDiv.children(".HKFlow_work").css({"width":(width-337)+"px","height":(height-53)+"px"});//@SS -78
		HKPM.$workTabs.css("top",(height-30)+"px");//@SS -55
		$(".HKFlow_tool_div").css("height",(height-30)+"px");//@SS -55
		$(".HKFlow_property").css("height",(height-parseInt($("#HKFlow_lib").css("height"))-56)+"px");//@SS
	}
	//初始化编辑器宽高样式大小
	svgBoxStyleAuto();	
	window.moveNodesLength=[];
	window.j = 0;
	
	//编辑器扩展功能
	(function(){	//以下变量、方法*保证只能在*本匿名函数(自调)中使用，避免了与其他window全局变量的冲突 
		
		//选择器优化
		var HKFlow = HKPM.$bgDiv,								//$("#HKFlow"),//限制以下选择器的最高查找范围draw_HKFlow
			checkAllParent = $("#checkAll",HKFlow).parent(),
			HKFlow_tool_a = $("a[type='selector']",HKPM.$tool),
			HKFlow_work = HKPM.$bgDiv.children(".HKFlow_work"), //$(".HKFlow_work",HKFlow),
			textarea = HKPM.$definitionTextArea,				//$("#processdefinitioninput",HKFlow_work),
			rs_ghost = HKPM.$ghost,								//$("#rs_ghost",HKFlow),
			rs_ghostNextTextarea = rs_ghost.next(),
			svgBox = HKPM.$workArea,							//$("#svgBox",HKFlow),
			
			HKFlow_line_oper = HKPM.$lineOper,
			
			lineText = $("#HKFlow>textarea"),							//连线名称编辑框
		
			HKFlow_item = null,
			draw_HKFlow = $("#draw_HKFlow",svgBox),
		
			//----提取画布初始宽高   
			svgBoxWid = getSvgBoxWinHei().svgBoxWid,
			svgBoxHei = getSvgBoxWinHei().svgBoxHei,
			
			//----变量初始化
			svgBoxChangeWid = svgBoxWid-54,svgBoxChangeHei = svgBoxHei-50,	//扩充画布的宽高临界值 
			i = 10,	//定义画布扩展(鼠标拖拽移动)宽高的步长(单位：px) 
			k = 0, 	//扩充画布时，自增滚动条left/top值得初始变量并赋初始值 
			isCopy = false, 	//判断是否能执行'复制节点到dom'功能的判断条件,初始为false(不允许 )
			x = 0,	//在获得焦点情况下粘贴的次数  (累加)  
			offset = 54,	//在获得焦点情况下，每粘贴一次新节点的偏移量 
			addId = null,type = null,left = null,top = null, //调用HKPM.addNode()方法时所需的id、type、left、top变量   
			nodeConfig = null, //要被复制节点的其它不相关配置信息
			moveNodesLength = window.moveNodesLength,//[],//保存每次框选移动的节点数，为撤销，返回提供数据参数
			j = window.j,//0,	//记录撤销次数(无论是框选下的撤销还是单个节点的撤销),赋初始值0
			activeNodesArr = [],//在多选情况下，记录被激活的节点
			nodeLine = {},//线复制来源信息，格式{***:***,***:***,.....}
			activegs = [],//框选下记录当前激活的所有线
			centerXY = {},//框选下记录当前激活的所有线离的坐标中心点的偏移量，格式{***:["*,*","*,*","*,*",...],......}
			copyObj = [],//节点批量复制形如：[{id:id,config:onfig,left:left,top:top,type:type},....],这里的left、top代表多节点下的中心偏移距离
			nowX=0,nowY=0;
		
		//编辑器宽高样式大小自适应监控函数
		$(window).resize(function(){
			svgBoxStyleAuto();
			HKPM.$workArea.css({'width':'100%'});
			HKPM.$workArea.css({'height':'100%'});
			svgBoxWid = getSvgBoxWinHei().svgBoxWid;
			svgBoxHei = getSvgBoxWinHei().svgBoxHei;		
			//----变量初始化
			svgBoxChangeWid = svgBoxWid-54,svgBoxChangeHei = svgBoxHei-50;	//扩充画布的宽高临界值 
		});
		svgBox.attr("tabindex","0");
		
		if(!$("#selBox",svgBox)[0]) svgBox.append("<div id='selBox' style='position:absolute;left:0px;top:0px;width:0px;height:0px;border:1px #666 dashed;background:transparent;display: none;'>&nbsp;</div>");
		var selBox = $("#selBox",svgBox);
		
		//*画布自适应已保存的作业流程图宽高判断执行块*/
		//如果新打开的画布中存在作业流程节点  ，自动扩充画布	 
		autoResetSvgBox();
		
		//*遍历节点，自动扩充画布*/
		function autoResetSvgBox(){
			var HKFlow_item = $(".HKFlow_item",svgBox),
				circles = $("circle",draw_HKFlow);
			//初始化自定义变量 用于存储节点中最大的left、top值 
			strWidth = 0,strHeight = 0;	
			
			for(var m = 0,nowLeft = null,nowTop = null,len = HKFlow_item.size(); m <len  ; m++){	
				//提取当前节点left、top值 
				
				nowLeft = parseInt(getStyles(HKFlow_item[m]).left)+10;
				nowTop = parseInt(getStyles(HKFlow_item[m]).top)+30;
				//逻辑判断  true则赋值操作  
				nowLeft > svgBoxWid && nowLeft > strWidth && (strWidth = nowLeft);	
				nowTop > svgBoxHei && nowTop > strHeight && (strHeight = nowTop);	
			}
			for(var i = 0,nowLeft = null,nowTop = null,size = circles.size(); i <size  ; i++ ){
				//提取当前折点left、top值 
				nowLeft = parseInt(circles[i].getAttribute("cx"))+10;
				nowTop = parseInt(circles[i].getAttribute("cy"))+30;
				//逻辑判断  true则赋值操作  
				nowLeft > svgBoxWid && nowLeft > strWidth && (strWidth = nowLeft);	
				nowTop > svgBoxHei && nowTop > strHeight && (strHeight = nowTop);	
			}
			//判断     true则重新设置画布宽高 足以显示完节点范围 
			
			strWidth > svgBoxWid && svgBox.css({'width':(strWidth+100)});

			strHeight > svgBoxHei && svgBox.css({'height':(strHeight+100)});
			
		}
		
		
		//*提取画布宽高功能函数*/
		//提取画布宽高方法 
		function getSvgBoxWinHei(){
			return {svgBoxWid:parseInt(svgBox.css("width")) , svgBoxHei:parseInt(svgBox.css("height")) }
		}
		
		
		
		//*重置计算、扩展画布宽高功能函数*/
		//重新定义画布宽高方法   
		function restSvgBixSize(left,top){

			if( left == undefined ){		
				//---获取目标元素top、left值 
				left = parseInt(rs_ghost.css("left"));
				top = parseInt(rs_ghost.css("top"));
			}else{
				i = 54;//若是节点复制时步长值赋新值  
			}
			
			if(left >= svgBoxChangeWid) { 
				svgBox.css({'width':(getSvgBoxWinHei().svgBoxWid += i)});
				HKFlow_work.scrollLeft(k += (i+20));
				
			}
			
			if(top >= svgBoxChangeHei){
				svgBox.css({'height':(getSvgBoxWinHei().svgBoxHei += i)});
				HKFlow_work.scrollTop(k += (i+20));
			}
			
		}
			
			
		//*粘贴(Ctrl+V)功能函数*/
		
		function ctrl_V(item_focus,is_item_focus,k,copyFrom){
			
			var HKFlow_item = $(".HKFlow_item",svgBox),
				max = HKFlow_item.size();	//获取当前共有多少个作业节点，作为新节点的编号数字值
			
			addId = "HKFlow_cnode_"+max;	//新节点ID  
			
			//获取要复制的节点的left、top值
			var returnLeftTop = null;
			if(is_item_focus){
				
				var item_focus_left = parseInt(item_focus.css("left")),
					item_focus_top = parseInt(item_focus.css("top"));
				//保证复制粘贴的新节点不会超出画布顶端 
				item_focus_top < 54 && (item_focus_top = 50);
				//粘贴新增新节点的left、top计算规则 
				left = item_focus_left+88+(x*offset);
				top = item_focus_top-37;
				
				returnLeftTop = function(){
					return {left:0,top:0};
				}
				
			}else{
				
				//动态获取鼠标所在位置 作为left、top值		
				svgBox.keyup(function(e){	
					
					var resultObj = noFocusmousePosition(e);
					left = resultObj.left;
					top = resultObj.top;
					
				})
				
				returnLeftTop = function(){
					return {left:copyObj[k].left,top:copyObj[k].top};
				}
				
			}
			
			HKPM.addNode(addId,{name: "cnode_"+max, left: left + returnLeftTop().left-28 , top: top + returnLeftTop().top-13 , type: type ,config: nodeConfig});//调用新增节点方法，传递相关参数配置	
			
			HKPM.$nodeData[addId].copyFrom = copyFrom;//此信息是连线复制时的唯一标识依据
			
			nodeLine[copyFrom] = addId;
			
			returnLeftTop = null;
			
			//调用画布重新宽高设置方法函数 
			restSvgBixSize(left-parseInt(svgBox.attr("data_scorllLeft"))+20,top-parseInt(svgBox.attr("data_scorllTop"))+20);
			
			moveNodesLength.push([addId]);
			j = moveNodesLength.length;
			
		}
		
		//*获取鼠标相对于画布的x(left)、y(top)坐标功能函数*/
		function noFocusmousePosition(e){
			
			var leftChazhi = svgBox.attr("data_scorllLeft"),
				topChazhi = svgBox.attr("data_scorllTop");
			
			$(function(){
				HKFlow_work.scroll(function(){
					
					svgBox.attr({data_scorllLeft:this.scrollLeft,data_scorllTop:this.scrollTop});
					
				})
			})
			
			left = mousePosition(e).x-38+parseInt(leftChazhi);
			left < 0 && (left = 0);
			
			top = mousePosition(e).y-26+parseInt(topChazhi);			
			top < 0 && (top = 0);
			
			return {"left":left,"top":top};
			
		}
		
		
		//*兼容各种浏览器，提取元素样式（兼容各种浏览器*/
		//提取指定元素的所有css样式
		function getStyles(obj){
			return (window.getComputedStyle(obj, null) || obj.currentStyle);
		}
		

		
		//*兼容各种浏览器、获取事件对象、keycode号*/
		
		function getEvCode(e){
			var e = window.event || e,
				code = e.keyCode || e.which,
				target = e.Element || e.target,
				isCtrl = e.ctrlKey || code === 91; //	true/false
			return {e: e,code: code,target: target,isCtrl: isCtrl};
		}
		
		
		
		//*文本复制到系统粘贴板--兼容各种浏览器*/
		
		function copyText(){ 
			
			try{
				
				if(typeof(ROOTPATH) != 'undefined' ){
					ZeroClipboard.setMoviePath("http://"+ROOTPATH+'/com/sunsheen/jfids/pm/js/lib/ZeroClipboard.swf'); //设置所需要的swf文件路径 //@SS 
				}else{
					ZeroClipboard.setMoviePath('js/lib/ZeroClipboard.swf'); //设置所需要的swf文件路径 
				}
				
				var clip = new ZeroClipboard.Client(); // 新建一个对象
				clip.reposition();	//自动调整位置适合绑定的目标元素宽高大小
				//clip.setHandCursor( true );  //设置鼠标为小手形状

				clip.addEventListener( "mouseover", function() {
					checkAllParent.addClass("hover");
				})
				
				clip.addEventListener( "mouseout", function() {
					checkAllParent.removeClass("hover");
				})
				
				clip.addEventListener( "mouseUp", function() {
					textarea.css({"background":"#B1D7FE","color":"#333"});
					clip.setText("");	//清空粘贴板内容
					var txt = textarea.val();
					clip.setText(txt); // 设置要复制的文本。
				});
				
				// 注册一个 button，参数为 id。点击这个 button 就会复制。
				//这个 button 不一定要求是一个 input 按钮，也可以是其他 DOM 元素。
				clip.glue("checkAll"); // 和上一句位置不可调换

				clip.addEventListener( "complete", function(client) {
					clip.hide();
				});
				
			}catch(err){
				
				console.log("复制异常！"+err);
				
			}
			
//----------以下只兼容IE、火狐浏览器，暂时不用！--------------//
//			
//			 if (window.clipboardData) {
//			        window.clipboardData.clearData();
//			        window.clipboardData.setData("Text", txt);
//			        alert("已经成功复制到剪帖板上！");
//			    } else if (navigator.userAgent.indexOf("Opera") != -1) {
//			        window.location = txt;
//			    } else if (window.netscape) {
//			        try {
//			            netscape.security.PrivilegeManager.enablePrivilege("UniversalXPConnect");
//			        } catch (e) {
//			            alert("被浏览器拒绝！\n请在浏览器地址栏输入'about:config'并回车\n然后将'signed.applets.codebase_principal_support'设置为'true'");
//			        }
//			        var clip = Components.classes['@mozilla.org/widget/clipboard;1'].createInstance(Components.interfaces.nsIClipboard);
//			        if (!clip) return;
//			        var trans = Components.classes['@mozilla.org/widget/transferable;1'].createInstance(Components.interfaces.nsITransferable);
//			        if (!trans) return;
//			        trans.addDataFlavor('text/unicode');
//			        var str = new Object();
//			        var len = new Object();
//			        var str = Components.classes["@mozilla.org/supports-string;1"].createInstance(Components.interfaces.nsISupportsString);
//			        var copytext = txt;
//			        str.data = copytext;
//			        trans.setTransferData("text/unicode", str, copytext.length * 2);
//			        var clipid = Components.interfaces.nsIClipboard;
//			        if (!clip) return false;
//			        clip.setData(trans, null, clipid.kGlobalClipboard);
//			        alert("已经成功复制到剪帖板上！");
//			    }
			
			
		}; 
		
		//*跟随鼠标模拟操作系统的框选层*/
		function resetSelBox(x,y,w,h){
			
			var origin = 0;//默认向右下角延伸,lightBottom:0,rightTop:1,leftBottom:2,leftTop:3
			
			if(w > 0){
				h < 0 && (origin = 1);
			}else{
				if(h > 0) origin = 2; 
				else origin = 3; 
			}
			
			switch(origin){     
				case 0 :      
					selBox.css({display:"block",left:x,top:y,width:w-2,height:h-3});
					break;
				case 1 : 
					selBox.css({display:"block",left:x-2,top:y+h,width:w,height:-h});
					break;
				case 2 : 
					selBox.css({display:"block",left:x+w+4,top:y-2,width:-w,height:h});
					break;
				default : 
					selBox.css({display:"block",left:x+w+4,top:y+h+4,width:-w,height:-h});
					break;
			}
			
		}
		
		//*激活在框选范围内的节点*/
		
		function activeNodes(x,y,xLength,yLength){
			
			x = parseInt(x);
			y = parseInt(y);
			xLength = parseInt(xLength);
			yLength = parseInt(yLength);
			
			var activeX = false,activeY = false ,HKFlow_item = $(".HKFlow_item",svgBox),canPush = true,id = null,nowItemInfo = null;
			
			if(HKFlow_item[0]){
				
				for(var i = 0,left,top,len = HKFlow_item.size(); i<len;i++){
					
					nowItemInfo = getStyles(HKFlow_item[i]);
					left = parseInt(nowItemInfo.left);
					top = parseInt(nowItemInfo.top);
					
					if(left >= x && left <= (x + xLength) && top >= y && top <= (y + yLength)){
						
						HKFlow_item.eq(i).addClass("item_focus");
						canPush = true,id = HKFlow_item.eq(i).attr("id");
						
						for(var n in activeNodesArr){
							
							activeNodesArr[n] === id && (canPush = false);
							
						}
						
						canPush && activeNodesArr.push(id);
						
					}	
					
				}

				activeNodesArr.length > 1 && selMoveNodes();
			}			
		}
		
		//激活在框选范围内的连线
		function activeLine(x,y,xLength,yLength){
			x+=50,y+=50,xLength-=100,yLength-=100;//保证要框选到线上的两个作业节点，才能激活这条线！
			var gs = $("g",draw_HKFlow);
			activegs = [];
			for(var i = 0,len = gs.size();i<len;i++){
				if(gs.eq(i).attr("from").split(",")[0]>x && gs.eq(i).attr("from").split(",")[1]>y && gs.eq(i).attr("to").split(",")[0]<(x+xLength) && gs.eq(i).attr("to").split(",")[1]<(y+yLength)){
					activegs.push(gs.eq(i));
					gs.eq(i).children().eq(1).attr({"stroke":"rgb(255, 51, 0)","marker-end":"url(#arrow2)"});
				}
			}
		} 
		
		
		//*-激活在框选范围内的线转折点*/
		function activeCircle(x,y,xLength,yLength){
			xLength = x + xLength, 
			yLength = y + yLength;
			//console.log(x,y,xLength,yLength);
			var circles = $("circle",draw_HKFlow);
			//console.log(circles);
			for(var i = 0,len = circles.size(); i <len ; i++){
				
				var nowCircle = circles.eq(i),
					circleX = Number(nowCircle.attr("cx")),
					circleY = Number(nowCircle.attr("cy"));
				
				circleX > x && circleX < xLength && circleY > y && circleY < yLength && (nowCircle[0].setAttribute("class","show"));
				
			}
		}
		
		
		
		//*节点框选后的移动功能函数*//
		
		function selMoveNodes(){
			
			var item_focus = $(".item_focus",svgBox),startLeft,startTop,endLeft,endTop,n=0,focus;
						
			item_focus.off("mousedown").on({
				mousedown : function(){
					
//					for(var n in activeNodesArr){
//						$("#"+activeNodesArr[n],svgBox).hasClass("item_focus") || $("#"+activeNodesArr[n],svgBox).addClass("item_focus")
//					}
//					item_focus = $(".item_focus",svgBox);
					
					startLeft = 0 ,startTop = 0 ,endLeft = 0 ,endTop = 0,n = 0;
					
					startLeft = parseInt(getStyles(this).left);
					startTop = parseInt(getStyles(this).top);
					focus = $(this);

				}
				
			});
			
			rs_ghost.mouseup(function(){
				
					if(n > 0)  return; //避免出现自动再循环  
					
					item_focus = $(".item_focus",svgBox);
					var circles = $("circle.show",draw_HKFlow);
					
					endLeft = parseInt(rs_ghost.css("left")) + HKFlow_work.scrollLeft(),
					endTop = parseInt(rs_ghost.css("top")) + HKFlow_work.scrollTop();

					var distanceLeft = endLeft - startLeft,
						distanceTop = endTop - startTop,
						maxLeft = 0,maxTop = 0,
					
						date = [];//用于存储要传送给节点移动的数据,格式： [{id:***,left:***,top:***},{...},{...},.....] .
					
					if(distanceLeft && distanceTop){
						for(var i = 0,id,left,top,len = item_focus.size(); i<len;i++){
							
							id = item_focus[i].getAttribute("id"),
							left = parseInt(getStyles(item_focus[i]).left) + distanceLeft-35,
							top = parseInt(getStyles(item_focus[i]).top) + distanceTop-24;

							left > maxLeft && (maxLeft = left);
							top > maxTop && (maxTop = top);

							if(left<0 || top<0){
								
								HKPM.moveNode(focus.attr("id"),startLeft,startTop);
								
								//alert("节点不能超出左、上边界！");
								return;
							}
							date.push({id:id,left:left,top:top});
						}
						
						//折点移动
						//console.log(circles,distanceLeft);
//						if(circles.size()){
//							for(var m = 0 , nowcx , nowcy; m < circles.size() ; m++){
//								nowcx = Number(circles.eq(m).attr("cx"));
//								nowcy = Number(circles.eq(m).attr("cy"));
//								circles.eq(m).attr("cx",nowcx+distanceLeft);
//							}
//						}

						for(var i = 0,arr=[],len = date.length; i < len ; HKPM.moveNode(date[i].id,date[i].left,date[i].top),arr.push(date[i].id),i++);
						//isMoveAll = true,
						moveNodesLength.push(arr),
						j = moveNodesLength.length;
						
						//移动后扩充画布
						(maxLeft+100) > getSvgBoxWinHei().svgBoxWid && svgBox.css({width:maxLeft+100});
						(maxTop+100) > getSvgBoxWinHei().svgBoxHei && svgBox.css({height:maxTop+100});
					}
					n++;	
					//autoResetSvgBox(); //原来的函数中设置有滚动条自动跟随，但是在节点框选移动时位置会出错
					
			});
			
		}
		
		
		//*启动直线连接功能*/
		function startSL(target,id,points){
			//console.log(target,id,points);
			var oldpath = target.parentNode.childNodes[1];
			
			
			if(oldpath.nodeName.toUpperCase()!="PATH"){
			//if($("#"+id).clildren()[1].nodeName.toUpperCase()!="PATH"){
				
				var path=document.createElementNS("http://www.w3.org/2000/svg","path");
				path.setAttribute("d","M "+points[0].replace(","," ")+" L "+points[1].replace(","," "));
				path.setAttribute("stroke-width",1.4);
				path.setAttribute("stroke-linecap","round");
				path.setAttribute("fill","none");
				path.setAttribute("stroke","#5068AE");
				path.setAttribute("marker-end","url(#arrow1)");
				
				//配置线条信息
				HKPM.$lineData[id].type = "sl";
				HKPM.$lineData[id].points = [];
				var x = Math.min(HKPM.$nodeData[HKPM.$lineData[id].from].left,HKPM.$nodeData[HKPM.$lineData[id].to].left)+(Math.abs(HKPM.$nodeData[HKPM.$lineData[id].from].left-HKPM.$nodeData[HKPM.$lineData[id].to].left)/2)+30;
				var y = Math.min(HKPM.$nodeData[HKPM.$lineData[id].from].top,HKPM.$nodeData[HKPM.$lineData[id].to].top)+(Math.abs(HKPM.$nodeData[HKPM.$lineData[id].from].top-HKPM.$nodeData[HKPM.$lineData[id].to].top)/2)+16;
				HKPM.$lineData[id].lp = x+","+y;
				
				//text
				target.parentNode.childNodes[2].setAttribute("x",x);
				target.parentNode.childNodes[2].setAttribute("y",y);
				//目标dom替换
				target.parentNode.replaceChild(path,target.parentNode.childNodes[1]);
				//移除circle
				$("#"+id+">circle").remove();
			}
		
		}
		
		
		//*启动折线连接功能*/
		
		function startCP(start,end,target,e,id){
			
			//console.log(start,end,target,e,id);
			
			var parentNode = target.parentNode;
				
			if(parentNode){
				var	polyline = document.createElementNS("http://www.w3.org/2000/svg","polyline"),
					points = start[0]+","+start[1]+" "+end[0]+","+end[1];
				
				polyline.setAttribute("id",id);
				polyline.setAttribute("points",points);
				polyline.setAttribute("stroke","#5068ae");
				polyline.setAttribute("stroke-width","1.4");
				polyline.setAttribute("marker-end","url(#arrow1)");
				polyline.style.fill = "none";
				
				parentNode.replaceChild(polyline,parentNode.childNodes[1]);
				
				return polyline;
			}
		}
		
		//改变折线轨迹
		function changePath(target,e,points,n){
			
			//调用增加折点函数
			addCycle(target,e,points,n);
			
//			if(n || n === 0){
//				//斜率相等时，移除此折点，退出函数
//				if(isMoveCycle(points,n,e)){
//					//移除折点函数
//					removeCycle(target,n);
//					//移除折点上的小圆圈函数
//					removeCircle(target.parentNode.getAttribute("id"),n);
//				} 
//			}	
		}
		
		//专门计算传入两对坐标值的斜率
		function returnSlope(x1,y1,x2,y2){
			return Number(((y2 - y1)/(x2 - x1)).toString().substring(0,5));
		}
		
		//判断抛出是否取消该折点
		function isMoveCycle(points,n,e){
				//参数说明：points并不包含将要可能被添加的折点坐标。datatype：string
				var slope0 = 0 ,slope1 = 1,
					
					x = noFocusmousePosition(e).left,y=noFocusmousePosition(e).top,
				
					newPoints = points.split(" "),
					//1、-------------------相邻的一组
					//相邻上一个折点坐标  
					mousePosiionLeftX = newPoints[n].split(",")[0],
					mousePosiionLeftY = newPoints[n].split(",")[1],
					//相邻下一个折点坐标
					mousePosiionRightX = newPoints[n+1].split(",")[0],
					mousePosiionRightY = newPoints[n+1].split(",")[1];

				//求出与相邻坐标组成的两段斜率值
				slope0 = returnSlope(x,y,mousePosiionLeftX,mousePosiionLeftY),
				slope1 = returnSlope(x,y,mousePosiionRightX,mousePosiionRightY);
				
				if((slope0 - slope1) > -0.3 && (slope0 - slope1) < 0.3){
					return true;
				}else{
					return false;
				}

		}
		
		//判断抛出相邻两折点是否该取消
		function isMoveAdjacent(points,n,e){
			//----参数说明：points并不包含刚被添加的折点坐标。datatype：string
//			console.log("检测开始",points,n);
			var calln = [],//返回需要侧晓得第几个折点
				
				slope0 = 0 ,slope1 = 1,//某个折点左右两端斜率初始值
				x1 = null, y1 = null,
				x2 = null, y2 = null,
				
				x = noFocusmousePosition(e).left,y=noFocusmousePosition(e).top,
			
				newPoints = points.split(" ");
			
			//如果折点超过（不包括将要添加的折点）3个，则在相邻的基础上再往下扩展，检测相邻两组的斜率情况
			if(newPoints.length>3){
				//2、***特别的，n为0时，只扩展相邻下一组取1,2，再加上坐标值对 ，中心点为第1个折点
				if(n === 0){
					x1 = newPoints[1].split(",")[0];
					y1 = newPoints[1].split(",")[1];
					x2 = newPoints[2].split(",")[0];
					y2 = newPoints[2].split(",")[1];
					
					slope0 = returnSlope(x1,y1,x2,y2);
					slope1 = returnSlope(x1,y1,x,y);
					
					if((slope0 - slope1) > -0.3 && (slope0 - slope1) < 0.3){
						calln.push(1);
					}
				}
				//3、***特别的，n为(newPoints.length-2)时,只扩展相邻上一组取最后两个点，再加上坐标值对 ，倒数第2个点
				else if( n === (newPoints.length-2)){
					x1 = newPoints[n].split(",")[0];
					y1 = newPoints[n].split(",")[1];
					x2 = newPoints[n-1].split(",")[0];
					y2 = newPoints[n-1].split(",")[1];
					
					slope0 = returnSlope(x1,y1,x2,y2);
					slope1 = returnSlope(x1,y1,x,y);
					
					if((slope0 - slope1) > -0.3 && (slope0 - slope1) < 0.3){
						calln.push(n);
					}
				}
				//4、***一般的，相邻上一组、下一组都要扩展
				else{
				  //----相邻上一组
					//相邻上个折点坐标
					//相邻上上个折点坐标
					x1 = newPoints[n].split(",")[0];
					y1 = newPoints[n].split(",")[1];
					x2 = newPoints[n-1].split(",")[0];
					y2 = newPoints[n-1].split(",")[1];
					
					slope0 = returnSlope(x1,y1,x2,y2);
					slope1 = returnSlope(x1,y1,x,y);
					
					if((slope0 - slope1) > -0.3 && (slope0 - slope1) < 0.3){
						calln.push(n);
					}
				  //----相邻下一组
					//相邻下个折点坐标
					//相邻下下个折点坐标
					x1 = newPoints[n+1].split(",")[0];
					y1 = newPoints[n+1].split(",")[1];
					x2 = newPoints[n+2].split(",")[0];
					y2 = newPoints[n+2].split(",")[1];
					
					slope0 = returnSlope(x1,y1,x2,y2);
					slope1 = returnSlope(x1,y1,x,y);
					
					if((slope0 - slope1) > -0.3 && (slope0 - slope1) < 0.3){
						calln.push(n+2);
					}
				}
				
				//抛出需要移除的这个点下标组成的一维数组，下标从0开始
				return calln;
			}
		}
		
		//添加折线上的折点小圆圈
		function addCircle(x,y,id){
			var circles = $("#"+id+">circle",draw_HKFlow);	
			//判断是否已存在该点
//			for(var i = 0 ; i < circles.size() ; i++){
//				if(circles.eq(i).attr("cx") == x){
//					if(circles.eq(i).attr("cy") == y) return;
//				}
//			}
			var points = $("#"+id+" polyline").attr("points").split(" ");
			var oFragment = document.createDocumentFragment();
		
			for(var i = 0,len = points.length;i<len;i++){
				if(i === 0 || i === points.length-1) continue;
				 var circle = document.createElementNS("http://www.w3.org/2000/svg","circle");
				 circle.setAttribute("cx",points[i].split(",")[0]);
				 circle.setAttribute("cy",points[i].split(",")[1]);
				 circle.setAttribute("r",3);
				 circle.setAttribute("stroke","blank");
				 circle.style.fill = "#15428B";
				 oFragment.appendChild(circle);
			}
			
			circles.remove();
			
			$("#"+id,draw_HKFlow).append(oFragment);
			
			$("circle",draw_HKFlow).off("mouseover").off("mouseout").on({
				
				mouseover : function(){
					$(this)[0].setAttribute("class","show");
				},
				mouseout : function(){
					$(this)[0].setAttribute("class","");
				}
				
			})
			
		}
		
		//移除折线上的折点小圆圈
		function removeCircle(id,n){
			$("#"+id+" circle").eq(n+1).remove();
		}
		
		//返回应该插入坐标points的位置i(在位置i之后插入该坐标值对)
		function regPoints(x,y,cycleArr){
			
			cycleArr = cycleArr.split(" ");
			
			for( var i = 0 ,len = cycleArr.length-1; i<len ; i++){
				
				var startX = cycleArr[i].split(",")[0],
					startY = cycleArr[i].split(",")[1],
					endX = cycleArr[i+1].split(",")[0],
					endY = cycleArr[i+1].split(",")[1];

				//如果points中，存在这个坐标值，则退出函数
				if(parseInt(x*(endY-startY)/(endX-startX) + (startY-(startX*(endY-startY)/(endX-startX)))) >= y-25 && parseInt(x*(endY-startY)/(endX-startX) + (startY-(startX*(endY-startY)/(endX-startX)))) <= y+25){//有可能是取整的原因，扩大范围，前后包含了5个像素
					
					return i;
					
				}				
			}
			
		}
		
		
		//判断抛出折点圆圈在mousedown时所在坐标顺序
		function regCircle(x,y,cycleArr){
			
			cycleArr = cycleArr.split(" ");
			
			//console.log(cycleArr);
			
			for( var i = 0 ,len = cycleArr.length-1; i<len ; i++){
				
				if( i === 0 ) continue;
				
				var startX = cycleArr[i].split(",")[0],
					startY = cycleArr[i].split(",")[1];
				
				if( (startX <= x+20 && startX >= x-20) && (startY <= y+20 && startY >= y-20) ){ return i; }
							
			}
		}
		
		//添加折线上的折点
		function addCycle(target,e,points,n){
			
				//console.log(points);
				//*****参数n为折线特有参数，要临时加参数请加在n之前
			
				var cycleArr = points.split(" ");
				
				var x = noFocusmousePosition(e).left,y=noFocusmousePosition(e).top;
				
				if(n || n === 0 ){
					
					var newarr = [];
					for(var i = cycleArr.length ; i > n ; i-- ){
						cycleArr[i] = cycleArr[i-1];
					}
					
					cycleArr[n+1] = x+","+y;
					
					target.setAttribute("points",cycleArr.join(" "));
	
				}else{
					
					cycleArr.length > 2 && cycleArr.splice(1,1);//临时去掉正在move时刚填上去的第二个坐标点
					
					cycleArr[2] = cycleArr[1];
					cycleArr[1] = x+","+y;
					
					target.setAttribute("points",cycleArr.join(" "));
					
				}
				
				target.nextElementSibling.setAttribute("x",x);
				target.nextElementSibling.setAttribute("y",y+18);
				
				
		}
		
		//移除折点函数功能
		function removeCycle(target,n){
			
			var Points = target.getAttribute("points").split(" ");
			
			//移除折点功能块
			Points.splice(n+1,1);
			
			target.setAttribute("points",Points.join(" "));
			
			//检测坐标组，只有两组时立即更换为直线连接
//			Points = target.getAttribute("points").split(" ");
//			if(Points.length === 2){
//				//console.log("可以启动直线功能.");
//			}
			
		}
		
		//计算是否重置连线的起始点、终点坐标
		function restStarEndPoint(polyline,x,y,n){//参数说明：x、y：当前鼠标坐标，n：当前激活折点的索引（从0开始）
			
			var w = 60 , h = 48, //图标宽高
				Points = polyline.getAttribute("points").split(" "),//获取连线坐标，初始化为数组
				x0,y0, //起始点坐标
				x1,x1, //终点坐标
				linId = polyline.id.split("_").slice(0,3).join("_");
			
			//获取连线起点、终点坐标
			var nodeFromPoin = [Number(HKPM.$nodeData[HKPM.$lineData[linId].from].left),Number(HKPM.$nodeData[HKPM.$lineData[linId].from].top)],
				nodeToPoin = [Number(HKPM.$nodeData[HKPM.$lineData[linId].to].left),Number(HKPM.$nodeData[HKPM.$lineData[linId].to].top)];
			
			//判断是否重置起始点
			if(n == Points.length-2 || n == 1){
				//起始点
				if(x < nodeFromPoin[0]){
					x0 = nodeFromPoin[0]+6;
					y0 = nodeFromPoin[1]+h/2;
				}else if(x > nodeFromPoin[0]+w){
					x0 = nodeFromPoin[0]+w-6;
					y0 = nodeFromPoin[1]+h/2;
				}else{
					x0 = nodeFromPoin[0]+w/2;
					y0 = y>nodeFromPoin[1] ? nodeFromPoin[1]+h : nodeFromPoin[1];
				}
				//终点
				if(x < nodeToPoin[0]){
					x1 = nodeToPoin[0]+6;
					y1 = nodeToPoin[1]+h/2;
				}else if(x > nodeToPoin[0]+w){
					x1 = nodeToPoin[0]+w-6;
					y1 = nodeToPoin[1]+h/2;
				}else{
					x1 = nodeToPoin[0]+w/2;
					y1 = y>nodeToPoin[1] ? nodeToPoin[1]+h : nodeToPoin[1];
				}
				
				Points[0] = x0+","+y0;
				Points[Points.length-1] = x1+","+y1;
				
				polyline.setAttribute("points",Points.join(" "));
			}
		}
		
		//框选各种类型的具体实现函数
		var nodesSelectRealize = {
				
				"PATH" : function(e,target,isActiveNodes){
					//获取直线path起点，终点坐标
					var ordinates_id = (target.parentNode.getAttribute("id")),
						oldTarget = target,
						cp_id = ordinates_id+"_cp";
						ordinates_start_end = target.getAttribute("d").split(" "), //对象写法，预防IE8之前getAttribute()出现错误的bug					
						ordinates_start = [ordinates_start_end[1],ordinates_start_end[2]],
						ordinates_end = [ordinates_start_end[ordinates_start_end.length-2],ordinates_start_end[ordinates_start_end.length-1]];
					
					var polyline = null;
				
					draw_HKFlow.on({

						mousemove : function(e){

								if(!polyline){
									
									polyline = startCP(ordinates_start,ordinates_end,target,e,cp_id);
									
								}else{ 
									
									changePath(polyline,e,polyline.getAttribute("points"));
									
								}
								
						},
						mouseup : function(e){
							
							draw_HKFlow.off("mousemove");

							if(getEvCode(e).target.nodeName.toUpperCase() === "SVG" && polyline){
							
								
								var points = polyline.getAttribute("points"),
									x = noFocusmousePosition(e).left,
									y = noFocusmousePosition(e).top;
								
								polyline.parentNode.childNodes[3] || addCircle(x,y,ordinates_id);
								
								//配置连线信息（type,points）
								HKPM.$lineData[ordinates_id].type = "cp",
								HKPM.$lineData[ordinates_id].points = points.split(" ");
								HKPM.$lineData[ordinates_id].lp = points.split(" ")[1].split(",")[0]+","+(Number(points.split(" ")[1].split(",")[1])+18);
								//压入操作记录站
								//console.log(HKPM.$undoStack);
								var push= true;
								for(var i in HKPM.$undoStack){
									if(HKPM.$undoStack[i][0] === "toSL"){
										push = false;
										break;
									}
								}
								push && HKPM.pushOper("toSL",[ordinates_id,[points.split(" ")[0],points.split(" ")[2]],points.split(" ")]);//target,id,points,cpPoints
								
								//计算是否重置连线的起始点、终点坐标
								restStarEndPoint(polyline,x,y,1);
								
							}
													
						}
					})
				},
				"POLYLINE" : function(e,target,isActiveNodes){
					//取消所有锚点激活的激活状态
					$("circle",draw_HKFlow).attr("class","");
					
					var ordinates_id = (target.parentNode.getAttribute("id")),
						points = target.getAttribute("points"),
						x = noFocusmousePosition(e).left,
						y = noFocusmousePosition(e).top,
						n = null;
				
					//判断应该插入到point属性坐标组的第几组(参数n)之后
					var cycleArr = points;
					
					n = regPoints(x,y,cycleArr);
					
					draw_HKFlow.on({
						
						mousemove : function(e){
							
							e.isImmediatePropagationStopped();
							
							(n || n===0) && (getEvCode(e).target.nodeName.toUpperCase() === "SVG" ) && changePath(target,e,points,n);
							
						},
						
						mouseup : function(e){
							
							e.isImmediatePropagationStopped();
							
							draw_HKFlow.off("mousemove");
							
							if( n && (getEvCode(e).target.nodeName.toUpperCase() === "SVG" || getEvCode(e).target.nodeName.toUpperCase() ==="POLYLINE")){
								
								if(!isMoveCycle(points,n,e)){//判断是否在斜率允许范围之外
									
									//检查相邻的其它折点斜率情况，如果在禁区内，则移除相关折点
									var delCarr = isMoveAdjacent(points,n,e);
									if(delCarr && delCarr.length>0){
//										console.log(delCarr)
										var newPoints=target.getAttribute("points").split(" ");
										for(var i=0,len = delCarr.length;i<len;i++){
											i === 1 && (delCarr[i] -= 1);
											newPoints.splice(delCarr[i],1);
											removeCircle(ordinates_id,delCarr[i]-2);
										}
										
										//先移除掉相关折点
										target.setAttribute("points",newPoints.join(" "));
										
									}
									//检查end
									
									var x = noFocusmousePosition(e).left,
										y = noFocusmousePosition(e).top;
									
									//调用增加锚点方法
									addCircle(x,y,ordinates_id);
									k = 0;
									
									//配置连线信息（points）
									HKPM.$lineData[ordinates_id].points = target.getAttribute("points").split(" ");
									HKPM.$lineData[ordinates_id].lp = HKPM.$lineData[ordinates_id].points[1].split(",")[0]+","+(Number(HKPM.$lineData[ordinates_id].points[1].split(",")[1])+18);
									HKPM.pushOper("delCP",[ordinates_id,x,y,n]);
									
								}else{
									//target.setAttrbute && target.setAttrbute("points",points);
									$("#"+ordinates_id+" polyline").attr("points",points);
									//线名称回到第一个节点处
									$("#"+ordinates_id+" text").attr("x",points.split(" ")[1].split(",")[0]).attr("y",Number(points.split(" ")[1].split(",")[1])+18);
								}
							}
						}	
					})
				},
				"CIRCLE" : function(e,target,isActiveNodes){
					var x = target.getAttribute("cx"), y = target.getAttribute("cy"), //x = noFocusmousePosition(e).left,y=noFocusmousePosition(e).top,
					ordinates_id = (target.parentNode.getAttribute("id")),
					polyline = target.parentNode.childNodes[1],
					points = polyline.getAttribute("points") ||  polyline.points,
				
					n = regCircle(x,y,points),

					newPoints = points.split(" "), goPoints, 
				
					hasShowAttrCircle = $("circle.show",draw_HKFlow),//获取被选中或者激活的转折点
					
					svgWin = 0,svgHei = 0;
					
					svgBox.scrollLeft = 0;
					svgBox.scrollTop = 0;
					//console.log(hasShowAttrCircle);
					//**********暂时不考虑多个转折点的拖拽！！！！！
					//**********在选中锚点，锚点处于激活状态下，去mousedown其它的锚点还需要判断一下，是否该取消所有折点锚点的激活状态

					draw_HKFlow.on({
						
						mousemove : function(e){
							
							e.stopPropagation();
								
								var nx = noFocusmousePosition(e).left,
									ny = noFocusmousePosition(e).top;
								
								var cx = Math.floor(Number(nx) - Number(x)),cy = Math.floor(Number(ny) - Number(y));
								
								newPoints[n] = nx+","+ny;
								
								target.setAttribute("cx",nx);
								target.setAttribute("cy",ny);
								polyline.setAttribute("points",newPoints.join(" "));
								polyline.nextElementSibling.setAttribute("x",nx);
								polyline.nextElementSibling.setAttribute("y",ny+18);
								
								//获取画布宽高,扩展画布
								svgWin = getSvgBoxWinHei().svgBoxWid, svgHei = getSvgBoxWinHei().svgBoxHei;
								if(nx+20 > svgWin){
									svgBox.css({width:svgWin+20}).scrollLeft+=20;
								}
								if(ny+20 > svgHei){
									svgBox.css({height:svgHei+20}).scrollTop+=20;
								} 
								
//								for(var i = 0; i<hasShowAttrCircle.size();i++){
//									if(hasShowAttrCircle[i] == target) continue;
//									var showX =  hasShowAttrCircle.eq(i).attr("cx"),
//										showY =  hasShowAttrCircle.eq(i).attr("cy");
//									hasShowAttrCircle.eq(i).attr("cx",Number(showX)+cx);
//									hasShowAttrCircle.eq(i).attr("cy",Number(showX)+cy);
//								}
	
						},
						
						mouseup : function(e){
							
							e.stopPropagation();// || window.event.cancelBubble = true; //取消冒泡
							
							draw_HKFlow.off("mousemove");
							
							var x = noFocusmousePosition(e).left,
								y = noFocusmousePosition(e).top;
							
							//配置连线信息（points）
							HKPM.$lineData[ordinates_id].points = polyline.getAttribute("points").split(" ");
							HKPM.$lineData[ordinates_id].lp = HKPM.$lineData[ordinates_id].points[1].split(",")[0]+","+(Number(HKPM.$lineData[ordinates_id].points[1].split(",")[1])+18);
							//HKPM.pushOper("delCP",[ordinates_id,x,y]);
							
							//拖动放开折点小圆圈时调用函数 判断是否该删除盖点
							goPoints = points.split(" ");
							goPoints.splice(n,1);

							if(isMoveCycle(goPoints.join(" "),n-1,e)){
								target.style.display = "none";
								polyline.setAttribute("points",goPoints.join(" "));
								var Points = polyline.getAttribute("points").split(" ");
								if(Points.length === 2){	
									if(target.parentNode.childNodes && target.parentNode.childNodes[1].nodeName.toUpperCase() !== "PATH"){
										//调用启用直线功能函数
										startSL(target,ordinates_id,Points);
									}		
								}
								
							}
							
							//计算是否重置连线的起始点、终点坐标
							restStarEndPoint(polyline,x,y,n);
							
						}				
					})
				},
				"draw_HKFlow" : function(e,target,isActiveNodes){
					var HKFlow_item = $(".HKFlow_item",svgBox);
					HKFlow_item.removeClass("item_focus");
					$("circle",draw_HKFlow).attr("class","");
					for(var i = 0 ,len = activegs.length; i<len ;activegs[i].children().eq(1).attr({"stroke":"#5068AE","marker-end":"url(#arrow1)"}),i++);
					activeNodesArr = [];

					if(HKFlow_tool_a.attr('class').indexOf('down') !== -1 ){
	
						var startX = noFocusmousePosition(e).left , startY = noFocusmousePosition(e).top,	//新建框选层起点坐标
							width = 0 , height = 0,		//新建框选层宽高
							left = 0 , top = 0,			//框选层left、top值
							opacity = 0,
							x = 0 , y = 0 , xLength = 0 , yLength = 0 ;//用于保存框选后返回来的起点坐标值和范围值
						
						draw_HKFlow.on({
							
							mousemove : function(e){
								
											isActiveNodes = true,
											width = noFocusmousePosition(e).left - startX,
											height = noFocusmousePosition(e).top - startY;
											
											resetSelBox(startX,startY,width,height);
											
										},
										
							mouseup : function(e){
											//console.log("ds");
								
											draw_HKFlow.off("mousemove");	//注销mousemove
											
											if(isActiveNodes){

												var selBoxInfo = getStyles(selBox[0]);
												
												x = parseInt(selBoxInfo.left),
												y = parseInt(selBoxInfo.top),
												xLength = parseInt(selBoxInfo.width),
												yLength = parseInt(selBoxInfo.height);
												
												//调用激活多个节点函数方法
												activeNodes(x,y,xLength,yLength);
												activeLine(x,y,xLength,yLength);
												
												//调用激活在框选范围内的多个转折点上的小圆圈
												activeCircle(x,y,xLength,yLength);
												
												selBox[0].style.display = "none";//.css({display:"none"});
												
												isActiveNodes = false;
												
											}
											
										}

						});
						
					}
				}
		}
		
		//*节点框选功能函数*/
		function nodesSelect(){
			
			var isActiveNodes = false;
			
			draw_HKFlow.mousedown(function(e){
				
				//取得mousedown的具体目标,节点名,鼠标code号
				var target = getEvCode(e).target, n,
					targetNodeName = target.nodeName.toUpperCase(),
					code = getEvCode(e).code;
				
				//console.log("总线，获取节点名："+targetNodeName);
				
				target.id === "draw_HKFlow" && (targetNodeName = "draw_HKFlow");
				
				if(code === 1){
					
					if(targetNodeName == "draw_HKFlow" || targetNodeName == "PATH" || targetNodeName == "POLYLINE" || targetNodeName == "CIRCLE")
					nodesSelectRealize[targetNodeName](e,target,isActiveNodes);
					
				}		
				
			})
		}
		
		//-----------------选中节点下的快捷键具体实现函数集
		var selectCopyRealize = {

			//复制操作
			"67" : function(e,item_focus){
				if(!$(getEvCode(e).target).parents(".HKFlow_work")[0]) return;
				isCopy = true,
				x = 0,
				e.keyCode = 0,
				centerXY = {},
				copyObj = [];
				
				var centerLeft = 0,centerTop = 0,size = item_focus.size();
				
				
				if(item_focus.size()>1){//框选情况下，先算出所有框选节点的left、top中心点，为后来的框选粘贴的妹儿节点的left/top偏移量做好计算依据
					for(var i = 0; i <size ; i++){
						
						var id = item_focus[i].id,
							copyNodeInfo = HKPM.getItemInfo(id,"node");
						
						centerLeft += copyNodeInfo.left;
						centerTop += copyNodeInfo.top;
						
					}
					
					//计算节点中心点的left/top值
					centerLeft = centerLeft/item_focus.size();
					centerTop = centerTop/item_focus.size();
					
				}
				
				for(var i = 0 ;i <size ; i++){
					
					var id = item_focus[i].id,
						copyNodeInfo = HKPM.getItemInfo(id,"node");
					
					if(size === 1){ //单选节点下的复制，left、top偏移量为0，和其他信息一并压入数组
						copyObj.push({id:id,type:copyNodeInfo.type,left:0,top:0,config:copyNodeInfo["config"]});
						return;
					}
					// 框选节点下复制，分别计算每一次循环到的每个节点的距离中心点的left、top偏移量，和其他信息一并压入数组
					copyObj.push({id:id,type:copyNodeInfo.type,left:copyNodeInfo.left-centerLeft,top:copyNodeInfo.top-centerTop,config:copyNodeInfo["config"]});
				}
				
				//计算线的坐标中心值（只有折线才会触发）
				for(var i = 0 ,len = activegs.length; i < len;i++){
					var id = activegs[i].attr("id");
					if(HKPM.$lineData[id].type !== "sl" ){
						if(HKPM.$lineData[id].type === "cp"){
							var points = HKPM.$lineData[id].points,X=0,Y=0;
							for(var i = 0 ,length = points.length; i <length  ; i++){
								X+=Number(points[i].split(",")[0]);
								Y+=Number(points[i].split(",")[1]);
							}
							var centerX = Math.floor(X/points.length),centerY = Math.floor(Y/points.length);
							centerXY[id] = [];
							for(var i = 0 ,leng=points.length; i <leng  ; i++){
								if(i == 0 || i == points.length-1) continue;
								var chaX = Number(points[i].split(",")[0])-centerX,chaY = Number(points[i].split(",")[1])-centerY;
								centerXY[id].push([chaX,chaY]);
							}
							centerXY[id]["lp"]=[HKPM.$lineData[id].lp.split(",")[0]-centerX,HKPM.$lineData[id].lp.split(",")[1]-centerY];
						}else{
							//console.log("sad");
						}	
					}
				}
				
//				console.log("centerXY: ",centerXY);
			},
			//撤销操作
			"68" : function(e,item_focus){
				HKPM.delNode(id);
			},
			//粘贴操作
			"86" : function(e,item_focus){
				if(!$(getEvCode(e).target).parents(".HKFlow_work")[0]) return;
				if(isCopy){
					
					//console.log(HKPM.$undoStack);
					
					for(var k = 0 ,len = copyObj.length; k < len ; k++){
						
						var obj = copyObj[k],
							id = obj.id;
						
						nodeConfig = eval("("+JSON.stringify(obj.config)+")");
						type = obj.type;
						
						for(var i = 0 ,size = item_focus.size(); i < size ; i++){//以防顺序不一样，注意这里要循环检出符合条件的节点，并调用粘贴函数
							var itemObj = item_focus.eq(i);
							itemObj.attr("id") === id && ctrl_V(itemObj,true,i,id);
						}	
						
					}
					
					
					//粘贴线操作
					var gsize = $("g",draw_HKFlow).size();
					
					for(var i = 0 ,len = activegs.length; i<len;i++){
						
						var oldLineId = activegs[i].attr("id"), newLineId = "HKFlow_cline_"+gsize+i,
							from = nodeLine[HKPM.$lineData[oldLineId].from],
							to = nodeLine[HKPM.$lineData[oldLineId].to],
							name = "";
						
						if(HKPM.$lineData[oldLineId].type === "sl"){
							
							HKPM.addLine(newLineId,{from:from,to:to,name:name});
							
						}else if(HKPM.$lineData[oldLineId].type === "cp"){
							
							var point = HKPM.$lineData[oldLineId].points.join(" "),points = point.split(" "); 
							for(var n = 0,leng = points.length;n<leng;n++){
								if(n === 0){
									points[n] = (HKPM.$nodeData[nodeLine[HKPM.$lineData[oldLineId].from]].left+40)+","+(HKPM.$nodeData[nodeLine[HKPM.$lineData[oldLineId].from]].top+14);
								}else
								if(n === (points.length-1)){
									points[n] = (HKPM.$nodeData[nodeLine[HKPM.$lineData[oldLineId].to]].left+14)+","+(HKPM.$nodeData[nodeLine[HKPM.$lineData[oldLineId].to]].top+14);
								}else{
									var X = (Number(points[n].split(",")[0])+offset)<0 ? 0 : Number(points[n].split(",")[0])+offset;
									var Y = Number(points[n].split(",")[1])-offset <0 ? 0 :Number(points[n].split(",")[1])-offset;
									points[n] = X+","+Y;
								}
							}
							
							HKPM.addLine(newLineId,{from:from,to:to,name:name,type:"cp",points:points});
							
						}else{
							HKPM.addLine(newLineId,{from:from,to:to,name:name,type:HKPM.$lineData[oldLineId].type,M:(Number(HKPM.$nodeData[from].left)+Number(HKPM.$nodeData[to].left))/2+30,mark:false});
						}
						
						HKPM.$lineData[newLineId].expr = HKPM.$lineData[oldLineId].expr || "";
						
						HKPM.$draw.appendChild(HKPM.$lineDom[newLineId]);
						
					}
																		
					x++;
					
				} 
			},
			"89" : function(e,item_focus){
				try{
					
					j > moveNodesLength.length && (j = moveNodesLength.length-1);
					length = parseInt(moveNodesLength[j++].length);
					if(length <= 1 ){
						HKPM.redo();
					}else{
						for(var i = 0 ; i <= length; HKPM.redo(),i++);
					}
					
				}catch(err){
					
					HKPM.redo();
					
				}
			},
			"90" : function(e,item_focus){
				try{
					
					j < 1 && (j = 1);
					
					length = parseInt(moveNodesLength[--j].length);											

					if(length <= 1){
						HKPM.undo();
					}else{
						for(var i = 0 ; i <= length; HKPM.undo(),i++);
					}
				}catch(err){
					HKPM.undo();
				}
				svgBox.focus(); //撤消后，画布自动获取焦点 
			}
		}
		
		//----------------没有选中节点下的快捷键具体实现函数集
		var noSelectCopyRealize = {

			//粘贴操作
			"86" : function(e){
				//如果之前已经Ctrl+C了某个对象节点 ，而且在没有选中任何节点情况下，进入判断（true）
				if(!$(getEvCode(e).target).parents(".HKFlow_work")[0]) return;
				if(isCopy){
					for(var k = 0 ,len = copyObj.length; k < len ; k++){
						
						var obj = copyObj[k],
							id = obj.id;
						
						nodeConfig = eval("("+JSON.stringify(obj.config)+")");
						type = obj.type;
						
						ctrl_V(null,false,k,id);
							
					}
					autoResetSvgBox();
				}
				
				//粘贴线操作
				var gsize = $("g",draw_HKFlow).size();
				
				for(var i = 0 ,leng =activegs.length ; i<leng;i++){
					
					var oldLineId = activegs[i].attr("id"), newLineId = "HKFlow_cline_"+gsize+i,
						from = nodeLine[HKPM.$lineData[oldLineId].from],
						to = nodeLine[HKPM.$lineData[oldLineId].to],
						name = "";
					
					if(HKPM.$lineData[oldLineId].type === "sl"){
						
						HKPM.addLine(newLineId,{from:from,to:to,name:name});
						
					}else if(HKPM.$lineData[oldLineId].type === "cp"){
						
						var point = HKPM.$lineData[oldLineId].points.join(" "),points = point.split(" ");
						
						for(var n = 0,len = points.length;n<len;n++){
							if(n === 0){
								points[n] = (HKPM.$nodeData[nodeLine[HKPM.$lineData[oldLineId].from]].left+40)+","+(HKPM.$nodeData[nodeLine[HKPM.$lineData[oldLineId].from]].top+14);
							}else
							if(n === (points.length-1)){
								points[n] = (HKPM.$nodeData[nodeLine[HKPM.$lineData[oldLineId].to]].left+14)+","+(HKPM.$nodeData[nodeLine[HKPM.$lineData[oldLineId].to]].top+14);
							}else{
								points[n] = (nowX+centerXY[oldLineId][n-1][0]-34)+","+(nowY+centerXY[oldLineId][n-1][1]+42);
							}
						}
						
						HKPM.addLine(newLineId,{from:from,to:to,name:name,type:"cp",points:points});
						
						HKPM.$lineData[newLineId].lp = (nowX+centerXY[oldLineId]["lp"][0])+","+(nowY+centerXY[oldLineId]["lp"][1]);
						
					}else{
						HKPM.addLine(newLineId,{from:from,to:to,name:name,type:HKPM.$lineData[oldLineId].type,M:(Number(HKPM.$nodeData[from].left)+Number(HKPM.$nodeData[to].left))/2+30,mark:false});
					}
					
					HKPM.$lineData[newLineId].expr = HKPM.$lineData[oldLineId].expr || "";
					
					HKPM.$draw.appendChild(HKPM.$lineDom[newLineId]);
					
				}
			},
			"89" : function(e){
				try{
					
					j > moveNodesLength.length && (j = moveNodesLength.length-1);
					length = parseInt(moveNodesLength[j++].length);
					if( length <= 1 ){
						HKPM.redo();
					}else{
						for(var i = 0 ; i <= length; HKPM.redo(),i++);
					}
					
				}catch(err){
					
					HKPM.redo();
					
				}
			},
			"90" : function(e){
				try{
					j < 1 && (j = 1);
					length = parseInt(moveNodesLength[--j].length);											
					//console.log(j);
					if(length <= 1){
						HKPM.undo();
					}else{
						for(var i = 0 ; i <= length-1; HKPM.undo(),i++);
					}
				}catch(err){
					HKPM.undo();
				}
				
				svgBox.focus(); //撤消后，画布自动获取焦点 
			}
			
		}
		
		
		//*选中节点情况下的节点复制、粘贴、撤销功能函数*/
		function focusToCtrl(target){
			
					//目标节点的复制(Ctrl+C)、粘贴(Ctrl+V)、删除(Ctrl+D)功能 
					document.body.onkeydown = function(e){
						
						var e = getEvCode(e).e,
							code = getEvCode(e).code,
							item_focus = $(".item_focus",svgBox),
							length;//保存当前要撤销、返回的节点数

						item_focus.attr("tabindex","0");
						if(e.ctrlKey && code === 65){ //2017/10/25 ctrl+a优化
							HKPM.switchToolBtn("cursor");
							var width=$("#svgBox").width();
							var height=$("#svgBox").width();
							    activeNodes(0,0,width,height);
							    activeLine(0,0,width,height);
								return false;
							}
						if(e.ctrlKey || code === 91){
								
							if(rs_ghostNextTextarea.css("display") !== "block"){//判断是否是节点的复制
									
								//选中节点情况下的节点复制、粘贴、撤销功能函数块
								if(item_focus[0]){
										
									if(code == 67 || code == 68 || code == 86 || code == 89 || code == 90)
									selectCopyRealize[code](e,item_focus);
										
								}
								//没有选中节点情况下的节点复制、粘贴、撤销功能函数块
								else{
										
									if(code == 86 || code == 89 || code == 90)
									noSelectCopyRealize[code](e);
										
								}
							}								
						}
						
			        }	
					
					//文本标签文本的 Ctrl+A(全选文本内容)、Ctrl+C(复制文本到粘贴板)功能
					var id = target.getAttribute("id");
					if( id === "processdefinitioninput"){
						
						var isCopyTxt = false;
						
						target.onmousedown = function(e){
							
							var code = getEvCode(e).code;
							
							if(code === 1) {//单击取消全选
								this.style.background = "#fff";
								this.style.color = "initial";
								isCopyTxt = false;
							}
							
						}
					}
		}
		
		
		//*-------------------------------以上属于各种功能函数，以下块属于启用功能函数源头---------------------------*/
		
		nodesSelect();//启动框选函数
		copyText();//调用方法，监控画布上方的全选复制按钮，将内容复制到系统粘贴板
		
		//动态获取鼠标在画布中相对于画布的位置 
		svgBox.mousemove(function(e){	
			
			nowX = noFocusmousePosition(e).left;
			nowY = noFocusmousePosition(e).top;
			
		})
		
		//拖动作业节点时，调用restSvgBixSize()方法函数 ，监控是否扩展画布以及扩展动作 
		rs_ghost.mousemove(function(){	
			
			restSvgBixSize();
			
		})
		
		document.body.onmousedown = function(e){
			
			focusToCtrl(getEvCode(e).target);
			
		}
		
		//*------------------------------------------------------------------------------------------*/
		
		//续写扩展HKPM对象方法
		HKPM.addCP = function(id,left,top,n){//id是线的标识名称，将要添加折点的left、top值,n表示应该在第几个点之后加入这个折点
			var pl = $("#"+id+" polyline"),ps = pl.attr("points").split(" ");
			ps.splice(n+1,0,left+","+top);
			pl.attr("points",ps.join(" "));
			HKPM.pushOper("delCP",[id,left,top,n]);
			//同步配置连线信息
			HKPM.$lineData[id].points = ps;
			//描点同步
			addCircle(left,top,id);
		}
		
		HKPM.delCP = function(id,left,top,n){//id是线的标识名称，将要撤销的折点left、top值，n表示应该在第几个点之后撤销这个折点
			
			var pl = $("#"+id+" polyline"),ps = pl.attr("points").replace(left+","+top+" ","");
			pl.attr("points",ps);
			HKPM.pushOper("addCP",[id,left,top,n]);
			//同步配置连线信息
			HKPM.$lineData[id].points = ps.split(" ");
			//描点同步
			removeCircle(id,n-1);
		}
		//*****************
		//撤销与返回操作之转换为折线
		HKPM.toCP=function(start,end,id,cpPoints){
			
			var polyline = HKPM.drawCustomLine(id,start,end,cpPoints,false);
			HKPM.$lineDom[id] = polyline;
			$("#"+id).eq(0).replaceWith(polyline);
			//console.log(cpPoints);
			//折点描点同步
			addCircle(cpPoints[1].split(",")[0],cpPoints[1].split(",")[1],id);
			
			//配置连线信息
			HKPM.$lineData[id].type = "cp",
			HKPM.$lineData[id].points = cpPoints;
			HKPM.$lineData[id].lp = cpPoints[1].split(",")[0]+","+(Number(cpPoints[1].split(",")[1])+18);
			
			
			HKPM.pushOper("toSL",[id,[start.join(","),end.join(",")],cpPoints]);
			
		}
		//撤销与返回操作之转换为直线
		HKPM.toSL=function(id,points,cpPoints){//id,sp,ep,mark,dash

			var path=document.createElementNS("http://www.w3.org/2000/svg","path");
			path.setAttribute("d","M "+points[0].replace(","," ")+" L "+points[1].replace(","," "));
			path.setAttribute("stroke-width",1.4);
			path.setAttribute("stroke-linecap","round");
			path.setAttribute("fill","none");
			path.setAttribute("stroke","#5068AE");
			path.setAttribute("marker-end","url(#arrow1)");
			
			$("#"+id+" polyline").eq(0).replaceWith(path);
			//折点描点同步
			removeCircle(id,-1);
			
			//配置连线信息
			HKPM.$lineData[id].type = "sl";
			HKPM.$lineData[id].points = [];
			var x = Math.min(HKPM.$nodeData[HKPM.$lineData[id].from].left,HKPM.$nodeData[HKPM.$lineData[id].to].left)+(Math.abs(HKPM.$nodeData[HKPM.$lineData[id].from].left-HKPM.$nodeData[HKPM.$lineData[id].to].left)/2)+30;
			var y = Math.min(HKPM.$nodeData[HKPM.$lineData[id].from].top,HKPM.$nodeData[HKPM.$lineData[id].to].top)+(Math.abs(HKPM.$nodeData[HKPM.$lineData[id].from].top-HKPM.$nodeData[HKPM.$lineData[id].to].top)/2)+16;
			HKPM.$lineData[id].lp = x+","+y;
			
			HKPM.pushOper("toCP",[points[0].split(","),points[1].split(","),id,cpPoints]);		
		}
		
		//比较函数
		function numberorder(a, b) { return a - b; }//由小到大
		function numberorderMax(a, b) { return b - a; }//有大到小
		//判断是否贴边其它节点
		function getMin(type,actives,i){
			var top = parseInt($("#"+actives[i],svgBox).css("top")),
				left = parseInt($("#"+actives[i],svgBox).css("left"));
			for(var n = i ; n > 0 ; n-- ){
				if(type == "left" && (Math.abs(parseInt($("#"+actives[n-1],svgBox).css("top"))-top) < 65)){
					return parseInt($("#"+actives[n-1],svgBox).css("left"));
				}else
				if(type == "top" && (Math.abs(parseInt($("#"+actives[n-1],svgBox).css("left"))-left)) < 62){
					return parseInt($("#"+actives[n-1],svgBox).css("top"));
				}
			}
			return false;
		}
		
		//框选节点的垂直靠左/靠右对齐
		HKPM.onBtnLeftCenterClick = function(R){//R代表是否是向右靠齐
			var actives = $(".item_focus",svgBox),
				minArr = [],
				nodeLeft = [],
				nodeId = [],
				left,top;
			for(var i = 0 ,size = actives.size(); i< size; i++){minArr[actives.eq(i).attr("id")]=parseInt(actives.eq(i).css("left"));}
			for(var i in minArr){nodeLeft.push(minArr[i]);}
			R ? nodeLeft.sort(numberorderMax) : nodeLeft.sort(numberorder);
			for(var n = 0,len = nodeLeft.length ; n < len ; n++){
				for(var i in minArr){
					if(minArr[i] == nodeLeft[n]){nodeId.push(i);minArr[i] = null;}
				}
			}
			for(var i = 0 ,leng = nodeId.length; i < leng ; i++){
				var top = parseInt($("#"+nodeId[i],svgBox).css("top"));
				if(i && getMin("left",nodeId,i)){
					HKPM.moveNode(nodeId[i],getMin("left",nodeId,i)+(R?-62:62),top);
				}else{
					HKPM.moveNode(nodeId[i],nodeLeft[0],top);
				}
			}
		}
		
		//框选节点的水平靠上对齐
		HKPM.onBtnTopCenterClick = function(B){//B代表是否靠下对齐
			var actives = $(".item_focus",svgBox),
				minArr = [],
				nodeTop = [],
				nodeId = [],
				left,top;
			for(var i = 0 ,size = actives.size(); i<size ; i++){minArr[actives.eq(i).attr("id")]=parseInt(actives.eq(i).css("top"));}
			for(var i in minArr){nodeTop.push(minArr[i]);}
			B ? nodeTop.sort(numberorderMax) : nodeTop.sort(numberorder);
			for(var n = 0 ; n < nodeTop.length ; n++){
				for(var i in minArr){
					if(minArr[i] == nodeTop[n]){nodeId.push(i);minArr[i] = null;}
				}
			}
			for(var i = 0 ,leng =nodeId.length ; i < leng ; i++){
				var left = parseInt($("#"+nodeId[i],svgBox).css("left"));
				if(i && getMin("top",nodeId,i)){
					HKPM.moveNode(nodeId[i],left,getMin("top",nodeId,i)+(B?-65:65));
				}else{
					HKPM.moveNode(nodeId[i],left,nodeTop[0]);
				}
			}
		}
		
		
		//等间距操作
		HKPM.onEqDistance = function(B){//说明：参数B为boolean型，值为true则为水平等间距，反之则为垂直等间距
			var actives = $(".item_focus",svgBox) , min=0 , max=0 , distance = 0 , moveI=0 , nodeId=[];
			if(actives.size()<3) return;
			//水平等间距
			if(B){
				var leftArr = [] , leftVle = [], minLeft = 0;
				for(var i = 0 ,size = actives.size() , left; i<size ; i++){
					left = HKPM.getItemInfo(actives.eq(i).attr("id"),"node").left;
					if(!i) min = left;
					else min = left < min ? left : min;
					max = left > max ? left : max;
					leftArr[actives.eq(i).attr("id")]=left;
				}
				distance = (max-min)/(actives.size()-1);
				
				for(var i in leftArr){ leftVle.push(leftArr[i]); }
				leftVle.sort(numberorder);
				for(var n = 0 ,leng = leftVle.length; n < leng ; n++){
					for(var key in leftArr){
						if( leftArr[key] == leftVle[n] ){ nodeId.push(key) ; leftArr[key] = undefined;}
					}
				}
				
				for(var i = 0 , leng = nodeId.length ; i<leng ; i++){
					HKPM.getItemInfo(nodeId[i],"node") && HKPM.moveNode( nodeId[i] , min + distance*(moveI++) , HKPM.getItemInfo(nodeId[i],"node").top);
				}
				
			}
			//垂直等间距
			else{
				var topArr = [] , topVle = [] , minTop = 0;
				for(var i = 0 ,size = actives.size() ,top; i<size ; i++){
					top = HKPM.getItemInfo(actives.eq(i).attr("id"),"node").top;
					if(!i) min = top;
					else min = top < min ? top : min;
					max = top > max ? top : max;
					topArr[actives.eq(i).attr("id")]=top;
				}
				distance = (max-min)/(actives.size()-1);
				
				for(var i in topArr){ topVle.push(topArr[i]); }
				topVle.sort(numberorder);
				for(var n = 0 ,leng = topVle.length; n < leng ; n++){
					for(var key in topArr){
						if( topArr[key] == topVle[n] ){ nodeId.push(key) ; topArr[key] = undefined;}
					}
				}
				
				for(var i = 0 , leng = nodeId.length ; i<leng ; i++){
					HKPM.getItemInfo(nodeId[i],"node") && HKPM.moveNode( nodeId[i] , HKPM.getItemInfo(nodeId[i],"node").left , min + distance*(moveI++));
				}
			}
			
		}
		
		
		//扩充画布上右键菜单中的生成构件菜单项的事件监控
		$("#componentsAdding,#componentAdding").click(function(){
			
			var $This = $(this),$ThisId=$This.attr("id");
			$("#jqContextMenu").hide().next().hide();

			if ($ThisId=="componentsAdding") {
				if(!HKPM.$dbid){
					alert('流程未保存');
					return;
				}
			}
			else if($ThisId=="componentAdding"){
				if(!$(".item_focus",svgBox)[0]){
					alert("请选择要生成的构件！！！");
					return;
				}
				if($(".item_focus",svgBox).size()>1){
					alert("生成构件不允许同时选中多个节点 ！");
					return;
				}
			}
			else{
				alert("生成构件类型(构件或子流构件)异常！");
				return;
			}
			
			var libHTML=$.ajax({url:HKPM.$compLibPath,async:false});
			$("#componentsLibs-box")[0] && $("#componentsLibs-box").remove();
			var html = '<div id="componentsLibs-box" class="componentsLibs-box">'+
							'<div class="componentsLibs-conent" style="left:'+(parseInt(svgBox.css("width"))/2-180)+'px;">'+
								'<div class="componentsLibs-hdiv">'+
									'<h2>构件生成</h2>'+
									'<b id="componentsLibs-close" title="关闭">x</b>'+
								'</div>'+
								'<div class="componentsLibs-body">'+
									'<h3>请选择需要生成的构件目录：</h3>'+
									'<div id="componentsLibs" class="componentsLibs-bul">'+
										'<ul class="simpleTree" style="padding:0 20px;">'+
											'<li class="root">'+
												'<span>构件库</span>'+
												'<ul class="simpleTree">'+libHTML.responseText+'</ul>'+
											'</li>'+
										'</ul>'+
									'</div>'+
									'<div class="componentsLibs-btnGroup">'+
										'<button id="componentsLibs-sure" style="margin: 0 50px 0 105px;">确定</button>'+
										'<button id="componentsLibs-away">取消</button>'+
									'</div>'+
								'</div>'+
							'</div>'+
						'</div>';

			svgBox.append(html);
			
			var $addGutsLibs_box = $("#componentsLibs-box");
			
			//生成樹
			$('#componentsLibs').simpleTree({ 
				autoclose: true, 
				animate:true,
				flow:HKPM,
				drag:false
			});
			
			//关闭或取消操作
			$("#componentsLibs-close,#componentsLibs-away",$addGutsLibs_box).click(function(){
				$addGutsLibs_box.css("display","none");
			})
			
			//确定操作
			$("#componentsLibs-sure",$addGutsLibs_box).click(function(){
				
				//选中构件目录
				if($('#componentsLibs span.active',$addGutsLibs_box)[0]){
					var parentNode = $('#componentsLibs span.active',$addGutsLibs_box)[0];
					var path = parentNode.innerText;
					
					var info = null;
					var newCompName = "custom";
					
					//构件路徑
					while (true) {
						var pnn = parentNode.parentNode.parentNode;
						if (pnn.localName=="complib")
							break;
						parentNode = pnn.parentNode.children[1];
						var path = parentNode.innerText +"/"+path;
					}
					
					//获取构件配置信息--------->			
					//*****单构件*****
					if($ThisId == "componentAdding"){
							if(!$(".item_focus",svgBox)[0]){
								JFUI.Msg.alert("没有选中要生成的构件！");
								return;
							}else if($(".item_focus",svgBox).size()>1){
								JFUI.Msg.alert("生成构件不允许同时选中多个节点 ！");
								return;
							}
							var nodeId = $(".item_focus",svgBox)[0].id , 
								nodeInfo = HKPM.getItemInfo(nodeId,"node");
							
							newCompName = nodeInfo.name;
							
							var newInfo = {};
							newInfo['name'] = nodeInfo.name;
							newInfo['type'] = nodeInfo.type;
							
							if(nodeInfo.hasOwnProperty("config")){
								nodeInfo.config.hasOwnProperty("params") && (newInfo['params'] = nodeInfo.config.params);
								nodeInfo.config.hasOwnProperty("classname") && (newInfo['classname'] = nodeInfo.config.classname);
								nodeInfo.config.hasOwnProperty("dialog") && (newInfo['dialog'] = nodeInfo.config.dialog);
							}
							
							info = JSON.stringify(newInfo);
							
					}
					//*****子作业流构件*****
					else if($ThisId == "componentsAdding"){
						info = '{id:"'+HKPM.$dbid+'",reference:"'+HKPM.$uniquekey+'",name:"'+HKPM.$name+'",type:"subprocess",params:[{}]}';
						newCompName = HKPM.$name;
					}
					
					if(!info){
						alert("生成构件配置信息异常！！！");
						return;
					}
					
					//发起请求
					$.ajax({
						url:PM.PATHS.RESTROOT+"/library/component",
						data:{data: path + "/" + newCompName, info:info},
						type:"post",
						dataType:"json",
						success:function(data){
							if(data.status == 1){
								$addGutsLibs_box.css("display","none");
								alert("生成构件成功！");
								var libHTML=$.ajax({url:HKPM.$compLibPath,async:false});
								$("#libContainer").html('').append(libHTML.responseText);
								//生成樹
								$('#HKFlow_lib').simpleTree({ 
									autoclose: true, 
									animate:true,
									flow:HKPM
								}); 
							}else{
								$addGutsLibs_box.css("display","none");
								alert("生成构件失败：" + data.message);
							}
						},error:function(){
							alert("数据请求失败！");
						}
					})
					
				}
				//没有选中构件目录
				else{	
					alert("请选择需要新增到构件库的目录！");
					return;
				}
				
			})
			
		})
		
		//json转字符串小公举
		function jsonToString(obj){
			var str = "",type=null,This=this;
			function callBack(key,value,isArr){
				if(value===null||value===undefined) return;
				type = typeof value;
				isArr||(str+='"'+key+'":');
				switch(type){
					case "object" : str+= jsonToString(value)+","; break;
					case "boolean" : str+= value+","; break;
					case "string" : str+= '"'+value+'",'; break;
					case "number" : str+= value.toString()+","; break;
				}
			}	
			if(obj instanceof Array){
				str+="[";
				for(var key in obj) callBack(key,obj[key],true);
				str+="]";
			}else
			if(obj instanceof Object){
				str+="{";
				for(var key in obj) callBack(key,obj[key],false);
				str+="}";
			}
			return str.replace(/\,\}/g,"}").replace(/\,\]/g,"]");
		}
		
	})();
	
}






