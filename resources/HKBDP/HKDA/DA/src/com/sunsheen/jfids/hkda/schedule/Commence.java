package com.sunsheen.jfids.hkda.schedule;

import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.remoting.WebRemote;

import com.sunsheen.hkbp.xxljob.schedule.api.JobInfoAPI;

@Name("com.sunsheen.jfids.hkda.schedule.Commence")
public class Commence {
	@WebRemote
	public void commence(String jobInfoId) throws Exception{
		System.out.println("commence:"+jobInfoId);
		JobInfoAPI jfa=new JobInfoAPI();
		jfa.triggerJob(jobInfoId);
	}
}
