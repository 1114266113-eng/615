function setVisible(id,status){
 	JFUI.getCmp(id).setVisible(status);
	JFUI.getCmp(id).getEl().up('.x-form-item').setDisplayed(status);
}