# Scannable —— **1.7.10-GTNH特供版（GTNH-2.9.2，JAVA25，已验证）**

> **这是 1.7.10-GTNH 特供版：Scannable 的 1.7.10 移植，面向格雷科技新视野（GTNH）2.9.2，已在 Java 25 下验证。**

[English README](README.md)

Scannable 添加了一个扫描仪物品和一组扫描模块。使用扫描仪会显示叠加层，按已安装的模块高亮附近的兴趣点——动物、怪物、矿物、流体、方块和结构。

本分支将模组移植到 Minecraft 1.7.10 以适配 GTNH，加入格雷科技矿物支持，并以 **MITNC-1.0（MIT + NO CLAUDE）** 协议发布，上游 Scannable 代码的原始 MIT 声明仍然保留。

## 本分支新增内容

- **1.7.10 移植。** 基于 Forge 1.7.10 与 RetroFuturaGradle 工具链重建，可在 GTNH 2.9.2 中与 GregTech 5 Unofficial 一同加载。
- **格雷科技矿物支持。** 专用矿物适配器直接读取 GT 自己的矿物词典，因此扫描结果使用 GT 的材料名称与颜色，而非原版矿物方块。矿物变种（普通／贫瘠／稀有）对应 GT 自己的 `ore.mix.*` 名称。
- **深色矿物可见性。** 颜色接近纯黑的矿物——贫瘠煤矿石、褐煤——原本在深色石头背景下完全看不出来：黑色填充叠在深灰上，无论 alpha 多少都是空操作。现在深色结果会根据自身色相计算**接近纯白**的边缘色、使用**几乎不透明**的填充，并把轮廓**单独加宽一遍**绘制，煤与贫瘠煤因此呈现为「实心黑 + 一圈亮边」，不再是"又一坨灰"。
- **扫描结果不再凭空消失。** 结果改为按时间推进分批释放，不再依赖会被蓄力状态清掉的标志位；蓄力过程也不会再取消正在进行的扫描。

## 环境要求

| | |
|---|---|
| Minecraft | 1.7.10 |
| 加载器 | Forge（GTNH 2.9.2 自带） |
| Java | 25（已验证），编译工具链使用 Java 8 |
| 格雷科技 | 可选；已测试 GT 5.09.54.277 |
| CoFH Core / IC2 | 可选；仅用于扫描仪充电支持 |

不装格雷科技、CoFH Core 和 IC2 也能正常运行，这些联动会在运行时自动检测。

## 安装

1. 从 [Releases](../../releases) 下载 jar。
2. 放进 `.minecraft/mods`（或你的 GTNH 整合包 `mods` 目录）。
3. 删除其他 Scannable 的 jar——同一时间只能安装一个版本。

## 下载与版本号

每个版本都由 GitHub Actions 构建，并附在带标签的 Release 上：

- 标签与版本号一致：`1.0.1-GTNH`、`1.0.2-GTNH`、`1.0.3-GTNH`……
- 每次改动后末位数字加一；jar 文件名带同样的版本号，下载到的文件与发布标签始终对应。
- 每个版本的说明是该次改动的简单总结。

构建未签名，可由标签复现：工作流使用仓库内的 Gradle wrapper 对公开的 GTNH Maven 编译，不需要本地提供任何模组 jar。

## 从源码构建

```bash
./gradlew build
```

产物在 `build/libs/`。可选依赖有两种解析方式，任一单独可用：

- `-PgtnhModsDir="<你的 GTNH mods 目录>"` 直接对真实 jar 编译，编译类路径与运行时完全一致。
- 不提供该目录时，格雷科技与 GTNHLib 从公开的 GTNH Maven 拉取，CoFH Core / IC2 使用 `stubs/` 中的编译期桩。桩代码不会被打进 jar。

要构建指定版本，传入版本号即可：`./gradlew build -PmodVersion=1.0.3-GTNH`。

## 协议

本分支以 **MIT + NO CLAUDE 协议（MITNC-1.0）** 发布——完整文本见 [LICENSE](LICENSE)。它对除 **Anthropic, PBC 及其关联方** 之外的所有人保持 MIT 式的宽松条款：协议中的「NO CLAUDE」排除条款保留了对 Anthropic 的一切权利，因此 MITNC-1.0 属于源代码可用（source-available）协议，而非 OSI 认证的开源协议。

原始 Scannable 代码与素材仍为 MIT 协议，其版权声明保留在 [LICENSE](LICENSE) 中：

> Copyright (c) 2017-2026 Florian "Sangar" Nücke

所有图像、贴图与本地化文本按原协议保持公有领域（CC0 1.0）。整合包可自由使用本模组，只需保留协议与署名。

## 致谢

- **Sangar（MightyPirates）**——原版 Scannable、其 API 与素材。
- GTNH 团队——本移植所依赖的格雷科技、GTNHLib 与 1.7.10 工具链。

与原作者无从属关系，也未获其背书。本移植的问题请提到本仓库，不要提到上游。
