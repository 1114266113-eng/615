/**
 * 该文件为向流程图中添加菜单时使用。文件名PM_EXT_MEMU.js为关键字名，不能修改为其他值。
 * 每一个数组项为一个json键值对:
 * 			id-为菜单项的key值，在PM_EXT.js中应该为其实现具体的菜单执行功能(MENU节点);
 * 			ics-为菜单项的图标相对路径;
 * 			text-为菜单的显示名称;
 * 			target-为菜单显示的目标对象（N-只在节点上显示,P-只在流程图上显示）
 * 有问题联系:xiao.hui@sunsheen.cn
 */

[
//{
	//id:"redoExt",ics:"com/sunsheen/jfids/pm/css/img/details.png",text:"重做",target:"N"
//},
{
	id:"property",ics:"com/sunsheen/jfids/pm/css/img/property.png",text:"作业运行信息",target:"N"
}
//,
//{
//	id:"showInstanceDetail",ics:"com/sunsheen/jfids/pm/css/img/details.png",text:"作业流实例菜单",target:"P"
//}
]