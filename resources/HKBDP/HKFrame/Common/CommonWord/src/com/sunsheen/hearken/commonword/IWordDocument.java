package com.sunsheen.hearken.commonword;

import java.util.List;
import java.util.Map;

public interface IWordDocument {
	public void start(String filePath);
	public void replaceAll(Map<String, Object> params);
	public void writeTable(int tableIndex, List<String[]> params);
	public void finish(String filePath);

}
