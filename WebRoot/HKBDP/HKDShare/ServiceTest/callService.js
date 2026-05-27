var json;
function callService(dt){
	$.ajax({
        url:'data/webservice.svt'+dt.url,
        async:false,
        dataType: "json",
        data:dt,
        type :'GET',
        success:function(data){
           json=eval(data);
        }
    });
	return json;
}
function callIUDService(dt){
	$.ajax({
        url:'data/IUDdata.svt',
        async:false,
        dataType: "json",
        data:dt,
        type :'GET',
        success:function(data){
           json=eval(data);
        }
    });
	return json;
}
function callHDFSService(dt){
	$.ajax({
	 url: 'data/HDFSWebService.svt' ,   
     type: 'GET',  
     data: dt,  
     dataType: "json",
     async: false,  
     success: function (data) {  
    	 json=eval(data); 
     }
    }); 
	return json;
}