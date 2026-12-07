# 仍须你手敲的部分（不要整段粘贴 AI 生成）

| 类 | 方法 | 状态 |
|----|------|------|
| `AuthService` | `register` | 已按你的思路修正（去掉手动 setId）；可保留或重写 |
| `AuthService` | `login` | **待手敲** |
| `AuthService` | `requireUserId` | **待手敲** |
| `ItemService` | `create` / `list` / `get` | **待手敲** |
| `ClaimService` | `apply` / `approve` / `reject` | **已整理**（approve 事务为灵魂；面试能口述状态机） |

脚手架（可直接用）：Entity、Repository、Request、Controller、`common/*`、`tokenStore` 字段、`schema.sql`、`pom.xml`。

## IDEA 不报红检查清单

1. 打开目录必须是 `demo`（含 `pom.xml`），不要只开外层 `CampusFounding`
2. Maven home 选 **Bundled (Maven 3)**，不要用 Maven 3.10 Wrapper
3. JDK for importer / Project SDK 用 **17**
4. Maven 窗口 Reload 成功后再写代码
5. ##Git.test
6. 分支练习: feature
