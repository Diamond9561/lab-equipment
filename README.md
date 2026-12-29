# 湖北理工学院计算机学院实验室设备预约管理系统

[项目文件说明](项目文件说明.md) 列出了各个源码文件的用途、打开工具和运行方式。

## 启动与登录

点击登录页下方的“学生注册”，填写学号、姓名、密码及确认密码。学号可使用数字和英文字母，最长 24 位，密码至少 8 位。注册后即可登录，账号固定为学生，未接入学校学籍核验。管理员可以在用户管理中查询或停用账号。

学生侧栏分为学生首页、实验室与设备、预约与报修、个人中心。管理员侧栏分为管理首页、实验室与设备、预约与使用、报修与维护、用户管理。点击带箭头的菜单展开或收起。

在 Windows 中双击 [start.cmd](start.cmd)，看到服务地址后打开 [系统首页](http://127.0.0.1:28687/)。启动脚本使用本机的 Node.js、Java 17、MySQL 8（含 mysqld、mysql、mysqladmin），前端打包文件由 Spring Boot 提供。已启动时直接打开网页即可，重复启动会提示端口被占用。前台运行时按 Ctrl+C 停止。

| 角色 | 账号 | 演示密码 |
| --- | --- | --- |
| 学生 | 202440405110 | Lab@123456 |
| 学生 | 202440405137 | Lab@123456 |
| 管理员 | TeacherZhang | Lab@123456 |

建议在普通窗口和隐私窗口分别登录学生、管理员。各标签页独立保存令牌，重启后重新登录。示例密码和数据仅供本机实训。

1. 学生在设备大厅打开设备详情，选日期和可用时段，填写用途并提交。
2. 管理员在预约审批中通过或驳回。切换窗口会刷新，也可点击刷新数据。
3. 学生在对应时段内签到，签退时登记设备情况。演示时可由管理员在预约时段页新增覆盖当前时间的空闲时段。
4. 学生在设备详情提交故障。管理员在故障报修管理中核实。设备正常时填写处理结果，故障时安排维修。登记完工时可填写结果同步结单，留空可回到报修管理逐单验收。

## 数据库

首次启动会在项目的 `.runtime/data` 初始化独立 MySQL 实例，仅监听 127.0.0.1 的 33318 端口。库名为 `lab_booking`，应用账号为 `lab_app`，随机密码在 `.runtime/mysql.json` 的 app 字段。保留该目录以保存数据，切勿把它随源码分发。使用 Navicat 等工具可以按以上参数连接。

[建表脚本](database/schema.sql) 和 [演示数据](database/data.sql) 按顺序在空库执行一次。提供 10 名学生、1 名管理员、4 间实验室、5 个类别、12 台设备，以及从初始化当天起 31 天的时段，之后可由管理员添加。房间、设备型号和编码为演示数据。保留原始 CDM 文件，用户表增加可选性别，预约表增加生成列 occupied_slot，报修维修关联表增加设备编号用于同设备复合外键检查。

数据库共 11 张表。预约时段按设备加锁检查重叠。学生提交后占用时段，取消或驳回后释放。相同设备时段由唯一索引保护，审批与使用各限一条记录。未结报修暂停审批通过和签到，允许签退。维修中禁止新预约，保养可不关联报修。时间使用北京时间，起点包含、终点不包含。过期状态按结束时间计算。

## 源码和测试

- [前端](frontend/src) 使用 Vue 3、Vite、Element Plus、Pinia、Vue Router、Axios、SCSS 和 ECharts。原型中的重复设备页面共用数据驱动的组件。校徽和示例头像来自所提供的墨刀原型。
- [后端](backend/src/main/java/cn/lab) 使用 Spring Boot 3、Spring Security、JWT、BCrypt。MyBatis-Plus 读取账号，JdbcTemplate 执行业务查询和事务操作。登录接口为 POST /api/login。[Swagger 接口文档](http://127.0.0.1:28687/swagger-ui/index.html) 支持填入登录返回的 token。
- 修改源码后在项目根目录运行以下命令，然后重启。前端开发可在后端运行时使用 `npm.cmd --prefix frontend run dev`，Vite 代理到 28687。

```powershell
npm.cmd --prefix frontend ci
npm.cmd --prefix frontend run build
Set-Location backend
.\mvnw.cmd package
Set-Location ..
node start.mjs
```

使用已有 MySQL 时可手工导入 SQL，创建仅有 lab_booking 读写权限的用户，设置 DB_PORT、DB_USER、DB_PASSWORD，再从项目根目录执行 `java -jar backend/target/booking-1.1.0.jar --server.port=28687 --spring.web.resources.static-locations=file:./frontend/dist/`。此方式无需运行 start.cmd。

执行 `node start.mjs --test --api` 运行独立接口测试，使用 .work/check、33319 和 18081。完整浏览器测试需本机 Chrome 和 `npm.cmd install --prefix .work playwright-core`，运行 `node start.mjs --test`。测试数据与演示库分开。



