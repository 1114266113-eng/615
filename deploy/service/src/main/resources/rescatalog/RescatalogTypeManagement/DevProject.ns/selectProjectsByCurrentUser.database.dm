<?xml version="1.0" encoding="UTF-8"?>
<sqlMap namespace="DevProject">
    <database id="selectProjectsByCurrentUser" description="" >
        <![CDATA[
            SELECT DISTINCT
                p.PROJECT_ID,
                p.PROJECT_CODE,
                p.PROJECT_NAME,
                p.OWNER_NAME,
                p.MEMO,
                p.PROJECT_STATE
            FROM
                BDST_DEV_PROJECT p
            WHERE
                p.PROJECT_STATE = '10'
                AND p.PROJECT_ID IN (
                    SELECT pu.PROJECT_ID FROM BDST_DEV_PROJECT_USER pu
                    WHERE pu.USER_ID = (SELECT user_id FROM ts_user WHERE account = '$S.account')
                    UNION
                    SELECT pr.PROJECT_ID FROM BDST_DEV_PROJECT_ROLE pr
                    INNER JOIN ts_role r ON pr.ROLE_CODE = r.role_code
                    INNER JOIN ts_user_role ur ON r.role_id = ur.role_id
                    WHERE ur.user_id = (SELECT user_id FROM ts_user WHERE account = '$S.account')
                )
            ORDER BY p.PROJECT_NAME
            
        ]]>
    </database>
</sqlMap>