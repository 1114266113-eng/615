package com.sunsheen.hearken.hkbdst.filein.componnet.http;

import java.io.IOException;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.jsoup.select.Elements;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.Jsoup;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.sunsheen.hearken.hkbdst.filein.componnet.BdstInFileConfig;
import com.sunsheen.hearken.hkbdst.filein.componnet.FileInfo;
import com.sunsheen.jfids.system.bizass.annotation.BixComponentPackage;
import com.sunsheen.jfids.system.bizass.annotation.Component;
import com.sunsheen.jfids.system.bizass.annotation.ParamItem;
import com.sunsheen.jfids.system.bizass.annotation.Params;
import com.sunsheen.jfids.system.bizass.annotation.ReturnItem;
import com.sunsheen.jfids.system.bizass.annotation.Returns;
import com.sunsheen.jfids.system.bizass.annotation.WebRemote;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;

/**
 * HTTP获取文件列表组件
 */
@Service("HTTPGetFileListComponent")
@BixComponentPackage(dirname = "hkbdst/filein", type = "SYSTEM")
public class HTTPGetFileListComponent extends ABaseComponent {

    private static final Logger logger = LoggerFactory.getLogger(HTTPGetFileListComponent.class);

    @Override
    @WebRemote
    @Component(name = "HTTPGetFileListComponent", memo = "HTTP 获取文件组件", type = "data")
    @Params({
        @ParamItem(type = "com.sunsheen.hearken.hkbdst.filein.componnet.BdstInFileConfig", name = "tableConfig", comment = "配置信息")
    })
    @Returns({
        @ReturnItem(type = "java.util.List", name = "result", comment = "获取文件列表结果")
    })
    public Object run(Map param) {
        // String dirUrl = "http://172.18.195.253/中西数据资源/01西医数据资源/01现代书籍/";
        BdstInFileConfig tableConfig = (BdstInFileConfig) param.get("tableConfig");
        String dirUrl = tableConfig.getSource_file_path();
        //是否递归获取，0为是，1为否
        String is_contain_sub_directory = tableConfig.getIs_contain_sub_directory();
        
        if (dirUrl == null || dirUrl.isEmpty()) {
            logger.error("dirUrl 不能为空");
            return new ArrayList<FileInfo>();
        }
        
        // 确保URL以/结尾
        if (!dirUrl.endsWith("/")) {
            dirUrl = dirUrl + "/";
        }
        
        // 对URL进行编码处理
        String encodedUrl = encodeUrl(dirUrl);
        // 示例：非递归获取
        if (is_contain_sub_directory.equals("1")) {
            return listFiles(encodedUrl, dirUrl);
        }
        // 示例：递归获取
        List<FileInfo> files = listFilesRecursive(encodedUrl, dirUrl);
        logger.info("递归获取完成，共 {} 个文件", files.size());

        return files;
    }

    /**
     * 非递归获取目录下的文件列表（仅当前层级）
     *
     * @param encodedDirUrl 编码后的目录URL（用于访问）
     * @param rawDirUrl 原始目录URL（用于显示）
     * @return List<FileInfo> 文件列表
     */
    public List<FileInfo> listFiles(String encodedDirUrl, String rawDirUrl) {
        List<FileInfo> fileList = new ArrayList<>();
        try {
            Document doc = Jsoup.connect(encodedDirUrl)
                    .timeout(30000)
                    .userAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
                    .get();

            // 首先尝试从pre标签中解析（Apache/Nginx目录列表格式）
            Elements preElements = doc.select("pre");
            if (!preElements.isEmpty()) {
                for (Element pre : preElements) {
                    // 获取pre标签中的所有a标签
                    Elements links = pre.select("a[href]");
                    for (Element link : links) {
                        String href = link.attr("href");
                        // 跳过父目录链接
                        if (href.equals("../") || href.equals("..") || href.isEmpty()) {
                            continue;
                        }
                        
                        // 从href提取文件名
                        String name = extractFileNameFromHref(href);
                        if (name == null || name.isEmpty()) {
                            continue;
                        }
                        
                        // 获取链接后的文本（包含日期和大小）
                        String siblingText = link.nextSibling() != null ? link.nextSibling().toString() : "";
                        
                        // 解析日期和大小
                        String dateStr = "";
                        String sizeStr = "";
                        
                        // 尝试匹配日期和大小格式：" 14-Aug-2020 15:54 109175 "
                        Pattern pattern = Pattern.compile("\\s+(\\d{1,2}-[A-Za-z]{3}-\\d{4}\\s+\\d{1,2}:\\d{2})\\s+([\\d\\-]+)\\s*");
                        Matcher matcher = pattern.matcher(siblingText);
                        if (matcher.find()) {
                            dateStr = matcher.group(1);
                            sizeStr = matcher.group(2);
                        }
                        
                        // 判断是否为目录
                        boolean isDir = name.endsWith("/");
                        
                        // 构建完整路径
                        String path = buildPath(encodedDirUrl, href);
                        
                        FileInfo fileInfo = new FileInfo();
                        fileInfo.setName(name);
                        fileInfo.setPath(path);
                        fileInfo.setDirectory(rawDirUrl);
                        fileInfo.setModifyTime(parseDate(dateStr).getTime());
                        fileInfo.setSize(sizeStr);
                        fileInfo.setIsDirectory(isDir);
                        
                        fileList.add(fileInfo);
                    }
                }
            }
            
            // 如果pre标签解析没有结果，尝试table格式
            if (fileList.isEmpty()) {
                Elements rows = doc.select("table tr");
                for (Element row : rows) {
                    Elements cols = row.select("td");
                    if (cols.isEmpty()) {
                        cols = row.select("th");
                    }
                    
                    if (cols.size() >= 2) {
                        Element link = cols.first().selectFirst("a[href]");
                        if (link == null) continue;
                        
                        String href = link.attr("href");
                        if (href.equals("../") || href.equals("..") || href.isEmpty()) {
                            continue;
                        }
                        
                        String name = extractFileNameFromHref(href);
                        if (name == null || name.isEmpty()) {
                            continue;
                        }
                        
                        // 尝试从其他列获取日期和大小
                        String dateStr = "";
                        String sizeStr = "";
                        for (int i = 1; i < cols.size(); i++) {
                            String text = cols.get(i).text().trim();
                            if (isDateString(text)) {
                                dateStr = text;
                            } else if (isSizeString(text)) {
                                sizeStr = text;
                            }
                        }
                        
                        boolean isDir = name.endsWith("/");
                        String path = buildPath(encodedDirUrl, href);
                        
                        FileInfo fileInfo = new FileInfo();
                        fileInfo.setName(name);
                        fileInfo.setPath(path);
                        fileInfo.setDirectory(rawDirUrl);
                        fileInfo.setModifyTime(parseDate(dateStr).getTime());
                        fileInfo.setSize(sizeStr);
                        fileInfo.setIsDirectory(isDir);
                        
                        fileList.add(fileInfo);
                    }
                }
            }
            
            // 如果以上都没有结果，尝试直接获取所有a标签
            if (fileList.isEmpty()) {
                Elements links = doc.select("a[href]");
                for (Element link : links) {
                    String href = link.attr("href");
                    if (href.equals("../") || href.equals("..") || href.isEmpty()) {
                        continue;
                    }
                    
                    String name = extractFileNameFromHref(href);
                    if (name == null || name.isEmpty()) {
                        continue;
                    }
                    
                    boolean isDir = name.endsWith("/");
                    String path = buildPath(encodedDirUrl, href);
                    
                    FileInfo fileInfo = new FileInfo();
                    fileInfo.setName(name);
                    fileInfo.setPath(path);
                    fileInfo.setDirectory(rawDirUrl);
                    fileInfo.setIsDirectory(isDir);
                    
                    fileList.add(fileInfo);
                }
            }

        } catch (IOException e) {
            logger.error("获取目录列表失败: {}", encodedDirUrl, e);
        }
        return fileList;
    }

    /**
     * 递归获取目录下的所有文件列表
     *
     * @param encodedDirUrl 编码后的目录URL（用于访问）
     * @param rawDirUrl 原始目录URL（用于显示）
     * @return List<FileInfo> 文件列表
     */
    public List<FileInfo> listFilesRecursive(String encodedDirUrl, String rawDirUrl) {
        List<FileInfo> result = new ArrayList<>();
        listFilesRecursiveHelper(encodedDirUrl, rawDirUrl, result);
        return result;
    }

    private void listFilesRecursiveHelper(String encodedDirUrl, String rawDirUrl, List<FileInfo> result) {
        List<FileInfo> files = listFiles(encodedDirUrl, rawDirUrl);
        for (FileInfo file : files) {
            result.add(file);
            // 如果是目录，递归获取
            if (file.isDirectory()) {
                String subEncodedDirUrl = file.getPath();
                String subRawDirUrl = file.getDirectory() + file.getName();
                listFilesRecursiveHelper(subEncodedDirUrl, subRawDirUrl, result);
            }
        }
    }

    /**
     * 对URL中的中文路径进行编码
     */
    private String encodeUrl(String url) {
        try {
            // 分离协议和主机部分
            int protocolEnd = url.indexOf("://");
            if (protocolEnd == -1) return url;

            String protocol = url.substring(0, protocolEnd + 3);
            String remaining = url.substring(protocolEnd + 3);

            // 分离主机和路径
            int pathStart = remaining.indexOf('/');
            if (pathStart == -1) return url;

            String host = remaining.substring(0, pathStart);
            String path = remaining.substring(pathStart);

            // 对路径中的中文字符和空格进行编码
            StringBuilder encodedPath = new StringBuilder();
            for (char c : path.toCharArray()) {
                if (c == ' ') {
                    // 空格编码为 %20
                    encodedPath.append("%20");
                } else if (c > 127) {
                    // 非ASCII字符使用 URLEncoder
                    encodedPath.append(URLEncoder.encode(String.valueOf(c), "UTF-8"));
                } else {
                    encodedPath.append(c);
                }
            }

            return protocol + host + encodedPath.toString();
        } catch (Exception e) {
            logger.error("URL编码失败: {}", url, e);
            return url;
        }
    }

    /**
     * 从href属性中提取文件名
     */
    private String extractFileNameFromHref(String href) {
        if (href == null || href.isEmpty()) {
            return null;
        }
        try {
            // 移除URL参数
            int queryIndex = href.indexOf('?');
            if (queryIndex > 0) {
                href = href.substring(0, queryIndex);
            }
            // 处理目录（以/结尾的情况）
            boolean isDir = href.endsWith("/");
            if (isDir) {
                // 去掉末尾的/
                href = href.substring(0, href.length() - 1);
            }
            // 获取最后一部分作为文件名
            int lastSlash = href.lastIndexOf('/');
            if (lastSlash >= 0) {
                href = href.substring(lastSlash + 1);
            }
            // URL解码
            href = URLDecoder.decode(href, "UTF-8");
            // 如果是目录，重新加上/
            if (isDir) {
                href = href + "/";
            }
            return href;
        } catch (Exception e) {
            logger.warn("从href提取文件名失败: {}", href, e);
            return null;
        }
    }

    /**
     * 构建完整路径，确保baseUrl和href之间正确拼接
     */
    private String buildPath(String baseUrl, String href) {
        if (baseUrl == null || baseUrl.isEmpty()) {
            return href;
        }
        if (href == null || href.isEmpty()) {
            return baseUrl;
        }
        // 如果href是绝对路径，直接返回
        if (href.startsWith("http://") || href.startsWith("https://")) {
            return href;
        }
        // 确保baseUrl以/结尾，href不以/开头
        StringBuilder path = new StringBuilder(baseUrl);
        if (!baseUrl.endsWith("/") && !href.startsWith("/")) {
            path.append("/");
        }
        // 如果baseUrl以/结尾且href以/开头，去掉href开头的/
        if (baseUrl.endsWith("/") && href.startsWith("/")) {
            href = href.substring(1);
        }
        path.append(href);
        return path.toString();
    }

    /**
     * 解析日期字符串为Date对象
     */
    private Date parseDate(String dateStr) {
        if (dateStr == null || dateStr.isEmpty()) {
            return null;
        }
        try {
            // 尝试多种日期格式
            String[] patterns = {
                "dd-MMM-yyyy HH:mm",
                "yyyy-MM-dd HH:mm:ss",
                "yyyy/MM/dd HH:mm:ss",
                "dd/MM/yyyy HH:mm:ss",
                "MM/dd/yyyy HH:mm:ss"
            };
            for (String pattern : patterns) {
                try {
                    SimpleDateFormat sdf = new SimpleDateFormat(pattern, Locale.ENGLISH);
                    return sdf.parse(dateStr);
                } catch (Exception e) {
                    // 继续尝试下一个格式
                }
            }
        } catch (Exception e) {
            logger.warn("无法解析日期: {}", dateStr);
        }
        return null;
    }

    /**
     * 判断字符串是否为日期格式
     */
    private boolean isDateString(String text) {
        if (text == null || text.isEmpty()) {
            return false;
        }
        return text.matches("\\d{1,2}-[A-Za-z]{3}-\\d{4}\\s+\\d{1,2}:\\d{2}") ||
               text.matches("\\d{4}[-/]\\d{1,2}[-/]\\d{1,2}.*");
    }

    /**
     * 判断字符串是否为文件大小格式
     */
    private boolean isSizeString(String text) {
        if (text == null || text.isEmpty()) {
            return false;
        }
        return text.matches("\\d+") || text.matches("\\d+[\\s\\w]*");
    }
}
