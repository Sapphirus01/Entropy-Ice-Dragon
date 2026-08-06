# 项目协作规则

以下规则适用于整个项目目录。

- VS Code 和 Codex 只负责读取、搜索和编辑代码。
- IntelliJ IDEA 负责 Gradle 同步、构建、测试、Minecraft 启动和调试。
- 允许执行只读检查，例如 `rg`、`git status` 和 `git diff`。
- 未经用户在当前对话中明确要求，禁止运行 Gradle、`gradlew`、Java、Minecraft、测试、构建和数据生成。
- 禁止安装、删除或更新依赖。
- 禁止执行 `git add`、`commit`、`reset`、`restore`、`checkout`、`clean`、`merge`、`rebase`、`push` 等改变仓库状态的命令。
- 禁止修改 `.idea`、Gradle Wrapper、`build`、`run` 和生成文件。
- `build.gradle`、`settings.gradle`、`gradle.properties` 及版本配置，只有在用户明确指定时才允许修改。
- 不覆盖与当前任务无关的用户修改。
- 修改必须小且聚焦。
- 不要仅为了消除警告而修改代码。
- 删除未使用的符号前，必须检查引用、注解、反射、序列化、事件注册、Mixin、资源文件以及初始化表达式的副作用。
- 将 Blockbench 和 GeckoLib 模型代码视为生成代码；除非用户明确要求，否则不要清理。
- 弃用 API 的迁移必须与未使用代码的清理分开处理。
- 完成后列出修改文件和修改摘要，并告诉用户应在 IntelliJ IDEA 中验证什么，但不要自行验证。
