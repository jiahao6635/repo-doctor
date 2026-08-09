# Repo Doctor 中文说明

**为无法构建或启动的代码仓库提供证据优先的诊断。**

> **当前状态：pre-alpha Java CLI。** 项目已经有一个可运行的小型诊断核心，但目前只有 3 条内置检查；尚未发布正式构件，也没有 Python 检查、自动修复或 AI/Agent 集成。`0.1.0` 之前接口仍可能调整。

[English README](../README.md) · [架构决策](adr/0001-evidence-first-core.md) · [12 周路线图](roadmap/12-week-roadmap.md) · [参与贡献](../CONTRIBUTING.md)

## 想解决的问题

一个仓库“跑不起来”时，根因经常不在最后一条编译错误里。例如：

- 本地环境与构建文件声明了不同的 JDK 版本；
- Maven 或 Gradle Wrapper 文件不完整；
- `JAVA_HOME`、CI、Spring 配置和真实运行环境逐渐漂移；
- 多个小配置错误组合成一个难以定位的失败；
- 工具给出结论，却没有说明证据来自哪里。

Repo Doctor 希望把这些信号整理成少量、可复现、可验证的 Finding。每条诊断都应说明：看到了什么、证据在哪里、为什么重要，以及下一步可以怎样验证。

当前实现刻意保持窄范围：只对少量 Java 构建元数据进行确定性的本地静态检查。

## 快速开始

目前没有发布好的二进制文件，需要从源码构建 Snapshot。

环境要求：

- JDK 21 或更高版本
- Git

```bash
git clone https://github.com/jiahao6635/repo-doctor.git
cd repo-doctor

./mvnw test
./mvnw package

java -jar target/repo-doctor-0.1.0-SNAPSHOT.jar --help
java -jar target/repo-doctor-0.1.0-SNAPSHOT.jar check . --format console
java -jar target/repo-doctor-0.1.0-SNAPSHOT.jar check . --format json
```

Windows 使用：

```powershell
mvnw.cmd test
mvnw.cmd package
java -jar target/repo-doctor-0.1.0-SNAPSHOT.jar check . --format console
```

首次运行时 Maven Wrapper 会下载项目锁定的 Maven 版本，因此不需要预先安装 Maven。

## CLI 演示

下面是检查当前目录时的 Console 输出格式。`Target` 固定显示为 `.`，运行时 JDK 版本会随机器变化。

```text
$ java -jar target/repo-doctor-0.1.0-SNAPSHOT.jar check . --format console
Repo Doctor 0.1.0-SNAPSHOT
Target: .

[SKIP] build.gradle-wrapper - Gradle Wrapper (INFO)
  No Gradle build file was found.

[PASS] build.maven-wrapper - Maven Wrapper (INFO)
  The Maven Wrapper is available for Unix-like systems and Windows.
  - .mvn/wrapper/maven-wrapper.properties — Required Maven Wrapper file is present.
  - mvnw — Required Maven Wrapper file is present.
  - mvnw.cmd — Required Maven Wrapper file is present.

[PASS] jdk.minimum-version - Minimum JDK version (INFO)
  Current runtime JDK 21 satisfies the repository minimum JDK 21.
  - .java-version:1 — .java-version declares JDK 21
  - pom.xml:24 — maven.compiler.release declares JDK 21
  - runtime — Repo Doctor is running on JDK 21.

Summary: 2 pass, 0 warn, 0 fail, 1 skip, 0 error, 3 total
```

加上 `--format json` 可以输出同一个结构化结果。当前草案协议见 [`schema/report-v1.0.schema.json`](../schema/report-v1.0.schema.json)。

### 退出码

| 退出码 | 含义 |
| --- | --- |
| `0` | 只有 `PASS`、`WARN` 或 `SKIP` |
| `1` | 至少一条检查为 `FAIL` 或 `ERROR` |
| `2` | 输入无效，或扫描发生顶层运行错误 |

当前 `WARN` 仅作提示，不会让命令失败。

## Evidence-first：先有证据，再有结论

Repo Doctor 不会把无法解释的“健康分”当成诊断。当前每条检查包含：

- 稳定的规则 ID、标题、状态和严重级别；
- 一条可读消息；
- 零个或多个 Evidence，包含来源、可选行号和细节；
- 可选的 Remediation 摘要与步骤。

文本和 JSON 从同一个结构化结果生成，Finding 使用确定性排序。项目早期宁可只有少量高置信度规则，也不追求大量泛泛建议。

## 为什么它不是 AI Wrapper

项目当前没有任何 AI 或 Agent 依赖，核心也会保持无模型可用：

- 扫描不需要 API Key、模型账号或网络连接；
- Java Collector 和 Rule 负责产生诊断事实；
- 未来模型不能伪造证据，也不能静默修改规则结果；
- 未来 Agent 只能使用有边界的类型化能力，默认不能执行任意 Shell；
- AI 生成的修改只是候选方案，通过确定性检查后才能称为已验证。

Agent 解释和自动修复不在首个 12 周路线图内。若要引入，必须新增 ADR 和评测方案。

## 安全边界

当前 CLI：

- 只对明确支持的元数据路径进行静态、只读检查；
- 规范化所选仓库根目录，并拒绝逃逸根目录的相对路径；
- 拒绝受检路径任意层级中的符号链接；
- 拒绝读取大于 1 MiB 的受支持文件；
- 不执行仓库代码，也不会执行 Remediation 中展示的命令；
- 不修改目标仓库、不调用模型、不发送遥测，扫描本身不需要网络；
- 对常见 Token、密码、Authorization 和凭证格式做尽力脱敏。

它仍然是测试样本有限的 pre-alpha 工具，不是沙箱，也不能替代安全扫描器。处理恶意或敏感仓库前请阅读 [SECURITY.md](../SECURITY.md)。

## 当前真实支持范围

| 能力 | 当前状态 |
| --- | --- |
| 实现 | Java 21、Picocli、Jackson |
| CLI | `check [path] --format console\|json` |
| JDK 检查 | 读取 `.java-version`、受支持的 Maven Compiler 声明和少量 Gradle Toolchain 写法，并与当前运行时比较 |
| Maven Wrapper 检查 | 存在 `pom.xml` 时检查标准 Wrapper 属性文件和两个启动脚本 |
| Gradle Wrapper 检查 | 存在 `build.gradle` 或 `build.gradle.kts` 时检查标准 Wrapper 文件 |
| 输出 | 确定性的 Console / JSON 报告；草案 Schema 版本为 `1.0` |
| 脱敏 | 对若干常见敏感值格式做尽力掩码 |
| 自动化验证 | 当前 Maven 测试套件全部通过，无失败、错误或跳过 |
| Python 仓库检查 | 未实现 |
| CI 与运行时漂移检查 | 未实现 |
| 自动修改或命令执行 | 未实现 |
| AI / Agent | 未实现，核心功能也不依赖它 |
| 发布版本 | 暂无 |

静态解析有意保持有限。动态 Gradle 逻辑、复杂 Maven 继承、任意属性和不支持的版本表达式可能被跳过，或以保守结果呈现。

## 当前架构

```text
受支持的仓库文件
       |
       v
RepositoryContext -> 内置 Rule -> Finding 列表
                                  |
                                  v
                               Redactor
                                  |
                    +-------------+-------------+
                    |                           |
             ConsoleReporter               JsonReporter
```

CLI 不会调用 Maven、Gradle、Python、Shell 脚本，也不会执行 Remediation 中的命令。设计理由见 [ADR 0001](adr/0001-evidence-first-core.md)。

## 近期路线图

未来 12 周继续聚焦 Java 应用的构建与启动链路，而不是迅速扩展语言范围：

- 稳定 CLI 与报告协议；
- 增加 fixture 评测与安全回归测试；
- 加深 JDK、`JAVA_HOME` 与 CI 运行时诊断；
- 增加窄范围的 Spring 配置、端口与外部服务依赖检查；
- 在不引入 Agent 的前提下探索模型与 MCP Endpoint 的安全静态检查；
- 在获得维护者同意的公开仓库上试用；
- 先发布明确说明限制的 `0.1.0` pre-alpha，再评估 Python 或 Agent 支持。

自动补丁、自动创建 PR、托管面板和 Agent 能力继续延后。具体验收条件见 [12 周路线图](roadmap/12-week-roadmap.md)。

## `0.1.0` 不做什么

- 替代编译器、Lint、依赖扫描或安全扫描器；
- 执行任意仓库代码来“试试看”；
- 给出通用仓库质量分；
- 自主重写仓库；
- 强制使用 LLM；
- 默认收集使用遥测。

## 如何贡献

项目早期最有价值的贡献通常是：最小可复现 fixture、可能误报的反例、证据模型改进，或把过于宽泛的规则缩小成可验证范围。

开始前请阅读 [CONTRIBUTING.md](../CONTRIBUTING.md)、[行为准则](../CODE_OF_CONDUCT.md) 和 [安全报告流程](../SECURITY.md)。

## 许可证

Apache License 2.0，见 [LICENSE](../LICENSE)。
