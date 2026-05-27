package com.sunsheen.jfids.hkdts.dataout;

import javax.servlet.http.HttpServlet;


public class DataOutServer extends HttpServlet{
	
	private static final long serialVersionUID = -4176031215202716486L;

	public void init(){
		try {
			System.out.println("-----------------begin dataoutservice successfully！----------------------");
			new DataOutThread().start();
		} catch (Exception e) {
			e.printStackTrace();
		}
	}
}
