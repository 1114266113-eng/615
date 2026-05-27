package com.sunsheen.hkbdp.hkdshare.servicecommon;

import java.lang.reflect.Method;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;

import org.jboss.seam.ScopeType;
import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.Scope;
import org.jboss.seam.annotations.remoting.WebRemote;

import com.sunsheen.jfids.system.config.Configs;

@Name("com.sunsheen.hkbdp.hkdshare.servicecommon.RecordSysLog")
@Scope(ScopeType.SESSION)
@Entity
// 说明该类是实体类
@Table(name = "t_handle")
// 说明该类映射的是表t_handle
public class RecordSysLog {

	private static String A = null;
	private static String B = null;
	private static String C = null;
	private static String D = null;
	private static String E = null;
	private static String F = null;
	private static String G = null;

	/**
	 * 
	 * @param model_name
	 *            模块名称
	 * @param handle_type
	 *            操作类型 （0：新增；1：修改；2：删除）
	 * @param handle_name
	 *            操作名（新增或修改或删除）
	 * @param describes
	 *            操作详细说明
	 * @param handle_target
	 *            操作目标（指操作的对象，即表名）
	 * @param marjoy_key
	 *            操作表的主键值
	 * @param status
	 *            操作状态（成功/失败） @
	 */
	static String model_name;
	static String handle_type;
	static String handle_name;
	static String describes;
	static String handle_target;
	static String marjoy_key;
	static String status;

	public String getmodel_name() {
		return model_name;
	}

	public static String setmodel_name(String model_name) {
		return model_name = model_name;
	}

	public String gethandle_type() {
		return handle_type;
	}

	public void sethandle_type(String handle_type) {
		this.handle_type = handle_type;
	}

	public String gethandle_name() {
		return this.handle_name;
	}

	public void sethandle_name(String handle_name) {
		this.handle_name = handle_name;
	}

	public String getdescribes() {
		return this.describes;
	}

	public void setdescribes(String describes) {
		this.describes = describes;
	}

	public String gethandle_target() {
		return handle_target;
	}

	public void sethandle_target(String handle_target) {
		this.handle_target = handle_target;
	}

	@Id
	// 说明该属性映射的是表t_handle的主键
	@Column(name = "marjoy_key", unique = true, nullable = false)
	public String getmarjoy_key() {
		return marjoy_key;
	}

	public void setmarjoy_key(String marjoy_key) {
		this.marjoy_key = marjoy_key;
	}

	public String getstatus() {
		return status;
	}

	public void setstatus(String status) {
		this.status = status;
	}

	public static String getItem(String item, String model_name,
			String handle_type, String handle_name, String describes,
			String handle_target, String marjoy_key, String status) {
		if (item.equals("model_name")) {
			return model_name;
		} else if (item.equals("handle_type")) {
			return handle_type;
		} else if (item.equals("handle_name")) {
			return handle_name;
		} else if (item.equals("describes")) {
			return describes;
		} else if (item.equals("handle_target")) {
			return handle_target;
		} else if (item.equals("marjoy_key")) {
			return marjoy_key;
		} else if (item.equals("status")) {
			return status;
		}

		return null;
	}

	@WebRemote
	public static boolean equals(String model_name, String handle_type,
			String handle_name, String describes, String handle_target,
			String marjoy_key, String status) {
		try {
			boolean isEquals = false;
			if (Configs.get("SysLog.path") != null) {

				// com.sunsheen.gbd.test.Test foo = new
				// com.sunsheen.gbd.test.Test();
				// Class clazz = foo.getClass();
				Class clazz = Class.forName(Configs.get("SysLog.path"));
				Object foo = clazz.newInstance();
				if (Configs.get("SysLog.A") != null
						|| Configs.get("SysLog.B") != null
						|| Configs.get("SysLog.C") != null
						|| Configs.get("SysLog.D") != null
						|| Configs.get("SysLog.E") != null
						|| Configs.get("SysLog.F") != null
						|| Configs.get("SysLog.G") != null) {
					A = getItem(Configs.get("SysLog.A"), model_name,
							handle_type, handle_name, describes, handle_target,
							marjoy_key, status);
					B = getItem(Configs.get("SysLog.B"), model_name,
							handle_type, handle_name, describes, handle_target,
							marjoy_key, status);
					C = getItem(Configs.get("SysLog.C"), model_name,
							handle_type, handle_name, describes, handle_target,
							marjoy_key, status);
					D = getItem(Configs.get("SysLog.D"), model_name,
							handle_type, handle_name, describes, handle_target,
							marjoy_key, status);
					E = getItem(Configs.get("SysLog.E"), model_name,
							handle_type, handle_name, describes, handle_target,
							marjoy_key, status);
					F = getItem(Configs.get("SysLog.F"), model_name,
							handle_type, handle_name, describes, handle_target,
							marjoy_key, status);
					G = getItem(Configs.get("SysLog.G"), model_name,
							handle_type, handle_name, describes, handle_target,
							marjoy_key, status);
					System.out.println("参数A=" + A);
					System.out.println("参数B=" + B);
					System.out.println("参数C=" + C);
					System.out.println("参数D=" + D);
					System.out.println("参数E=" + E);
					System.out.println("参数F=" + F);
					System.out.println("参数G=" + G);
					if (A != null && B == null) {
						Method m1 = clazz.getMethod(
								Configs.get("SysLog.object"), String.class);
						m1.invoke(foo, A);
						System.out.println("记录日志函数参数个数为1");
					} else if (A != null && B != null && C == null) {
						Method m2 = clazz.getMethod(
								Configs.get("SysLog.object"), String.class,
								String.class);
						m2.invoke(foo, A, B);
						System.out.println("记录日志函数参数个数为2");
					}

					else if (A != null && B != null && C != null && D == null) {
						Method m3 = clazz.getMethod(
								Configs.get("SysLog.object"), String.class,
								String.class, String.class);
						m3.invoke(foo, A, B, C);
						System.out.println("记录日志函数参数个数为3");
					} else if (A != null && B != null && C != null && D != null
							&& E == null) {
						Method m4 = clazz.getMethod(
								Configs.get("SysLog.object"), String.class,
								String.class, String.class, String.class);
						m4.invoke(foo, A, B, C, D);
						System.out.println("记录日志函数参数个数为4");
					} else if (A != null && B != null && C != null && D != null
							&& E != null && F == null) {
						Method m5 = clazz.getMethod(
								Configs.get("SysLog.object"), String.class,
								String.class, String.class, String.class,
								String.class);
						m5.invoke(foo, A, B, C, D, E);
						System.out.println("记录日志函数参数个数为5");
					} else if (A != null && B != null && C != null && D != null
							&& E != null && F != null && G == null) {
						Method m6 = clazz.getMethod(
								Configs.get("SysLog.object"), String.class,
								String.class, String.class, String.class,
								String.class, String.class);
						m6.invoke(foo, A, B, C, D, E, F);
						System.out.println("记录日志函数参数个数为6");
					} else if (A != null && B != null && C != null && D != null
							&& E != null && F != null && G != null) {
						Method m7 = clazz.getMethod(
								Configs.get("SysLog.object"), String.class,
								String.class, String.class, String.class,
								String.class, String.class, String.class);
						m7.invoke(foo, A, B, C, D, E, F, G);
						System.out.println("记录日志函数参数个数为7");
					} else if (A == null && B == null && C == null && D == null
							&& E == null && F == null && G == null) {
						Method m0 = clazz.getMethod(Configs
								.get("SysLog.object"));
						m0.invoke(foo);
						System.out.println("记录日志函数参数个数为0");

					}

					isEquals = true;
				}
				;

				while (Configs.get("SysLog.path") == null) {
					System.out.println("请调用其他记录日志的方法");
				}
			}
			return isEquals;

		} catch (Exception e) {
			e.printStackTrace();
			return false;
		}
	}
}
