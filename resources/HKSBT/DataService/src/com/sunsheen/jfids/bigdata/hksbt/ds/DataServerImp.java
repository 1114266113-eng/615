package com.sunsheen.jfids.bigdata.hksbt.ds;

import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.util.List;
import java.util.Map;

import com.sunsheen.jfids.bigdata.hksbt.dataservice.DataServer;

//import echartsTest.Test001;

/**
 * 
 */
public class DataServerImp extends UnicastRemoteObject implements DataServer{

	private static final long serialVersionUID = -4296509276708127013L;

	protected DataServerImp() throws RemoteException {
		super();
	}

	@Override
	public List<Map<String, Object>> getData(String sqlstr)
			throws RemoteException {
		GetData getData=new GetData();
		getData.executeSql(sqlstr);
		return getData.executeSql(sqlstr);
	}

}
