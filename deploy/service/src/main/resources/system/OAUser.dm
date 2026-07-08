<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="OAUser">
    <url id="getUserMsg" description="获取oa用户列表">
        <![CDATA[
          	{
                "interface": "http://oa.sunsheen.cn/OA5.0/data/GridData.svt?sqlid=Emp_post.selectEmpInfo",
                "params":{
                    "start":$P.start,
                    "limit":$P.limit,
                    "emp_name":"$P.emp_name",
                    "org_name":"$P.org_name",
                    "account":"$P.account"
                },
                "method": "get"
            }
        ]]>
    </url>
</sqlMap>