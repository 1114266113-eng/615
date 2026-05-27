/**
 * Created by zhou on 2016/4/21.
 */

    var LOGIN={
    	bool:true,
    	showWin:function(excute){
    		
        	
        	if(LOGIN.bool){
        		LOGIN.excute=excute;
        		document.getElementsByTagName("body")[0].appendChild(LOGIN.html());
        		 document.getElementById("cancelWin").onclick=document.getElementById("closeWin").onclick=LOGIN.closeWin//关闭窗口
                 document.getElementById("submitWin").onclick=LOGIN.login;
        		
                 LOGIN.bool=false;
        	}
        	 document.getElementsByClassName("mask-win")[0].style.display="block";
             document.getElementById("login-win").style.display="block";  
           
                   
        }, 	
        
        closeWin:function(){
            document.getElementsByClassName("mask-win")[0].style.display="none";
            document.getElementById("login-win").style.display="none";
        },
        submitByEnter:function(){
        	 if(event.keyCode == 13)
             {
        		 LOGIN.login();
             }
        },
        login:function(){
        	
            var user=LOGIN.trim(document.getElementById("account").value);
            var pwd=LOGIN.trim(document.getElementById("userPwd").value);
            if(user&&pwd){//验证通过后执行
            	LOGIN.excute(user,pwd);
            }else{
                alert("请检查用户名或者密码是否输入为空")
            }
        },
        excute:function(){//验证成功后提供的接口

        },
        trim:function(str){
            var reg=/\s+$|^\s+/g;
            return str?str.replace(reg,''):'';
        },
        html:function(){//生成html
        	
        	 var div=document.createElement("div"); 
        	
        	 div.innerHTML=' <div class="mask-win"></div > <div class="window " id="login-win" style="width:400px;height:200px;margin:-100px 0px 0px -200px">'
                 +'<div class="head-win"><span class="title-win">用户登录</span><span class="close-win" id="closeWin"></span></div>'
                 +'<form class="form-panel" style="width:390px;  height:164px;" onkeydown="LOGIN.submitByEnter();">'
                 +'<p class="margin-define"><label for="account">账号：</label><input type="text" id="account" ></p>'
                  +' <p class="margin-define"><label for="userPwd">密码：</label><input type="password" id="userPwd" ></p>'
                   +' <p class="form-panel-btr"><a class="form-panel-btn" id="submitWin">登录</a><a class="form-panel-btn" id="cancelWin">取消</a></p>'
                 +'</form> </div>';
        
              return div;     
        }

    }
