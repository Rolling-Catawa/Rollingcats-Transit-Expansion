# 在线线路图 M3：地形渲染 实施计划

**目标：** 在网页地图底层显示接近游戏俯视（原版地图物品风格）的彩色地形，支持多级缩放、磁盘缓存与增量更新。

**架构：** 服务端主线程每 tick 在预算内轮询玩家周围已加载的区块，按原版地图规则算出每一列的颜色（方块地图色 + 与北侧相邻列的高度差明暗 + 水深明暗），写入 0 级瓦片（256×256 格，1 格 1 像素）的内存缓冲。后台线程把改动过的瓦片编码为 PNG 写盘，并由 4 个子瓦片缩小合成上一级瓦片，最多到第 6 级。网页按缩放程度选择瓦片级别，作为 WebGL 纹理画在矢量图层下面，并定时用 ETag 刷新可见瓦片。

**依据：** `docs/dev/online-map-plan.md` 第 4.3 节与 M3 验收标准；沿用 M0/M1 计划的全局约束。

## 全局约束

- 沿用 M0/M1 的全部全局约束。
- 只读取已加载的区块，用 `getChunkNow` 获取，绝不触发区块加载或生成。
- 服务端主线程每 tick 采样不超过 `terrainChunksPerTick` 个区块（默认 4，新增服务端配置 `webMapTerrain` 总开关，默认开启）。
- 验收：全量出图期间 TPS 保持 20；区块变化后 10 秒内网页上能看到更新；与游戏内地图物品颜色基本一致。
- 瓦片目录：`<世界存档>/rte_webmap/tiles/<维度路径>/<级别>/<x>_<z>.png`，维度路径把 `:` 换成 `_`。

## 关键检查点

1. **瓦片坐标为负**：`x`、`z` 为负时，方块到瓦片的换算必须向下取整（任务 1）。
2. **空白区域**：没有数据的像素保持透明，不画成黑色；不存在的瓦片返回 404，网页静默跳过（任务 1、任务 3、任务 4）。
3. **路径注入**：瓦片接口的级别、x、z 必须是整数，维度只取快照里已有的维度，不能拼出任意文件路径（任务 3）。
4. **磁盘写入失败**：写盘异常只记日志，不影响游戏线程（任务 2）。
5. **服务器关闭**：退出世界时把未写盘的瓦片写完再停止后台线程（任务 2）。

---

### 任务 1：纯逻辑——坐标、明暗、合成

**文件：** 新建 `web/core/TileMath.java`、`web/core/TerrainShading.java`、`web/core/TileImages.java`；测试 `TileMathTest`、`TerrainShadingTest`、`TileImagesTest`。

**接口：**
- `TileMath`：`TILE_SIZE = 256`、`MAX_LEVEL = 6`；`tileOf(int block, int level) -> int`（向下取整，覆盖 `256 << level` 格）；`pixelOf(int block) -> int`（0 级瓦片内像素，0–255，负数正确取模）；`parent(int tile) -> int`（向下取整除以 2）。
- `TerrainShading.shade(int rgb, int height, int northHeight, int waterDepth, int x, int z) -> int`：返回不透明 ARGB；`rgb` 为 0 时返回 0（透明）。规则同原版地图：
  - 非水（`waterDepth == 0`）：`d = (height - northHeight) * 1.0 + (((x + z) & 1) - 0.5) * 0.4`，`d > 0.6` 为亮（255），`d < -0.6` 为暗（180），否则正常（220）；
  - 水：`d = waterDepth * 0.1 + ((x + z) & 1) * 0.2`，`d < 0.5` 为亮，`d > 0.9` 为暗，否则正常；
  - 各通道乘以亮度 / 255 后取整。
- `TileImages.downsample(int[] topLeft, int[] topRight, int[] bottomLeft, int[] bottomRight) -> int[]`：每个参数为 256×256 ARGB 或 `null`（视为全透明）；结果每像素取对应 2×2 中不透明像素的 RGB 平均，全透明则透明。
- `TileImages.encodePng(int[] argb) -> byte[]`、`decodePng(byte[]) -> int[]`（`javax.imageio`）。

**测试：**
- `tileOf(-1, 0) == -1`、`tileOf(255, 0) == 0`、`tileOf(256, 0) == 1`、`tileOf(-513, 1) == -2`；`pixelOf(-1) == 255`；`parent(-1) == -1`、`parent(3) == 1`。
- 同高、偶数格的颜色为正常亮度；高于北侧 1 格为亮；低于北侧 1 格为暗；水深 1 为亮、水深 10 为暗；`rgb == 0` 返回 0。
- `downsample` 四个全红瓦片得到全红；只有左上为红、其余为 `null` 时，结果左上四分之一为红、其余透明；2×2 中两红两透明时取红。
- PNG 编解码往返结果与原数组一致，包括透明像素。

### 任务 2：服务端采样与瓦片存储

**文件：** 新建 `web/TerrainSampler.java`、`web/TerrainService.java`；修改 `RTEConfig.java`（`webMapTerrain`、`terrainChunksPerTick`）、`RTE.java`（注册每世界 tick）、`web/WebSnapshotService.java`（停止时 `TerrainService.shutdown()`）。

**接口：**
- `TerrainSampler.sampleChunk(ServerLevel level, LevelChunk chunk) -> int[]`：16×16 ARGB。每列从 `WORLD_SURFACE` 高度向下找第一个地图色非 0 的方块；遇到水继续向下统计水深直到非水；北侧高度取 z-1 列（跨区块时用 `getChunkNow` 取邻居，取不到用本列高度）。
- `TerrainService`：
  - `tick(ServerLevel level)`：网页已挂载且 `webMapTerrain` 开启时，按玩家位置和服务端视距收集已加载区块坐标，轮询采样 `terrainChunksPerTick` 个；结果与该区块上次采样的哈希相同则跳过，否则写入 0 级瓦片缓冲并标记脏。
  - 后台单线程每 2 秒把脏瓦片写盘（写临时文件后原子替换），并把受影响的上级瓦片按 `downsample` 逐级重算写盘，直到 `MAX_LEVEL`。
  - `tileFile(String dimension, int level, int x, int z) -> Path`；`shutdown()` 写完脏瓦片后停止线程，下次挂载重新启动。
  - 内存中 0 级瓦片缓冲最多 64 张，超出时先写盘再按最近最少使用淘汰；需要修改时从磁盘读回。

**验证：** 编译通过；实机进入测试存档 30 秒后，`rte_webmap/tiles/minecraft_overworld/0` 下出现 PNG，`6` 级也存在；放置一排方块后 10 秒内对应 0 级瓦片的修改时间更新；整个过程 F3 显示 TPS 为 20。

### 任务 3：瓦片接口

**文件：** 修改 `web/core/WebRouter.java`（`/tiles/{dim}/{level}/{x}/{z}.png` → `Kind.TILE`）、`web/core/WebRoute.java`、`web/RteWebServlet.java`、`web/WebEndpoints.java`（`info` 的 `terrain` 设为 `true`，并给出 `tileSize` 和 `maxLevel`）；测试 `WebRouterTest`。

**接口：**
- `WebRoute` 新增字段不变，`resource` 存 `"level/x/z"`；`WebRouter` 只接受 `level` 为 0–6、`x` 与 `z` 为可解析的 `int`，否则 `NOT_FOUND`。
- Servlet：维度必须在快照维度列表中；文件不存在回 404；存在时 `Content-Type: image/png`，`ETag` 为 `"<修改时间毫秒>-<大小>"`，`Cache-Control: no-cache`，`If-None-Match` 相同回 304。

**测试：** `/tiles/minecraft:overworld/0/-3/5.png` 为 `TILE`；`/tiles/minecraft:overworld/7/0/0.png`、`/tiles/x/0/a/0.png`、`/tiles/x/0/0/0.jpg` 为 `NOT_FOUND`。

### 任务 4：网页地形图层

**文件：** 新建 `assets/rte/web/map/tiles.mjs`；修改 `renderer.mjs`（纹理着色器与瓦片绘制，先于矢量图层）、`app.js`；测试 `tests/online_map/web/tiles.test.mjs`。

**接口：**
- `tiles.mjs`：`levelFor(blocksPerPixel, maxLevel) -> int`（`floor(log2(bpp))` 后限制在 0 到 `maxLevel`）；`visibleTiles(box, level, tileSize) -> [{level, x, z, minX, minZ, maxX, maxZ}]`；`tileKey(t)`。
- 渲染：每张瓦片一个纹理，`NEAREST` 采样（放大时保持像素风格）；最多缓存 256 张纹理，按最近使用淘汰；可见瓦片缺失时先用已加载的上一级瓦片顶替。
- 刷新：每 15 秒对可见瓦片重新请求一次（浏览器按 ETag 发条件请求）。
- 面板新增"地形"开关，默认开启。

**测试：** `levelFor(0.5,6) == 0`、`levelFor(1,6) == 0`、`levelFor(5,6) == 2`、`levelFor(1000,6) == 6`；`visibleTiles([-10,-10,10,10],0,256)` 返回 4 张，坐标为 (-1,-1)(0,-1)(-1,0)(0,0)；1 级时每张覆盖 512 格。

### 任务 5：收尾

- 运行全部测试与 1.20.1、1.21.1 编译。
- README 补地形说明与两个配置项。
- 实机核对验收标准，录制演示视频到 I 盘。
