var approve_vacate = {
		loadFrom : function(result) {
			console.log(result);
			var name,vacateNum,desc;
			
			for(var i = 0; i < result.length; i++) {
				var key = result[i].name;
				var value = result[i].value;
				
				if(key == "name") {
					name = value;
				}
				
				if(key == "vacateNum") {
					vacateNum = value;
				}
				
				if(key == "desc") {
					desc = value;
				}
				
			}
			
			FORM.setFormValue("name",name);
			FORM.setFormValue("vacateNum",vacateNum);
			FORM.setFormValue("desc",desc);
		}
}