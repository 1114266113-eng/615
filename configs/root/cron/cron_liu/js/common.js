/**
 * Created by jk on 2016/11/17.
 */
/**
 * 错误提示
 * @param msg
 * @param code
 */
function  alertError(msg,code){
    alertErrorF(msg,code,null);
}
function  alertErrorF(msg,code,f){
    $(".alertError").text(msg);
    if(code>0){
        $(".alertError").addClass("alertSucc");
    }else{
        $(".alertError").removeClass("alertSucc");
    }
    $(".alertError").show();
    window.setTimeout(function(){
        $(".alertError").hide();
        if(f!=null && typeof(f) == "function" && code>0){
            f.call(f);
        }
    },2000)
}
//记录日志
function insertLog(permissionSourceId,desc,type,basePath){
    $.ajax({
        type: "POST",
        url: basePath+"/log/insert",
        dataType: "json",
        data:{
            permissionSourceId:permissionSourceId,
            desc:desc,
            type:type
        },
        success: function (data) {

        }
    })
}
//格式验证
function validate(type,content){
    var istrue;
    var pwd = /^(\w){6,20}$/;
    var staffName =/^[a-zA-Z\d]\w{3,14}[a-zA-Z\d]$/;
    var userName =/^([a-zA-Z0-9\u4e00-\u9fa5\·]{1,10})$/;
    var phone =/^(0[0-9]{2,3}\-)?([2-9][0-9]{6,7})+(\-[0-9]{1,4})?$|(^(1[3|4|5|7|8][0-9]|15[0|3|6|7|8|9]|18[8|9])\d{8}$)/;
    var emil =/^([a-zA-Z0-9_\.\-])+\@(([a-zA-Z0-9\-])+\.)+([a-zA-Z0-9]{2,4})+$/;
    switch (type){
        case "登录密码" :  istrue = pwd.test(content); break;
        case "确认密码" :  istrue = pwd.test(content); break;
        case "登陆名" : istrue = staffName.test(content); break;
        case  "用户姓名" : istrue = userName.test(content); break;
        case "用户电话" : istrue = phone.test(content); break;
        case  "用户邮箱" : istrue = emil.test(content); break;
    }
    return istrue;
}
//url后面追加id
function appendPermissionSourceId(url,permissionSourceId){
    if(url != undefined && url !="" && url !=null ){
        if(url.indexOf("?")>=0){
            url = url+"&permissionSourceId="+permissionSourceId;
        }else{
            url = url+"?permissionSourceId="+permissionSourceId;
        }
    }
    return url;
}