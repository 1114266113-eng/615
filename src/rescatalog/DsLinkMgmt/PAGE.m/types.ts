interface DsLink {
    connect_id?: string
    database_type: string
    connect_name: string
    db_server_port: string
    db_username: string
    db_password: string
    database_driver: string
    db_classify: string
    db_schema: string
    // 模式名(schema)：仅 PG / 人大金仓 使用（db_schema 在 PG 系里存的是库名）
    db_public?: string
    database_driver_jar: string
    url_config: string
    storage_type: string
    db_server_ip: string
}