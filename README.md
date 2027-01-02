<img src="docs/assets/rte.png" width="92" align="right" alt="RTE">

# Rollingcats Transit Expansion

**Rollingcats Transit Expansion（RTE）** 是 Minecraft Transit Railway 4 的扩展模组，提供轨道线形设计、沿线施工、列车驾驶与编组、网页调度，以及旧版车辆资源包兼容功能。

[项目主页](https://rolling-catawa.github.io/Rollingcats-Transit-Expansion/) · [操作手册](https://rolling-catawa.github.io/Rollingcats-Transit-Expansion/manual/) · [脚本 API](https://rolling-catawa.github.io/Rollingcats-Transit-Expansion/js/) · [更新日志](CHANGELOG.md) · [问题反馈](https://github.com/Rolling-Catawa/Rollingcats-Transit-Expansion/issues/new/choose)

## 版本与下载

**[1.1.0 · 正式版](https://github.com/Rolling-Catawa/Rollingcats-Transit-Expansion/releases/tag/v1.1.0)**　|　[按 Minecraft 版本下载](https://rolling-catawa.github.io/Rollingcats-Transit-Expansion/#download)　|　[历史版本](https://github.com/Rolling-Catawa/Rollingcats-Transit-Expansion/releases)　|　[CurseForge](https://www.curseforge.com/minecraft/mc-mods/rollingcats-transit-expansion/files/all)

1.1.0 加入自由车组、司机台和 ATP 速度防护。按 `O` 可搜索设置和键位。对准轨道按 `R` 可编辑线形，复合创建器支持沿线施工预览。多人游戏中，轨道编辑器会先确认服务端已安装 RTE。详见 [1.1.0 更新记录](CHANGELOG.md#110)。

**1.2.0 开发中** · [F8 铺轨编辑器操作指南](https://rolling-catawa.github.io/Rollingcats-Transit-Expansion/preview/1.2.0.html)介绍双线铺设、道岔与渡线、桥隧施工和 3D 放样。1.1.0 不含该编辑器。

| Minecraft | Java | 加载器 | MTR 最低版本 | 适配状态 |
|:---|:---|:---|:---|:---|
| 1.20.1 | 17 | Fabric、Forge | 4.0.5 | 常规支持 |
| 1.20.4 | 17 | Fabric、Forge | 4.0.5 | 常规支持 |
| 1.19.2 | 17 | Fabric、Forge | 4.0.5 | 实验性支持 |
| 1.21.1 | 21 | Fabric、NeoForge | 4.1.0-beta.2 | [实验性支持，部分功能受限](MANUAL.md#支持的版本) |

### 安装与升级

1. 按上表选择 Minecraft 版本和加载器，安装 [Minecraft Transit Railway](https://modrinth.com/mod/minecraft-transit-railway) 与 [Architectury API](https://modrinth.com/mod/architectury-api)。Fabric 还需要 [Fabric API](https://modrinth.com/mod/fabric-api)。接触网规划器需另装 [MTR Station Decoration](https://modrinth.com/mod/station-decoration)（MSD）。
2. 从[下载页](https://rolling-catawa.github.io/Rollingcats-Transit-Expansion/#download)选择对应的 JAR，放入游戏实例的 `mods` 目录。升级前备份存档并移除旧版 RTE。使用轨道编辑、自由车组或调度功能时，请在客户端和服务端安装同一版本。
3. 启动游戏并进入世界。按 `O` 打开[模组设置](MANUAL.md#配置参考)，可按名称或配置键搜索；将准星对准一段已连接的轨道，按 `R` 打开“轨道编辑”窗口。

标准版由 GitHub 和 CurseForge 分发。Modrinth 专版（`-mr`）使用嵌套 JAR，与方速 MTR 扩展（FangSu MTR Addon）不兼容。两种版本不可同时安装。Android 用户请参阅 [FCL 安装与排查](MANUAL.md#android-与-fcl)。

> [!IMPORTANT]
> 自由车组与时刻表列车之间尚未实现双向占用检测。请使用独立线路进行调车与编组作业。

## 功能导览

| 使用场景 | 功能与操作说明 |
|:---|:---|
| 轨道设计 | 编辑[路径模式](MANUAL.md#路径模式)、[节点坡度与纵曲线](MANUAL.md#坡度与纵曲线)和[超高](MANUAL.md#超高)，检查最小半径、最大坡度与建议速度。 |
| 工程施工 | 使用[复合创建器](MANUAL.md#复合创建器)沿轨道布置隧道、桥面与桥墩，或通过[线形工具](MANUAL.md#轨道线形工具)平行复制轨道、排列物件。 |
| 列车驾驶 | 使用[司机台](MANUAL.md#手动驾驶)查看速度防护与牵引状态；使用[自由车组](MANUAL.md#自由车组)执行道岔切换、连挂、解编与单车操作。 |
| 线路运营 | 在[在线线路图](MANUAL.md#在线线路图)查看二维、三维路网与运行图，回放列车位置，按权限管理列车、区段和车厂。 |
| 资源包 | 使用[资源包工作台](MANUAL.md#资源包工作台)预览、修改并导出车辆；查阅 [MTR 3 与 NTE 兼容选项](MANUAL.md#旧版资源包兼容)及 [JavaScript 接口](https://rolling-catawa.github.io/Rollingcats-Transit-Expansion/js/)。 |

更多内容：[完整功能列表](FEATURES.md) · [物品与方块](https://rolling-catawa.github.io/Rollingcats-Transit-Expansion/wiki/) · [键位与命令](MANUAL.md#键位与命令) · [配置参考](MANUAL.md#配置参考)

## 在线线路图

进入单人世界后，在本机浏览器打开 `http://localhost:8888/rte/`。服务端使用 MTR 的网页端口，默认只接受本机访问。管理员可在「模组设置 → 服务端」调整访问范围与调度权限，或停服后编辑存档目录的 `rte_config.json`。

需要调度时，在游戏内执行 `/rteweb login`，在网页输入一次性登录码。默认需要 2 级管理员权限才能下达调度指令。请勿公开登录码。参阅[服务端访问配置](MANUAL.md#访问地址)、[调度操作与审计](MANUAL.md#登录与调度)及[道口互锁](MANUAL.md#道口互锁)。

## 从源码构建

使用 JDK 21、Python 3.10 或以上版本和 Node.js。首次构建会下载 MTR、MSD 等依赖。Windows 使用 `.\gradlew.bat` 替代 `./gradlew`。

| 任务 | 命令 |
|:---|:---|
| 构建并校验全部 8 个标准版 JAR | `./gradlew clean build` |
| 仅构建指定的 Minecraft 版本 | `./gradlew -Pminecraft_version=1.21.1 -PrteMatrixChild=true releaseBuild` |
| 启动 Fabric 开发客户端 | `./gradlew :fabric:runClient` |
| 启用开发工具并启动客户端 | `./gradlew -PrteDev=true :fabric:runClient` |
| 生成手册、站内搜索索引与站点地图 | `python tools/build_site.py` |
| 检查文档与内部链接 | `python tools/build_site.py --check` |

发布包及 `CHECKSUMS.txt` 位于 `build/dist/`。`main` 对应标准版，`mr` 对应 Modrinth 专版。各平台共用游戏逻辑，差异主要在第三方依赖的封装方式。

正式代码位于 `common/src/main/java` 和 `common/src/mc12101/java`。`common/src/dev/java` 与 `common/src/dev-mc12101/java` 内的自检、测试路网及自动化工具仅用于开发环境，不能随 `-PrteDev=true` 打包。`tests/` 下的测试不进入发布包。

操作手册的源文件为 [MANUAL.md](MANUAL.md)。更新手册、物品条目或脚本接口后，请重新生成网页与索引。

## 反馈与许可

提交 [Issue](https://github.com/Rolling-Catawa/Rollingcats-Transit-Expansion/issues/new/choose) 时请注明 Minecraft、加载器、MTR 与 RTE 的版本，附上复现步骤和已脱敏的日志。车辆显示问题还需注明资源包名称、版本与加载顺序。

Copyright (C) 2026 Rolling-Catawa

本项目采用 [GPL-3.0-or-later](LICENSE.txt) 许可。第三方代码与资源依各自许可分发，详见 [第三方声明](THIRD-PARTY-NOTICES.md)。
