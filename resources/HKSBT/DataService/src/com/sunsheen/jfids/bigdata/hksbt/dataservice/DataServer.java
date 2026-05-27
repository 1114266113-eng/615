package com.sunsheen.jfids.bigdata.hksbt.dataservice;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;
import java.util.Map;

public interface DataServer extends Remote{
	public List<Map<String,Object>> getData(String sqlstr) throws RemoteException;
}
