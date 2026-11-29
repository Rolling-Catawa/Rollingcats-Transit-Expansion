# 在线线路图 M0 与 M1 实施计划

**目标：** 在 1.20.1（MTR 4.0.5）的服务端，通过 MTR 网页服务的 `/rte/` 路径提供一个可浏览的网页地图。地图按真实几何绘制全部轨道，并显示车站、站台、车厂、存车线和线路。

**架构：** 服务端每秒在主线程把 MTR 模拟器和 RTE 轨道几何打成不可变快照，Jetty 线程只读快照并返回 JSON。网页是打包进 jar 的单页应用：WebGL 绘制轨道和区域，Canvas 2D 叠加文字和高亮。可单测的逻辑都放进不依赖 Minecraft 的纯 Java 类和纯 JS 模块。

**技术栈：** Java 17、Mixin、Architectury 事件、MTR 内嵌 Jetty（`org.mtr.libraries.javax.servlet` 与 `org.mtr.libraries.org.eclipse.jetty`）、原生 ES 模块 + WebGL1、Node 内置测试运行器。

**依据：** `docs/dev/online-map-plan.md`

## 全局约束

- 目标版本只有 1.20.1（MTR 4.0.5）。新代码放在 `common/src/main/java`，不得在其他版本的源码目录新增文件。
- 代码中不写注释（行注释、块注释、Javadoc 都不写）。
- 网页资源全部打包在 `assets/rte/web/` 下，不引用任何外部 CDN。
- 网页挂在 MTR 网页服务的 `/rte/*` 路径下，不修改 MTR 原有路径和页面。
- Jetty 线程不得直接访问 `Simulator`、`Level` 或任何游戏对象，只读快照。
- 默认只允许本机访问（`127.0.0.1`、`::1`）；`webMapPublic` 为 true 时才允许其他地址访问。
- 坐标一律使用世界方块坐标，网页平面为 x–z，y 作为属性保存。
- 新增的界面文字同时写入 `zh_cn`、`zh_tw`、`zh_hk`、`en_us` 四个语言文件；网页文字放在 `assets/rte/web/i18n/` 下的同名 JSON。
- 提交信息为一句英文；只在用户要求时提交。

## 关键检查点

以下是规格隐含、但各任务的常规测试不一定覆盖的情况。每一条都在对应任务里加了专门的测试：

1. **路径穿越**：请求 `/rte/../`、`/rte/%2e%2e/` 或绝对路径时，必须返回 404，不能读出 jar 外或 `web/` 目录外的文件（任务 2）。
2. **服务端没有维度数据或 MTR 未就绪**：接口返回空集合和 `ready:false`，不能返回 500 或卡住（任务 3、任务 5）。
3. **零长度或异常的轨道**：长度为 0、NaN 或采样点少于 2 个的轨道，要跳过而不是让整个快照失败（任务 4）。
4. **超大视口或非法参数**：`bbox` 缺失、格式错、最小值大于最大值，或 `lod` 超出范围，都要返回 400 和错误码，不能返回整个世界的数据（任务 5）。
5. **同一条物理轨道的两个方向**：MTR 中 A→B 与 B→A 可能对应同一段轨道，导出时只能出现一次（任务 4）。

---

### 任务 1：测试运行器与访问来源校验

**文件：**
- 新建：`tests/online_map/run.py`
- 新建：`tests/online_map/java/WebAccessTest.java`
- 新建：`common/src/main/java/cn/jstxjf_/rte/web/core/WebAccess.java`
- 修改：`build.gradle`（新增 `onlineMapTests` 任务，并加入 `verifyDistribution` 的依赖）
- 修改：`common/src/main/java/cn/jstxjf_/rte/RTEConfig.java`

**接口：**
- 提供：`WebAccess.isAllowed(String remoteAddress, boolean publicAccess) -> boolean`
- 提供：`RTEConfig.webMapEnabled`（`boolean`，默认 `true`）、`RTEConfig.webMapPublic`（`boolean`，默认 `false`），按现有 `readBoolean` 和 `addProperty` 的方式读写。
- 提供：`tests/online_map/run.py`。它的做法：
  1. 把 `common/src/main/java/cn/jstxjf_/rte/web/core/**/*.java` 和 `tests/online_map/java/*.java` 一起用 `javac --release 17` 编译，类路径为 MTR 4.0.5 的重映射 jar，查找方式同 `tests/path_geometry/run.py`；
  2. 依次以 `java -cp ... <类名>` 运行 `tests/online_map/java/` 下每个以 `Test` 结尾的类；
  3. 执行 `node --test tests/online_map/web`；
  4. 任一步失败即返回非零。

- [ ] **步骤 1：写失败测试** `WebAccessTest.main`，失败时抛出 `AssertionError`：
  - `isAllowed("127.0.0.1", false)` 为 true；
  - `isAllowed("0:0:0:0:0:0:0:1", false)` 为 true；
  - `isAllowed("::1", false)` 为 true；
  - `isAllowed("192.168.1.5", false)` 为 false；
  - `isAllowed("192.168.1.5", true)` 为 true；
  - `isAllowed(null, false)` 为 false；
  - `isAllowed("", true)` 为 false。
- [ ] **步骤 2：运行** `python tests/online_map/run.py`，预期编译失败，提示找不到 `WebAccess`。
- [ ] **步骤 3：实现** `WebAccess.isAllowed`：
  - 用 `InetAddress.getByName` 解析后调用 `isLoopbackAddress()` 判断本机地址；
  - 解析失败返回 false；
  - 参数为空返回 false。

  同时新增两个配置字段，并在 `build.gradle` 中注册 `onlineMapTests`（与 `pathGeometryTests` 同样的 `Exec` 写法），再把它加入 `verifyDistribution` 的 `dependsOn`。
- [ ] **步骤 4：运行** `python tests/online_map/run.py`，预期全部通过，退出码 0。
- [ ] **步骤 5：提交**（用户同意后）`git commit -m "Add the online map test runner and loopback access check."`

### 任务 2：Servlet 挂载、路由与静态资源

**文件：**
- 新建：`common/src/main/java/cn/jstxjf_/rte/web/core/WebRoute.java`
- 新建：`common/src/main/java/cn/jstxjf_/rte/web/core/WebRouter.java`
- 新建：`common/src/main/java/cn/jstxjf_/rte/web/core/StaticFiles.java`
- 新建：`common/src/main/java/cn/jstxjf_/rte/web/RteWebServlet.java`
- 新建：`common/src/main/java/cn/jstxjf_/rte/mixin/WebserverMixin.java`
- 修改：`common/src/main/resources/rte.mixins.json`（在 `"mixins"` 列表加入 `"WebserverMixin"`）
- 新建：`common/src/main/resources/assets/rte/web/index.html`、`assets/rte/web/app.js`、`assets/rte/web/style.css`、`assets/rte/web/i18n/zh_cn.json`、`assets/rte/web/i18n/en_us.json`
- 测试：`tests/online_map/java/WebRouterTest.java`、`tests/online_map/java/StaticFilesTest.java`

**接口：**
- 使用：`WebAccess.isAllowed`、`RTEConfig.webMapEnabled`、`RTEConfig.webMapPublic`。
- 提供：`record WebRoute(Kind kind, String dimension, String resource)`，其中 `enum Kind { STATIC, INFO, DATA, NOT_FOUND }`。
- 提供：`WebRouter.match(String pathInfo) -> WebRoute`。参数是 Servlet 的 `getPathInfo()`，即 `/rte` 之后的部分，取值规则：
  - `null`、`""` 和 `/`：`STATIC`，resource 为 `index.html`；
  - `/api/info`：`INFO`；
  - `/api/{dim}/{resource}`：`DATA`，`dim` 原样保留，例如 `minecraft:overworld` 在 URL 中写作 `minecraft%3Aoverworld`，由 Servlet 先解码；`resource` 取值为 `rails`、`stations`、`platforms`、`depots`、`sidings`、`routes` 之一，其他值为 `NOT_FOUND`；
  - 其余路径：`STATIC`，resource 为去掉开头 `/` 的路径。
- 提供：`StaticFiles.resolve(String resource) -> Optional<String>`。返回 classpath 路径 `assets/rte/web/<resource>`；遇到 `..` 段、反斜杠、空段、以 `/` 开头，或者 URL 解码后仍含 `..` 的路径时返回空。
- 提供：`StaticFiles.contentType(String resource) -> String`。对应关系：
  - `html` → `text/html; charset=utf-8`
  - `js`、`mjs` → `text/javascript; charset=utf-8`
  - `css` → `text/css; charset=utf-8`
  - `json` → `application/json; charset=utf-8`
  - `png` → `image/png`
  - `svg` → `image/svg+xml`
  - 其他 → `application/octet-stream`
- 提供：`RteWebServlet extends org.mtr.libraries.javax.servlet.http.HttpServlet`。`doGet` 的处理顺序：
  1. 访问来源校验失败返回 403；
  2. `webMapEnabled` 为 false 返回 404；
  3. 按路由分发：`STATIC` 从 classpath 读出资源；`INFO` 和 `DATA` 交给任务 3 和任务 5 的处理器；`NOT_FOUND` 返回 404。

  所有 JSON 响应都带 `Cache-Control: no-cache`；静态资源带 `Cache-Control: max-age=300`。
- 提供：`WebserverMixin`，目标 `org.mtr.core.servlet.Webserver`，`remap = false`。在 `start()` 的 HEAD 注入，调用 `addServlet(new ServletHolder(new RteWebServlet()), "/rte/*")`。

- [ ] **步骤 1：写失败测试** `WebRouterTest`：
  - `match("/")` 为 `STATIC/index.html`；
  - `match("/api/info").kind()` 为 `INFO`；
  - `match("/api/minecraft:overworld/rails")` 为 `DATA`，维度为 `minecraft:overworld`，资源为 `rails`；
  - `match("/api/minecraft:overworld/trains").kind()` 为 `NOT_FOUND`；
  - `match("/app.js")` 为 `STATIC/app.js`。

  `StaticFilesTest`：
  - `resolve("app.js")` 为 `assets/rte/web/app.js`；
  - `resolve("../RTE.class")`、`resolve("a/../../x")`、`resolve("%2e%2e/x")`、`resolve("/etc/passwd")`、`resolve("a\\b")` 都为空；
  - `contentType("x.mjs")` 为 `text/javascript; charset=utf-8`。
- [ ] **步骤 2：运行** `python tests/online_map/run.py`，预期编译失败。
- [ ] **步骤 3：实现** `WebRoute`、`WebRouter`、`StaticFiles`、`RteWebServlet`、`WebserverMixin` 和网页骨架。
  - 网页骨架：`index.html` 引入 `style.css` 和 `type="module"` 的 `app.js`，页面上只有一个铺满窗口的 `<canvas id="map">` 和一个 `<div id="panel">`；
  - `app.js` 在本任务中只负责：请求 `api/info`，把返回的版本号显示在面板上；
  - 资源一律使用相对路径，保证在 `/rte/` 下能正常加载。
- [ ] **步骤 4：运行测试**，预期通过。
- [ ] **步骤 5：实机验证**：
  1. 执行 `./gradlew :fabric:runClient` 并进入单人世界；
  2. 浏览器打开 `http://localhost:8888/rte/`，页面显示模组版本号；
  3. 打开 `http://localhost:8888/rte/../`，预期 404；
  4. 打开 `http://localhost:8888/`，MTR 原有页面不受影响。
- [ ] **步骤 6：提交**（用户同意后）`git commit -m "Serve the online map shell under the MTR webserver at /rte/."`

### 任务 3：快照数据模型与快照服务

**文件：**
- 新建：`common/src/main/java/cn/jstxjf_/rte/web/core/MapSnapshot.java`
- 新建：`common/src/main/java/cn/jstxjf_/rte/web/core/SnapshotStore.java`
- 新建：`common/src/main/java/cn/jstxjf_/rte/web/WebSnapshotService.java`
- 修改：`common/src/main/java/cn/jstxjf_/rte/RTE.java`（在 `init()` 中注册事件）
- 测试：`tests/online_map/java/SnapshotStoreTest.java`

**接口：**
- 提供：`MapSnapshot` 及其中的 record，全部只读：
  - `record MapSnapshot(String dimension, long version, long builtAtMillis, List<RailShape> rails, List<AreaShape> stations, List<AreaShape> depots, List<SavedRailShape> platforms, List<SavedRailShape> sidings, List<RouteShape> routes)`
  - `record RailShape(String id, String typeKey, int speedLimitKph, boolean oneWay, String transportMode, double minX, double minZ, double maxX, double maxZ, double[][] lods)`。其中 `lods[i]` 是第 i 级 LOD 的扁平坐标 `[x0,y0,z0,x1,y1,z1,...]`，共 4 级。
  - `record AreaShape(String id, String name, int color, String transportMode, long minX, long minZ, long maxX, long maxZ, long minY, long maxY)`
  - `record SavedRailShape(String id, String name, String areaId, long dwellMillis, double[] points)`
  - `record RouteShape(String id, String name, int color, String routeType, boolean hidden, List<String> platformIds)`
  - `static MapSnapshot empty(String dimension)`：返回版本为 0、各列表为空的快照。
- 提供：`SnapshotStore`，线程安全：
  - `void publish(MapSnapshot snapshot)`：只保留每个维度的最新快照；如果传入快照的版本不大于现有版本，则忽略；
  - `MapSnapshot get(String dimension)`：没有数据时返回 `MapSnapshot.empty(dimension)`；
  - `List<String> dimensions()`：返回已发布过快照的维度，按字典序排序。
- 提供：`WebSnapshotService`：
  - `static SnapshotStore store()`；
  - `static void tick(MinecraftServer server)`：每 20 个服务端 tick 对每个 `ServerLevel` 执行一次；通过 `MtrBridge.simulator(level)` 取模拟器，为 null 时跳过该维度；构建快照后 `publish`，版本号单调递增；
  - 注册方式：在 `RTE.init()` 中用 `dev.architectury.event.events.common.TickEvent.SERVER_POST.register(WebSnapshotService::tick)`。

  本任务的快照只填充区域对象：
  - `stations`、`depots` 从 `AreaBase` 的 `getMinX/getMaxX/getMinY/getMaxY/getMinZ/getMaxZ` 取范围；
  - `routes` 用 `getRoutePlatforms()` 中各项的 `getPlatform()` 的十六进制 id 组成站台列表；
  - `rails`、`platforms`、`sidings` 先置为空列表，由任务 4 填充。
- `INFO` 接口在本任务实现，返回的 JSON 结构如下：

```json
{"api":1,"mod":"<BuildConfig.MOD_VERSION>","minecraft":"1.20.1","ready":true,"dimensions":["minecraft:overworld"],"features":{"rails":true,"areas":true,"trains":false,"terrain":false,"dispatch":false}}
```

  `ready` 表示存储中至少有一个维度的快照版本大于 0。

- [ ] **步骤 1：写失败测试** `SnapshotStoreTest`：
  - 对一个空的 store，`get("a")` 返回版本 0、各列表为空；
  - `publish` 版本 2 后再 `publish` 版本 1，`get` 仍返回版本 2；
  - 发布 `b` 和 `a` 两个维度后，`dimensions()` 为 `["a","b"]`；
  - 两个线程各 `publish` 1000 次递增版本，最终 `get` 的版本等于两者中的最大值。
- [ ] **步骤 2：运行测试**，预期编译失败。
- [ ] **步骤 3：实现** `MapSnapshot`、`SnapshotStore`（`ConcurrentHashMap` 配合 `compute`）、`WebSnapshotService`、事件注册和 `INFO` 处理。
- [ ] **步骤 4：运行测试**，预期通过。
- [ ] **步骤 5：实机验证**：
  - 进入有 MTR 车站的测试存档，`/rte/api/info` 返回 `"ready":true`，维度列表正确；
  - 在没有任何 MTR 数据的新世界中，同样返回 200，`ready` 为 true，维度列表包含主世界；
  - 服务端日志中没有异常。
- [ ] **步骤 6：提交**（用户同意后）`git commit -m "Build periodic read-only map snapshots on the server thread for the online map."`

### 任务 4：轨道几何、站台与存车线导出

**文件：**
- 新建：`common/src/main/java/cn/jstxjf_/rte/web/core/PolylineSimplifier.java`
- 新建：`common/src/main/java/cn/jstxjf_/rte/web/core/RailDeduplicator.java`
- 新建：`common/src/main/java/cn/jstxjf_/rte/web/RailShapeExporter.java`
- 修改：`common/src/main/java/cn/jstxjf_/rte/web/WebSnapshotService.java`
- 测试：`tests/online_map/java/PolylineSimplifierTest.java`、`tests/online_map/java/RailDeduplicatorTest.java`

**接口：**
- 使用：`MapSnapshot.RailShape`、`MapSnapshot.SavedRailShape`、`RailExtraSupplier.getLength()`、`RailExtraSupplier.getPosition(double)`、`RailAccessor.rte$getPosition1()` / `rte$getPosition2()`。
- 提供：`PolylineSimplifier.simplify(double[] xyz, double tolerance) -> double[]`：
  - 按 x–z 平面距离做 Douglas–Peucker 抽稀，始终保留首尾两点；
  - 输入点数少于 2 时原样返回；
  - 返回值是新数组，不修改输入。
- 提供：`PolylineSimplifier.LOD_TOLERANCES = {0.05, 0.5, 2.0, 8.0}`（单位为方块）。
- 提供：`RailDeduplicator.key(long ax, long ay, long az, long bx, long by, long bz) -> String`：把两个端点按字典序排好后拼成键，使 A→B 与 B→A 得到同一个键。
- 提供：`RailShapeExporter.export(Simulator simulator) -> List<RailShape>`：
  - 遍历 `simulator.rails`，按 `RailDeduplicator.key` 去重；
  - 采样步长为 `max(0.25, length / 2048)` 方块，覆盖从 0 到 length（含终点），每点取 `getPosition` 的 x、y、z；
  - 长度不是有限正数，或有限采样点少于 2 个的轨道，跳过并计数；跳过的总数每次快照最多打印一条 debug 日志；
  - `typeKey` 使用 `RailRebuildHelper.getStoredOrInferredRailTypeName(rail)`，`speedLimitKph` 使用 `RailRebuildHelper.getStoredOrCurrentSpeedLimitKph(rail)`；
  - `oneWay` 的判定：反方向的限速为 0；
  - `lods` 由 `LOD_TOLERANCES` 依次生成，包围盒取第 0 级 LOD 的所有点。
- 提供：`RailShapeExporter.savedRails(Simulator simulator, Collection<? extends SavedRailBase<?, ?>> items) -> List<SavedRailShape>`。对每个站台或存车线，找出两个端点都满足 `item.containsPos(...)` 的那条轨道，取其第 0 级 LOD 作为 `points`；找不到时 `points` 为空数组。站台的 `dwellMillis` 取 `Platform.getDwellTime()`，存车线为 0。
- 修改：`WebSnapshotService` 填充 `rails`、`platforms`、`sidings`。

- [ ] **步骤 1：写失败测试** `PolylineSimplifierTest`：
  - 共线的 5 点 `(0,0,0)…(4,0,0)` 以容差 0.1 抽稀后，结果为 `[0,0,0, 4,0,0]`；
  - 中间点偏离 1 的折线 `(0,0,0)(1,0,1)(2,0,0)`，容差 0.5 时保留 3 点，容差 2 时保留 2 点；
  - 只有一点的输入原样返回；
  - 抽稀后输入数组不变；
  - 1 万点的正弦曲线在 0.05 容差下，结果首尾点与输入一致。

  `RailDeduplicatorTest`：
  - `key(1,2,3, 4,5,6)` 等于 `key(4,5,6, 1,2,3)`；
  - `key(1,2,3, 4,5,6)` 不等于 `key(1,2,3, 4,5,7)`。
- [ ] **步骤 2：运行测试**，预期编译失败。
- [ ] **步骤 3：实现** `PolylineSimplifier`、`RailDeduplicator`、`RailShapeExporter`，并接入 `WebSnapshotService`。
- [ ] **步骤 4：运行测试**，预期通过。
- [ ] **步骤 5：实机验证**：
  - 在测试存档中，日志打印的快照轨道数等于 `simulator.rails` 去重后的数量；
  - 对一段贝塞尔曲线和一段带偏移的自由节点轨道，第 0 级 LOD 的首尾点与游戏内节点的实际位置相差不超过 0.5 格。
- [ ] **步骤 6：提交**（用户同意后）`git commit -m "Export RTE rail geometry, platforms and sidings into online map snapshots with four LOD levels."`

### 任务 5：数据接口

**文件：**
- 新建：`common/src/main/java/cn/jstxjf_/rte/web/core/BoundingBox.java`
- 新建：`common/src/main/java/cn/jstxjf_/rte/web/core/MapJson.java`
- 修改：`common/src/main/java/cn/jstxjf_/rte/web/RteWebServlet.java`
- 测试：`tests/online_map/java/BoundingBoxTest.java`、`tests/online_map/java/MapJsonTest.java`

**接口：**
- 使用：`SnapshotStore.get`、`MapSnapshot` 及其 record。
- 提供：`record BoundingBox(double minX, double minZ, double maxX, double maxZ)`：
  - `static Optional<BoundingBox> parse(String text)`：格式为 `minX,minZ,maxX,maxZ`，四个值都必须是有限数且 min ≤ max，宽或高不超过 `MAX_SPAN = 65536`；否则返回空；
  - `boolean intersects(double minX, double minZ, double maxX, double maxZ)`：边界相接也算相交。
- 提供：`MapJson`，使用 MTR 自带的 Gson（`org.mtr.libraries.com.google.gson`），不手拼字符串：
  - `String rails(MapSnapshot snapshot, BoundingBox box, int lod)`，返回：

```json
{"version":12,"dimension":"minecraft:overworld","lod":1,"rails":[{"id":"…","type":"…","speed":80,"oneWay":false,"mode":"TRAIN","p":[x,y,z,…]}]}
```

    坐标保留两位小数；只包含与视口相交的轨道。
  - `String areas(MapSnapshot snapshot, String resource)`：`resource` 为 `stations`、`depots`、`platforms`、`sidings` 或 `routes`，输出对应 record 的全部字段，键名使用 camelCase。
  - `String error(String code)`：返回 `{"error":"<code>"}`。
- 修改：`RteWebServlet` 处理 `DATA` 路由：
  - `rails` 必须带 `bbox` 参数，`lod` 默认为 0；`bbox` 非法时返回 400 和 `error("bad_bbox")`，`lod` 不是 0–3 时返回 400 和 `error("bad_lod")`；
  - 维度不存在时返回 200 和空集合；
  - 响应头带 `ETag: "<version>-<lod>"`；请求头 `If-None-Match` 与之相同时返回 304。

- [ ] **步骤 1：写失败测试** `BoundingBoxTest`：
  - `parse("0,0,10,10")` 有值；
  - `parse("10,0,0,10")`、`parse("a,b,c,d")`、`parse("0,0,10")`、`parse("0,0,NaN,1")`、`parse("0,0,70000,1")`、`parse(null)` 都为空；
  - `(0,0,10,10)` 与 `(10,10,20,20)` 相交，与 `(11,11,20,20)` 不相交。

  `MapJsonTest`：
  - 构造包含两条轨道的快照，一条在视口内、一条在视口外，`rails` 输出只含视口内那条，且 `p` 数组长度等于该轨道对应 LOD 的坐标数；
  - `error("bad_bbox")` 等于 `{"error":"bad_bbox"}`；
  - 对空快照调用 `areas(..., "stations")`，结果包含 `"stations":[]`。
- [ ] **步骤 2：运行测试**，预期编译失败。
- [ ] **步骤 3：实现** `BoundingBox`、`MapJson`，并在 Servlet 中接入。
- [ ] **步骤 4：运行测试**，预期通过。
- [ ] **步骤 5：实机验证**：
  - `curl -i "http://localhost:8888/rte/api/minecraft%3Aoverworld/rails?bbox=0,0,10,10&lod=9"` 返回 400 和 `bad_lod`；
  - 带合法参数请求两次，第二次带上第一次的 ETag，返回 304；
  - 请求 `/api/xx:none/stations`，返回 200 和空列表。
- [ ] **步骤 6：提交**（用户同意后）`git commit -m "Add viewport-filtered rail and area JSON endpoints with validation and ETag caching."`

### 任务 6：网页地图渲染

**文件：**
- 新建：`common/src/main/resources/assets/rte/web/map/camera.mjs`
- 新建：`common/src/main/resources/assets/rte/web/map/geometry.mjs`
- 新建：`common/src/main/resources/assets/rte/web/map/style.mjs`
- 新建：`common/src/main/resources/assets/rte/web/map/hit.mjs`
- 新建：`common/src/main/resources/assets/rte/web/map/renderer.mjs`
- 新建：`common/src/main/resources/assets/rte/web/map/data.mjs`
- 修改：`common/src/main/resources/assets/rte/web/app.js`、`style.css`、`i18n/zh_cn.json`、`i18n/en_us.json`
- 测试：`tests/online_map/web/camera.test.mjs`、`geometry.test.mjs`、`style.test.mjs`、`hit.test.mjs`

**接口：**
- 使用：任务 5 的接口格式和任务 3 的 `INFO` 格式。
- 提供 `camera.mjs`：
  - `createCamera({centerX, centerZ, blocksPerPixel})`；
  - `worldToScreen(cam, x, z, width, height) -> [sx, sy]` 与 `screenToWorld(cam, sx, sy, width, height) -> [x, z]`：屏幕 y 向下对应世界 z 增大，与游戏俯视方向一致；
  - `zoomAt(cam, sx, sy, factor, width, height)`：以鼠标位置为中心缩放，`blocksPerPixel` 限制在 `[1/32, 64]`；
  - `viewportBox(cam, width, height) -> [minX, minZ, maxX, maxZ]`；
  - `lodFor(cam) -> 0..3`：`blocksPerPixel < 0.25` 时为 0，`< 1` 时为 1，`< 4` 时为 2，其余为 3。
- 提供 `geometry.mjs`：`strokeTriangles(points, halfWidth) -> Float32Array`。把扁平 `[x,y,z,…]` 折线在 x–z 平面展开成三角形条带的独立三角形（每段 2 个三角形，每个顶点 2 个浮点数）；少于 2 点时返回空数组。
- 提供 `style.mjs`：`railColor(rail, mode) -> [r,g,b,a]`，其中 `mode` 为 `"type"` 或 `"speed"`：
  - 按类型：站台轨为 `#FFB000`，存车线轨为 `#3FA7FF`，折返轨为 `#B36BFF`，其余为 `#D0D0D0`；
  - 按限速：≤ 40 为 `#2E7D32`，≤ 80 为 `#F9A825`，≤ 160 为 `#EF6C00`，其余为 `#C62828`。

  区域填充色为对象颜色加 0.18 透明度，描边为对象颜色加 0.9 透明度。
- 提供 `hit.mjs`：`nearestRail(rails, x, z, maxDistance) -> {id, distance} | null`，按 x–z 平面计算点到线段的距离。
- 提供 `data.mjs`：
  - `loadInfo()`；
  - `loadAreas(dim)`：一次性取 stations、platforms、depots、sidings、routes；
  - `loadRails(dim, box, lod)`：带上一次的 ETag，相同视口和 LOD 时复用缓存。
- 提供 `renderer.mjs`：WebGL1 绘制，按顺序画车厂与车站填充、区域描边、轨道、站台与存车线高亮；再用一个叠在上方的 Canvas 2D 画站名与车厂名（`blocksPerPixel < 2` 时才显示）以及选中高亮。
- `app.js` 的交互：
  - 拖动平移、滚轮缩放；视口变化停止 200 毫秒后再请求轨道数据；
  - 点击时用 `nearestRail` 命中轨道（阈值 6 像素换算成方块）或命中区域，在面板中显示详情：
    - 轨道：类型、限速、是否单向、长度（按第 0 级 LOD 累计）；
    - 车站：名称、范围；
    - 车厂：名称、所辖存车线数；
  - 面板顶部有维度下拉框、配色切换（类型或限速）和线路列表；点选线路后，该线路经过的站台加粗显示。
  - 网页文字全部来自 `i18n/<语言>.json`，按浏览器语言选择，找不到时用 `en_us`。

- [ ] **步骤 1：写失败测试**：
  - `camera.test.mjs`：
    - `screenToWorld(worldToScreen(p)) ≈ p`，误差小于 1e-9；
    - 在 `(100,100)` 处放大 2 倍后，该屏幕点对应的世界坐标不变；
    - `blocksPerPixel` 不会越出 `[1/32, 64]`；
    - `lodFor` 在 0.2、0.5、2、10 时分别为 0、1、2、3。
  - `geometry.test.mjs`：
    - 两点折线 `[0,0,0, 10,0,0]`、半宽 1 时，返回 12 个浮点数，所有 z 坐标为 ±1；
    - 单点返回长度为 0。
  - `style.test.mjs`：
    - 限速 40、41、80、200 时分别对应 4 种颜色；
    - 类型为站台轨时为 `#FFB000`。
  - `hit.test.mjs`：
    - 点 `(5,1)` 到折线 `[0,0,0,10,0,0]` 的距离为 1；
    - 超出 `maxDistance` 时返回 null。
- [ ] **步骤 2：运行** `node --test tests/online_map/web`，预期失败，提示模块不存在。
- [ ] **步骤 3：实现**上述模块和交互。
- [ ] **步骤 4：运行** `python tests/online_map/run.py`，预期 Java 和 JS 测试全部通过。
- [ ] **步骤 5：实机验证**：
  - 在测试存档中打开 `/rte/`；
  - 轨道、车站、车厂、站台、存车线都显示出来；
  - 缩放时 LOD 切换不卡顿；
  - 点击轨道和车站能显示详情，线路高亮正确；
  - 把网页截图与游戏内同一区域的俯视截图叠加对比，轨道偏差不超过 0.5 格。
- [ ] **步骤 6：提交**（用户同意后）`git commit -m "Render rails, stations, platforms, depots, sidings and routes in the online map with WebGL."`

### 任务 7：收尾验收

**文件：**
- 修改：`common/src/main/resources/assets/rte/lang/zh_cn.json`、`zh_tw.json`、`zh_hk.json`、`en_us.json`：加入配置项 `webMapEnabled` 和 `webMapPublic` 的说明文字（如果模组配置界面会显示它们）。
- 修改：`README.md`：新增"在线线路图"小节，说明访问地址 `http://<服务器>:<MTR 网页端口>/rte/`，以及 `webMapPublic` 的安全含义。

- [ ] **步骤 1：运行** `./gradlew build`，预期构建成功，`onlineMapTests` 被执行并通过，`build/dist` 中生成 1.20.1 的两个发布包。
- [ ] **步骤 2：实机验证访问控制**：
  - `webMapPublic` 为 false 时，从局域网另一台设备访问返回 403；
  - 改为 true 并重启后，可以访问。
- [ ] **步骤 3：在大存档中检查性能**：
  - 连续 5 分钟，服务端 TPS 保持 20；
  - 快照构建平均耗时不超过 50 毫秒（通过 debug 日志统计）。
- [ ] **步骤 4：提交**（用户同意后）`git commit -m "Document the online map and verify access control and snapshot performance."`
