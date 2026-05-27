<%@ page language="java" contentType="text/html; charset=UTF-8"
    pageEncoding="UTF-8"%>
<!DOCTYPE html PUBLIC "-//W3C//DTD HTML 4.01 Transitional//EN" "http://www.w3.org/TR/html4/loose.dtd">
<html>
<head>
<meta http-equiv="Content-Type" content="text/html; charset=UTF-8">
<title>节点配置窗口</title>

<%
String path = request.getContextPath();
String basePath = request.getScheme()+"://"+request.getServerName()+":"+request.getServerPort()+path+"/";
%>  
<base href="<%=basePath%>">
	<link rel="stylesheet" type="text/css" href="./ui/jfui/resources/css/allcss.css"/>
    <link rel="stylesheet" type="text/css" href="./ui/jfui/resources/css/jfui-all.css"/>
	<link rel="stylesheet" type="text/css" href="./ui/jfui/resources/css/jfui-ext.css"/>
	<link rel="stylesheet" type="text/css" href="./com/sunsheen/jfids/pm/css/style.css"/>
	<script type="text/javascript" src="./ui/jfui/adapter/jfui-base.js" ></script>
	<script type="text/javascript" src="./ui/jfui/jfui-main.js"></script>
	<script type="text/javascript" src="<%=basePath%>com/sunsheen/jfids/pm/workflow/participant/js/ParticipantSelector.js"></script>
	<script type="text/javascript" src="<%=basePath%>com/sunsheen/jfids/pm/workflow/config/js/taskConfigWindow.js"></script>
	<script type="text/javascript" src="<%=basePath%>com/sunsheen/jfids/pm/workflow/config/js/interceptorWindow.js"></script>
<style>

/* 
.customTable .x-table-layout-container{
	overflow:-Scroll;overflow-x:hidden;
}
.customTable .x-table-layout-container .x-table-layout-cell{
	float: left;
} */

</style>
<script type="text/javascript">
var params={       //节点完成事件拦截器
   "preInterceptors": [
          {
       	   "key": "com.sunsheen.jfids.pm.interceptor.TaskProExecutionInterceptor",
       	   "name": "任务执行前的拦截器",
       	   "type": "java"
          }
      ],
    "finishInterceptors": [
         {
             "key": "com.sunsheen.jfids.pm.interceptor.TaskFinishExecutionInterceptor",
             "name": "任务完后后的拦截器",
             "type": "java"
         }
     ],
    "postInterceptors": [
         {
      	   "key": "com.sunsheen.jfids.pm.interceptor.TaskPostExecutionInterceptor",
      	   "name": "任务执行后的拦截器",
      	   "type": "java"
         }
      ],
     "params": [
/*          {
             "key": "HKPM_WF_TASK_PARTICIPANTS",//任务参与者信息
             "name": "参与者",
          //   "value": "[{type:0,participant:10001,participantName:\"淞幸科技\"},{type:0,participant:10002,participantName:\"成信高科\"}]"
             "value": "[{type:0,participant:\"HKPM_WF_TASK_PARTICIPANTS_STARTOR\",participantName:\"HKPM_WF_TASK_PARTICIPANTS_STARTOR\"}]"
         }, */
         {
        	 "key": "HKPM_WF_TASK_PARTICIPANTS_CUSTOM",//任务参与者自定义信息
        	 "name": "任务参与者自定义",
        	 "value": "[{key:'com.sunsheen.jfids.pm.interceptor.TaskParticipantHandler',name:'参与者分配器',type:'Json'}]"
         },
         {
             "key": "HKPM_WF_TASK_TYPE",//任务类型
             "name": "类型",
             "value": "4"//默认值：0-一般；2-分支；4-多人
         },
         {
             "key": "HKPM_WF_TASK_TYPE_MULTI_RULE",//多人任务规则类型
             "name": "规则",
             "value": "2"//0-计数；2-百分比
         },
         {
             "key": "HKPM_WF_TASK_TYPE_MULTI_RULE_VALUE",//多人任务规则值
             "name": "规则值",
             "value": "99"//如果“多人任务规则类型”为计数，则该值为大于0的正整数；如果“多人任务规则类型”为百分比，则该值为0-100%之间的数字
         },
         {
        	 "key": "HKPM_WF_TASK_TYPE_MULTI_RULE_TYPE",//多人任务决策类型
        	 "name": "决策类型",
        	 "value": "2"//0-一般；2-通过；4-拒绝
         },
         {
             "key": "HKPM_WF_TASK_ACTION_URL",//绑定的表单
             "name": "表单",
             "value": "com/sunsheen/jfids/pm/demo/index.xhtml"//表单值
         },
         {  
        	  "key":"HKPM_WF_TASK_BASE_SEND_MSG_ABLE",
        	  "name":"是否发送短信" ,
        	  "value":"1"   // 1-是、0-否
         },
         {    "key":"HKPM_WF_TASK_BASE_SEND_EMAIL_ABLE",
        	  "name":"是否发送邮件" ,
        	  "value":"1"   // 1-是、0-否
         },
         {    "key":"HKPM_WF_TASK_BASE_CHANGE_AFTER_PARTICIPANT_ABLE",
       	  	  "name":"是否可改变后续节点参与者" ,
       	      "value":"1"   // 1-是、0-否
        },
        {    "key":"HKPM_WF_TASK_BASE_CHANGE_CURRENT_PARTICIPANT_ABLE",
     	  	  "name":"是否可改变当前节点参与者" ,
     	      "value":"1"   // 1-是、0-否
        },
        {    
          	  "key":"HKPM_WF_TASK_BASE_JUMP_FREE_ABLE",
 	  	       "name":"是否可自由跳转" ,
 	           "value":"1"   // 1-是、0-否
  	    },
  	    {    
	  	      "key":"HKPM_WF_TASK_EVENT_START_CODE",
	 	  	  "name":"开始事件代码" ,
	 	      "value":"1	11"   
  	    },
  	    {    
	  		  "key":"HKPM_WF_TASK_EVENT_END_CODE",
	 	  	  "name":"结束事件代码" ,
	 	      "value":"1	11"   
  	    } 	  
     ]

}
JFUI.onReady(function(){ 
	var button= new JFUI.Button({ 
	  renderTo:JFUI.getBody(), 
	  text:"确定", 
	  listeners:{ 
	    "click":function() { 
	    	TaskConfigWindow.getView({callback:function(taskConfig){
				 debugger;
				 console.log(taskConfig);
			 }	   
		},params,{name:"111",key:"3333",desc:"4444"});
 	 }}
	})
})
</script>
</head>
<body>


</body>
</html>