# Changelog

Rollingcats Transit Expansion 的版本更新记录。
Release notes for Rollingcats Transit Expansion.

---

## 1.1.0

### 中文

- 自由车组可以脱离时刻表运行，支持切换道岔、连挂、解编和逐车开关门。驾驶时按 `V` 打开司机台，按 `N` 在停车后换向。手动驾驶加入列车物理和 ATP 速度防护。
- 对准轨道按 `R` 可直接编辑线形，不改变笔刷设置。轨道支持节点坡度、单侧纵曲线和超高对齐；复合创建器可在施工前预览沿线切片。
- 在线线路图新增图例、比例尺、视野控制和列车回放。回放期间不能下达调度指令。（#22）
- 修复坡道上单向箭头悬空、未开启光影时透过玻璃看不到轨道的问题。感谢 XiaoEliot 对在线线路图和轨道渲染的改进。（#23）
- 节点重算保留手动贝塞尔与拟合曲线的控制点。仅将准星对准轨道不再改写线形。多人游戏中，未收到服务端 RTE 响应时会提示检查安装，避免把仅在本地显示的曲线当作已保存的修改。（#24）
- 按 `O` 可在同一个设置界面中搜索模组选项、键位和存档设置。修复蒸汽粒子、超高滑块和轨道刷新设置未生效的问题。1.21.1 会标出当前不可用的选项。
- 修复 FCL 启动时的窗口创建错误、Android 隐藏 HUD 后打开编辑器黑屏，以及 JCM 车辆在重载资源包后丢失共用脚本的问题。

升级前请备份存档，移除旧版 RTE，并在客户端与服务端安装同一版本。自由车组与时刻表列车仍需分线运行。1.2.0 的 F8 铺轨编辑器不包含在此版本中。

### English

- Drive free consists off timetable, throw switches, couple and uncouple cars, and operate doors per car. Press `V` for the cab controls or `N` to change direction at a standstill. Manual driving now includes train physics and ATP speed supervision.
- Point at a rail and press `R` to edit it without changing your brush. Set node grades, apply a vertical curve at one end, or match cant across a joint. The compound creator previews slices along the track before construction.
- The web map adds a legend, a scale bar, view controls and train playback. Dispatch commands are disabled during playback. (#22)
- One-way arrows follow the rail on slopes, and rails remain visible through glass without shaders. Thanks to XiaoEliot for the map and rendering improvements. (#23)
- Refreshing a node now preserves control points on manual Bézier and fitted curves. Pointing at a rail no longer edits it. On multiplayer servers, the editor checks for an RTE response before accepting changes so a client-only preview cannot be mistaken for a saved edit. (#24)
- Press `O` to search mod settings, key bindings and world options in one place. Steam particles, cant sliders and track refresh settings now respond to changes. Unavailable settings are marked on 1.21.1.
- Fixed window creation on FCL, a black screen when opening editors with the HUD hidden on Android, and JCM vehicles losing shared scripts on resource reload.

Back up your world and remove the old RTE jar before upgrading. Use the same RTE version on the client and server. Keep free consists and scheduled trains on separate tracks. The F8 track editor is in development for 1.2.0 and is not in this release.

---

## 1.1.0-beta.2

### 中文

- 修复 FCL 启动时在 `GLFW.nglfwCreateWindow` 报错的问题。Android 由启动器创建窗口，ARM64 和 x86_64 使用对应的 ImGui 原生库。修复隐藏 HUD 后打开编辑器可能黑屏的问题。
- 修复 JCM 车辆共用脚本时，重载资源包后部分车辆丢失脚本的问题。分装在不同资源包里的脚本也能正确识别。
- 在线线路图新增图例、比例尺、缩放和适应视野按钮。站名会避让重叠，浅色主题下的标记更容易看清。调度台适配窄屏，回放期间禁用调度操作。感谢 XiaoEliot（#22）。

升级前请备份存档。自由车组和时刻表列车仍需分线运行。使用过 `-Drte.disableMixins=GLFWMixin` 临时参数的玩家，换包后可以移除该参数。

### English

- Fixed a startup crash in `GLFW.nglfwCreateWindow` on FCL. The launcher now creates the window on Android. ImGui uses native libraries for ARM64 and x86_64, and opening an editor with the HUD hidden no longer leaves a black screen.
- Fixed JCM vehicles losing shared scripts on resource reload, including scripts supplied by a separate pack.
- The web map now has a legend, a scale bar, zoom and fit controls, and fewer overlapping station names. Light theme markers are easier to read. The dispatch panel fits narrow screens and disables commands during replay. Thanks to XiaoEliot (#22).

Back up your world before updating. Keep free consists and scheduled trains on separate tracks. The temporary `-Drte.disableMixins=GLFWMixin` argument is no longer needed.

---

## 1.1.0-beta.1

### English

- Grade at the nodes: a rail can keep the grade of the rail before it instead of starting level. The rail settings show the grade at both nodes, and when two rails disagree you choose which one the node follows.
- The online map uses its own drop-down lists, switches, sliders, number fields and confirmation dialogs, so they look and behave the same in every browser. (#20)
- Straight lengths at the ends of a rail are shown while connecting, in the rail settings and in the straight node window, so you can see when a curve does not use the whole rail.
- Compromise buttons: a straight node can turn itself so that the tightest curve among its rails is as wide as possible, and two rails that meet at different grades can be given one grade in between.
- Vertical curve radius on automatic Bezier rails, including rails between free nodes: the plan of the curve stays, both ends keep the grade of their nodes and the grade changes with the radius you enter. 0 keeps the original height. A radius that was already stored on such a rail had no effect before and now takes effect.
- Grades can be entered in permille or degrees, for rail ends and for the pitch of straight nodes, and the rail settings show one as the other.
- Cant can be entered in centimetres as well as degrees, based on 150 cm between the rail heads.
- The suggested speed of a rail now follows the standard for ordinary railway sections, and when the rail has cant it is calculated from the actual cant at each point. Cant towards the inside of the curve raises it, cant towards the outside lowers it.
- Live preview for the compound creator: while you hold it and point at a rail, every slice task is shown on that rail with the blocks that will be added, replaced and removed. The preview follows your edits and starts from the node you clicked first. Rail modifier tasks are not previewed.
- Every option is now in the config screen, sorted into tabs, and hovering over an option shows its configuration key. The server options of a world can be changed there too by the owner of a single-player world or an operator with permission level 4.
- Rotated collision boxes, like Create: rail and train collision boxes now follow the actual direction and slope of curved, diagonal and sloped track instead of being enlarged into axis-aligned blocks. You can walk right next to a diagonal train or rail without bumping into invisible corners, slide along diagonal walls, and stand on slopes without creeping downhill. Free consists get the same rotated body boxes: you can stand on the roof and the body blocks you, and the sides open while the consist is stopped so you can step in.
- Manual driving follows train physics (`realisticManualDriving`, on by default): traction changes with notch and speed, and grades, curves and running resistance all affect speed. Every train parameter can be set per siding with `/rte trainphysics`.
- ATP for manual driving: the permitted speed follows the line speed, lower limits ahead and the next point the train must stop at. A few km/h over only warns, more applies the service brake, far over applies the emergency brake.
- A reverser handle (key N by default): forward, neutral and reverse, changed only at a standstill. Timetabled trains reverse at up to 10 km/h for up to 50 m per move, and not when another train is within 30 m behind.
- A driver dashboard in two skeuomorphic styles you can switch between, a metro desk and a high-speed DMI: speed with the permitted and target speeds, notch, reverser, ATP state and the switch ahead.
- A driver console (V by default): drag the master controller handle, click the reverser knob and the switch buttons with the mouse.
- Free consists: trains that leave the timetable and run anywhere on the track. Spawn one from the MTR siding screen with one click, right-click a car with a driver key to take the cab, and sneak-right-click a car to uncouple or remove. Standing on a car floor or roof carries you along, the sides open at a standstill so you can step on and off, and walking out of the cab stops driving. Server operators can also use `/rte consist` commands. They are drawn with their own vehicle models and play their motor and running sounds, saved with the world and shown to every player.
- Train Sim World style driving for free consists: holding a key moves the handle smoothly instead of stepping notches, with a short pause at the zero and brake positions. Simple mode uses one combined power and brake handle that brakes at once; expert mode (J at a standstill) splits the power handle from the brake handle (' and ; by default), and the brake builds up and releases over a few seconds like an air brake. A second press at full brake gives the emergency brake. A new HUD in the corner shows speed, the line limit, the next lower limit and how far away it is, the next platform, the grade and both handles with the effort actually applied, and the driver console has continuous sliders.
- Free consist parts: every car keeps its own door, headlight and pantograph state, saved with the world and following the car through coupling and uncoupling. Drivers open and close the left and right doors with [ and ], switch the headlights with G and raise or lower the pantographs with P; passengers can only step on or off on the side whose doors are open. Train scripts read the states with `train.part(name)` and `train.part(name, car)`.
- Horn and more parts: drivers sound the horn with H. The default horn is RTE's own two-tone horn, and resource packs can give each vehicle its own horn sound. The driver console can work a part on one car or on the whole train, and vehicles can declare wipers, cab lights, sunblinds and bells as parts.
- Redrawn driver dashboards: the metro desk and the DMI are drawn in high resolution with Noto Sans and full anti-aliasing. The DMI lays out the speedometer, a planning area with the limits and grade ahead, door and pantograph states for every car and live train data (traction and brake force, brake cylinder, brake pipe, line current, mass, consist and grade) on one screen.
- Coupling and uncoupling: free consists couple when they meet at up to 5 km/h, head on or from behind, and bounce apart in faster collisions. `/rte consist uncouple` splits a consist between any two cars.
- Fixed car position interpolation and orientation across coupling and uncoupling, contact at rail junctions, and stale rendering after removing the last free consist.
- Fixed free-consist vehicle snapshots on dedicated servers. Transferring driving control now revokes the previous driver immediately, and disconnected players, spectators and flying players no longer retain obsolete riding or driving sessions.
- Beta limitation: free consists do not share occupancy protection with timetable trains; use separate tracks.
- Unpowered rolling: free consists roll down grades, coast against running resistance and curve resistance, and stop at buffers.
- Switches for free consists: at each junction a free consist takes the branch the switch is set to (straight on by default). Switches can be thrown with `/rte switch`, by sneak-clicking a junction node with the rail path editor (arrows show the setting while you hold it), by clicking a junction on the online map, or from the cab with the arrow keys or the driver console buttons before reaching it. A switch with a train on it cannot be thrown.
- JavaScript API for car crowding: scripts can read how full each car is.
- Oversized block atlases no longer break resource reloads. When the block and item textures of all packs and mods would not fit, RTE shrinks only the largest textures, one power of two at a time and keeping their proportions, until the atlas fits within `atlasMaxSize` (16384 by default, capped by what the graphics card supports). The log lists which textures were shrunk. Not available on Minecraft 1.19.2, which stitches atlases differently.
- Worlds from MTR 3 with ANTE keep their straight nodes: `mtrsteamloco:direct_node` blocks, items and block entities load as RTE straight nodes and keep their bound angle. ANTE eye candies are already taken over by MTR 4 itself.
- ImGui on Android: RTE bundles an arm64 build of the ImGui native library for Android launchers such as FCL. Actual launcher compatibility still needs testing.
- A separate rail window on R: it lists every property of the rail you point at, changes apply at once, and your brush settings are neither read nor changed. The brush keeps its own window. Long rails can be picked and edited again.
- Rigid catenary in the catenary planner: supports sit above the track nodes and on block centres of straight rails, so the beam follows the track. Portal frames and a truss along the track can be built with it for outdoor lines.
- The online map has a light theme and follows the system by default. (#21)
- The line voltage on the driver dashboards drops under traction and rises with regenerative braking.
- Resource pack scripts can use `console.log` and, with Cloth Config installed, `IScreen.ClothConfig2.newButtonListEntry` and `newButtonCycleListEntry`.
- Refresh the player's position when stepping onto or off a gangway without applying the same movement twice. (#11)
- Fixed outdated gangway policy caches during resource registration and retained required vehicle metadata when delegating scripts to JCM.
- Improved compatibility with JCM when several add-ons register scripting objects; unknown objects no longer interrupt detection of supported entries.
- Fixed MTR 3 vehicle OBJ part placement on Minecraft 1.21.1; specific packs still need player retesting. (#16)
- Fixed legacy vehicle resource registration failing on MTR 4.1.0-beta.2. Some legacy OBJ rendering and JS callbacks on 1.21.1 still need verification; this build remains experimental.
- Fixed the compound creator starting or ending away from the nodes: work starts at the node you click first and covers the whole rail.
- Fixed a crash when clicking in the slice canvas after the canvas size had changed.
- Fixed the grade, rating and straight lengths in the rail window not updating until it was reopened.
- Fixed doors of some MTR 3 vehicles not opening visually when a car is made of several models.
- Fixed a new rail that the server rejected staying visible until you rejoined.
- Fixed the time in the web dispatch console being reset while you were entering it.

- The network protocol has changed. Update both the client and server; back up your world before upgrading from 1.0.0.

### 中文

- 节点坡度：轨道可以延续相邻轨道在节点处的坡度，不再一律从平坡开始。轨道设置窗口显示两端节点处的坡度；两侧坡度不同时，可选择以哪一侧为准。
- 在线地图的下拉列表、开关、滑块、数字框和确认窗口改为自制控件，在各浏览器中外观和操作一致。（#20）
- 连接轨道时的屏幕下方、轨道设置窗口和直线节点窗口显示轨道两端的直线长度，便于判断弯道是否充分利用。
- “折中”按钮：直线节点可自动调整朝向，使相连轨道中最小的曲线半径尽可能大；两段轨道坡度不同时，可统一采用居中的节点坡度。
- 自动贝塞尔曲线轨道（包括连接自由节点的轨道）支持纵曲线半径：平面走向不变，两端保持节点的坡度，中间按输入的半径过渡；输入 0 时保持原有高度。此类轨道上原先保存的半径不起作用，更新后将会生效。
- 坡度可按 ‰ 或角度输入，适用于轨道两端的坡度和直线节点的俯仰角，轨道设置窗口同时显示两种单位。
- 超高可按厘米输入，以两侧轨头中心距 150 cm 与角度换算。
- 建议速度改按铁路一般地段的标准估算；轨道设置超高后，根据各处的实际超高计算。向弯道内侧倾斜时建议速度提高，向外侧倾斜时降低。
- 复合创建器即时预览：手持复合创建器并指向轨道时，沿该轨道显示全部切片任务的铺设结果，区分新增、替换和清除的方块。预览随编辑内容更新，并从先点击的节点开始。轨道修改器任务不显示预览。
- 全部配置项已整理至配置界面并分页显示，将指针停留在选项上可查看对应的配置键。单人存档的所有者和具有 4 级权限的管理员还可以在界面中修改存档的服务端选项。
- 斜向碰撞箱（类似 Create）：轨道和列车的碰撞箱现在会跟着弯道、斜线和坡道的实际走向与坡度旋转，不再被放大成横平竖直的方块。斜着的列车或轨道旁边可以贴着走，不会被看不见的角挡住；撞到斜墙会顺着墙滑开；站在坡上不会慢慢往下溜。碰撞箱预览也画成旋转后的形状。自由车组也有同样的斜向车身碰撞箱：车顶能站人、车身挡人，停稳时两侧打开可以走进车厢。
- 手动驾驶按列车物理计算（`realisticManualDriving`，默认打开）：牵引力随档位和速度变化，坡道、曲线和运行阻力都会影响速度。所有列车参数都可以用 `/rte trainphysics` 按存车线单独设置。
- 手动驾驶加入 ATP：允许速度按线路限速、前方更低的限速和前方必须停车的位置计算；超速不多只报警，超得多施加常用制动，超得很多施加紧急制动。
- 换向手柄（默认 N 键）：前进、中立、后退三挡，只能在停稳时扳动。时刻表列车倒车最快 10 km/h、单次最多 50 米，车尾后方 30 米内有别的列车时不能倒车。
- 司机仪表：拟物化的地铁司机台和高铁 DMI 两种风格，可以随时切换。显示速度、允许速度和目标速度、档位、换向手柄、ATP 状态和前方道岔。
- 司机台：按 V 打开，用鼠标拖动司控器手柄、点换向旋钮和道岔按钮来操作。
- 自由车组：脱离时刻表、可以在任意轨道上运行的车组。在 MTR 存车线设置界面一键生成，手持司机钥匙右键车厢上车驾驶，潜行右键车厢可以摘钩或移除；站在车厢地板或车顶上会随车移动，停稳时两侧打开可以上下车；驾驶时走出驾驶室即停止驾驶。服主也可以用命令控制。自由车组显示各自的车辆模型并播放电机和运行声音，随存档保存，所有玩家都能看到。
- 自由车组的 TSW 式驾驶：按住按键时手柄连续平滑移动，不再一格一格跳，经过零位和制动起始位时稍作停顿。简单模式是牵引制动合一的单手柄，制动立即生效；专家模式（停车时按 J 切换）牵引手柄和制动手柄分开（制动默认 ' 和 ; 键），制动像空气制动一样在几秒内逐渐建立和缓解。制动满位再按一次进入紧急制动。屏幕角落的新 HUD 显示速度、线路限速、前方更低的限速及距离、前方站台、坡度，以及两根手柄的位置和实际出力；司机台也改成了连续滑杆。
- 自由车组部件：每节车各自记录车门、头灯和受电弓的状态，随存档保存，连挂和解编时跟着车走。司机用 [ 和 ] 开关左右车门，G 开关头灯，P 升降受电弓；乘客只能从开着门的一侧上下车。列车脚本可以用 `train.part(name)` 和 `train.part(name, car)` 读取这些状态。
- 鸣笛与更多部件：司机按 H 鸣笛，默认是 RTE 自带的原创双音风笛，资源包可以给每种车单独指定鸣笛声音。司机台可以只操作某一节车，也可以操作整列车；车辆还可以声明雨刷、司机室灯、遮阳帘和电铃等部件。
- 重新绘制的司机仪表：地铁司机台和 DMI 改为用 Noto Sans 高分辨率绘制，全部抗锯齿。DMI 在一屏内同时显示速度表、带前方限速和坡度的规划区、每节车的车门和受电弓状态，以及实时列车数据（牵引力、制动力、制动缸、列车管、网流、总质量、编组和坡度）。
- 连挂与摘钩：自由车组以 5 km/h 以内相遇时自动连挂（追尾或迎面都可以），更快相撞时互相弹开；`/rte consist uncouple` 可以在任意两节车厢之间摘开。
- 修复连挂和摘钩后的车厢插值、朝向、轨道节点处接触以及最后一列自由车组的残影。
- 修复专用服务端自由车组的车型同步；司机接管时立即撤销原司机的驾驶权，断线、旁观或飞行时不再残留过期的驾驶和乘坐状态。
- Beta 版限制：自由车组与时刻表列车尚未共享占用防护，请分线运行。
- 无动力溜行：自由车组会顺坡溜行，惰行时受运行阻力和曲线阻力减速，到车挡停下。
- 自由车组的道岔：每个岔口按道岔开向通过，默认开直股。可以用 `/rte switch` 扳道，可以拿轨道路径编辑器潜行右键岔心节点（手持时显示开向箭头），可以在在线地图上点岔口，也可以在驾驶室里用方向键或司机台按钮扳前方的道岔。道岔上有车时不能扳动。
- 车厢拥挤度 JS API：脚本可以读取每节车厢的拥挤程度。
- 方块图集过大时不再导致资源重载失败。所有资源包和模组的方块、物品贴图拼不进图集时，RTE 只缩小最大的那些贴图，每次缩一半并保持原有比例，直到图集能放进 `atlasMaxSize` 之内（默认 16384，同时受显卡上限约束）。日志会列出被缩小的贴图。Minecraft 1.19.2 拼图集的方式不同，不支持这项功能。
- MTR 3 + ANTE 的老存档保留直线节点：`mtrsteamloco:direct_node` 方块、物品和方块实体会作为 RTE 直线节点加载，已绑定的角度保持不变。ANTE 的装饰物由 MTR 4 自己接管。
- 安卓上的 ImGui：RTE 附带 arm64 版的 ImGui 原生库，面向 FCL 等安卓启动器。仍待安卓实机确认。
- 按 R 打开独立的“轨道编辑”窗口：直接列出所指轨道的全部属性，修改后立即生效，不读取也不改写刷子中的设置；刷子保留原有窗口。较长的轨道恢复可选取和编辑。
- 接触网规划器支持刚性接触网：支撑点设在轨道节点上方和直线上的方块中心，汇流排与轨道走向一致；室外线路可同时架设门架和纵向桁架。
- 在线地图新增浅色主题，默认跟随系统。(#21)
- 司机仪表的网压随负载变化：牵引时下降，再生制动时上升。
- 资源包脚本可使用 `console.log`，安装 Cloth Config 后还可使用 `IScreen.ClothConfig2.newButtonListEntry` 和 `newButtonCycleListEntry`。
- 进出贯通道时立即更新玩家位置，避免同一帧重复计算行走距离。（#11）
- 修复资源注册时风挡判断缓存未刷新的问题；交由 JCM 执行脚本时仍会加载必要的车辆资料。
- 改善 JCM 与其他附属的脚本兼容性，未知脚本对象不再中断其他受支持对象的检测。
- 修复 Minecraft 1.21.1 下 MTR 3 OBJ 车辆部件的位置计算，具体资源包仍待玩家复测。（#16）
- 修复 MTR 4.1.0-beta.2 下旧版车辆资源无法注册的问题。1.21.1 的部分旧版 OBJ 显示和 JS 回调仍待验证，该版本为实验性支持。
- 修复复合创建器的起止位置偏离节点：现从先点击的节点开始，铺满整段轨道。
- 修复画布尺寸改变后，在切片画布中点击导致的崩溃。
- 修复轨道窗口中的坡度、评级和直线长度须重新打开才更新。
- 修复部分 MTR 3 车辆的车厢由多个模型组成时，车门没有开启动画。
- 修复被服务端拒绝的新建轨道在重新进入前仍然显示。
- 修复网页调度台的世界时间在输入时被重置。
- 网络协议已更新，客户端与服务端需同时更新；从 1.0.0 升级前请备份存档。


---

## 1.0.0-hotfix.5

### English

- Fixed gangways being stretched across a whole car when a model is left out of some cars of the train, as in the Chongqing AS series pack. (#9)
- A rail or eye candy model that fails to load no longer keeps the other entries in the same file from loading, and the log now names the resource pack it came from. (#13)
- Fixed delayed trains jumping to a higher speed in an instant when they run into a section with a higher limit while catching up. They now accelerate normally. (#15)
- Fixed car bodies of some MTR 3 packs drawn with the wrong texture on Minecraft 1.21.1. (#16)
- Fixed vehicle lights not being drawn, and the light editor finding no nearby train, on Minecraft 1.21.1. (#17)
- Fixed the reversed pinch zoom direction on the 2D web map. (#18)
- The network protocol is unchanged, so 1.0.0-hotfix.2 to 1.0.0-hotfix.4 clients and servers work with 1.0.0-hotfix.5.

### 中文

- 修复部分模型不在某些车厢显示时，连接处被拉长至整节车厢的问题，例如重庆 AS 系列车辆追加。（#9）
- 某个轨道或装饰物件模型加载失败时，不再连带同一文件中的其他条目无法加载；日志会写明它来自哪个资源包。（#13）
- 修复晚点列车赶点时，进入限速更高的区段后速度瞬间跳升的问题，现在会正常加速。（#15）
- 修复 Minecraft 1.21.1 下部分 MTR 3 资源包车身贴图错误的问题。（#16）
- 修复 Minecraft 1.21.1 下车灯不显示、灯光编辑器检测不到附近列车的问题。（#17）
- 修复网页地图 2D 模式双指缩放方向相反的问题。（#18）
- 网络协议没有变化，1.0.0-hotfix.2 至 1.0.0-hotfix.4 的客户端、服务端都可以和 1.0.0-hotfix.5 互通。

## 1.0.0-hotfix.4

### English

- The web map no longer rebuilds its data or scans terrain while nobody has it open, which lowers the server tick time. Data for rail crossings and dispatching is still collected when those features are in use. Alert history and terrain are therefore only recorded while the map is open.
- The background terrain scan of saved chunks is now off by default and pauses when the server is slow. Existing worlds keep the value already in `rte_config.json`; set `terrainScanChunksPerTick` to 0 there to turn it off.
- Rail edits refused by the server are no longer silent. You get a message saying why, and the rail goes back to its saved state at once instead of after rejoining.
- The 128 block edit range is now measured to the nearest point of an existing rail instead of to both ends, so long rails can be edited from the middle.
- Fixed the game or server freezing when previewing or connecting nearly straight rails with a huge radius.
- Roll position, roll angle and roll offset can now be typed in as well as dragged.
- Rails can now have a single vertical curve. The rail brush and the compound creator have a new "Vertical curve at" option: both ends (default, as before), low end only or high end only. The other end keeps its slope, and the brush shows its gradient so you can match the next rail. It applies to rails between normal nodes, not to Bezier rails. All players and the server need 1.0.0-hotfix.4 to see it; older versions show such rails with two curves and drop the setting when they edit them.
- Trains now follow the vertical curve radius set on a rail. Before, only the rail was drawn with it while trains kept the default height, so they could sink into or float above the rail.
- Fixed straight sloped rails having their high and low ends swapped after a node angle was changed, depending on which end the rail was built from.
- The path editor now says that the vertical curve radius has no effect on Bezier rails, such as those connected to free nodes, instead of showing 0.
- The network protocol is unchanged, so 1.0.0-hotfix.2 and 1.0.0-hotfix.3 clients and servers work with 1.0.0-hotfix.4.

### 中文

- 没有人打开网页地图时，不再重建地图数据，也不再扫描地形，降低服务器每刻耗时。道口联锁、调度等功能在用时仍会照常采集数据。因此告警历史和地形只在有人打开地图时记录。
- 存档区块的后台地形扫描改为默认关闭，服务器较卡时自动暂停。已有存档沿用 `rte_config.json` 里原来的值，想关闭请把 `terrainScanChunksPerTick` 改为 0。
- 服务器拒绝轨道修改时不再毫无提示：会说明原因，并立即恢复成已保存的样子，不用等到重新进入才发现。
- 修改已有轨道的 128 格距离限制改为按离轨道最近的点计算，不再要求两端都在范围内，长轨道可以站在中间修改。
- 修复预览或连接半径极大、接近直线的轨道时，游戏或服务器卡死。
- 滚转的位置、角度和偏移现在除了拖动，也可以直接输入数字。
- 轨道可以只设一个纵曲线。轨道刷和复合构建器新增“纵曲线位置”：两端（默认，和以前一样）、仅低端、仅高端。另一端保持斜坡，轨道刷会显示那一端的坡度，方便和下一段轨道对齐。只适用于普通节点之间的轨道，贝塞尔轨道不适用。服务器和所有玩家都要用 1.0.0-hotfix.4 才能正确显示；旧版本仍会显示成两个纵曲线，用旧版本修改这条轨道还会丢失这项设置。
- 列车现在会按轨道设置的纵曲线半径行驶。以前只有轨道按它绘制，列车仍走默认高度，可能陷进轨道或浮在上方。
- 修复了直线坡道在调整节点角度后，因铺设方向不同而可能高低颠倒的问题。
- 贝塞尔轨道（例如连接自由节点的轨道）的纵曲线半径不起作用，路径编辑器现在会直接说明，不再显示 0。
- 网络协议没有变化，1.0.0-hotfix.2 和 1.0.0-hotfix.3 的客户端、服务端都可以和 1.0.0-hotfix.4 互通。

## 1.0.0-hotfix.3

### English

- Fixed train scripts failing with "No language for id regex found" whenever GraalJS ran a script that uses regular expressions. The regex engine was left out of the packaged jar, so every script that fell back from Rhino to GraalJS and used a regular expression stopped working. Doors, displays and other script-driven parts of those trains are drawn again.
- OBJ models whose material library (`.mtl`) is missing from the resource pack no longer stop the whole train script. RTE logs a warning and uses the texture named after each material instead, for example `jscn.png` for material `jscn`.
- Fixed mirrored parts of legacy OBJ trains (`mirror: true`) being placed on the wrong side.
- Fixed the compound creator swapping left and right on some curves. Sections now follow the direction you are facing instead of the order the rail was stored in.
- Legacy trains with legacy doorways get their floor built whenever legacy doorways are on, and the floor stays inside the car body, so you can walk out through open doors.
- Free node editor: right click selects a node and right click on the selected node opens its settings; left click on a node breaks it, and left click on a gizmo handle still drags it.
- When ImGui cannot start (for example on Android launchers such as FCL), the path editor and route path creator skip their ImGui panels instead of crashing the game.
- RTE now requires MTR 4.0.5 or newer, the oldest version its compatibility hooks are checked against.
- The network protocol is unchanged, so 1.0.0-hotfix.2 clients and servers work with 1.0.0-hotfix.3.

### 中文

- 修复 GraalJS 运行带正则表达式的脚本时报错“No language for id regex found”。正则引擎没有被打包进 jar，凡是从 Rhino 退回 GraalJS、又用到正则的列车脚本都会失效；现在这些列车的车门、屏幕等由脚本驱动的部分恢复正常。
- 资源包缺少 OBJ 的材质文件（`.mtl`）时，不再导致整个列车脚本中止。RTE 会打一条警告，改用和材质同名的贴图，例如材质 `jscn` 对应 `jscn.png`。
- 修复老格式 OBJ 列车中 `mirror: true` 的镜像部件位置左右反了。
- 修复复合建造器在部分弯道上左右颠倒。现在按玩家面朝的方向铺设，不再取决于轨道的存储方向。
- 开启老格式门洞时，老格式列车始终会生成车厢地板，并且地板保持在车体内部，可以从打开的车门走出去。
- 自由节点编辑：右键选中节点，对已选中的节点再右键打开设置；左键点节点直接破坏，左键点坐标轴手柄仍然是拖动。
- ImGui 无法启动时（例如 FCL 等安卓启动器），轨道路径编辑器和线路路径创建器会跳过 ImGui 面板，不再导致游戏崩溃。
- RTE 现在要求 MTR 4.0.5 或更新版本，这是兼容代码经过核对的最低版本。
- 网络协议没有变化，1.0.0-hotfix.2 与 1.0.0-hotfix.3 的客户端和服务端可以混用。

---

## 1.0.0-hotfix.2

### English

- Fixed players being unable to walk between cars of trains whose resource pack leaves out every gangway field. Only `has_gangway_connection: false` now stops "Force gangways on all cars". (#11)
- Server security: several client requests could change blocks anywhere without any permission check. A player could write data into any block entity, place trackside objects, parallel nodes and catenary anywhere, and change depot rules and train settings. Each of them now needs operator rights, or build permission within 128 blocks, and block data can only be written into RTE eye candy and direct nodes.
- The network protocol is unchanged, so 1.0.0-hotfix.1 clients can join 1.0.0-hotfix.2 servers. Server owners should update as soon as possible.

### 中文

- 修复资源包没有写任何贯通道字段的列车无法在车厢之间走动。现在只有明确写了 `has_gangway_connection: false` 才会让“强制所有车厢带贯通道”不生效。（#11）
- 服务端安全：多个客户端请求原本没有任何权限检查，玩家可以向任意方块实体写入数据，在任意位置放置轨旁物件、平行节点和接触网，还能修改车厂规则和列车设置。现在这些请求都需要管理员权限，或在 128 格内且有建造权限；方块数据也只能写入 RTE 的装饰物和直线节点。
- 网络协议没有变化，1.0.0-hotfix.1 的客户端可以直接进入 1.0.0-hotfix.2 的服务器。服主请尽快更新服务端。

---

## 1.0.0-hotfix.1

### English

- Fixed RTE failing to load on NeoForge 21.1 for Minecraft 1.21.1 ("Cannot register payload rte:packet"). Server to client packets now use their own channel. (#6)
- Fixed LCD scripts losing route and interchange information because the script sandbox refused the proxy objects that MTR returns. (#8)
- Fixed script light layers covering the screen layers right behind them, which left Dalian door screens showing only red dots. Light layers are now drawn before the other layers without a depth offset, the same way MTR does. (#10)
- Fixed NeoForge 1.21.1 failing to load MTR vehicles with a mixin error, and several legacy train fixes being skipped silently on 1.21.1. MTR builds for Fabric and NeoForge number their internal lambdas differently, so RTE now matches them by signature.
- Fixed MTR 3 resource pack trains being run by both JCM 2.3 and RTE, which drew parts twice, made air conditioners and floors flicker and stretched gangways. (#2)
- Fixed MTR 3 script-only trains standing one block too far apart, which stretched or squashed the gangways between cars. (#2)
- Fixed the built-in gangway disappearing on trains whose script file names merely contain "conn_"; RTE now looks at what the scripts draw. (#7)
- Fixed switching a node to a direct node dropping its offsets, pitch and attachment face. (#5)
- Fixed the vertical curve recursion crash in the rail brush editor and new rails on direct nodes snapping to the block centre. (#3)
- ImGui screens scale with the window height on high resolution displays; `imguiScale` in `rte.json` sets the scale by hand. (#12)
- The network protocol changed: clients and servers both need 1.0.0-hotfix.1.

### 中文

- 修复 Minecraft 1.21.1 的 NeoForge 21.1 上 RTE 无法加载（“Cannot register payload rte:packet”）。服务端发往客户端的包改用独立的通道。（#6）
- 修复脚本沙箱拒绝 MTR 返回的代理对象，导致 LCD 脚本拿不到线路和换乘信息。（#8）
- 修复脚本灯光层盖住紧贴在后面的屏幕层，导致大连门屏只剩红点。灯光层改为与 MTR 一致，先于其他层绘制，且不再做深度偏移。（#10）
- 修复 NeoForge 1.21.1 加载 MTR 车辆时因 mixin 错误失败，以及 1.21.1 上多项老车修复被静默跳过。Fabric 与 NeoForge 版 MTR 内部 lambda 编号不同，RTE 改为按签名匹配。
- 修复 MTR3 资源包列车同时被 JCM 2.3 和 RTE 执行脚本，导致部件画两遍、空调和地板闪烁、风挡被拉长。（#2）
- 修复 MTR3 纯脚本列车车厢之间多隔了一格，导致连接处被拉长或压扁。（#2）
- 修复脚本文件名里只是带有“conn_”的列车被误判为自带风挡，内置风挡消失；现在按脚本实际绘制的内容判断。（#7）
- 修复把节点切换为直线节点时丢失偏移、俯仰和贴附面。（#5）
- 修复轨道刷子编辑器中竖曲线递归导致的崩溃，以及在直线节点上新建的轨道吸附到方块中心。（#3）
- 高分辨率屏幕上 ImGui 界面会随窗口高度放大；也可以在 `rte.json` 里用 `imguiScale` 手动指定倍数。（#12）
- 网络协议有变化，客户端和服务端都需要更新到 1.0.0-hotfix.1。

---

## 1.0.0

### English

- Scripted rail styles: rail styles in resource packs can run a JavaScript file (`scriptFiles`) to draw animated models along each rail. Styles with only a script and no `model` now work too.
- Rail triggers: a rail can carry key/value pairs that are written into a train's custom data when its head enters the rail, so train scripts can switch parts at chosen places.
- Rails that only use MTR 4's own rail styles keep those styles instead of being drawn with RTE's default sleepers.
- Two node editor windows open at once no longer share buttons.
- Vehicle light editor: adjust light positions in 3D on the train, plus colour, brightness, flare size, blinking and mirroring, saved per vehicle type and exportable as a resource pack file.
- Headlights draw a lens glare with a horizontal streak; automatically found lamps are moved to the outer surface of the car so they no longer light up the cab.
- The train screen lists custom data that no script has registered, so rail trigger values can be seen and edited.
- Fixed the route path creator crashing when right-clicking the air.
- Fixed rails set to "(hidden)" still drawing MTR's default rail.
- Fixed scripted LCDs going blank when two packs declare the same top-level `const` (for example several Wanfang packs together), and the GraalJS fallback failing to start since beta.3.
- Volumetric headlight beams are smoother: less grain, no hard edge at the beam boundary, and slightly less haze.
- Experimental builds for Minecraft 1.19.2 with MTR 4.0.5 (Fabric and Forge).
- Experimental builds for Minecraft 1.21.1 with MTR 4.1.0-beta.2 (Fabric and NeoForge). Not yet available on 1.21.1: the catenary planner (MSD has no 1.21.1 release), the door and floor fixes for old OBJ resource packs, the extra node and rail tool actions, and the depot screen and map additions.
- OBJ and CSV models whose material names carry an unknown render type (such as Blender's `436.002`) now load and draw as exterior instead of failing.
- Scripted rails expose the NTE-style rail getters such as `getRenderReversed()`.
- One runaway script on a train no longer stops the other scripts on that train from creating their textures.
- Fixed `train.trainCars()` returning 1 for head and tail cars whose script list differs from the middle cars, which sent some car number scripts into an endless loop. Cars in one coupled unit now all see the whole unit again.
- Online map: a web page served by the game shows rails, stations, depots, terrain and live trains, with search, share links, image export, distance measuring, replay and route diagrams. Players log in with `/rteweb login`.
- Web dispatching for players with permission: hold, skip, delay, speed limits, emergency stop, return to depot, blocking or limiting rail sections, deploying or clearing depots, extra trips from a siding or a platform, a dispatch console and an audit log.
- Yielding: routes can be given a priority. A lower-priority train stopped at a station with a passing track waits for an approaching higher-priority train to pass, at most once per stop and for at most five minutes, and never when the faster train is blocked.
- 3D view of the online map: rails at their real heights, viaduct pillars, stations with several levels and live trains. Clicking a train opens the same dispatch panel as the 2D map.
- The online map can colour rails by route.
- Fixed rails and eye candy drawn black where they pass through a block that absorbs light.
- In-game self tests and the test network generator are no longer included in release builds.
- Level crossing interlock (`crossingInterlock` in `rte_config.json`, off by default): rails that cross each other at the same height let only one train through at a time, and a train does not enter a crossing whose exit is occupied. It suits lines whose rails are split into short sections around each crossing; with one very long rail between stations the whole rail is locked, so leave it off.
- Fixed elevated rails sometimes drawn black when their chunk was built before the client had light data.
- Train dots on the online map and the in-game dashboard no longer twitch between position updates.
- Trains that loop back to the start of their route no longer drag their cars across the online map.
- Rails used by several routes take the colour of the main line instead of a branch or through service.
- Yielding is stricter: a train only waits for a faster train that runs over the same approach rails, is moving and not blocked, and is close enough to arrive soon; it never waits when its own departure track is occupied.
- A train that yields or is held at a platform keeps its doors open while it waits and leaves as soon as it is released, instead of waiting with closed doors and then opening them again. This also covers platforms with very short dwell times.

### 中文

- 支持资源包脚本轨道：资源包里的轨道样式可以用 `scriptFiles` 挂 JS 脚本，沿每段轨道画会动的模型；只写脚本、不写 `model` 的样式也能使用。
- 新增轨道触发：轨道可以带键值，列车车头驶上时写进这列车的自定义数据，列车脚本据此在指定地点切换部件。
- 只用 MTR 4 自带轨道样式的轨道保留原样式，不再被 RTE 默认枕木覆盖。
- 同时打开两个节点编辑窗口时，按钮不再互相冲突。
- 新增车灯编辑器：在车上用 3D 方式调整灯位，并可调颜色、亮度、光斑大小、闪烁和左右镜像，按车型保存，可导出为资源包文件。
- 车头灯改为带横向光带的炫光；自动识别的灯位推到车体外表面，不再照亮司机室内部。
- 列车界面会列出没有被脚本登记的自定义数据，轨道触发写入的值可以查看和修改。
- 修复路线路径创建器右键空气时崩溃。
- 修复设为「（隐藏）」的轨道仍然显示 MTR 默认轨道。
- 修复多个资源包在顶层重复声明同名 `const`（例如同时装多个万方包）时脚本 LCD 不显示，以及 beta.3 起 GraalJS 备用引擎无法启动的问题。
- 车头灯体积光更平滑：噪点更少，光锥边缘不再出现硬边，整体雾感略微减弱。
- 新增 Minecraft 1.19.2（MTR 4.0.5）测试版构建，支持 Fabric 和 Forge。
- 新增 Minecraft 1.21.1（MTR 4.1.0-beta.2）测试版构建，支持 Fabric 和 NeoForge。1.21.1 上暂不可用：接触网规划器（MSD 没有 1.21.1 版本）、老资源包 OBJ 的车门与地板修正、节点与轨道工具的扩展操作、车厂界面与地图的附加功能。
- 材质名带有未知渲染类型（例如 Blender 自动生成的 `436.002`）的 OBJ、CSV 模型不再加载失败，按 exterior 绘制。
- 脚本轨道补上 `getRenderReversed()` 等 NTE 风格的轨道属性方法。
- 同一列车上某个脚本陷入死循环时，不再连带其他脚本无法创建贴图。
- 修复头尾车与中间车脚本列表不同时，头尾车的 `train.trainCars()` 只返回 1，导致部分车号脚本死循环。同一编组单元内的车重新按整组计数。
- 新增在线线路图：游戏直接提供网页，显示轨道、车站、车厂、地形和实时列车，支持搜索、分享链接、导出图片、测距、回放和线路运行图。玩家用 `/rteweb login` 登录。
- 新增网页调度（需要权限）：扣车、越站、延时发车、临时限速、紧急停车、收车回厂、区段封锁与限速、车厂立即发车与清空、从存车线或站台临时开行、调度台和审计日志。
- 新增待避：可以给线路设置优先级。低优先级列车停在有越行股道的车站时，会等后方即将到达的高优先级列车先通过；每站最多一次、最长 5 分钟，快车被挡住时不会等待。
- 在线线路图新增 3D 视图：轨道按真实高度显示，带高架桥墩、多层车站和实时列车；点击列车打开与 2D 地图相同的调度面板。
- 在线线路图新增「按线路」轨道配色。
- 修复轨道和装饰物件经过吸光方块时显示成全黑。
- 游戏内自检和测试路网生成工具不再打包进正式版。
- 新增平交道口互锁（`rte_config.json` 中的 `crossingInterlock`，默认关闭）：同一高度互相交叉的轨道同一时间只放行一列车，道口出口被占用时列车不进入道口。适合在道口前后把轨道切成短区段的线路；如果两站之间是一整根超长轨道，整根轨道都会被锁住，不建议打开。
- 修复客户端还没拿到光照数据就构建区块时，高架轨道有时显示成全黑。
- 在线线路图和游戏内仪表板上的列车点在两次位置更新之间不再抽搐。
- 跑完一圈回到起点的列车，不再在在线线路图上拖着车厢横穿地图。
- 多条线路共用的轨道按干线配色，不再被支线或跨线车的颜色覆盖。
- 待避判断更严格：只等走同一进站轨道、正在行驶且没有被挡住、并且很快就会到达的快车；本车出站轨道被占用时不待避。
- 待避或被扣在站台的列车，等待期间保持开门，放行后直接关门发车，不再关着门等完再重新开门停站；停站时间很短的站台也一样。

---

## 1.0.0-beta.4

### English

- Vehicle lights: headlights with soft volumetric beams that light up the track and ground per pixel, plus tail lights. Lamp positions are read from the vehicle model (MTR 4 packs, MTR 3 JSON packs and scripted trains). Works with Iris shader packs. Packs can define their own lights in `rte_vehicle_lights.json`.
- Rail scripts and mechanisms: group rails in the rail editor and attach a JavaScript file to build turntables, transfer tables and drawbridges. Scripts react to approaching trains, redstone and right clicks, can move and rotate rails, hold signals at red, set speed limits and talk to train scripts. Trains wait until the mechanism lines up. Turntable and drawbridge examples are included.
- Road markings: 11 kinds of lane lines, stop lines and crosswalks applied as rail models.
- Train exterior collision (off by default): stand and walk on train roofs, car bodies block players, open doors let you board.
- Immersive Vehicles (1.20.1) cars collide with rail collision boxes.
- `/rte rails check` and `/rte rails clean` find and remove rails whose ends have no node block.
- Rail models, vertical curves, roll and other rail settings from NTE and ANTE worlds carry over when the world is opened with RTE.
- Fixed legacy OBJ door leaves being offset twice and mirrored doors opening the wrong way.
- Fixed legacy car filters in mixed formations, reversed tail cabs and missing gangways in some legacy packs.
- Fixed the LCD next station in manual driving, script displays flickering or drifting on curves, and displays lagging behind moving trains with shader packs.
- Fixed trains and rails turning black where they pass through solid blocks, and rail editor checkboxes not working without a brush in hand.
- Rail edits from non-operators are now limited to 128 blocks from the player and to places the player can build.

### 中文

- 新增车辆灯光：车头灯带柔和的体积光束，逐像素照亮轨道与地面；另有尾灯。灯的位置从车辆模型里读取，支持 MTR 4 资源包、MTR 3 的 JSON 资源包和脚本列车。兼容 Iris 光影。资源包可在 `rte_vehicle_lights.json` 里自定义灯光。
- 新增轨道脚本与机构：在轨道编辑界面把几段轨道编成一组并挂上 JS 脚本，就能做转车台、移车台、开合桥。脚本可以响应列车接近、红石和右键，转动或平移轨道，把信号保持红灯，限速，并和列车脚本互发消息。机构没对准时列车会停下等待。自带转车台与开合桥示例。
- 新增公路标线：11 种车道线、停止线与人行横道，以轨道模型的形式铺设。
- 新增列车外部碰撞箱（默认关闭）：车顶可以站人行走，车身挡住玩家，开门时可以上车。
- 沉浸式车辆（1.20.1）的车可以开上轨道碰撞箱。
- 新增 `/rte rails check` 与 `/rte rails clean`，查找并清除端点处没有节点方块的悬空轨道。
- 用 RTE 打开 NTE / ANTE 存档时，保留原来的轨道模型、竖曲线、超高等轨道设置。
- 修复旧版 OBJ 车门叶片偏移两次、镜像车门开反方向。
- 修复混编列车的旧版车型筛选、部分旧包尾车车头朝反、连接处缺失。
- 修复手动驾驶时 LCD 下一站不更新、脚本显示闪烁与曲线错位，以及开光影时显示屏落后于行驶中的列车。
- 修复列车和轨道穿过实心方块处发黑，以及不手持刷子时轨道编辑界面的复选框失效。
- 非 OP 玩家的轨道编辑限制在自身 128 格内、且自己有建造权限的位置。

---

## 1.0.0-beta.3

### English

- Minecraft 1.20.4 builds are now released; 1.20.1 is still supported.
- Free nodes: non-integer positions, Y offset and wall snapping, moved and rotated with a gizmo.
- Standable rail collision boxes with multi-column layouts and script-defined layouts.
- MTR 4 coupled and mixed consists: each unit runs its own train script, so LCDs and car numbers stay correct per unit; no gangway between units that meet cab to cab.
- JS debug panel; texture downscaling options in the `O` settings; the resource workbench exports vehicle sounds and can merge several vehicles into one pack.
- ReplayMod replays show free nodes and the gizmo.
- Fixed memory leaks in long sessions; script work and LCD textures for a single-unit train drop to 1/2–1/3; a script call over 3 seconds is stopped and its file and line are logged.
- Fixed doors, door lights, gangways, floors and multi-locomotive cab parts in legacy packs.
- Fixed free node smoothing, one-way rail mirroring, manual Bézier defaults and route path angle checks; brush edits apply immediately.
- Fixed missing OBJ materials in workbench exports, decorations not rendering with BBMODEL preloading, and several disconnect and script errors.

### 中文

- 正式发布 Minecraft 1.20.4 版本，1.20.1 继续支持。
- 新增自由节点：非整数坐标、Y 轴位移、墙面吸附，用 Gizmo 拖动和旋转。
- 新增可站立的轨道碰撞箱，支持多列排布与 JS 自定义布局。
- 支持 MTR 4 列车重联与混编：每个车组单独运行脚本，LCD 与车号按车组正确显示；车头相对的车组之间不画连接处。
- 新增 JS 调试面板；「O」键设置可调贴图降采样；资源工作台可导出车辆音效，多辆车可合并导出为一个资源包。
- ReplayMod 回放中显示自由节点与 Gizmo。
- 修复长时间游玩的内存泄漏；单车组列车的脚本开销与 LCD 贴图数量降至 1/2～1/3；脚本单次运行超过 3 秒自动中止，并在日志中给出文件与行号。
- 修复旧版资源包列车的车门、门灯、连接处、地板，以及多机车连挂时的车头部件。
- 修复自由节点轨道平滑、单向轨道镜像、手动贝塞尔默认方向、线路路径创建器误报角度；刷子编辑立即生效。
- 修复资源工作台导出遗漏 OBJ 材质、开启 BBMODEL 预加载后装饰不渲染，以及多项断线和脚本报错。

---

## 1.0.0-beta.2

### English

227 commits since beta.1. **All beta.1 users should update** — three separate
startup crashes are fixed here, including one that made the Forge build unusable
alongside another popular addon.

#### Startup crashes

- **Fixed the Forge build failing to launch when FangSu MTR Addon is installed.**
  Both mods bundled GraalJS under its original package names, and Forge's module
  system rejects two modules exporting the same package:
  `ResolutionException: Modules fangsu and rte export package
  com.oracle.truffle.api.exception`. The game never reached the mod loading stage.
  Every bundled dependency is now relocated under `cn.jstxjf_.rte.libs`, so RTE no
  longer collides with anything. Fabric was unaffected because it does not use JPMS.
- **Fixed a crash on Java 22 and newer.** The bundled GraalJS depends on an internal
  method removed in JDK 22. RTE now detects this and uses Rhino directly instead of
  attempting Graal and failing once per script. Rhino works on 17, 21 and 24.
- **Fixed the dedicated server crashing during item registration.**
  `NoClassDefFoundError: net/minecraft/class_437` — a client-only `Screen` type
  appeared in a method signature check, which the bytecode verifier resolves at class
  load time even though the code never runs server-side. Screen construction now
  happens inside a client-only class.
- **Fixed a hard crash that could terminate the game outright.** A race between the
  script thread uploading an LCD texture and the main thread reclaiming it wrote to
  freed native memory (`EXCEPTION_ACCESS_VIOLATION`). Most likely on trains with many
  displays.

#### New — compatibility with other MTR addons

RTE, JCM, FangSu and S1 all patch the same MTR code. When two mods hook the same
place and cancel the original, only the first one runs — **the other silently stops
working with no error**. That is the "installing A broke B" class of bug.

- **Added an arbitration prompt.** On first launch with any of these installed, RTE
  asks who should own each area: track angle maths, node right-click, track preview
  angles, one-way arrows, mesh de-duplication, vehicle scripts, eye-candy scripts.
  Where two addons contest the same area you can decide per addon.
- **Defaults are not "RTE always wins."** Mesh de-duplication defaults to JCM, whose
  implementation is an O(n) hash pass against RTE's "skip past a face limit".
- **Added eye-candy script de-duplication.** Previously only vehicle scripts were
  de-duplicated against JCM; scripted decorations rendered twice with no way to stop it.
- **Added `ModelManager.upload` as an alias.** Scripts loaded from the `mtrsteamloco`
  namespace are supplied by JCM but execute in RTE's engine, so the two APIs must
  agree on names.
- **Lowered mixin intrusiveness.** Several `@Overwrite` hooks became cancellable
  injections, so other mods hooking the same methods still run.

#### New — script `use` callback

Scripts can now declare clickable regions and receive right-clicks, on vehicles and
on decorations. Buttons, driving desks and manual door controls become scriptable.

```js
function create(ctx, state, train) {
    ctx.addUseBox("door_left", 0, -1.4, 1.0, -1.2, -1.2, 1.4, -0.8);
}
function use(ctx, state, train, event) {
    if (event.box === "door_left") { state.doorRequested = true; }
}
```

The event carries the hit point in local coordinates, distance, look direction, held
item and sneak state. **The coordinates are the same ones you draw the model in** —
no conversion needed. Scripts that register no regions are not affected at all.

#### New — Minecraft 1.20.4

The common module now compiles for both 1.20.1 and 1.20.4 through a source
preprocessor, and `collectJars` produces all four artifacts with SHA-256 checksums.
1.20.4 builds are confirmed to compile and load; in-game features are not yet
individually verified.

#### Resource Workbench — expanded

The in-game editor for vehicle resources shipped in beta.1; this release adds:

- Recursive model and part editor with enum dropdowns
- bbmodel import and local texture hot-swap
- Textured model viewport with element rotations applied
- Persistent copies via autoload, and export to a distributable resource pack zip

#### Catenary planner — expanded

- Plan the whole run inside the GUI with a top-view preview
- MSD model catenary blocks with facing and mirror variants
- Poles align perpendicular to the rail tangent; one-click yaw presets when a pack
  needs a different reference orientation
- Pole block offset is separate from wire position
- NaN nodes and runaway spans are rejected rather than producing broken geometry

#### Compound creator — expanded

- **Segmented slices** — cycle several cross-sections along the track, each with its
  own length. Click a segment to edit it on the canvas.
- **Piers** — drop a column straight down at a fixed spacing, stopping at the first
  non-air block.
- **Capture from world** — stand where the track will run, face along it, and pull the
  surrounding cross-section straight into the template.
- **Templates now store blocks by name** (`namespace:id[properties]`) instead of a
  numeric palette id, so a saved template survives changing your mod set. Old
  templates still load.

#### Track editing

- All three path editors share one canvas and toolbar layout, drawn through ImGui
- Rail path editor gained a geometry rating and view controls
- User-editable rail chain selection, with endpoint handles draggable in the world
- Chain smoothing uses adaptive control arms and angle-bisector tangents, and rolls
  itself back when it would introduce a kink
- Manual bezier endpoints snap to neighbour tangents sampled from geometry
- `R` bound to look-ray rail editing

#### Roll / superelevation

Substantial rework so that the car body, bogies, rails and riding camera all agree:

- Camera roll resolves at frame start and holds through starved frames
- Body and bogies bank about the rail plane using the same per-frame sample
- Rails draw with the same frame's roll as the world
- Roll only applies to the car the player is actually riding
- Roll sampling now matches ANTE's contract, including the pivot wrap
- One-click seam alignment for roll angles

#### Railway dashboard

- Routes coloured by pathfinding each line, with animated drawing
- Solid lines, labels and resilient segments on the map
- Rail archive so the map survives depot data dropping out

#### MTR 3.x resource pack compatibility

- `default.png` matched by filename, not by exact path
- `pack_format` check relaxed for packs built for older Minecraft versions
- Illegal resource paths get a legal alias generated
- Door direction, door side and `DOORWAY` part synthesis corrected
- Gangways use the pack's own textures, and legacy car spacing was restored
- Missing dependency packs are summarised instead of throwing per entry
- Missing textures render untextured rather than as the missing-texture checkerboard
- Oversized textures are downsampled on read
- Script paths tolerate uppercase and invalid characters
- Collections get array semantics under Rhino
- **Experimental**: `legacyVehicleTakeover` parses legacy obj vehicle definitions
  directly, bypassing MTR's conversion chain

#### Performance

- **Vehicle scripts run in parallel across vehicle types.** Previously all vehicles
  and decorations shared one script thread, so LCD refresh rate fell as more trains
  came into view even at a healthy frame rate.
- **Per-vehicle engine selection.** `scriptEngineOverrides` accepts wildcards, so heavy
  scripts can use GraalJS while everything else stays on Rhino for compatibility —
  no longer an all-or-nothing choice.
- Repeatedly failing script functions are backed off, fixing an exception storm that
  could exhaust memory
- Texture downsampling rewritten to use direct memory access
- bbmodel preloading capped by count and heap headroom, per reload rather than on a timer
- Preloaded vehicle models load on demand instead of at registration

#### Other fixes

- **Decoration collision boxes were rotated 180° away from their model** on every
  facing. This went unnoticed because all three built-in decorations are
  symmetric; only asymmetric custom shapes showed it.
- **Missing optional resource packs no longer open an error screen.** "Pack X is not
  installed, 27 decorations skipped" was reported as an exception with a full stack
  trace, indistinguishable from a real crash, on every launch.
- Fixed asymmetric coupling gaps — only the front padding had been overridden
- Fixed LCD station timing reading from two different path lists once server-side
  path sync engaged
- Fixed dwell being reported as a depot return
- Fixed platform distance and the built-in LCD layout
- Fixed car length rounding that misaligned couplers
- Removed D51 and DK3 assets originating from NTE

#### Interface

- All UI strings are now available in both English and Simplified Chinese
  (515 entries each, no gaps); Traditional Chinese and five other languages fall back
  to English where untranslated
- Log messages are English throughout, since logs get attached to issue reports
- Brush editing and MTR screen replacement are now separate options —
  `rteBrushEditing` (on) and `overrideMtrScreens` (off)

#### Still unresolved

- Front/rear mirroring is wrong on some legacy pack vehicles. RTE's own vehicle mixins
  were ruled out by disabling all fifteen of them, and MTR 4's `mirror`/`reversed`
  conversion was verified case by case against decompiled source. Root cause unknown.
- Car positions are offset on some legacy pack vehicles, unrelated to the above and
  likewise unlocated.
- The route path creator can crash when right-clicking air.
- Enabling bbmodel preloading hides catenary masts and other decoration models —
  MTR's `CachedResource` uses a static gate allowing one resource load per tick, and
  preloading hundreds of vehicles starves everything else. Workaround: leave it off.

---

### 中文

相对 beta.1（2026-07-17）的 227 个提交。**beta.1 用户请尽快更新** ——
本版修掉了三个各自独立的启动崩溃，其中一个使 Forge 版在与另一个常用附属共存时完全不可用。

#### 启动崩溃

- **修复 Forge 版在装有方速 MTR 扩展时无法启动。** 两个模组都以原包名内嵌了 GraalJS，
  而 Forge 的模块系统拒绝两个模块导出同一个包：
  `ResolutionException: Modules fangsu and rte export package com.oracle.truffle.api.exception`。
  游戏根本走不到模组加载阶段。现已把全部内嵌依赖重定位到 `cn.jstxjf_.rte.libs` 之下。
  Fabric 不走 JPMS，故不受影响。
- **修复 Java 22 及以上版本的崩溃。** 内嵌的 GraalJS 依赖一个在 JDK 22 中被移除的内部方法。
  现会直接改用 Rhino，不再每个脚本都先失败一次。Rhino 在 17 / 21 / 24 上均可用。
- **修复专用服务端在注册物品时崩溃。** `NoClassDefFoundError: net/minecraft/class_437` ——
  客户端专属的 `Screen` 类型出现在方法签名的可赋性检查中，字节码校验器会在类加载期解析它，
  哪怕那段代码在服务端永远不会执行。现已把界面构造移入客户端专属类。
- **修复一个会导致游戏直接退出的崩溃。** 脚本线程上传 LCD 贴图与主线程回收贴图之间存在竞态，
  会写入已释放的原生内存。显示屏较多的列车更容易触发。

#### 新增 —— 与其他 MTR 附属的兼容仲裁

RTE、JCM、方速、S1 都会改动 MTR 的同一批代码。两个模组在同一处注入并取消原版时，
只有先跑的一方生效，**另一方静默失效且不报错** —— 这就是「装了 A 之后 B 就没了」的成因。

- **新增仲裁弹窗。** 首次与这些附属共存时询问各领域由谁接管：轨道角度运算、节点右键、
  轨道预览角度、单向箭头、网格去重、车辆脚本、眼糖脚本。同一领域有多个附属在场时可分别设置。
- **默认值并非「RTE 全都要」。** 网格去重默认让给 JCM —— 其实现是 O(n) 哈希去重，
  而 RTE 只是超过面数上限就跳过，前者严格更优。
- **新增眼糖脚本去重。** 此前只有车辆脚本会与 JCM 去重，带脚本的装饰会被渲染两遍且无从关闭。
- **补 `ModelManager.upload` 别名。** 以 `mtrsteamloco` 命名空间分发的脚本由 JCM 提供，
  却在 RTE 的引擎中执行，两边的 API 命名必须对得上。
- **降低 mixin 侵入性。** 若干 `@Overwrite` 改为可取消的注入，其他模组在同一方法上的注入仍能执行。

#### 新增 —— 脚本 use 回调

脚本可以为车厢和装饰物件划出可点击区域并接收右键。按钮、驾驶台、手动开关门都能脚本化。

事件带命中点的局部坐标、距离、视线方向、手持物品与潜行状态。
**这套坐标就是你画模型用的坐标**，不需要换算。没登记区域的脚本完全不受影响。

#### 新增 —— Minecraft 1.20.4

common 模块经源码预处理器可同时编译 1.20.1 与 1.20.4，`collectJars` 一次产出四个构件并附
SHA-256。1.20.4 已确认可构建与加载，游戏内功能尚未逐项验证。

#### 资源包工作台 —— 扩充

资源包工作台在 beta.1 已经提供，本版新增：递归的模型与部件编辑器（枚举下拉）、
bbmodel 导入与本地贴图热替换、带贴图的模型预览视口（应用元素旋转）、
经自动加载持久化的副本，以及导出为可分发的资源包 zip。

#### 接触网规划器 —— 扩充

全程在界面内完成，带俯视预览；支持 MSD 模型接触网方块的朝向与镜像变体；
支柱垂直于轨道切线对齐，并提供一键朝向预设；支柱方块偏移与导线位置分离；
拒绝 NaN 节点与异常跨距。

#### 复合构建器 —— 扩充

**分段切片**（沿轨道循环铺多种横截面，各段可设不同长度）、
**桥墩点式分布**（每隔固定距离向下打柱，撞到非空气即停）、
**从世界抓取**（站到轨道将经过的位置一键吸取横截面）。
切片模板改按 `namespace:id[properties]` 存储，换整合包后仍能正确还原，旧模板照常可读。

#### 轨道编辑

三个路径编辑器统一到同一套画布与工具栏；轨道路径编辑器新增几何评级与视图控制；
轨道链可手动选择，端点手柄可在世界内拖动；链条平滑改用自适应控制臂与角平分线切线，
会在引入折角时自动回滚；手动贝塞尔端点吸附到由几何采样得出的邻接切线；`R` 键绑定视线射线编辑。

#### 超高与滚转

车身、转向架、轨道与乘车视角现已统一：滚转在帧首解析并在掉帧时保持；
车身与转向架绕轨道平面倾斜，用的是同一份逐帧采样；轨道以与世界同一帧的滚转绘制；
只对玩家实际乘坐的那节车应用；采样语义与 ANTE 对齐（含枢轴换算）；滚转角提供一键接缝对齐。

#### 铁路仪表板

按线路寻路着色并带动画绘制；地图改为实线并加标签，分段更健壮；
新增轨道归档，车厂数据掉线时地图仍可用。

#### MTR 3.x 资源包兼容

`default.png` 按文件名匹配；放宽 `pack_format` 校验；为不合法的资源路径生成合法别名；
修正车门朝向、开门侧与 `DOORWAY` 部件合成；贯通道改用资源包自带贴图并补回老包车厢间距；
缺失依赖包改为汇总而非逐条抛异常；缺失贴图改为不贴图而非显示缺失纹理；
超大贴图读取时降采样；脚本路径容忍大写与非法字符；Rhino 下为集合补齐数组语义。
**实验性**：`legacyVehicleTakeover` 直接解析老包 obj 车辆定义，绕开 MTR 的转换链。

#### 性能

**车辆脚本按车型并行执行** —— 此前所有车辆与装饰共用一条脚本线程，视野内列车越多显示屏刷新越慢，
即使帧率正常也如此。**引擎可按车辆指定** —— `scriptEngineOverrides` 支持通配，
重脚本走 GraalJS、其余留 Rhino 保兼容，不再是全局二选一。
反复失败的脚本函数会退避，修复了每帧抛异常导致内存耗尽的问题；
贴图降采样改用直接内存访问；bbmodel 预加载按数量与堆余量设限，且改为按重载而非定时；
预加载的车辆模型改为按需加载。

#### 其他修复

- **装饰物件的碰撞箱与模型恒差 180°**，四个朝向全部错位。此前未被发现，
  是因为内置的三个装饰形状全部中心对称，只有非对称的自定义形状才会暴露。
- **缺少可选资源包不再弹出错误界面。**「未安装某包，27 个装饰跳过」此前被报告为带完整堆栈的
  异常，与真实崩溃无从区分，且每次启动必弹。
- 修复车钩间距前后不对称 —— 此前只重写了前端间距
- 修复服务端路径同步生效后 LCD 站点判断读取了两份不同的路径列表
- 修复停站被误判为回厂、站台距离与内置 LCD 版面、车厢长度取整导致的连接件错位
- 移除源自 NTE 的 D51 与 DK3 素材

#### 界面

全部界面文案现已中英齐备（各 515 条，无缺失），繁体中文与其余五种语言在未翻译处回落英文；
日志文案统一为英文，因为日志是要贴进 issue 的；
刷子编辑与 MTR 界面替换拆分为两个独立开关 —— `rteBrushEditing`（开）与 `overrideMtrScreens`（关）。

#### 仍未解决

- 部分老资源包车辆的车头/车尾镜像异常。已停用全部 15 个车辆 mixin 排除 RTE 自身，
  并对照反编译源码逐 case 验证了 MTR 4 的 `mirror`/`reversed` 转换本身正确。根因未定位。
- 部分老资源包车辆的车厢位置错位，与上一条无关，同样未定位。
- 线路路径创建器对空气右键可能崩溃。
- 开启 bbmodel 预加载会使接触网支柱等装饰模型不渲染 —— MTR 的 `CachedResource` 用静态闸门限制
  每 tick 只加载一个资源，预加载数百辆车会饿死其它模型。规避办法：保持关闭。
