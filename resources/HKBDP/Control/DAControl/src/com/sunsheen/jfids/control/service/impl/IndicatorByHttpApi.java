package com.sunsheen.jfids.control.service.impl;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import org.apache.http.HttpEntity;
import org.apache.http.client.ClientProtocolException;
import org.apache.http.client.config.RequestConfig;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.util.EntityUtils;

import com.sunsheen.jfids.system.config.Configs;

public class IndicatorByHttpApi {
	

	/**
	 * 获取调用的外部系统的基础url
	 * @param system
	 * @return
	 */
	public String getBaseUrl(String system){
		//配置文件名称为：   IndiMonBaseConfig
		return Configs.get("IndiMonBaseConfig."+system);
	}
	
	
	/**
	 * 获取完整请求url
	 * @param system
	 * @param reqUrl
	 * @return
	 */
	public String getFullUrl(String system,String reqUrl){
		String fullUrl = getBaseUrl(system)+reqUrl;
		System.out.println("fullUrl="+fullUrl);
		return fullUrl;
	}
	
	/**
	 * 获取认证信息
	 * @param system
	 * @return
	 */
	public String getAuthorizationBasic(String system){
		return Configs.get("IndiMonBaseConfig."+system+"_authorizationBasic");
	}
	
	/**
	 * 获取httpclirnt相关的时间值
	 * @param cfgName
	 * @return
	 */
	public int getHttpTimes(String cfgName){
		return Integer.parseInt(Configs.get("IndiMonBaseConfig."+cfgName));
	}
	
	public Map<String,Object> getData(Map<String,Object> data){
		Map<String, Object> result = new HashMap<String, Object>();
		
		String responMsg = "";
		String responCode = "";
		
		CloseableHttpClient httpClient = null;
        CloseableHttpResponse response = null;
        
        try {
            // 通过址默认配置创建一个httpClient实例
            httpClient = HttpClients.createDefault();
            // 创建httpGet远程连接实例
            HttpGet httpGet = new HttpGet(getFullUrl(data.get("system").toString(),data.get("reqUrl").toString()));
            // 设置请求头信息，鉴权

            httpGet.setHeader("Authorization", getAuthorizationBasic(data.get("system").toString()));
            // 设置配置请求参数
            RequestConfig requestConfig = RequestConfig.custom().setConnectTimeout(getHttpTimes("connectTimeout"))// 连接主机服务超时时间
                    .setConnectionRequestTimeout(getHttpTimes("connectionRequestTimeout"))// 请求超时时间
                    .setSocketTimeout(getHttpTimes("socketTimeout"))// 数据读取超时时间
                    .build();
            // 为httpGet实例设置配置
            // httpGet.setConfig(requestConfig);
            // 执行get请求得到返回对象
            response = httpClient.execute(httpGet);
            
            // 通过返回对象获取返回数据
            HttpEntity entity = response.getEntity();
            // 通过EntityUtils中的toString方法将结果转换为字符串
            responMsg = EntityUtils.toString(entity);
            responCode = response.getStatusLine().toString();
            
            result.put("retData", responMsg);
            result.put("retCode", responCode);
            
        } catch (ClientProtocolException e) {
            e.printStackTrace();
        } catch (IOException e) {
            e.printStackTrace();
        } finally {
            // 关闭资源
            if (null != response) {
                try {
                    response.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
            if (null != httpClient) {
                try {
                    httpClient.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }
        return result;
	}
}
