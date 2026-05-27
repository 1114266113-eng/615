$(function(){
	//alert(parent.document.getElementById("content").value);
	var content=decodeURI(parent.document.getElementById("content").value);
	//alert(content);
	$("#bd").html(content);
});