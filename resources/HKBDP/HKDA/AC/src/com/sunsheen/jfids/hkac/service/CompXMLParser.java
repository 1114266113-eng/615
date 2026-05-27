package com.sunsheen.jfids.hkac.service;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.codehaus.jackson.JsonFactory;
import org.codehaus.jackson.JsonNode;
import org.codehaus.jackson.JsonParser.Feature;
import org.codehaus.jackson.JsonProcessingException;
import org.codehaus.jackson.map.ObjectMapper;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.Node;
import org.jsoup.parser.Parser;
import org.jsoup.select.Elements;

import com.sunsheen.jfids.hkac.entities.CompNode;
import com.sunsheen.jfids.hkac.entities.CompNode.Payload;
import com.sunsheen.jfids.hkac.exceptions.CompXMLFileException;
import com.sunsheen.jfids.hkac.util.StringUtil;

/**
 * xml形式的构件解析器
 * 
 * @author manlier
 *
 */
public class CompXMLParser {

	public static ObjectMapper mapper = new ObjectMapper(new JsonFactory());

	static {
		mapper.configure(Feature.ALLOW_UNQUOTED_FIELD_NAMES, true);
		mapper.configure(Feature.ALLOW_COMMENTS, true);
		mapper.configure(Feature.ALLOW_SINGLE_QUOTES, true);
	}

	/**
	 * 将一个xml文件解析为一颗构件树
	 * 
	 * @param xmlPath
	 *            xml路径
	 * @return 构件节点对象
	 */
	public CompNode decode(Path xmlPath) {
		try {
			Document doc = Jsoup.parse(Files.newInputStream(xmlPath), "UTF-8",
					"");
			Element liElement = doc.getElementsByTag("li").first();// 第一级是分类
			String type = doc.getElementsByTag("complib").first().attr("type");
			Element classfyEle = liElement.getElementsByTag("span").first();
			String rootName = classfyEle.text();
			String classfyMemo = classfyEle.attr("memo");
			String implementClassRoot = classfyEle.attr("impl");
			Elements alElements = liElement.getElementsByTag("ul").first()
					.children();// 第二级是算法,li

			List<CompNode> children = new LinkedList<CompNode>();
			for (Element al : alElements) {
				Elements als = al.getElementsByTag("span");
				Elements alChildren = al.children();
				boolean isLeaf = false;
				JsonNode jsonNode = null;
				// 判断当前是否为叶子节点：以含有treeNodeData的class属性为标准
				for (Element e : alChildren) {
					if (e.hasClass("treeNodeData")) {
						isLeaf = true;
					}
				}

				Element alSpan = als.first();
				String alName = alSpan.text();
				String implementClass = alSpan.attr("impl");
				String memo = alSpan.attr("memo");
				List<CompNode> compList = new LinkedList<CompNode>();
				Element compUlElement = al.getElementsByTag("ul").first();
				if (compUlElement != null) {
					Elements compElements = compUlElement.children();// 第三级是构件,li
					for (Element compElement : compElements) {
						CompNode comp = null;
						try {
							comp = createCompNode(compElement);
						} catch (Exception e) {
							throw new CompXMLFileException("文件解析失败：" + xmlPath,
									e);
						}
						comp.setLeaf(true);
						comp.setBelongto(alName);
						comp.getPayload().setType(type);
						comp.getPayload().setImplementClass(implementClass);
						comp.getPayload().setClassfy(rootName);
						comp.getPayload().setLayer(CompLayer.LAYER_3);
						compList.add(comp);
					}
				} else if (isLeaf) {
					String config = als.get(1).text();
					try {
						if (StringUtil.isNotEmpty(config)) {
							jsonNode = mapper.reader().readTree(config);
						}
					} catch (IOException e) {
						throw new RuntimeException("treeNodeData节点参数解析失败", e);
					}
				}

				CompNode alNode = new CompNode(alName, compList);
				alNode.setLeaf(false);
				alNode.setBelongto(rootName);
				alNode.setMemo(memo);
				alNode.getPayload().setType(type);
				alNode.getPayload().setMemo(memo);
				alNode.getPayload().setImplementClass(implementClass);
				alNode.getPayload().setClassfy(rootName);
				alNode.getPayload().setLayer(CompLayer.LAYER_2);
				alNode.getPayload().setConfig(jsonNode);

				if (alNode.getChildren().size() == 0) {
					alNode.setLeaf(true);
				}
				children.add(alNode);
			}

			CompNode rootNode = new CompNode(rootName, children);
			rootNode.getPayload().setType(type);
			rootNode.getPayload().setMemo(classfyMemo);
			rootNode.getPayload().setClassfy(rootName);
			rootNode.getPayload().setLayer(CompLayer.LAYER_1);
			if (StringUtil.isNotEmpty(implementClassRoot)) {
				rootNode.getPayload().setImplementClass(implementClassRoot);
			}

			if (rootNode.getChildren().size() == 0) {
				rootNode.setLeaf(true);
			}
			rootNode.setMemo(classfyMemo);
			rootNode.setBelongto("");

			return rootNode;
		} catch (IOException e) {
			throw new RuntimeException(e);
		}
	}

	private CompNode decodeLeaf(Element element, String belongto, String type,
			String implementClass, String classify) {
		CompNode comp = null;
		try {
			Elements comps = element.getElementsByTag("span");
			JsonNode json = null;
			String config = comps.get(1).text();
			json = mapper.reader().readTree(config);
			Element nameEle = comps.get(0);
			String name = nameEle.text();
			String memo = nameEle.attr("memo");

			comp = new CompNode(name, json);
			comp.setMemo(memo);
			comp.setLeaf(true);
			comp.setBelongto(belongto);
			comp.getPayload().setType(type);
			comp.getPayload().setMemo(memo);
			comp.getPayload().setImplementClass(implementClass);
			comp.getPayload().setClassfy(classify);
			comp.getPayload().setLayer(CompLayer.LAYER_3);
		} catch (Exception e) {
			throw new CompXMLFileException("节点解析失败：" + element.toString(), e);
		}
		return comp;
	}

	private CompNode decodeNotLeaf(Element element, String belongto,
			String type, String classify) {
		CompNode comp = null;

		Element alSpan = element.getElementsByTag("span").first();
		String alName = alSpan.text();
		String memo = alSpan.attr("memo");

		CompNode alNode = new CompNode(alName);
		alNode.setLeaf(false);
		alNode.setBelongto(belongto);
		alNode.setMemo(memo);
		alNode.getPayload().setType(type);
		alNode.getPayload().setMemo(memo);
		String implementClass = alSpan.attr("impl");
		if (implementClass != null) {
			alNode.getPayload().setImplementClass(implementClass);
		}
		alNode.getPayload().setClassfy(classify);
		alNode.getPayload().setLayer(CompLayer.LAYER_2);

		if (alNode.getChildren().size() == 0) {
			alNode.setLeaf(true);
		}
		return comp;
	}

	/**
	 * 将一个构件树编译为一个xml文档
	 * 
	 * @param node
	 *            构件树
	 * @return xml文档
	 */
	public Document encode(CompNode node) {
		Document document = Jsoup.parse(
				"<?xml version=\"1.0\" encoding=\"UTF-8\"?>", "",
				Parser.xmlParser());
		Element complibElement = new Element("complib").attr("name",
				node.getId());
		if (node.getPayload() != null) {
			complibElement.attr("type",
					node.getPayload().getType() == null ? "" : node
							.getPayload().getType());
			/*
			 * complibElement.attr("class",
			 * node.getPayload().getImplementClass() == null ? "" : node
			 * .getPayload().getImplementClass());
			 */
		}
		Element classfyElement = new Element("li")
				.attr("drag", "false")
				.addClass("ajax")
				.appendChild(
						new Element("span").text(node.getId()).attr("memo",
								node.getMemo()));// 第一层：分类，第一个li
		Element alUltElement = new Element("ul");// 第二层：算法层

		for (CompNode child : node.getChildren()) {
			Element compUlEle = new Element("ul");// 第三层，构件层，构件的ul
			for (CompNode comp : child.getChildren()) {
				compUlEle.appendChild(createElement(comp));
			}
			alUltElement.appendChild(createAlElement(child, compUlEle));
		}

		classfyElement.appendChild(alUltElement);
		complibElement.appendChild(classfyElement);

		document.appendChild(complibElement);
		return document;
	}

	/**
	 * 创建构件（叶子）节点
	 * 
	 * @param node
	 * @return
	 */
	private Element createElement(CompNode node) {
		Objects.requireNonNull(node.getPayload().getConfig(), "请检查xml文件格式");
		return new Element("li")
				.addClass("open")
				.appendChild(
						new Element("span").text(node.getId()).attr("memo",
								node.getMemo()))
				.appendChild(
						new Element("span").addClass("treeNodeData").text(
								node.getPayload().getConfig().toString()));

	}

	/**
	 * 创建算法节点
	 * 
	 * @param node
	 * @return
	 */
	private Element createAlElement(CompNode node, Element compUlEle) {
		Element nameEle = new Element("span").text(node.getId()).attr("memo",
				node.getMemo());
		if (node.getPayload() != null) {
			nameEle = nameEle.attr("impl", node.getPayload()
					.getImplementClass());
		}
		nameEle = nameEle.attr("memo", node.getMemo());
		return new Element("li").attr("drag", "false").addClass("ajax")
				.appendChild(nameEle).appendChild(compUlEle);

	}

	/**
	 * 根据xml文件中的li节点创建compNode
	 * 
	 * @param node
	 * @return
	 * @throws IOException
	 * @throws JsonProcessingException
	 */
	private CompNode createCompNode(Element node)
			throws JsonProcessingException, IOException {
		Elements comps = node.getElementsByTag("span");
		JsonNode json = null;
		CompNode compNode = null;
		if (comps.size() > 1) {
			String config = comps.get(1).text();
			json = mapper.reader().readTree(config);
		}
		if (comps.size() > 0) {
			Element nameEle = comps.get(0);
			String name = nameEle.text();
			String memo = nameEle.attr("memo");
			compNode = new CompNode(name, json);
			compNode.setMemo(memo);
		}
		return compNode;
	}

	public static void main(String[] args) throws IOException,
			URISyntaxException {
		CompNode node = new CompXMLParser().decode(Paths
				.get("C:\\Users\\14064\\Desktop\\测试.xml"));
		System.out.println(CompXMLParser.mapper.writer().writeValueAsString(
				node));
		Document document = new CompXMLParser().encode(node);
		System.out.println(document);

		/*
		 * String classfy = "分类"; String memo = "备注";
		 * 
		 * CompNode rootNode = new CompNode(classfy); rootNode.setMemo(memo);
		 * Payload rootpayload = new Payload(); rootpayload.setType(classfy);
		 * rootNode.setPayload(rootpayload);
		 * 
		 * Document document = new CompXMLParser().encode(rootNode);
		 * System.out.println(document);
		 */

	}

}
