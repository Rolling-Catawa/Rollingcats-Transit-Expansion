# 在线线路图 M2：列车实时显示 实施计划

**目标：** 网页地图实时显示视口内每列车的每节车厢，客户端平滑插值，点击列车查看车次信息。

**架构：** 服务端每 10 个 tick（0.5 秒）在主线程生成一份只读的列车快照。网页通过 SSE（`text/event-stream`，异步 Servlet）订阅自己的视口，服务端一个推送线程每 0.5 秒向所有订阅者发送视口内的列车帧。列车的静态信息（线路、颜色、车厢尺寸、名称）只在变化时随 `meta` 事件发送，位置帧只带车厢中心与朝向。客户端缓存最近两帧，按 0.5 秒延迟线性插值绘制。

**技术栈：** 同 M0/M1；Jetty 异步 Servlet（`request.startAsync()`）。

**依据：** `docs/dev/online-map-plan.md` 第 4.6 节与 M2 验收标准；`docs/dev/plans/2026-11-20-online-map-m0-m1.md` 的全局约束全部沿用。

## 全局约束

- 沿用 M0/M1 计划的全部全局约束（只做 1.20.1、无注释、无外部 CDN、Jetty 线程只读快照、默认仅本机访问、四种语言）。
- 验收：100 列车同时运行时单个订阅者带宽小于 50 KB/s；网页 60 帧不掉帧。
- 每个订阅连接最多存活到客户端断开；服务端同时订阅数上限 64，超出返回 503。

## 关键检查点

1. **客户端断开**：浏览器关闭后，推送线程写入失败时必须移除该订阅，不能无限累积（任务 3）。
2. **视口参数非法或过大**：`bbox` 非法返回 400，超过 `MAX_SPAN` 返回 400，与 M1 一致（任务 3）。
3. **列车出现与消失**：新列车先发 `meta` 再发位置；离开视口或回厂的列车在帧里消失，客户端要删除对应图形（任务 2、任务 4）。
4. **快照还没生成或维度不存在**：订阅照常建立，只发心跳，不报错（任务 3）。
5. **大量车厢**：单列车厢数不设上限，但每帧最多 500 列车，超出按距视口中心远近截断（任务 2）。

---

### 任务 1：列车快照模型与构建

**文件：**
- 新建：`web/core/TrainSnapshot.java`、`web/TrainSnapshotService.java`
- 修改：`mixin/VehicleAccessor.java`（新增 `@Accessor("elapsedDwellTime") long rte$getElapsedDwellTime()`）、`RTE.java`（注册每世界 tick）、`web/WebSnapshotService.java`（停止时一并清空列车快照）
- 测试：`tests/online_map/java/TrainSnapshotTest.java`

**接口：**
- `record TrainSnapshot(String dimension, long builtAtMillis, List<Train> trains)`
  - `record Train(String id, String routeId, int color, String routeName, String destination, String nextStation, String mode, double speedKph, boolean dwelling, List<Car> cars)`
  - `record Car(String vehicleId, double x, double y, double z, double yaw, double length, double width)`，`yaw` 为弧度，0 指向 +x，逆时针向 +z 方向增加。
  - `static Car carFromBogies(String vehicleId, double length, double width, double[] points)`：`points` 为该节车全部转向架端点的扁平 `[x,y,z,…]`；中心取全部点的平均，朝向取首点指向末点；点少于 2 个时朝向为 0。
  - `static TrainSnapshot empty(String dimension)`
- `TrainSnapshotService.tick(ServerLevel level)`：网页已挂载、启用、且 `gameTime % 10 == 0` 时构建，存入 `ConcurrentHashMap<String, TrainSnapshot>`；`get(dimension)`、`clear()`。
  - 数据来源：`simulator.sidings` → `SidingCompat.vehicles(siding)`；车厢用 `VehicleCompat.carsAndBogies(vehicle)`；速度 `VehicleAccessor.getSpeed() * 3600`（km/h）；`dwelling` 为速度为 0 且停站时长大于 0；线路信息来自 `vehicleExtraData` 的 `getThisRouteId/getThisRouteColor/getThisRouteName/getThisRouteDestination/getNextStationName`（无此方法时用空串）。

- [ ] 步骤 1：写失败测试 `TrainSnapshotTest`：
  - 两个转向架端点 `(0,64,0)` 与 `(10,64,0)`、长 12、宽 3 的车厢，中心为 `(5,64,0)`，`yaw` 为 0；
  - 端点 `(0,0,0)` 与 `(0,0,10)` 时 `yaw` 约为 π/2；
  - 只有一个点时 `yaw` 为 0；
  - `empty("d")` 的列车列表为空。
- [ ] 步骤 2：运行 `tests/online_map/run.py`，预期编译失败。
- [ ] 步骤 3：实现上述类、访问器与注册。
- [ ] 步骤 4：运行测试，预期通过；`:fabric:compileJava` 通过。

### 任务 2：帧编码

**文件：**
- 新建：`web/core/TrainFrames.java`
- 测试：`tests/online_map/java/TrainFramesTest.java`

**接口：**
- `TrainFrames.select(TrainSnapshot snapshot, BoundingBox box, int limit) -> List<Train>`：任一车厢中心落在视口内（含边界）的列车；超过 `limit` 时按首节车厢中心到视口中心的距离从近到远截断。`limit` 默认常量 `MAX_TRAINS = 500`。
- `TrainFrames.meta(List<Train> trains, Set<String> alreadySent) -> String`：只输出 `alreadySent` 里没有、或静态信息与上次不同的列车，JSON 为 `{"trains":[{"id","route","color","name","dest","next","mode","cars":[[vehicleId,length,width],…]}]}`；无内容时返回空串。调用方负责更新 `alreadySent`（以 `id + 静态信息哈希` 为键）。
- `TrainFrames.positions(List<Train> trains, long timeMillis) -> String`：`{"t":time,"v":[[id,speedKph(1位小数),dwelling?1:0,[x,z,yaw,…]],…]}`，x、z 保留 1 位小数，yaw 保留 3 位小数。

- [ ] 步骤 1：写失败测试 `TrainFramesTest`：
  - 视口内外各一列车，`select` 只返回视口内的；
  - 3 列车、`limit` 为 2 时返回离中心最近的两列；
  - `meta` 对同一列车第二次调用（集合已含其键）返回空串；线路颜色变化后再次输出；
  - `positions` 的车厢坐标按 1 位小数输出，100 列车 × 8 节车厢的帧长度小于 12 000 字节（2 Hz 下约 24 KB/s，满足 50 KB/s）。
- [ ] 步骤 2：运行测试，预期编译失败。
- [ ] 步骤 3：实现 `TrainFrames`。
- [ ] 步骤 4：运行测试，预期通过。

### 任务 3：SSE 订阅与推送

**文件：**
- 修改：`web/core/WebRouter.java`（`/api/{dim}/stream` → `Kind.STREAM`）、`web/RteWebServlet.java`、`mixin/WebserverMixin.java`（`ServletHolder.setAsyncSupported(true)`）
- 新建：`web/TrainStreamHub.java`
- 修改：`web/core/WebRoute.java`
- 测试：`tests/online_map/java/WebRouterTest.java`

**接口：**
- `TrainStreamHub.subscribe(String dimension, BoundingBox box, HttpServletRequest request, HttpServletResponse response) -> boolean`：超过 64 个订阅返回 false（Servlet 回 503）；否则 `startAsync()`，超时设为 0，设置 `Content-Type: text/event-stream; charset=utf-8`、`Cache-Control: no-cache`，加入订阅表。
- 推送线程：单个守护线程，每 500 毫秒对每个订阅：
  - 取该维度最新 `TrainSnapshot`，`select` 后先写 `event: meta`（有内容时），再写 `event: positions`；
  - 每 15 秒至少写一次 `: ping` 注释行作为心跳；
  - 写入或 flush 抛异常时 `complete()` 并移除订阅。
- 服务器停止时（`WebSnapshotService.onServerStopping`）关闭全部订阅并停止推送线程；下次挂载时重新启动。

- [ ] 步骤 1：在 `WebRouterTest` 增加：`/api/minecraft:overworld/stream` 为 `STREAM`，维度正确。
- [ ] 步骤 2：运行测试，预期失败。
- [ ] 步骤 3：实现路由、`TrainStreamHub` 与 Servlet 接入（`bbox` 校验与 M1 相同，`fitsLod(3)`）。
- [ ] 步骤 4：运行测试，预期通过。
- [ ] 步骤 5：实机：`curl -N` 订阅后每 0.5 秒收到 `positions`；关闭 curl 后日志中订阅数回落；非法 bbox 返回 400。

### 任务 4：网页列车图层与详情

**文件：**
- 新建：`assets/rte/web/map/trains.mjs`、`assets/rte/web/map/stream.mjs`
- 修改：`assets/rte/web/map/renderer.mjs`（列车图层，每帧单独上传动态缓冲）、`assets/rte/web/app.js`、四个 `i18n` 文件
- 测试：`tests/online_map/web/trains.test.mjs`

**接口：**
- `trains.mjs`：
  - `createTrainState()`；`applyMeta(state, meta)`；`applyPositions(state, frame, receivedAt)`：每列车保留上一帧与当前帧；帧中缺失的列车删除。
  - `interpolate(state, now, delayMs = 500) -> [{id, color, cars:[{x,z,yaw,length,width}]}]`：在上一帧与当前帧之间按时间线性插值，`yaw` 走最短角度差；超出范围时取端点。
  - `carQuad(car) -> Float32Array`：车厢矩形的两个三角形（12 个浮点数）。
- `stream.mjs`：`openTrainStream(dimension, box, handlers) -> {close()}`，基于 `EventSource`；视口变化（请求框变化）时关闭旧连接再开新连接。
- 渲染：列车用线路色填充、白色描边；选中列车加粗高亮。点击命中优先级：列车 > 轨道 > 区域。详情显示线路名、终点、下一站、速度、状态（运行中、停站中）、车厢数。

- [ ] 步骤 1：写失败测试 `trains.test.mjs`：
  - 两帧之间中点插值的 x 为两帧平均；
  - `yaw` 从 3.1 到 -3.1 插值走最短路径（中点约为 ±π）；
  - 第二帧中缺失的列车被删除；
  - `carQuad` 对长 10、宽 2、`yaw` 为 0、中心 `(0,0)` 的车厢，x 坐标范围为 [-5,5]，z 为 [-1,1]。
- [ ] 步骤 2：运行测试，预期失败。
- [ ] 步骤 3：实现模块、渲染与交互。
- [ ] 步骤 4：运行全部测试，预期通过。
- [ ] 步骤 5：实机：测试存档中列车平滑移动、停站时状态正确、点击显示详情；用浏览器开发者工具测一分钟的 SSE 流量并换算带宽。

### 任务 5：收尾

- [ ] 运行 `tests/online_map/run.py` 与 1.20.1、1.21.1 编译。
- [ ] 更新 README 的"在线线路图"小节：增加列车实时显示说明。
- [ ] 录制演示视频到 I 盘。
