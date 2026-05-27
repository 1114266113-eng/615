package com.sunsheen.hkbdp.hkdi.common.filecommon;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;


/**
 * 根据域映射关系，解析Html，并转换为HBase中的表记录
 * 
 * @author manlier
 *
 */
public class HtmlFileVariable {
	
	private Set<String> selectors = new HashSet<>();
	private List<Map<String,Object>> listmap = new ArrayList<Map<String,Object>>();
	private List<Map<String,Object>> rules = new ArrayList<Map<String,Object>>();
	private Pattern pattern = Pattern.compile("^attr=([^\\s]*)");
	
	private Document document;
	
	public HtmlFileVariable(Path filePath) throws IOException {
		document = Jsoup.parse(filePath.toFile(), null);
	}
	
	public List<Map<String, Object>> parse(List<Map<String, Object>> fieldMappingList) {
		clear();
		rules = getRules(fieldMappingList);
		selectors = getAllSelectors(rules);
		listmap = getAllValues(rules);
		return listmap;
	}
	
	public List<Map<String, Object>> getValues() {
		return listmap;
	}
	
	public Set<String> getSelectors() {
		return selectors;
	}
	
	public List<Map<String, Object>> getRules(List<Map<String, Object>> fieldMappingList) {
		 return fieldMappingList.parallelStream().map(new Function<Map<String, Object>, Map<String, Object>>() {
			 
			public Map<String, Object> apply(Map<String, Object> t) {
				Map<String, Object> rule = new HashMap<>();
				rule.put("select_field", t.get("source_field"));
				rule.put("selector", t.get("location").toString().trim().replaceAll("\\s+", " "));
				rule.put("target_field", t.get("target_field"));
				rule.put("familyName", t.get("target_field_type"));
				return rule;
			}
		}).collect(Collectors.toList());
	}
	
	private Set<String> getAllSelectors(List<Map<String, Object>> rules) {
		return rules.parallelStream().map(new Function<Map<String, Object>,String>() {

			@Override
			public String apply(Map<String, Object> t) {
				return t.get("selector").toString().replaceAll("( > )", " ");
			}
		}).collect(Collectors.toSet());
	}
	
	private List<Map<String, Object>> getAllValues(List<Map<String,Object>> rules) {
		return rules.parallelStream().flatMap(new Function<Map<String, Object>, Stream<? extends Map<String, Object>>>() {

			public Stream<? extends Map<String, Object>> apply(
					Map<String, Object> rule) {
				return getValueByRule(rule);
			}
		}).collect(Collectors.toList());
	}
	
	private Stream<Map<String, Object>> getValueByRule(Map<String, Object> rule){
		Elements elements = document.select(rule.get("selector").toString());
		
		String selectField = rule.get("select_field").toString().trim();
		Matcher matcher = pattern.matcher(selectField);
		boolean attributeKey = matcher.matches();
		return elements.parallelStream().map(new Function<Element, Map<String,Object>>() {

			public Map<String, Object> apply(Element t) {
				Map<String, Object> value = new HashMap<>();
				String uuid = UUID.randomUUID().toString().replaceAll("-", "").substring(0, 32);
				value.put("rowKey", uuid);
				value.put("familyName", rule.get("familyName"));
				value.put("qualifier", rule.get("target_field"));
				value.put("value", attributeKey ? t.attr(matcher.group(1)) : selectField.equals("html") ? t.html() : t.text());
				return value;
			}
		});
	}
	
	public void clear() {
		rules.clear();
		selectors.clear();
		listmap.clear();
	}
	
	public static void main(String[] args) throws Exception {
		Path htmlPath = Paths.get("C:\\Users\\14902\\Desktop\\sina.html");
		Map<String, Object> rule = new HashMap<>();
		rule.put("location", "div.article");
		rule.put("source_field", "text");
		rule.put("target_field", "paragraph");
		rule.put("familyName", "info");
		
		Map<String, Object> rule2 = new HashMap<>();
		rule2.put("location", "div.article   img");
		rule2.put("source_field", "attr=data-mcesrc");
		rule2.put("target_field", "imgs");
		rule2.put("familyName", "info");
		
		HtmlFileVariable variable = new HtmlFileVariable(htmlPath);
		variable.parse(Arrays.asList(rule, rule2));
		List<Map<String, Object>> result = variable.getValues();
		System.out.println(result);
		
		Set<String> selectors = variable.getSelectors();
		
		System.out.println(selectors);
	}

}
