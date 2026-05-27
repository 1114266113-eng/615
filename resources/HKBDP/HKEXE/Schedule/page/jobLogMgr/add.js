var divs = {
		
		// 添加子 div
		add: function(father,data) {
			var newDiv = document.createElement("div"); 
			newDiv.innerHTML = data;
			var currentDiv = document.getElementById(father).firstChild.firstChild; 
			currentDiv.appendChild(newDiv); 
		}
}