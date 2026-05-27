/**
 * Created by zhou on 2016/4/26.
 */
var showPage={
    onready:function(){
    //	console.log(window)
       var json=DIALOG.getParameter();//得到父窗口传来的值
        console.log(json)
        document.getElementById("test").innerHTML=json.test;
        document.getElementById("close-win").onclick=this.close;
        
    },
   close:function(){
       var data= document.getElementById('test').innerHTML;
       var name= document.getElementById('username').value;
        var json={data:data,name:name};//测试json
        DIALOG.closeWin(json)//关闭窗口并给父窗口传值
    },
}

window.onload=function(){
    showPage.onready()
}