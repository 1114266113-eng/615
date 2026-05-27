<%@ page language="java" contentType="text/html; charset=utf-8"
    pageEncoding="utf-8"%>
<!DOCTYPE html PUBLIC "-//W3C//DTD HTML 4.01 Transitional//EN" "http://www.w3.org/TR/html4/loose.dtd">
<html>
<head>
<meta http-equiv="Content-Type" content="text/html; charset=utf-8">
<title>连接配置窗口</title>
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
	<script type="text/javascript" src="./com/sunsheen/jfids/pm/js/lib/jquery.min.js"></script>	
	<script type="text/javascript" src="<%=basePath%>com/sunsheen/jfids/pm/workflow/config/js/expressionEditor.js"></script>
	
	<script type="text/javascript">

JFUI.onReady(function(){ 
	var button= new JFUI.Button({ 
	  renderTo:JFUI.getBody(), 
	  text:"确定", 
	  listeners:{ 
	    "click":function() { 
	    	ExpressionEditor.getView({callback:function(expressionValue){
				 debugger;
				 console.log(expressionValue);
			 }	   
		,expression:"三生三世"});
 	 }}
	})
})
</script>
</head>
<body>

</body>
</html>