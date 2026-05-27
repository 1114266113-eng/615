

getTotalDatas();
function getTotalDatas(){
	var data = {
			reqType:'getTotalDatas'
	};
	$.ajax({
		url:commonJs.getRootPath()+'/IndicatorServlet.svt',
		type:'post',
		//contentType: 'application/json',
	    dataType: 'text',
	    cache:false,
	    data:data,
		success:function(result){
			var obj = JSON.parse(result);
	        if(obj.retCode=='500'){
	        	var a = 0;
	        }else{
	        	var datas = obj.retData;
	        	
	        	setValues(datas);
	        }
		}
	});
}

function setValues(datas){
//	var disize_spanDom = document.getElementById("disize_span");
//	var ditables_spanDom = document.getElementById("ditables_span");
//	var dirows_spanDom = document.getElementById("dirows_span");
	
	document.getElementById("disize_span").innerHTML = datas.disize;
	document.getElementById("disize_span_loading").removeAttribute("class");
	document.getElementById("ditables_span").innerHTML = datas.ditables + ' 张';
	document.getElementById("ditables_span_loading").removeAttribute("class");
	document.getElementById("dirows_span").innerHTML = commonJs.formatBigNum(datas.dirows)+' 行';
	document.getElementById("dirows_span_loading").removeAttribute("class");
}