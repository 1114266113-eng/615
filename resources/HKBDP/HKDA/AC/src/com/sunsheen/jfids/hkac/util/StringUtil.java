package com.sunsheen.jfids.hkac.util;

/**
 * @Author: Veir
 * @Despriction:
 * @Date: Created at 2018/9/21 16:10
 * @Modify by:
 */
public class StringUtil {
    public static boolean isEmpty(String data){
        return data == null || "".equals(data.trim());
    }

    public static boolean isNotEmpty(String data){
        return !isEmpty(data);
    }

    public static String requireNonNull(String str, String message){
        if (isEmpty(str)){
            throw new NullPointerException(message);
        }
        return str;
    }
    public static String requireNonNull(String str){
        if (isEmpty(str)){
            throw new NullPointerException();
        }
        return str;
    }
}
