package com.sunsheen.jfids.bigdata.oracle.log;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;

public class OracleLogStart extends HttpServlet {

	private static final String path = "/lib/oracle/oracle-log-1.0-SNAPSHOT-distribution.jar";

	@Override
	public void init() throws ServletException {
/*
		System.out.println("Oracle 日志采集启动>>>>>>");
		String root = this.getClass().getResource("").getPath();
		String os = System.getProperty("os.name");
		if (os.toLowerCase().startsWith("win")) {
			root = root.substring(1, root.indexOf("/classes/"));
		} else {
			root = root.substring(0, root.indexOf("/classes/"));
		}
		String jar = root + path;
		System.out.println("jar:" + jar);
		new Thread(new Runnable() {
			@Override
			public void run() {
				List<String> params = new ArrayList<String>();
				params.add("java");
				params.add("-jar");
				params.add(jar);
				ProcessBuilder processBuilder = new ProcessBuilder(params);
				// System.out.println(processBuilder.directory());
				// System.out.println(processBuilder.environment());
				processBuilder.redirectErrorStream(true);
				try {
					Process process = processBuilder.start();
					BufferedReader br = new BufferedReader(new InputStreamReader(
							process.getInputStream()));
					String line;
					while ((line = br.readLine()) != null) {
						System.out.println(line);
					}
					int exitCode = process.waitFor();
					System.out.println("exitCode = " + exitCode);
				} catch (IOException e) {
					e.printStackTrace();
				} catch (InterruptedException e) {
					e.printStackTrace();
				}
			}
		}).start();
	
		System.out.println("Oracle 日志采集启动<<<<<<<");*/
	}

}
