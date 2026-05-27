package com.sunsheen.jfids.hkac.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import org.codehaus.jackson.JsonGenerationException;
import org.codehaus.jackson.JsonNode;
import org.codehaus.jackson.JsonParseException;
import org.codehaus.jackson.map.JsonMappingException;
import org.codehaus.jackson.map.ObjectMapper;
import org.codehaus.jackson.type.TypeReference;
import org.jsoup.nodes.Document;

import com.sunsheen.jfids.hkac.controller.ComponentConfiguration;
import com.sunsheen.jfids.hkac.entities.CompNode;
import com.sunsheen.jfids.hkac.exceptions.CompXMLFileException;
import com.sunsheen.jfids.hkac.exceptions.CompXMLNodeAlreadyExistsException;
import com.sunsheen.jfids.hkac.exceptions.CompXMLNodeNotFoundException;

/**
 * 构件库存储服务
 * 
 * @author manlier
 *
 */
public class CompProcesser {

	private CompXMLParser parser;

	public CompProcesser() {
		parser = new CompXMLParser();
	}

	/**
	 * 将xml文件转换成json字符串，若传入的路径是一个目录，则会将目录下的所有xml文件转换为一个json字符串
	 * 
	 * @param xmlPath
	 *            xml路径
	 * @return
	 * @throws JsonGenerationException
	 * @throws JsonMappingException
	 * @throws IOException
	 */
	public String getXMLAsJSON(Path xmlPath) throws JsonGenerationException,
			JsonMappingException, IOException {
		return CompXMLParser.mapper.writer()
				.writeValueAsString(getXML(xmlPath));
	}
	
	public String getXMLAsJSON(Path xmlPath, Predicate<CompNode> filter) throws JsonGenerationException,
	JsonMappingException, IOException {
		return CompXMLParser.mapper.writer()
				.writeValueAsString(getXML(xmlPath, filter));
	}
	
	public List<CompNode> getXML(Path xmlPath, Predicate<CompNode> filter){
		List<CompNode> nodes = getXML(xmlPath);
		if (nodes != null && !nodes.isEmpty() && filter != null) {
			nodes = nodes.stream().filter(filter).collect(Collectors.toList());
		}
		return nodes;
	}

	/**
	 * 将xml文件转为CompNode对象，若传入的路径是一个目录，则会将目录下的所有xml文件转换为一个CompNode对象
	 * 
	 * @param xmlPath
	 * @return
	 */
	public List<CompNode> getXML(Path xmlPath) {
		List<CompNode> children;
		if (Files.isDirectory(xmlPath)) {
			try {
				children = Files.list(xmlPath).filter(new Predicate<Path>() {

					@Override
					public boolean test(Path t) {
						String fileName = t.toString();
						return !fileName.endsWith("lib.xml")
								&& t.toString().endsWith("xml");
					}
				}).map(new Function<Path, Optional<CompNode>>() {

					@Override
					public Optional<CompNode> apply(Path t) {
						try {
							return Optional.of(parser.decode(t));
						} catch (Exception e) {
							e.printStackTrace();
							return Optional.empty();
						}
					}
				}).filter(new Predicate<Optional<CompNode>>() {
					@Override
					public boolean test(Optional<CompNode> node) {
						return node.isPresent();
					}
				}).map(new Function<Optional<CompNode>, CompNode>() {
					@Override
					public CompNode apply(Optional<CompNode> node) {
						return node.get();
					}
				}).collect(Collectors.toList());
			} catch (IOException e) {
				throw new RuntimeException(e);
			}
		} else {
			children = Collections.singletonList(parser.decode(xmlPath));
		}
		return children;
	}

	/**
	 * 从xml文件中删除指定的节点
	 * 
	 * @param compNode
	 *            构件节点对象
	 * @param xmlPath
	 *            xml路径
	 */
	public void deleteNode(CompNode compNode, Path xmlPath, String deleteType)
			throws CompXMLFileException {
		if (!Files.exists(xmlPath)) {
			throw new CompXMLFileException(String.format("文件：%s 不存在！", xmlPath));
		}
		CompNode root = parser.decode(xmlPath);
		CompNode old = root.get(compNode.getId());
		if (old == null) {
			throw new CompXMLNodeNotFoundException(String.format("节点 %s 未找到",
					compNode.getId()));
		}

		if (CompLayer.LAYER_3.equals(deleteType)) {
			// 待删除的构件节点id
			Set<String> ids = getChildrenIds(compNode);
			old.getChildren().removeIf(new Predicate<CompNode>() {

				@Override
				public boolean test(CompNode t) {
					return ids.contains(t.getId());
				}
			});
			if (old.getChildren().size() == 0) {
				root.getChildren().remove(old);// 如果算法里面一个构件都没有，则删除该算法
			}
		} else {
			root.getChildren().remove(old);// 如果算法里面一个构件都没有，则删除该算法
		}

		Document xml = parser.encode(root);
		writeXMLDoc(xml, xmlPath);
	}

	/**
	 * 删除指定的xml文件
	 * 
	 * @param xmlPath
	 *            xml文件路径
	 * @throws CompXMLFileException
	 */
	public void deleteXML(Path xmlPath) throws CompXMLFileException {
		try {
			Files.delete(xmlPath);
		} catch (IOException e) {
			throw new CompXMLFileException(e.getMessage(), e);
		}
	}

	/**
	 * 向指定的xml文件追加一个子节点
	 * 
	 * @param compNode
	 *            待增加的从算法层级到构件构件节点对象
	 * @param xmlPath
	 *            xml文件
	 */
	public void appendNode(CompNode compNode, Path xmlPath)
			throws CompXMLNodeAlreadyExistsException, CompXMLFileException {
		if (!Files.exists(xmlPath)) {
			throw new CompXMLFileException(String.format("文件：%s 不存在！", xmlPath));
		}
		CompNode root = parser.decode(xmlPath);// 整个xml文件
		CompNode comp = Objects.requireNonNull(compNode.getChildren().get(0),
				"构件不能为空");// 构件
		int idx = root.getChildren().indexOf(compNode);
		if (idx >= 0) {
			// 算法已存在
			CompNode alCompNode = root.getChildren().get(idx);
			if (alCompNode.getChildren().contains(comp)) {
				throw new CompXMLNodeAlreadyExistsException(String.format(
						"节点：{%s} 已经存在！", comp.getId()));
			}
			alCompNode.getChildren().add(comp);
		} else {
			// 算法不存在
			root.addChild(compNode);
		}
		Document xml = parser.encode(root);
		writeXMLDoc(xml, xmlPath);
	}
	
	public boolean isExist(Path xmlPath, CompNode child) {
		if (!Files.exists(xmlPath)) {
			throw new CompXMLFileException(String.format("文件：%s 不存在！", xmlPath));
		}
		Objects.requireNonNull(child, "节点不能为空");
		CompNode root = parser.decode(xmlPath);// 整个xml文件
		long count = root.getChildren().stream().filter(new Predicate<CompNode>() {
			@Override
			public boolean test(CompNode t) {
				return t.getId().equals(child.getId());
			}
			
		}).count();
		return count > 0;
	}

	/**
	 * 获取子节点的个数
	 * 
	 * @param xmlPath
	 * @return
	 */
	public int getChildNum(Path xmlPath) {
		if (!Files.exists(xmlPath)) {
			throw new CompXMLFileException(String.format("文件：%s 不存在！", xmlPath));
		}
		CompNode oldCompTree = parser.decode(xmlPath);
		Set<String> oldIds = getChildrenIds(oldCompTree);
		return oldIds.size();
	}

	/**
	 * 对指定的xml进行更新
	 * 
	 * @param compNode
	 *            构件节点对象
	 * @param oldNodeId
	 *            要更新的节点id
	 * @param xmlPath
	 *            xml文件路径
	 */
	public void updateNode(CompNode compNode, String oldNodeId, Path xmlPath)
			throws CompXMLFileException {
		if (!Files.exists(xmlPath)) {
			throw new CompXMLFileException(String.format("文件：%s 不存在！", xmlPath));
		}

		CompNode oldCompTree = parser.decode(xmlPath);
		Set<String> oldIds = getChildrenIds(oldCompTree);

		if (!oldIds.contains(oldNodeId)) {
			throw new CompXMLNodeNotFoundException(String.format(
					"待更新的节点：%s 未找到！", oldNodeId));
		}

		CompNode toBeUp = compNode.isLeaf() ? compNode : compNode.getChildren()
				.get(0);
		oldCompTree.getChildren().removeIf(new Predicate<CompNode>() {

			@Override
			public boolean test(CompNode t) {
				return t.getId().equals(oldNodeId);
			}
		});
		oldCompTree.addChild(toBeUp);

		Document xml = parser.encode(oldCompTree);
		writeXMLDoc(xml, xmlPath);
	}

	/**
	 * 2018.11.10 添加 根据修改类型(updateType)，修改某分类（xmlPath）下的算法或构件(compNode)
	 * 
	 * @param compNode
	 * @param oldNodeId
	 * @param xmlPath
	 * @param updateType
	 * @throws CompXMLFileException
	 */
	public void updateNode(CompNode compNode, String oldNodeId, Path xmlPath,
			String updateType) throws CompXMLFileException {
		if (!Files.exists(xmlPath)) {
			throw new CompXMLFileException(String.format("文件 %s 不存在！", xmlPath));
		}
		CompNode oldCompTree = parser.decode(xmlPath);
		CompNode al = null;
		if (updateType.equals(CompLayer.LAYER_2)) {
			// 修改算法节点
			al = oldCompTree.get(oldNodeId);
			if (al == null) {
				throw new CompXMLNodeNotFoundException(String.format(
						"待更新的节点 {%s} 未找到！", oldNodeId));
			}
			if (!compNode.getId().equals(oldNodeId)
					&& oldCompTree.get(compNode.getId()) != null) {
				throw new CompXMLNodeAlreadyExistsException(String.format(
						"节点 {%s} 已存在！", compNode.getId()));
			}
			List<CompNode> comps = al.getChildren();
			String implementClass = compNode.getPayload().getImplementClass();
			for (CompNode child : comps) {
				child.getPayload().setImplementClass(implementClass);
			}
			comps.stream().forEach(new Consumer<CompNode>() {
				@Override
				public void accept(CompNode child) {
					JsonNode config = child.getPayload().getConfig();
					try {
						Map<String, Object> configs = CompXMLParser.mapper
								.readValue(
										config,
										new TypeReference<Map<String, Object>>() {
										});
						List<Map<String, Object>> params = (List<Map<String, Object>>) configs
								.get("params");
						long classCount = params.stream()
								.filter(new Predicate<Map<String, Object>>() {
									@Override
									public boolean test(Map<String, Object> m) {
										return m.get("key")
												.toString()
												.equals(ComponentConfiguration.PARAMS_CLASS_KEY_VALUE);
									}
								}).count();
						if (classCount == 0) {
							Map<String, Object> m = new HashMap<String, Object>();
							m.put(ComponentConfiguration.PARAMS_KEY,
									ComponentConfiguration.PARAMS_CLASS_KEY_VALUE);
							m.put(ComponentConfiguration.PARAMS_NAME,
									ComponentConfiguration.PARAMS_CLASS_NAME_VALUE);
							m.put(ComponentConfiguration.PARAMS_VALUE,
									implementClass);
							params.add(m);
						}
						List<Map<String, Object>> newParams = params
								.stream()
								.map(new Function<Map<String, Object>, Map<String, Object>>() {
									@Override
									public Map<String, Object> apply(
											Map<String, Object> m) {
										if (m.get("key")
												.toString()
												.equals(ComponentConfiguration.PARAMS_CLASS_KEY_VALUE)) {
											m.put(ComponentConfiguration.PARAMS_VALUE,
													implementClass);
										}
										return m;
									}
								}).collect(Collectors.toList());

						configs.put("params", newParams);
						child.getPayload().setConfig(
								CompXMLParser.mapper.valueToTree(configs));
						;
					} catch (IOException e) {
						// TODO 自动生成的 catch 块
						e.printStackTrace();
						throw new RuntimeException("修改子节点config信息失败", e);
					}
					child.getPayload().setImplementClass(implementClass);
				}
			});
			compNode.setChildren(comps);
			oldCompTree.getChildren().remove(al);
			oldCompTree.addChild(compNode);
		} else if (updateType.equals(CompLayer.LAYER_3)) {
			// 修改构件节点
			al = oldCompTree.get(compNode.getId());
			CompNode newComp = compNode.getChildren().get(0);
			if (al == null) {
				throw new CompXMLNodeNotFoundException(String.format(
						"待更新的节点 {%s} 未找到！", oldNodeId));
			}
			if (!newComp.getId().equals(oldNodeId)
					&& al.get(compNode.getId()) != null) {
				throw new CompXMLNodeAlreadyExistsException(String.format(
						"节点 {%s} 已存在！", compNode.getId()));
			}
			CompNode comp = al.get(oldNodeId);
			if (comp == null) {
				throw new CompXMLNodeNotFoundException(String.format(
						"待更新的节点 %s 未找到！", oldNodeId));
			}
			al.getChildren().remove(comp);
			JsonNode jsonNode = comp.getPayload().getConfig();
			if (jsonNode != null) {
				String p = "params";
				Map<String, Object> oldConfig = getConfigs(jsonNode);
				Map<String, Object> newConfig = getConfigs(newComp.getPayload().getConfig());
				List<Map<String, Object>> oldParams = (List<Map<String, Object>>) oldConfig.get(p);
				List<Map<String, Object>> newParams = (List<Map<String, Object>>) newConfig.get(p);
				replaceParams(oldParams, newParams);
				newConfig.put(p, newParams);
				newComp.getPayload().setConfig(CompXMLParser.mapper.valueToTree(newConfig));
			}
			al.addChild(newComp);
		}
		Document xml = parser.encode(oldCompTree);
		writeXMLDoc(xml, xmlPath);
	}
	
	private Map<String, Object> getConfigs(JsonNode config){
		try {
			return CompXMLParser.mapper
					.readValue(
							config,
							new TypeReference<Map<String, Object>>() {
							});
		} catch (Exception e) {
			e.printStackTrace();
			throw new RuntimeException(e.getMessage(), e);
		}
	}
	
	private void replaceParams(List<Map<String, Object>> oldList, final List<Map<String, Object>> newList){
		String key = ComponentConfiguration.PARAMS_KEY;
        oldList.parallelStream().forEach(new Consumer<Map<String, Object>>() {
            @Override
            public void accept(Map<String, Object> old) {
                boolean in = false;
                for (Map<String, Object> newP : newList) {
                    if (old.get(key).toString().equals(newP.get(key).toString())){
                        in = true;
                    }
                }
                if (!in){
                    newList.add(old);
                }
            }
        });
    }

	/**
	 * 添加一个xml
	 * 
	 * @param compNode
	 *            构件节点对象
	 * @param xmlPath
	 *            xml文件路径
	 */
	public void addXML(CompNode compNode, Path xmlPath)
			throws CompXMLFileException {
		if (Files.exists(xmlPath)) {
			throw new CompXMLFileException(
					String.format("文件 ：%s 已存在！", xmlPath));
		}
		Document xml = parser.encode(compNode);
		writeXMLDoc(xml, xmlPath);
	}

	/**
	 * 变更xml文件名和类型，连同根节点id名一同修改
	 * 
	 * @param newName
	 *            新的文件名（根节点id名），不包括后缀名
	 * @param type
	 *            类型
	 * @param xmlPath
	 *            原来的xml文件路径
	 * @throws CompXMLFileException
	 *             当原文件不存在时抛出
	 * @throws CompXMLNodeAlreadyExistsException
	 *             当新的文件名已存在时抛出
	 */
	public void updateXML(String newName, String type, Path xmlPath)
			throws CompXMLFileException, CompXMLNodeAlreadyExistsException {
		this.updateXML(newName, type, null, xmlPath);
	}

	/**
	 * 同时更新implementClass
	 * 
	 * @param newName
	 * @param type
	 * @param implementClass
	 * @param xmlPath
	 * @throws CompXMLFileException
	 * @throws CompXMLNodeAlreadyExistsException
	 */
	public void updateXML(String newName, String type, String implementClass,
			Path xmlPath) throws CompXMLFileException,
			CompXMLNodeAlreadyExistsException {
		if (!Files.exists(xmlPath)) {
			throw new CompXMLFileException(String.format("文件：%s 不存在！", xmlPath));
		}

		Path newXmlPath = xmlPath.getParent().resolve(
				Paths.get(newName + ".xml"));

		if (!newXmlPath.equals(xmlPath)) {
			if (Files.exists(newXmlPath)) {
				throw new CompXMLNodeAlreadyExistsException(String.format(
						"文件名：%s 已存在！", newXmlPath.getFileName()));
			}
		}

		CompNode node = parser.decode(xmlPath);
		node.setId(newName);
		if (type != null && !type.trim().equals("")) {
			node.getPayload().setType(type);
		}
		if (implementClass != null && !implementClass.trim().equals("")) {
			node.getPayload().setImplementClass(implementClass);
			ObjectMapper mapper = new ObjectMapper();
			node.getChildren().stream().forEach(new Consumer<CompNode>() {
				@Override
				public void accept(CompNode child) {
					JsonNode config = child.getPayload().getConfig();
					try {
						Map<String, Object> configs = mapper.readValue(config,
								new TypeReference<Map<String, Object>>() {
								});
						List<Map<String, Object>> params = (List<Map<String, Object>>) configs
								.get("params");
						List<Map<String, Object>> newParams = params
								.stream()
								.map(new Function<Map<String, Object>, Map<String, Object>>() {
									@Override
									public Map<String, Object> apply(
											Map<String, Object> m) {
										if (m.get("key")
												.toString()
												.equals(ComponentConfiguration.PARAMS_CLASS_KEY_VALUE)) {
											m.put(ComponentConfiguration.PARAMS_VALUE,
													implementClass);
										}
										return m;
									}
								}).collect(Collectors.toList());
						configs.put("params", newParams);
						child.getPayload().setConfig(
								mapper.valueToTree(configs));
						;
					} catch (IOException e) {
						// TODO 自动生成的 catch 块
						e.printStackTrace();
						throw new RuntimeException("修改子节点config信息失败", e);
					}
					child.getPayload().setImplementClass(implementClass);
				}
			});
		}
		Document xmlDoc = parser.encode(node);
		deleteXML(xmlPath);
		writeXMLDoc(xmlDoc, newXmlPath);
	}

	/**
	 * 变更xml文件名，连同根节点id名一同修改
	 * 
	 * @param newName
	 *            新的文件名（根节点id名），不包括后缀名
	 * @param xmlPath
	 *            原来的xml文件路径
	 * @throws CompXMLFileException
	 *             当原文件不存在时抛出
	 * @throws CompXMLNodeAlreadyExistsException
	 *             当新的文件名已存在时抛出
	 */
	public void updateXML(String newName, Path xmlPath)
			throws CompXMLFileException, CompXMLNodeAlreadyExistsException {
		this.updateXML(newName, null, xmlPath);
	}

	private void writeXMLDoc(Document xml, Path xmlPath) {
		try {
			Files.write(xmlPath, xml.outerHtml().getBytes("UTF-8"));
		} catch (IOException e) {
			throw new CompXMLFileException(e.getMessage(), e);
		}
	}

	private Set<String> getChildrenIds(CompNode rootNode) {
		return rootNode.getChildren().stream()
				.map(new Function<CompNode, String>() {
					@Override
					public String apply(CompNode t) {
						return t.getId();
					}
				}).collect(Collectors.toSet());
	}

	/**
	 * 2018.11.12 添加 修改一个xml文件的名字，即分类
	 * 
	 * @param rootNode
	 *            新的节点
	 * @param before
	 *            旧名字
	 * @param xmlPath
	 */
	public void updateupdateXML(CompNode rootNode, Path xmlPath) {
		if (!Files.exists(xmlPath)) {
			throw new CompXMLFileException(String.format("分类 {%s} 不存在！",
					xmlPath.getFileName().toString().replace(".xml", "")));
		}
		Path newXmlPath = xmlPath.getParent().resolve(
				Paths.get(rootNode.getId() + ".xml"));

		if (!newXmlPath.equals(xmlPath)) {
			if (Files.exists(newXmlPath)) {
				throw new CompXMLNodeAlreadyExistsException(String.format(
						"分类 {%s} 已存在！", rootNode.getId()));
			}
		}
		CompNode oldCompTree = parser.decode(xmlPath);
		rootNode.setChildren(oldCompTree.getChildren());
		Document xmlDoc = parser.encode(rootNode);
		deleteXML(xmlPath);
		writeXMLDoc(xmlDoc, newXmlPath);
	}

	public static void main(String[] args) throws Exception {
		CompProcesser processer = new CompProcesser();
		Path xmlPath = Paths.get("C:\\Users\\14064\\Desktop\\测试.xml");
		CompNode node = new CompXMLParser().decode(xmlPath);
		node.setChildren(node.getChildren().subList(0, 1));
		String preId = node.getChildren().get(0).getId();
		node.getChildren().get(0).setId("another");

		processer.updateNode(node, preId, xmlPath);
	}

}
