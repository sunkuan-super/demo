# 本地示例升级说明

使用 JDK 17 和 Maven 3.9，在各模块目录单独构建。不要将实际密码、票据或个人配置提交到 Git。已进入旧提交或旧压缩包的真实凭据需要在对应服务端轮换。

## 连接配置

按需设置下列环境变量。仅编译和运行本文列出的离线测试，无需提供任何真实凭据。

| 示例 | 配置 |
| --- | --- |
| jpa-springboot | JPA_DB_PASSWORD |
| mybatis-springboot | MYBATIS_DB_PASSWORD |
| e-business | RABBITMQ_PASSWORD，Spring 和原生 RabbitMQ 示例使用同一变量 |
| Spark 读取、写入 MySQL | SPARK_MYSQL_PASSWORD |
| HiveServer2 | HIVE_JDBC_URL，可选 HIVE_JDBC_USER 和 HIVE_JDBC_PASSWORD |

独立的 MyBatis Generator XML 需要由生成器的配置属性提供 MYBATIS_DB_PASSWORD，Spring 环境变量不会自动传给独立工具。无锡脚本的下载函数改用 Wget 的本地 ~/.netrc，限制该文件仅本人可读写。未修改任何系统凭据。

## Hive 迁移

HiveJDBC 和 ReadFromHive 使用 Apache Kyuubi 1.13.0 的 JDBC 客户端，直接连接 HiveServer2。例如 HIVE_JDBC_URL 可设置为 `jdbc:kyuubi://localhost:10000/default`。请按实际部署修改主机和端口。不要填 Metastore 地址，也不要把密码写入 URL。原来的 Spark 本地 Hive 目录不再启用，查询在服务端执行并按行读取结果。ReadFromHive 仍要求 sk 库及原有示例表。

Kerberos 环境需按 [Kyuubi JDBC 文档](https://kyuubi.readthedocs.io/en/master/client/jdbc/kyuubi_jdbc.html) 配置服务主体和客户端认证。此示例不再调用 Hadoop 的硬编码 keytab 登录。未在真实 Kerberos 集群验证。

## Kafka 消费进度

KafkaDemo 使用固定消费组 KafkaDemo，串行处理批次，成功后通过 Spark 的 CanCommitOffsets 异步提交各分区的下一条位置。失败会阻止该实例发起新的提交。排查后重启，以 Kafka 已确认的偏移量为准。没有可用偏移量时从最早保留的消息开始。提交完成前若进程退出，可能重放，业务写入须支持幂等。另一个 KafkaDirectWithHBase 示例仍单独使用 HBase 管理进度。

## 验证

在 spark 和 hadoop 目录分别执行 `mvn clean test`。测试覆盖驱动加载、连接 URL 识别、旧类检查、HBase 客户端初始化、模拟分区进度和处理失败。测试不会连接实际集群。e-business 可用 `mvn clean test -Dtest=ExcelMigrationTest` 单独验证 Excel 读写。

接入测试环境后，先执行只读 Hive 查询，再用专用 Kafka 测试组验证重启续读、处理失败和重放。不要直接用生产组或生产数据库进行验证。
