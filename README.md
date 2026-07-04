# ATM System

一个基于 Java Swing、Socket 通信和 MySQL 的 ATM 银行系统课程项目，包含客户端、服务器端、账户管理、交易记录查询、Excel 导入导出和基础安全通信功能。

## 功能

- 客户端登录、查询余额、存款、取款、转账、修改密码
- 服务端账户新增、删除、冻结/解冻、重置密码
- 交易记录保存和查询
- Excel 账户数据导入导出
- 客户端和服务端 Socket 通信
- AES/RSA 相关安全通信工具

## 技术栈

- Java 8
- Maven
- Java Swing
- MySQL
- Apache POI
- Jackson
- Bouncy Castle

## 项目结构

```text
src/main/java/com/atm
├── client        # ATM 客户端入口、GUI、网络通信
├── common        # 通用常量、日志、JSON、安全工具
└── server        # 服务端入口、GUI、业务服务、持久化

src/main/resources
└── sounds        # 客户端背景音乐资源

docs              # 项目文档
```

## 运行前准备

1. 安装 JDK 8 或更高版本。
2. 安装 Maven。
3. 准备 MySQL，并创建数据库：

```sql
CREATE DATABASE atm_system DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

4. 配置数据库连接。默认连接为：

```text
URL: jdbc:mysql://localhost:3306/atm_system?useSSL=false&serverTimezone=UTC
USER: root
PASSWORD: 123456
```

也可以通过环境变量覆盖：

```powershell
$env:ATM_DB_URL = "jdbc:mysql://localhost:3306/atm_system?useSSL=false&serverTimezone=UTC"
$env:ATM_DB_USER = "root"
$env:ATM_DB_PASSWORD = "your_password"
```

## 构建

```bash
mvn clean package
```

## 运行

先启动服务端：

```bash
mvn exec:java -Dexec.mainClass="com.atm.server.ATMServer"
```

再启动客户端：

```bash
mvn exec:java -Dexec.mainClass="com.atm.client.ATMClient"
```

如果未配置 `exec-maven-plugin`，也可以在 IDE 中分别运行：

- `com.atm.server.ATMServer`
- `com.atm.client.ATMClient`

## 说明

- `docs/ATM结题报告.docx` 为项目结题报告。
- 外层目录中的测试视频体积较大，不建议直接提交到 GitHub 仓库，可改用 Release、网盘或 Git LFS 管理。
