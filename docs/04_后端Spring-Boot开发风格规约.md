# 后端 Spring Boot 开发风格规约

## 1. 适用范围
本规约适用于本项目全部 Spring Boot 后端代码，包括 API 层、业务层、领域层、Mapper 层、缓存层、外部集成层和测试代码。

## 2. 基础技术约束
- JDK：21
- Spring Boot：4.x
- 持久层：MyBatis + XML Mapper
- 数据库：MySQL
- 缓存：Redis
- 鉴权：Spring Security + JWT
- API 文档：OpenAPI/Swagger
- 序列化：Jackson

## 3. 总体原则
- 先定义边界，再写实现。
- 面向模块组织代码，不面向技术堆栈堆代码。
- Controller 只做协议层工作，业务逻辑必须进入 Service。
- Mapper 只表达数据访问，不承载业务规则。
- 任何跨模块调用都必须通过清晰的 Service 或 Integration 接口完成。
- 公共能力只沉淀到真正复用的地方，禁止建立“万能 util 包”。

## 4. 命名规范

### 4.1 包命名
- 统一使用小写英文单词。
- 按业务模块拆分，如 `module.movie`、`module.user`、`module.community`。

### 4.2 类命名
- Controller：`XxxController`
- Service 接口：`XxxService`
- Service 实现：`XxxServiceImpl`
- Mapper：`XxxMapper`
- Entity/DO：`XxxEntity`
- Command：`XxxCommand`
- Query：`XxxQuery`
- Response/VO：`XxxVO`、`XxxDTO`
- Converter：`XxxConverter`
- Client：`XxxClient`

### 4.3 方法命名
- 查询：`get/find/list/page/count`
- 新增：`create/add/save`
- 修改：`update/modify`
- 删除：`delete/remove`
- 状态变更：`enable/disable/publish/rollback/audit`

## 5. 分层规范

### 5.1 Controller 层
- 只负责：
  - 路由映射
  - 参数接收
  - 参数校验触发
  - 权限注解
  - 调用 Service
  - 返回统一响应结构
- 禁止：
  - 直接访问 Mapper
  - 手写业务事务
  - 手动拼装缓存 Key
  - 编写复杂 if/else 业务流程

### 5.2 Service 层
- Service 是业务规则主入口。
- 负责：
  - 事务控制
  - 业务校验
  - 多表更新
  - 缓存编排
  - 外部服务调用编排
  - 领域对象聚合
- 必须：
  - 一个公开方法表达一个完整用例
  - 写操作方法明确事务边界
  - 对外抛出业务异常，不返回模糊布尔值

### 5.3 Module/Domain 层
- 放领域实体、领域服务、枚举、领域规则对象。
- 不依赖 Controller。
- 不直接暴露 Web 层对象。

### 5.4 Mapper 层
- 负责单一职责的数据读写。
- 复杂 SQL 使用 XML。
- 不允许在 Java 代码中拼接长 SQL。
- SQL 命名要体现业务语义，不使用 `select1/select2` 之类命名。

### 5.5 Integration 层
- 对 Hive、Python ETL、外部文件服务、第三方风控服务等外部系统的调用统一放在 Integration 层。
- 不允许在 Controller 或普通 Service 中直接 new HTTP Client 调外部服务。

## 6. 对象设计规范

### 6.1 DTO、VO、Entity 分离
- `Command/Query`：接口入参对象
- `Entity/DO`：数据库持久化对象
- `VO/DTO`：接口出参对象
- 严禁直接把 Entity 返回给前端

### 6.2 字段类型
- 主键使用 `Long`
- 金额/分值使用 `BigDecimal`
- 时间使用 `LocalDateTime`、`LocalDate`，禁止 `Date`
- 状态字段使用枚举类，不要散落魔法字符串

### 6.3 枚举
- 所有业务状态、类型、动作必须定义枚举
- 枚举需要携带 `code` 和 `desc`

## 7. 接口规范

### 7.1 路由风格
- 统一前缀：`/api/v1`
- 资源名使用复数：`/movies`、`/topics`
- 管理端使用 `/admin`
- 内部回调接口使用 `/internal`

### 7.2 返回结构
- 所有接口统一使用 `ApiResponse<T>`
- 分页统一使用 `PageResponse<T>`
- 错误统一返回：
  - `code`
  - `message`
  - `traceId`
  - `timestamp`

### 7.3 参数校验
- 使用 `jakarta.validation`
- Controller 入参必须加 `@Validated`
- 常见校验：
  - `@NotNull`
  - `@NotBlank`
  - `@Size`
  - `@Min/@Max`
  - `@Email`
  - 自定义枚举校验

## 8. 事务规范
- `@Transactional` 只允许出现在 Service 层。
- 查询默认不开事务。
- 涉及多表写入、状态切换、审计写入的接口必须加事务。
- 外部服务调用与数据库事务解耦，避免长事务。
- 任务触发类接口采用“先落库，再调用外部服务”的方式，不在一个事务里等待外部任务完成。

## 9. MyBatis 规范

### 9.1 Mapper 接口
- 一张主表对应一个主 Mapper。
- 聚合查询可单独建立 `XxxQueryMapper`。

### 9.2 XML 规范
- XML 文件放在 `resources/mapper/**`
- 一个 namespace 对应一个 Mapper 接口
- SQL 片段可抽公共 `<sql>`，但不得过度抽象到不可读
- 动态 SQL 只用于可选条件，不要把整条 SQL 拼成模板引擎

### 9.3 SQL 规范
- 查询列明确写出，不使用 `select *`
- 更新语句必须限制主键或唯一键
- 删除优先逻辑删除，物理删除需注明场景
- 批量操作优先使用批量 SQL，不循环单条提交

## 10. Redis 规范

### 10.1 使用原则
- Redis 是缓存和辅助状态，不是业务真相源
- 采用 Cache-Aside

### 10.2 Key 命名
- 统一使用冒号分隔：
  - `movie:detail:{movieId}`
  - `rec:user:{userId}`
  - `dict:genre`
- 具体 Key 和 TTL 以 `13_Redis Key与缓存策略设计.md` 为准

### 10.3 缓存更新
- 写库成功后删缓存
- 多处读取的聚合数据优先缓存
- 禁止为了省事缓存整个 Entity 列表而不设 TTL

### 10.4 分布式控制
- 幂等、限流、任务互斥可以使用 Redis
- 分布式锁必须设置过期时间
- 任务幂等键和互斥锁命名以 `13_Redis Key与缓存策略设计.md` 为准

## 11. 异常处理规范
- 所有业务异常继承统一 `BusinessException`
- 系统异常统一进入全局异常处理器
- 不直接把底层异常栈返回前端
- 错误码按模块分段，例如：
  - `AUTH_xxx`
  - `MOVIE_xxx`
  - `ETL_xxx`
  - `ADMIN_xxx`
- 详细错误码清单与 HTTP 映射以 `12_任务协议与错误码规约.md` 为准

## 12. 日志规范
- 使用结构化日志
- 每次请求生成或透传 `traceId`
- 关键日志必须包含：
  - `traceId`
  - `userId`
  - `module`
  - `action`
  - `costMs`
- 禁止打印密码、令牌、完整手机号、完整邮箱

## 13. 安全规范
- 禁止明文存储密码和密钥
- 管理员接口必须做角色校验
- 文件上传必须校验类型、大小、后缀
- 对 ETL、数据同步、模型训练等高危接口增加操作审计
- 对登录、评论发布、发帖接口增加限流或风控预留点

## 14. 测试规范
- Service 层必须有单元测试或集成测试覆盖关键分支
- Mapper 层复杂 SQL 必须有集成测试
- Controller 层至少验证：
  - 参数校验
  - 权限拦截
  - 统一响应结构
- ETL 集成类接口需有契约测试或 Mock 测试

## 15. 配置规范
- 环境配置分离：
  - `application.yml`
  - `application-dev.yml`
  - `application-test.yml`
  - `application-prod.yml`
- 第三方地址、账号、密钥全部外置
- 禁止把密钥、数据库密码写入代码库

## 16. 代码评审检查项
- 是否存在 Controller 直连 Mapper
- 是否存在业务逻辑写在 XML 或 SQL 中
- 是否存在 Entity 直接出参
- 是否存在缓存未清理导致脏读
- 是否存在无分页的大列表查询
- 是否存在无索引条件查询
- 是否存在未记录审计的高危管理操作
