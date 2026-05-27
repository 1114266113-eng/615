package com.sunsheen.jfids.hkac.controller;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.PrintWriter;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Time;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.IntFunction;
import java.util.function.Predicate;
import java.util.stream.Collector;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import org.apache.commons.io.FileUtils;
import org.codehaus.jackson.JsonGenerationException;
import org.codehaus.jackson.map.JsonMappingException;

import com.sunsheen.jfids.gson.Gson;
import com.sunsheen.jfids.hkac.entities.Classfy;
import com.sunsheen.jfids.hkac.entities.CompNode;
import com.sunsheen.jfids.hkac.entities.FileInfo;
import com.sunsheen.jfids.hkac.entities.Classfy.Item;
import com.sunsheen.jfids.hkac.service.CompProcesser;
import com.sunsheen.jfids.hkac.service.CompXMLParser;
import com.sunsheen.jfids.hkac.util.ClassUtil;
import com.sunsheen.jfids.hkac.util.CommonUtil;
import com.sunsheen.jfids.hkac.util.FileUtil;
import com.sunsheen.jfids.hkac.util.StringUtil;
import com.sunsheen.jfids.system.config.Configs;
import com.sunsheen.jfids.system.security.login.Session;
import com.sunsheen.jfids.system.servlet.Servlet;

@Servlet("/data/UnclassifyAlgorithmQueryServlet.svt")
public class UnclassifyAlgorithmQueryServlet extends HttpServlet {
	private static CompProcesser processer = new CompProcesser();
	private static SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd HH:ss:mm");

	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		// TODO 自动生成的方法存根
		doPost(req, resp);
	}

	@Override
	protected void doPost(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		req.setCharacterEncoding("UTF-8");
		resp.setCharacterEncoding("UTF-8");
		resp.setContentType("text/plain; charset=utf-8");
		PrintWriter out = resp.getWriter();

		String sname = req.getParameter("sname");
		String start = req.getParameter("start");
		String end = req.getParameter("end");
		
		System.out.println("sname=" + sname);
		System.out.println("start=" + start);
		System.out.println("end=" + end == null);

		String dataString = getData(sname, start, end);
//		String dataString = "";

		out.write(dataString);
		out.flush();
	}

	class NameFilter implements Predicate<Path> {
		private String[] sname = null;

		public NameFilter(String snames) {
			if (StringUtil.isNotEmpty(snames)) {
				this.sname = Stream.of(snames.split(" +"))
		                .map(new Function<String, String>() {
		                    @Override
		                    public String apply(String t) {
		                        // TODO 自动生成的方法存根
		                        return t.toLowerCase();
		                    }
		                }).toArray(new IntFunction<String[]>() {
		                    @Override
		                    public String[] apply(int value) {
		                        return new String[value];
		                    }
		                });
			}
		}

		@Override
		public boolean test(Path t) {
			if (sname == null) {
				return true;
			}
			String t1 = t.getFileName().toString().toLowerCase();
			for (String s : sname) {
				if (t1.contains(s)) {
					return true;
				}
			}
			return false;
		}
	}

	class TimeFilter implements Predicate<Path> {
		private Long start = null;
		private Long end = null;

		public TimeFilter(Long start, Long end) {
			this.start = start;
			this.end = end;
		}

		@Override
		public boolean test(Path t) {
			File file = t.toFile();
			long t1 = file.lastModified();
			return (start == null || t1 >= start) && (end == null || t1 <= end);
		}

	}

	private String getData(String sname, String start, String end) {
		Long startTime = null;
		Long endTime = null;
		try {
			if (StringUtil.isNotEmpty(start)) {
				startTime = format.parse(start).getTime();
			}
			if (StringUtil.isNotEmpty(end)) {
				endTime = format.parse(end).getTime();
			}
		} catch (Exception e) {
			throw new RuntimeException(e);
		}

		Path xmlPath;
		HttpSession session = Session.getHttpSession();
		String configPath = session.getServletContext().getRealPath(
				Configs.get("Paths.unclassifyXmlPath"));
		try {
			List<FileInfo> infos = getFileInfo(configPath, 
					new NameFilter(sname), 
					new TimeFilter(startTime, endTime));
			Set<String> fields = ClassUtil.getProperties(FileInfo.class)
					.keySet();
			Map<String, Object> data = CommonUtil.generateGridData(infos,
					fields);
			return CompXMLParser.mapper.writer().writeValueAsString(data);
		} catch (JsonGenerationException e) {
			// TODO 自动生成的 catch 块
			e.printStackTrace();
		} catch (JsonMappingException e) {
			// TODO 自动生成的 catch 块
			e.printStackTrace();
		} catch (IOException e) {
			// TODO 自动生成的 catch 块
			e.printStackTrace();
		}
		;
		return null;

	}

	private List<FileInfo> getFileInfo(String path, Predicate<Path>... filter) {
		Path root = Paths.get(path);
		List<File> files = null;
		try {
			files = FileUtil.getFileList(root, filter);
		} catch (IOException e) {
			// TODO 自动生成的 catch 块
			e.printStackTrace();
		}
		return FileUtil.getFileInfo(files);
	}

}
