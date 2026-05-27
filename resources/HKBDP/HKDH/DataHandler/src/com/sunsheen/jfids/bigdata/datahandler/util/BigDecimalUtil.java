package com.sunsheen.jfids.bigdata.datahandler.util;



import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;


public class BigDecimalUtil {
	
	public static void main(String[] args) {
		float d1 = 4.3f;
		float d2 = 4.2f;
//		double d1 = 4.3;
//		double d2 = 4.2;
		
//		float c = sub(d1, d2);
	}
	
	/**
	 * double数保留两位小数点
	 * @param d
	 * @return
	 */
	public static String retainDecimal(double d) {
		final DecimalFormat formater = new DecimalFormat("0.00");
		formater.setRoundingMode(RoundingMode.FLOOR);
		String result = formater.format(Double.toString(d));
		return result;
	}
	
	/**
	 * float数保留两位小数点
	 * @param d
	 * @return
	 */
	public static String retainDecimal(float d) {
		final DecimalFormat formater = new DecimalFormat("0.00");
		formater.setRoundingMode(RoundingMode.FLOOR);
		String result = formater.format(Float.toString(d));
		return result;
	}
	
	  /**  
     * 对double数据进行取精度.  
     * @param value  double数据.  
     * @param scale  精度位数(保留的小数位数).  
     * @param roundingMode  精度取值方式.  
     * @return 精度计算后的数据.  
     */  
    public static double round(double value, int scale, 
             int roundingMode) {   
    	BigDecimal bd = new BigDecimal(Double.toString(value));   
    	bd = bd.setScale(scale, roundingMode);
        double d = bd.doubleValue();   
        bd = null;   
        return d;   
    }   
    
	  /**  
     * 对float数据进行取精度.  
     * @param value  double数据.  
     * @param scale  精度位数(保留的小数位数).  
     * @param roundingMode  精度取值方式.  
     * @return 精度计算后的数据.  
     */  
    public static float round(float value, int scale, 
             int roundingMode) {   
    	BigDecimal bd = new BigDecimal(Float.toString(value));   
    	bd = bd.setScale(scale, roundingMode);
        float d = bd.floatValue();   
        bd = null;   
        return d;   
    }   
    
     /** 
     * double 相加 
     * @param d1 
     * @param d2 
     * @return 
     */ 
    public static double sum(double d1,double d2){ 
        BigDecimal bd1 = new BigDecimal(Double.toString(d1)); //必须用Double.toString初始化BigDecimal,否则出错
        BigDecimal bd2 = new BigDecimal(Double.toString(d2)); 
        return bd1.add(bd2).doubleValue(); 
    } 
    
    /** 
    * float 相加 
    * @param d1 
    * @param d2 
    * @return 
    */ 
   public static float sum(float d1,float d2){ 
       BigDecimal bd1 = new BigDecimal(Float.toString(d1)); 
       BigDecimal bd2 = new BigDecimal(Float.toString(d2)); 
       return bd1.add(bd2).floatValue(); 
   } 
 
 
    /** 
     * double 相减 
     * @param d1 
     * @param d2 
     * @return 
     */ 
    public static double sub(double d1,double d2){ 
        BigDecimal bd1 = new BigDecimal(Double.toString(d1)); 
        BigDecimal bd2 = new BigDecimal(Double.toString(d2)); 
        return bd1.subtract(bd2).doubleValue(); 
    } 
    
    /** 
     * float 相减 
     * @param d1 
     * @param d2 
     * @return 
     */ 
    public static float sub(float d1,float d2){ 
        BigDecimal bd1 = new BigDecimal(Float.toString(d1)); 
        BigDecimal bd2 = new BigDecimal(Float.toString(d2)); 
        return bd1.subtract(bd2).floatValue(); 
    }
 
    /** 
     * double 乘法 
     * @param d1 
     * @param d2 
     * @return 
     */ 
    public static double mul(double d1,double d2){ 
        BigDecimal bd1 = new BigDecimal(Double.toString(d1)); 
        BigDecimal bd2 = new BigDecimal(Double.toString(d2)); 
        return bd1.multiply(bd2).doubleValue(); 
    } 
    
    /** 
     * float 乘法 
     * @param d1 
     * @param d2 
     * @return 
     */ 
    public static double mul(float d1,float d2){ 
        BigDecimal bd1 = new BigDecimal(Float.toString(d1)); 
        BigDecimal bd2 = new BigDecimal(Float.toString(d2)); 
        return bd1.multiply(bd2).floatValue(); 
    } 
 
 
    /** 
     * double 除法 
     * @param d1 
     * @param d2 
     * @param scale 四舍五入 小数点位数 
     * @return 
     */ 
    public static double div(double d1,double d2,int scale, int roundingMode){ 
        //  当然在此之前，你要判断分母是否为0，   
        //  为0你可以根据实际需求做相应的处理 
        BigDecimal bd1 = new BigDecimal(Double.toString(d1)); 
        BigDecimal bd2 = new BigDecimal(Double.toString(d2)); 
        return bd1.divide(bd2,scale,roundingMode).doubleValue(); 
    } 
    
    /** 
     * float 除法 
     * @param d1 
     * @param d2 
     * @param scale 四舍五入 小数点位数 
     * @return 
     */ 
    public static float div(float d1,float d2,int scale, int roundingMode){ 
        //  当然在此之前，你要判断分母是否为0，   
        //  为0你可以根据实际需求做相应的处理 
        BigDecimal bd1 = new BigDecimal(Float.toString(d1)); 
        BigDecimal bd2 = new BigDecimal(Float.toString(d2)); 
        return bd1.divide(bd2,scale,roundingMode).floatValue(); 
    }
    
    /**
     * double 除法 默认用ROUND_FLOOR作为保留模式
     * @param d1
     * @param d2
     * @param scale
     * @return
     */
    public static double div(double d1,double d2,int scale){ 
    	return div(d1, d2, scale, BigDecimal.ROUND_FLOOR);
    }
    
    /**
     * float 除法 默认用ROUND_FLOOR作为保留模式
     * @param d1
     * @param d2
     * @param scale
     * @return
     */
    public static float div(float d1,float d2,int scale){ 
    	return div(d1, d2, scale, BigDecimal.ROUND_FLOOR);
    }
    
    /**
     * double 取余
     * @param d1
     * @param d2
     * @param scale
     * @return
     */
    public static double divideAndRemainder(double d1,double d2){ 
        BigDecimal bd1 = new BigDecimal(Double.toString(d1)); 
        BigDecimal bd2 = new BigDecimal(Double.toString(d2)); 
    	return bd1.remainder(bd2).doubleValue();
    }
    
    /**
     * float 取余
     * @param d1
     * @param d2
     * @param scale
     * @return
     */
    public static float divideAndRemainder(float d1,float d2){ 
        BigDecimal bd1 = new BigDecimal(Float.toString(d1)); 
        BigDecimal bd2 = new BigDecimal(Float.toString(d2)); 
    	return bd1.remainder(bd2).floatValue();
    }
}
