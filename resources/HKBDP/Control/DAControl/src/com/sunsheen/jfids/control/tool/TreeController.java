package com.sunsheen.jfids.control.tool;

import java.util.Map; 
import org.jboss.seam.annotations.Name; 
import com.sunsheen.jfids.system.data.component.tree.ICheckboxTreeService; 
@Name ("JfidsDemoCheckboxTreeService") 
public class TreeController implements ICheckboxTreeService{
	public boolean isChecked(Map<String, Object> arg0) { 
		if(arg0.get("codeid")!=null&&!arg0.get("codeid").toString().equals("")){
			return true;
		}
	    return false; 
	  } 
}
