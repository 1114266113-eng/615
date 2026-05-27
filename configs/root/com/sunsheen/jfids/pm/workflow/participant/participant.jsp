<%@ page language="java" contentType="text/html; charset=UTF-8"
    pageEncoding="UTF-8"%>
<!DOCTYPE html PUBLIC "-//W3C//DTD HTML 4.01 Transitional//EN" "http://www.w3.org/TR/html4/loose.dtd">
<html>
<head>
<meta http-equiv="Content-Type" content="text/html; charset=UTF-8">
<title>Insert title here</title>

<%
String path = request.getContextPath();
String basePath = request.getScheme()+"://"+request.getServerName()+":"+request.getServerPort()+path+"/";
%>  
<base href="<%=basePath%>">
	<link rel="stylesheet" type="text/css" href="./ui/jfui/resources/css/allcss.css"/>
	
	
    <link rel="stylesheet" type="text/css" href="./ui/jfui/resources/css/jfui-all.css"/>
	<link rel="stylesheet" type="text/css" href="./ui/jfui/resources/css/jfui-ext.css"/>
	<script type="text/javascript" src="./ui/jfui/adapter/jfui-base.js" ></script>
	<script type="text/javascript" src="./ui/jfui/jfui-main.js"></script>	
	<script type="text/javascript" src="<%=basePath%>com/sunsheen/jfids/pm/workflow/participant/js/participantSelector.js"></script>
	

<script type="text/javascript">
__fullPath="";
	 
	 function clickBtn(){
		 ParticipantSelector.getView({callback:function(user){
			 debugger;
			 console.log(user);
		 }},false).show();
	 }
	 
	 
</script>
</head>
<body>
<div id="win" onclick="clickBtn();" style="width: 50%;height: 500px;background-color:#F00;float:left;"> 
<div id="win3" style="width: 50%;height: 50%;background-color:#00F;float:left; position:relative; left: 50%; ">
</div>
</div>
<div id="win4" style="width: 50%;height: 500px;background-color:#0F0;float:right">

<div id="win5" style="width: 50%;height: 50%;background-color:#00F;float:left; position:relative; left: 0px;top:50% "></div>  
</div>

</body>
</html>