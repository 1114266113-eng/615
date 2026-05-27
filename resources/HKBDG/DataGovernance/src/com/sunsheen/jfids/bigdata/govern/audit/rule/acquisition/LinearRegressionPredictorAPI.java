package com.sunsheen.jfids.bigdata.govern.audit.rule.acquisition;

import java.util.HashMap;
import java.util.Map;

import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.QueryParam;
import javax.ws.rs.core.MediaType;

import org.jboss.seam.annotations.Name;

@Name("LinearRegressionPredictorAPI")
@Path("LinearRegressionPredictor")
public class LinearRegressionPredictorAPI {
	 private double slope;
	    private double intercept;
	@SuppressWarnings("unchecked")
	@GET
	@Path("/predict")
	@Produces(MediaType.APPLICATION_JSON)
	public Map<String,Object> predict(@QueryParam("dataStr") String dataStr) {
		Map<String, Object> ret= new HashMap();
		if(dataStr == null){
			ret.put("retmsg", "操作失败，错误原因：未获取训练数据！");
        	ret.put("retcode", "0");
		}
        try{
		double[] history = convertStrToArr(dataStr);
//		double[] history = {1.5, 2.5, 5.5, 8.5, 12.5};
        LinearRegressionPredictorAPI predictor = new LinearRegressionPredictorAPI();
        predictor.train(history);
        double nextValue0 = predictor.predictNext(history.length+1);
        double nextValue1 = predictor.predictNext(history.length+2);
        System.out.println("预测第" + (history.length + 1) + "个值为: " + nextValue0);
        System.out.println("预测第" + (history.length + 2) + "个值为: " + nextValue1);
        ret.put("retmsg", "操作成功");
		ret.put("retcode", "1");
        ret.put("ret0", nextValue0);
        ret.put("ret1", nextValue1);
        }catch(Exception e){
        	ret.put("retmsg", "操作失败，错误原因："+e.getMessage());
        	ret.put("retcode", "0");
        	e.printStackTrace();
        }
		return ret;
	}
	public void train(double[] historyData) {
        int n = historyData.length;
        double sumX = 0, sumY = 0, sumXY = 0, sumXX = 0;

        // 将时间作为x轴（1,2,3...n），历史数据作为y轴
        for (int i = 0; i < n; i++) {
            sumX += (i + 1);
            sumY += historyData[i];
            sumXY += (i + 1) * historyData[i];
            sumXX += (i + 1) * (i + 1);
        }

        this.slope = (n * sumXY - sumX * sumY) / (n * sumXX - sumX * sumX);
        this.intercept = (sumY - slope * sumX) / n;
    }

    // 预测下一个值（第n+1个）
    public double predictNext(int n) {
        return slope * n + intercept;
    }

    public static double[] convertStrToArr(String input) {
        // 按逗号分割字符串并去除空格
        String[] parts = input.split("\\s*,\\s*");
        double[] result = new double[parts.length];
        
        // 顺序转换每个部分为double
        for (int i = 0; i < parts.length; i++) {
            result[i] = Double.parseDouble(parts[i]);
        }
        return result;
    }
    public static void main(String[] args) {
        // 示例：用前5个数据点预测第6个
        double[] history = {1.5, 2.5, 5.5, 8.5, 12.5};
        LinearRegressionPredictorAPI predictor = new LinearRegressionPredictorAPI();
        predictor.train(history);
        
        double nextValue = predictor.predictNext(history.length);
        System.out.println("预测第" + (history.length + 1) + "个值为: " + nextValue);
    }

}
