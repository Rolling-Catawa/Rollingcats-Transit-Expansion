package cn.jstxjf_.rte.dev;

import org.mtr.core.data.Position;
import org.mtr.core.tool.Angle;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

final class MetroBuilder {

    private static final long MIN_X = 3900;
    private static final long MAX_X = 31500;
    private static final long MIN_Z = -7600;
    private static final long MAX_Z = 6600;
    private static final long MIN_Y = -60;
    private static final long MAX_Y = 20;

    private static final long JUNCTION_L1 = -54;
    private static final long JUNCTION_BRANCH = -44;
    private static final long JUNCTION_L2_L5 = -24;
    private static final long FLYOVER = -14;

    private static final long SIDING_SPAN = 390;
    private static final long GROUND = -60;
    private static final long JUNCTION_RADIUS = 150;
    private static final long MIN_CLEARANCE = 7;
    private static final double MAX_GRADE = 0.05;
    private static final int TRAINS_PER_SIDING = 2;

    private final TestNetwork network;
    private final List<Line> lines = new ArrayList<>();

    MetroBuilder(TestNetwork network) {
        this.network = network;
    }

    static boolean contains(Position position) {
        return position.getY() >= MIN_Y && position.getY() <= MAX_Y && position.getX() >= MIN_X && position.getX() <= MAX_X && position.getZ() >= MIN_Z && position.getZ() <= MAX_Z;
    }

    void build() {
        final Line ring = line("MR", true,
            9500, -2600, -34, 12500, -2600, -30, 13600, -1500, -26, 13600, 1500, -30, 12500, 2600, -36, 9500, 2600, -40, 8400, 1500, -34, 8400, -1500, -34);
        ring.stop("梧桐路|Wutong Road", 9900, -2600, Kind.PLATFORM)
            .stop("北门|North Gate", 11000, -2600, Kind.PLATFORM)
            .stop("丝绸街|Silk Street", 12150, -2600, Kind.PLATFORM)
            .stop("望江|Wangjiang", 12850, -2250, Kind.PLATFORM)
            .stop("体育中心|Sports Centre", 13600, -1000, Kind.PLATFORM)
            .stop("东门|East Gate", 13600, -400, Kind.PLATFORM)
            .stop("科技园|Science Park", 13600, 900, Kind.PASSING)
            .stop("滨河路|Riverside Road", 13050, 2050, Kind.PLATFORM)
            .stop("南湖公园|South Lake Park", 12250, 2600, Kind.PLATFORM)
            .stop("南门|South Gate", 11000, 2600, Kind.PLATFORM)
            .stop("老城厢|Old Town", 9850, 2600, Kind.PASSING)
            .stop("云锦路|Yunjin Road", 8750, 1850, Kind.PLATFORM)
            .stop("文化宫|Culture Palace", 8400, 900, Kind.PLATFORM)
            .stop("西门|West Gate", 8400, -400, Kind.PLATFORM)
            .stop("枫林|Maple Grove", 8950, -2050, Kind.PLATFORM)
            .stop("北塔|North Tower", 9300, -2400, Kind.PLATFORM);
        ring.sidings(true, 12080, 2600, "测试环线内圈车厂|Ring Inner Depot");
        ring.sidings(false, 11200, 2600, "测试环线外圈车厂|Ring Outer Depot");

        final Line l1 = line("M1", false,
            4000, 600, -60, 5600, 600, -60, 6100, 100, -60, 7000, 100, -58, 7500, -400, -54, 14800, -400, -54,
            15800, 600, -50, 16600, 600, -46, 17100, 1100, -44, 18500, 1100, -40);
        l1.ends("江湾|Jiangwan", "空港|Air Terminal");
        l1.stop("西郊|West Suburb", 5300, 600, Kind.PLATFORM)
            .stop("苗圃|Nursery", 6550, 100, Kind.PASSING)
            .stop("青石桥|Qingshi Bridge", 7250, -150, Kind.PLATFORM)
            .stop("西门|West Gate", 8400, -400, Kind.PLATFORM)
            .stop("大学城|University Town", 9300, -400, Kind.PLATFORM)
            .stop("花鸟市场|Flower Market", 10100, -400, Kind.PASSING)
            .stop("人民广场|People's Square", 11000, -400, Kind.PLATFORM)
            .stop("金融街|Financial Street", 11900, -400, Kind.PLATFORM)
            .stop("会展中心|Expo Centre", 12700, -400, Kind.PASSING)
            .stop("东门|East Gate", 13600, -400, Kind.PLATFORM)
            .stop("港湾|Harbour", 15300, 100, Kind.PLATFORM)
            .stop("机场北|Airport North", 16200, 600, Kind.PLATFORM)
            .stop("机场|Airport", 17600, 1100, Kind.PLATFORM);
        l1.forwardNodes.add(new long[]{13900, -400});
        l1.backwardNodes.add(new long[]{14300, -400});
        l1.sidingsAtStart("测试1号线普通车厂|Line 1 Local Depot", "测试1号线快车车厂|Line 1 Express Depot", "测试1号线支线车厂|Line 1 Branch Depot");

        final Line branch = line("M1B", false, 14600, -1100, -44, 14600, -3000, -40, 15600, -4000, -36, 18200, -4000, -30);
        branch.startTerminus = false;
        branch.ends(null, "东滩|Dongtan");
        branch.stop("新城|New Town", 14600, -1900, Kind.PLATFORM)
            .stop("湿地公园|Wetland Park", 14600, -2700, Kind.PLATFORM)
            .stop("北岸|North Bank", 15100, -3500, Kind.PLATFORM)
            .stop("软件园|Software Park", 16200, -4000, Kind.PLATFORM)
            .stop("东湖湾|East Lake Bay", 17200, -4000, Kind.PASSING);

        final Line l2 = line("M2", false, 10000, -7000, -10, 10000, -4000, -16, 11000, -3000, -22, 11000, 3000, -24, 11800, 3800, -24, 11800, 4000, -24);
        l2.endTerminus = false;
        l2.ends("北郊|North Suburb", null);
        l2.stop("北站|North Railway Station", 10000, -5600, Kind.PLATFORM)
            .stop("植物园|Botanical Garden", 10000, -4700, Kind.PASSING)
            .stop("和平里|Heping", 10500, -3500, Kind.PLATFORM)
            .stop("北门|North Gate", 11000, -2600, Kind.PLATFORM)
            .stop("图书馆|Library", 11000, -1500, Kind.PASSING)
            .stop("人民广场|People's Square", 11000, -400, Kind.PLATFORM)
            .stop("市政府|City Hall", 11000, 700, Kind.PLATFORM)
            .stop("中心医院|Central Hospital", 11000, 1600, Kind.PASSING)
            .stop("南门|South Gate", 11000, 2600, Kind.PLATFORM)
            .stop("新村|New Village", 11400, 3400, Kind.PLATFORM);
        l2.sidingsAtStart("测试2号线车厂|Line 2 Depot");

        final Line l5 = line("M5", false, 4800, 5600, -60, 6500, 5600, -60, 7300, 4800, -50, 11500, 4800, -24, 13300, 4800, -24,
            15500, 4800, -30, 16300, 5600, -32, 18000, 5600, -36);
        l5.ends("西站|West Station", "港口|Port");
        l5.stop("西货场|West Yard", 6100, 5600, Kind.PLATFORM)
            .stop("铁路新村|Railway Village", 6900, 5200, Kind.PLATFORM)
            .stop("钢厂|Steelworks", 8000, 4800, Kind.PLATFORM)
            .stop("南苑|Nanyuan", 9200, 4800, Kind.PASSING)
            .stop("体育馆|Stadium", 10500, 4800, Kind.PLATFORM)
            .stop("南站|South Station", 13600, 4800, Kind.PLATFORM)
            .stop("物流园|Logistics Park", 14600, 4800, Kind.PASSING)
            .stop("南滨|Nanbin", 15900, 5200, Kind.PLATFORM)
            .stop("海港|Seaport", 16900, 5600, Kind.PLATFORM);
        l5.forwardNodes.add(new long[]{13000, 4800});
        l5.backwardNodes.add(new long[]{12100, 4800});
        l5.sidingsAtStart("测试5号线车厂|Line 5 Depot");

        final Line l3 = line("M3", false, 5000, 3600, -20, 7000, 3600, -16, 15000, -4400, -10, 17500, -4400, -4);
        l3.ends("西山|West Hill", "东郊|East Suburb");
        l3.stop("杏花村|Xinghua Village", 6300, 3600, Kind.PLATFORM)
            .stop("柳巷|Willow Lane", 7800, 2800, Kind.PASSING)
            .stop("云锦路|Yunjin Road", 8750, 1850, Kind.PLATFORM)
            .stop("美术馆|Art Museum", 9800, 800, Kind.PLATFORM)
            .stop("人民广场|People's Square", 11000, -400, Kind.PLATFORM)
            .stop("茶花巷|Camellia Lane", 12000, -1400, Kind.PASSING)
            .stop("望江|Wangjiang", 12850, -2250, Kind.PLATFORM)
            .stop("高新区|Hi-tech Zone", 13900, -3300, Kind.PLATFORM)
            .stop("北山|North Hill", 14600, -4000, Kind.PLATFORM)
            .stop("生态城|Eco City", 16000, -4400, Kind.PLATFORM);
        l3.sidingsAtStart("测试3号线普通车厂|Line 3 Local Depot", "测试3号线快车车厂|Line 3 Express Depot");

        final Line l4 = line("M4", false,
            6000, -6000, -60, 7500, -6000, -48, 8500, -5000, -30, 8500, -3800, -16, 9300, -3000, -6, 9300, -1800, 0,
            10200, -900, 2, 10200, 1000, 4, 11000, 1800, 4, 12600, 1800, 0, 13400, 2600, -4, 13400, 4000, -8, 14400, 5000, -4, 17500, 5000, -30);
        l4.ends("西北郊|Northwest Suburb", "海湾|Bay");
        l4.stop("西北新城|Northwest New Town", 7200, -6000, Kind.PLATFORM)
            .stop("青龙湾|Qinglong Bay", 8000, -5500, Kind.PLATFORM)
            .stop("采石场|Quarry", 8500, -4300, Kind.PASSING)
            .stop("双塔|Twin Towers", 8900, -3400, Kind.PLATFORM)
            .stop("北塔|North Tower", 9300, -2400, Kind.PLATFORM)
            .stop("银杏路|Ginkgo Road", 9750, -1350, Kind.PLATFORM)
            .stop("花鸟市场|Flower Market", 10200, -200, Kind.PLATFORM)
            .stop("东大街|East Avenue", 10200, 700, Kind.PLATFORM)
            .stop("竹林|Bamboo Grove", 10600, 1400, Kind.PLATFORM)
            .stop("南湖北|South Lake North", 11500, 1800, Kind.PLATFORM)
            .stop("会展南|Expo South", 12200, 1800, Kind.PASSING)
            .stop("滨河路|Riverside Road", 12950, 2150, Kind.PLATFORM)
            .stop("南岸|South Bank", 13400, 3300, Kind.PLATFORM)
            .stop("码头|Wharf", 13900, 4500, Kind.PLATFORM)
            .stop("新港|New Port", 15300, 5000, Kind.PLATFORM)
            .stop("海湾|Bay View", 16400, 5000, Kind.PASSING);
        l4.sidingsAtStart("测试4号线普通车厂|Line 4 Local Depot", "测试4号线快车车厂|Line 4 Express Depot");

        final Line l6 = ground("M6", 20000, -3000, 23000, -3000, 26000, 0, 31000, 0);
        l6.ends("东区西|East District West", "河口东|Estuary East");
        l6.stop("樱花路|Sakura Road", 21150, -3000, Kind.PLATFORM)
            .stop("棉纺厂|Cotton Mill", 22300, -3000, Kind.PASSING)
            .stop("金沙|Jinsha", 24200, -1800, Kind.PLATFORM)
            .stop("双桥|Twin Bridges", 26500, 0, Kind.PLATFORM)
            .stop("河口|Estuary", 28800, 0, Kind.PASSING)
            .stop("盐田|Salt Fields", 29800, 0, Kind.PLATFORM);
        l6.sidingsAtStart("测试6号线车厂|Line 6 Depot", "测试6号线跨线车厂|Line 6 Through Depot");

        final Line l7 = ground("M7", 20000, 2000, 23000, 2000, 26000, -1000, 31000, -1000);
        l7.ends("莲塘|Liantang", "科学城东|Science City East");
        l7.stop("莲花|Lotus", 21300, 2000, Kind.PLATFORM)
            .stop("青年路|Youth Road", 22400, 2000, Kind.PLATFORM)
            .stop("东湖畔|East Lakeside", 24700, 300, Kind.PLATFORM)
            .stop("蓝湾|Blue Bay", 26600, -1000, Kind.PLATFORM)
            .stop("科学城|Science City", 29300, -1000, Kind.PASSING);
        l7.sidingsAtStart("测试7号线车厂|Line 7 Depot", "测试7号线跨线车厂|Line 7 Through Depot");

        final Line l8 = ground("M8", 21500, -6000, 21500, -1500, 24500, 1500, 24500, 6000);
        l8.ends("北湖|North Lake District", "南湾|South Bay");
        l8.stop("北湖站|North Lake Station", 21500, -4500, Kind.PLATFORM)
            .stop("文昌路|Wenchang Road", 21500, -2100, Kind.PLATFORM)
            .stop("中和|Zhonghe", 22700, -300, Kind.PLATFORM)
            .stop("南山|South Hill", 24500, 3200, Kind.PASSING)
            .stop("南湾站|South Bay Station", 24500, 5000, Kind.PLATFORM);
        l8.sidingsAtStart("测试8号线车厂|Line 8 Depot", "测试8号线跨线车厂|Line 8 Through Depot");

        final Line l9 = ground("M9", 28500, -6000, 28500, -3000, 27500, -2000, 27500, 6000);
        l9.ends("北岭|North Ridge", "港南|South Harbour");
        l9.stop("北岭站|North Ridge Station", 28500, -4000, Kind.PLATFORM)
            .stop("东城|East Town", 27500, 1500, Kind.PASSING)
            .stop("港南站|South Harbour Station", 27500, 4500, Kind.PLATFORM);
        l9.sidingsAtStart("测试9号线车厂|Line 9 Depot");

        final Line l10 = ground("M10", 20000, 5000, 22000, 5000, 31000, -4000);
        l10.ends("西岸|West Shore", "北港湾|North Harbour Bay");
        l10.stop("西岸站|West Shore Station", 21500, 5000, Kind.PLATFORM)
            .stop("花园|Garden", 23700, 3300, Kind.PLATFORM)
            .stop("湖心|Lake Centre", 25800, 1200, Kind.PASSING)
            .stop("北港湾站|North Harbour Bay Station", 29500, -2500, Kind.PLATFORM);
        l10.sidingsAtStart("测试10号线车厂|Line 10 Depot");

        final Line l11 = ground("M11", 20000, 4000, 25500, 4000, 26500, 3000, 31000, 3000);
        l11.ends("柳岸西|Willow Bank West", "渔港东|Fishing Port East");
        l11.stop("柳岸|Willow Bank", 21500, 4000, Kind.PLATFORM)
            .stop("长桥|Long Bridge", 22000, 4000, Kind.PLATFORM)
            .stop("沙洲|Sandbar", 23700, 4000, Kind.PLATFORM)
            .stop("月湾|Moon Bay", 26000, 3500, Kind.PLATFORM)
            .stop("渔港|Fishing Port", 28700, 3000, Kind.PASSING)
            .stop("灯塔|Lighthouse", 29900, 3000, Kind.PLATFORM);
        l11.sidingsAtStart("测试11号线车厂|Line 11 Depot");

        final List<long[]> junctionRails = new ArrayList<>();
        junction(l6, l8, 21500, -3000, junctionRails);
        junction(l7, l9, 27500, -1000, junctionRails);
        junction(l8, l11, 24500, 4000, junctionRails);

        splitAtFlatCrossings();
        checkClearances();
        for (final Line line : lines) {
            buildTrack(line, true);
            buildTrack(line, false);
        }
        for (final long[] rail : junctionRails) {
            connect(rail[0], GROUND, rail[1], Dir.values()[(int) rail[2]], rail[3], GROUND, rail[4], Dir.values()[(int) rail[5]], TestNetwork.TURNOUT_SPEED);
        }

        connect(13900, JUNCTION_L1, -397, Dir.E, 14000, JUNCTION_L1, -388, Dir.E, TestNetwork.TURNOUT_SPEED);
        connect(14000, JUNCTION_L1, -388, Dir.E, 14400, JUNCTION_BRANCH, -388, Dir.E, TestNetwork.CURVE_SPEED);
        connect(14400, JUNCTION_BRANCH, -388, Dir.E, 14603, JUNCTION_BRANCH, -591, Dir.N, TestNetwork.CURVE_SPEED);
        connect(14603, JUNCTION_BRANCH, -591, Dir.N, 14603, JUNCTION_BRANCH, -1100, Dir.N, TestNetwork.MAIN_SPEED);
        connect(14597, JUNCTION_BRANCH, -1100, Dir.S, 14597, JUNCTION_L1, -700, Dir.S, TestNetwork.CURVE_SPEED);
        connect(14597, JUNCTION_L1, -700, Dir.S, 14300, JUNCTION_L1, -403, Dir.W, TestNetwork.CURVE_SPEED);

        connect(11797, JUNCTION_L2_L5, 4000, Dir.S, 11797, FLYOVER, 4350, Dir.S, TestNetwork.CURVE_SPEED);
        connect(11797, FLYOVER, 4350, Dir.S, 12097, FLYOVER, 4650, Dir.E, TestNetwork.CURVE_SPEED);
        connect(12097, FLYOVER, 4650, Dir.E, 12500, FLYOVER, 4812, Dir.E, TestNetwork.CURVE_SPEED);
        connect(12500, FLYOVER, 4812, Dir.E, 12900, JUNCTION_L2_L5, 4812, Dir.E, TestNetwork.CURVE_SPEED);
        connect(12900, JUNCTION_L2_L5, 4812, Dir.E, 13000, JUNCTION_L2_L5, 4803, Dir.E, TestNetwork.TURNOUT_SPEED);
        connect(12100, JUNCTION_L2_L5, 4797, Dir.W, 11803, JUNCTION_L2_L5, 4500, Dir.N, TestNetwork.CURVE_SPEED);
        connect(11803, JUNCTION_L2_L5, 4500, Dir.N, 11803, JUNCTION_L2_L5, 4000, Dir.N, TestNetwork.MAIN_SPEED);

        final Predicate<Stop> all = stop -> true;
        route("环线内圈|Ring Inner", 0x8E6F3E, 0, ring.forwardKeys(all), "测试环线内圈车厂|Ring Inner Depot");
        route("环线外圈|Ring Outer", 0xB08D57, 0, ring.backwardKeys(all), "测试环线外圈车厂|Ring Outer Depot");

        route("1号线|Line 1", 0xE4002B, 0, l1.fullKeys(all), "测试1号线普通车厂|Line 1 Local Depot");
        route("1号线快车|Line 1 Express", 0x9B0020, 1, l1.fullKeys(named("西门|West Gate", "人民广场|People's Square", "东门|East Gate", "港湾|Harbour", "机场|Airport")), "测试1号线快车车厂|Line 1 Express Depot");
        final int eastGate = l1.indexOf("东门|East Gate");
        final List<String> branchKeys = new ArrayList<>(l1.forwardKeys(stop -> l1.stops.indexOf(stop) <= eastGate));
        branchKeys.addAll(branch.forwardKeys(all));
        branchKeys.add(branch.code + "T2");
        branchKeys.addAll(branch.backwardKeys(all));
        branchKeys.addAll(l1.backwardKeys(stop -> l1.stops.indexOf(stop) <= eastGate));
        branchKeys.add(l1.code + "T1");
        route("1号线支线|Line 1 Branch", 0xF28C9B, 0, branchKeys, "测试1号线支线车厂|Line 1 Branch Depot");

        final int southStation = l5.indexOf("南站|South Station");
        final List<String> throughKeys = new ArrayList<>(l2.forwardKeys(all));
        throughKeys.addAll(l5.forwardKeys(stop -> l5.stops.indexOf(stop) >= southStation));
        throughKeys.add(l5.code + "T2");
        throughKeys.addAll(l5.backwardKeys(stop -> l5.stops.indexOf(stop) >= southStation));
        throughKeys.addAll(l2.backwardKeys(all));
        throughKeys.add(l2.code + "T1");
        route("2号线（直通5号线）|Line 2 (through to Line 5)", 0x78BE20, 0, throughKeys, "测试2号线车厂|Line 2 Depot");

        route("5号线|Line 5", 0x9B26B6, 0, l5.fullKeys(all), "测试5号线车厂|Line 5 Depot");

        route("3号线|Line 3", 0xFFC20E, 0, l3.fullKeys(all), "测试3号线普通车厂|Line 3 Local Depot");
        route("3号线快车|Line 3 Express", 0xC79100, 1, l3.fullKeys(named("云锦路|Yunjin Road", "人民广场|People's Square", "望江|Wangjiang", "北山|North Hill")), "测试3号线快车车厂|Line 3 Express Depot");

        route("4号线|Line 4", 0x00A3E0, 0, l4.fullKeys(all), "测试4号线普通车厂|Line 4 Local Depot");
        route("4号线快车|Line 4 Express", 0x005B96, 1, l4.fullKeys(named("西北新城|Northwest New Town", "北塔|North Tower", "花鸟市场|Flower Market", "滨河路|Riverside Road", "码头|Wharf")), "测试4号线快车车厂|Line 4 Express Depot");

        route("6号线|Line 6", 0xD7263D, 0, l6.fullKeys(all), "测试6号线车厂|Line 6 Depot");
        route("7号线|Line 7", 0xF46036, 0, l7.fullKeys(all), "测试7号线车厂|Line 7 Depot");
        route("8号线|Line 8", 0x2E294E, 0, l8.fullKeys(all), "测试8号线车厂|Line 8 Depot");
        route("9号线|Line 9", 0x1B998B, 0, l9.fullKeys(all), "测试9号线车厂|Line 9 Depot");
        route("10号线|Line 10", 0xC5D86D, 0, l10.fullKeys(all), "测试10号线车厂|Line 10 Depot");
        route("11号线|Line 11", 0x6A4C93, 0, l11.fullKeys(all), "测试11号线车厂|Line 11 Depot");
        route("6号线（转8号线）|Line 6 (via Line 8)", 0xE85D75, 0, through(l6, stop -> stop.x < 21500, l8, stop -> stop.z > -3000), "测试6号线跨线车厂|Line 6 Through Depot");
        route("7号线（转9号线）|Line 7 (via Line 9)", 0xF7A072, 0, through(l7, stop -> stop.x < 27500, l9, stop -> stop.z > -1000), "测试7号线跨线车厂|Line 7 Through Depot");
        route("8号线（转11号线）|Line 8 (via Line 11)", 0x5C5784, 0, through(l8, stop -> stop.z < 4000, l11, stop -> stop.x > 24500), "测试8号线跨线车厂|Line 8 Through Depot");
    }

    private Line line(String code, boolean ring, long... coordinates) {
        final Line line = new Line(code, ring, coordinates);
        lines.add(line);
        return line;
    }

    private Line ground(String code, long... coordinates) {
        final long[] withHeights = new long[coordinates.length / 2 * 3];
        for (int i = 0; i < coordinates.length / 2; i++) {
            withHeights[i * 3] = coordinates[i * 2];
            withHeights[i * 3 + 1] = coordinates[i * 2 + 1];
            withHeights[i * 3 + 2] = GROUND;
        }
        final Line line = line(code, false, withHeights);
        line.flatCrossings = true;
        return line;
    }

    private static List<String> through(Line first, Predicate<Stop> firstStops, Line second, Predicate<Stop> secondStops) {
        final List<String> keys = new ArrayList<>(first.forwardKeys(firstStops));
        keys.addAll(second.forwardKeys(secondStops));
        keys.add(second.code + "T2");
        keys.addAll(second.backwardKeys(secondStops));
        keys.addAll(first.backwardKeys(firstStops));
        keys.add(first.code + "T1");
        return keys;
    }

    private static void junction(Line from, Line onto, long x, long z, List<long[]> rails) {
        final Dir fromDir = from.direction(x, z);
        final Dir ontoDir = onto.direction(x, z);
        if (fromDir.diagonal() || ontoDir.diagonal() || fromDir.dx * ontoDir.dx + fromDir.dz * ontoDir.dz != 0) {
            throw new IllegalStateException("junctions need two straight lines crossing at a right angle");
        }
        final long[] before = {x - fromDir.dx * JUNCTION_RADIUS, z - fromDir.dz * JUNCTION_RADIUS};
        final long[] after = {x + ontoDir.dx * JUNCTION_RADIUS, z + ontoDir.dz * JUNCTION_RADIUS};
        from.forwardNodes.add(before);
        from.backwardNodes.add(before);
        onto.forwardNodes.add(after);
        onto.backwardNodes.add(after);
        final long[] fromForward = at(before, fromDir, 0, fromDir.track());
        final long[] ontoForward = at(after, ontoDir, 0, ontoDir.track());
        rails.add(new long[]{fromForward[0], fromForward[1], fromDir.ordinal(), ontoForward[0], ontoForward[1], ontoDir.ordinal()});
        final Dir ontoBack = ontoDir.reverse();
        final Dir fromBack = fromDir.reverse();
        final long[] ontoBackward = at(after, ontoBack, 0, ontoBack.track());
        final long[] fromBackward = at(before, fromBack, 0, fromBack.track());
        rails.add(new long[]{ontoBackward[0], ontoBackward[1], ontoBack.ordinal(), fromBackward[0], fromBackward[1], fromBack.ordinal()});
    }

    private static Predicate<Stop> named(String... names) {
        final List<String> list = List.of(names);
        return stop -> list.contains(stop.name);
    }

    private void route(String name, int color, int priority, List<String> keys, String depot) {
        final List<String> closed = new ArrayList<>(keys);
        closed.add(keys.get(0));
        network.routes.add(new TestNetwork.RouteSpec(name, color, priority, closed));
        network.depotSpecs.put(depot, new TestNetwork.DepotSpec(name, true, TRAINS_PER_SIDING));
    }

    private void splitAtFlatCrossings() {
        for (int a = 0; a < lines.size(); a++) {
            for (int b = a + 1; b < lines.size(); b++) {
                final Line first = lines.get(a);
                final Line second = lines.get(b);
                if (!first.flatCrossings || !second.flatCrossings) {
                    continue;
                }
                for (int i = 0; i < first.legCount(); i++) {
                    for (int j = 0; j < second.legCount(); j++) {
                        final double[] hit = intersect(first.point(i), first.point(i + 1), second.point(j), second.point(j + 1));
                        if (hit != null) {
                            first.splitAround(i, hit[0]);
                            second.splitAround(j, hit[1]);
                        }
                    }
                }
            }
        }
    }

    private void checkClearances() {
        for (int a = 0; a < lines.size(); a++) {
            for (int b = a + 1; b < lines.size(); b++) {
                final Line first = lines.get(a);
                final Line second = lines.get(b);
                if (first.flatCrossings && second.flatCrossings) {
                    continue;
                }
                for (int i = 0; i < first.legCount(); i++) {
                    for (int j = 0; j < second.legCount(); j++) {
                        final long[] p1 = first.point(i);
                        final long[] p2 = first.point(i + 1);
                        final long[] q1 = second.point(j);
                        final long[] q2 = second.point(j + 1);
                        final double[] hit = intersect(p1, p2, q1, q2);
                        if (hit == null) {
                            continue;
                        }
                        final double y1 = p1[2] + (p2[2] - p1[2]) * hit[0];
                        final double y2 = q1[2] + (q2[2] - q1[2]) * hit[1];
                        if (Math.abs(y1 - y2) < MIN_CLEARANCE) {
                            throw new IllegalStateException(first.code + " and " + second.code + " cross at " + Math.round(p1[0] + (p2[0] - p1[0]) * hit[0]) + "," + Math.round(p1[1] + (p2[1] - p1[1]) * hit[0]) + " only " + Math.round(Math.abs(y1 - y2)) + " blocks apart");
                        }
                    }
                }
            }
        }
    }

    private static double[] intersect(long[] p1, long[] p2, long[] q1, long[] q2) {
        final double rx = p2[0] - p1[0];
        final double rz = p2[1] - p1[1];
        final double sx = q2[0] - q1[0];
        final double sz = q2[1] - q1[1];
        final double denominator = rx * sz - rz * sx;
        if (Math.abs(denominator) < 1e-9) {
            return null;
        }
        final double t = ((q1[0] - p1[0]) * sz - (q1[1] - p1[1]) * sx) / denominator;
        final double u = ((q1[0] - p1[0]) * rz - (q1[1] - p1[1]) * rx) / denominator;
        return t >= 0 && t <= 1 && u >= 0 && u <= 1 ? new double[]{t, u} : null;
    }

    private void buildTrack(Line line, boolean forward) {
        final long[][] points = forward ? line.points : reversed(line.points);
        final int legs = line.ring ? points.length : points.length - 1;
        final Dir[] dirs = new Dir[legs];
        final long[] lengths = new long[legs];
        for (int i = 0; i < legs; i++) {
            final long[] a = points[i];
            final long[] b = points[(i + 1) % points.length];
            dirs[i] = Dir.of(b[0] - a[0], b[1] - a[1]);
            lengths[i] = Math.max(Math.abs(b[0] - a[0]), Math.abs(b[1] - a[1]));
        }
        final boolean terminusAtStart = !line.ring && (forward ? line.startTerminus : line.endTerminus);
        final boolean terminusAtEnd = !line.ring && (forward ? line.endTerminus : line.startTerminus);
        final long[] from = new long[legs];
        final long[] to = new long[legs];
        for (int i = 0; i < legs; i++) {
            final Dir dir = dirs[i];
            from[i] = line.ring || i > 0 ? dir.trim() : terminusAtStart ? dir.terminus() : 0;
            to[i] = line.ring || i < legs - 1 ? lengths[i] - dir.trim() : terminusAtEnd ? lengths[i] - dir.turn() - 2 * dir.half() : lengths[i];
        }
        final List<List<Feature>> features = new ArrayList<>();
        for (int i = 0; i < legs; i++) {
            features.add(new ArrayList<>());
        }
        final String suffix = forward ? "a" : "b";
        for (final Stop stop : line.stops) {
            final long[] located = locate(points, dirs, lengths, stop.x, stop.z, line.code + " " + stop.name);
            final int leg = (int) located[0];
            features.get(leg).add(new Feature(stop.kind, located[1], line.code + stop.key + suffix, line.code + stop.key + "P" + suffix, stop.name, List.of(), level(points, leg, located[1], lengths[leg])));
        }
        for (final long[] node : forward ? line.forwardNodes : line.backwardNodes) {
            final long[] located = locate(points, dirs, lengths, node[0], node[1], line.code + " node");
            final int leg = (int) located[0];
            features.get(leg).add(new Feature(Kind.NODE, located[1], null, null, "node", List.of(), level(points, leg, located[1], lengths[leg])));
        }
        for (final SidingGroup group : line.sidingGroups) {
            if (group.forward == forward) {
                final long[] located = locate(points, dirs, lengths, group.x, group.z, line.code + " sidings");
                final int leg = (int) located[0];
                features.get(leg).add(new Feature(Kind.SIDINGS, located[1], null, null, "sidings", group.depots, level(points, leg, located[1], lengths[leg])));
            }
        }
        for (int i = 0; i < legs; i++) {
            final long[] base = points[i];
            final Dir dir = dirs[i];
            final List<Feature> legFeatures = features.get(i);
            legFeatures.sort(Comparator.comparingLong(feature -> feature.start(dir)));
            long current = from[i];
            long currentY = level(points, i, from[i], lengths[i]);
            for (final Feature feature : legFeatures) {
                final long start = feature.start(dir);
                final long end = feature.end(dir);
                if (start < current || end > to[i]) {
                    throw new IllegalStateException(line.code + (forward ? " forward " : " backward ") + feature.label + " does not fit on leg " + i + ": " + start + ".." + end + " outside " + current + ".." + to[i]);
                }
                straight(base, dir, current, start, currentY, feature.level, TestNetwork.MAIN_SPEED);
                emit(feature, base, dir);
                current = end;
                currentY = feature.level;
            }
            final boolean endsAtTerminus = terminusAtEnd && i == legs - 1;
            final long endY = endsAtTerminus ? points[legs][2] : level(points, i, to[i], lengths[i]);
            straight(base, dir, current, to[i], currentY, endY, TestNetwork.MAIN_SPEED);
            if (line.ring || i < legs - 1) {
                final int next = (i + 1) % legs;
                add(at(base, dir, to[i], dir.track()), dir, at(points[next], dirs[next], from[next], dirs[next].track()), dirs[next], endY, level(points, next, from[next], lengths[next]), TestNetwork.CURVE_SPEED, TestNetwork.Kind.TRACK);
            }
        }
        if (terminusAtEnd) {
            final int last = legs - 1;
            terminus(points[last], dirs[last], lengths[last], points[legs][2], level(points, last, lengths[last] - dirs[last].terminus(), lengths[last]), line.code + (forward ? "T2" : "T1"), forward ? line.endName : line.startName);
        }
    }

    private static long level(long[][] points, int leg, long s, long length) {
        final long[] a = points[leg];
        final long[] b = points[(leg + 1) % points.length];
        return Math.round(a[2] + (b[2] - a[2]) * (double) s / length);
    }

    private void emit(Feature feature, long[] base, Dir dir) {
        final long s = feature.s;
        final long y = feature.level;
        final long track = dir.track();
        switch (feature.kind) {
            case PLATFORM -> platform(at(base, dir, s - dir.half(), track), at(base, dir, s + dir.half(), track), dir, y, feature.key, feature.label);
            case PASSING -> {
                final long loop = track + dir.loop();
                straight(base, dir, s - dir.pass(), s + dir.pass(), y, y, TestNetwork.MAIN_SPEED);
                add(at(base, dir, s - dir.pass(), track), dir, at(base, dir, s - dir.half(), loop), dir, y, y, TestNetwork.TURNOUT_SPEED, TestNetwork.Kind.TRACK);
                platform(at(base, dir, s - dir.half(), loop), at(base, dir, s + dir.half(), loop), dir, y, feature.key, feature.label);
                add(at(base, dir, s + dir.half(), loop), dir, at(base, dir, s + dir.pass(), track), dir, y, y, TestNetwork.TURNOUT_SPEED, TestNetwork.Kind.TRACK);
            }
            case NODE -> {
            }
            case SIDINGS -> {
                if (dir.diagonal()) {
                    throw new IllegalStateException("sidings must be on a straight east-west or north-south leg");
                }
                straight(base, dir, s, s + SIDING_SPAN, y, y, TestNetwork.MAIN_SPEED);
                int index = 0;
                for (final String depot : feature.depots) {
                    for (int k = 0; k < 2; k++) {
                        final long lateral = track + 14 + 6L * index++;
                        final long[] start = at(base, dir, s + 100, lateral);
                        final long[] end = at(base, dir, s + 270, lateral);
                        add(at(base, dir, s, track), dir, start, dir, y, y, TestNetwork.TURNOUT_SPEED, TestNetwork.Kind.TRACK);
                        add(end, dir, at(base, dir, s + SIDING_SPAN, track), dir, y, y, TestNetwork.TURNOUT_SPEED, TestNetwork.Kind.TRACK);
                        network.sidings.add(new TestNetwork.SidingSpec(depot, start[0], start[1], end[0], end[1], y));
                    }
                }
            }
        }
    }

    private void terminus(long[] base, Dir dir, long length, long y, long otherStartY, String key, String name) {
        final long track = dir.track();
        final long turn = dir.turn();
        final long platformStart = length - turn - 2 * dir.half();
        final long loopStart = length - turn;
        final Dir left = dir.left();
        final Dir back = dir.reverse();
        platform(at(base, dir, platformStart, track), at(base, dir, loopStart, track), dir, y, key, name);
        add(at(base, dir, loopStart, track), dir, at(base, dir, length, track - turn), left, y, y, TestNetwork.CURVE_SPEED, TestNetwork.Kind.TRACK);
        add(at(base, dir, length, track - turn), left, at(base, dir, loopStart, track - 2 * turn), back, y, y, TestNetwork.CURVE_SPEED, TestNetwork.Kind.TRACK);
        add(at(base, dir, loopStart, track - 2 * turn), back, at(base, dir, loopStart - turn, track - 2 * turn), back, y, y, TestNetwork.CURVE_SPEED, TestNetwork.Kind.TRACK);
        add(at(base, dir, loopStart - turn, track - 2 * turn), back, at(base, dir, length - dir.terminus(), -track), back, y, otherStartY, TestNetwork.CURVE_SPEED, TestNetwork.Kind.TRACK);
    }

    private void platform(long[] from, long[] to, Dir dir, long y, String key, String name) {
        add(from, dir, to, dir, y, y, 0, TestNetwork.Kind.PLATFORM);
        network.stops.computeIfAbsent(key, ignored -> new TestNetwork.StopSpec(name)).platforms.add(new Position[]{new Position(from[0], y, from[1]), new Position(to[0], y, to[1])});
    }

    private void straight(long[] base, Dir dir, long from, long to, long fromY, long toY, long speed) {
        if (to > from) {
            add(at(base, dir, from, dir.track()), dir, at(base, dir, to, dir.track()), dir, fromY, toY, speed, TestNetwork.Kind.TRACK);
        }
    }

    private void connect(long x1, long y1, long z1, Dir d1, long x2, long y2, long z2, Dir d2, long speed) {
        add(new long[]{x1, z1}, d1, new long[]{x2, z2}, d2, y1, y2, speed, TestNetwork.Kind.TRACK);
    }

    private void add(long[] from, Dir fromDir, long[] to, Dir toDir, long y1, long y2, long speed, TestNetwork.Kind kind) {
        final double horizontal = Math.hypot(to[0] - from[0], to[1] - from[1]);
        if (y1 != y2 && (horizontal < 1 || Math.abs(y2 - y1) / horizontal > MAX_GRADE)) {
            throw new IllegalStateException("rail from " + from[0] + "," + y1 + "," + from[1] + " to " + to[0] + "," + y2 + "," + to[1] + " is steeper than " + MAX_GRADE);
        }
        network.rails.add(new TestNetwork.RailSpec(new Position(from[0], y1, from[1]), fromDir.angle, new Position(to[0], y2, to[1]), toDir.angle.getOpposite(), speed, 0, kind));
    }

    private static long[] at(long[] base, Dir dir, long along, long lateral) {
        return new long[]{base[0] + dir.dx * along - dir.dz * lateral, base[1] + dir.dz * along + dir.dx * lateral};
    }

    private static long[] locate(long[][] points, Dir[] dirs, long[] lengths, long x, long z, String label) {
        for (int i = 0; i < dirs.length; i++) {
            final long[] base = points[i];
            final Dir dir = dirs[i];
            final long s = dir.dx != 0 ? (x - base[0]) * dir.dx : (z - base[1]) * dir.dz;
            if (s > 0 && s < lengths[i] && base[0] + dir.dx * s == x && base[1] + dir.dz * s == z) {
                return new long[]{i, s};
            }
        }
        throw new IllegalStateException(label + " at " + x + "," + z + " is not on the line");
    }

    private static long[][] reversed(long[][] points) {
        final long[][] copy = points.clone();
        Collections.reverse(java.util.Arrays.asList(copy));
        return copy;
    }

    private enum Kind {PLATFORM, PASSING, NODE, SIDINGS}

    private record Feature(Kind kind, long s, String key, String pocketKey, String label, List<String> depots, long level) {

        long start(Dir dir) {
            return switch (kind) {
                case PLATFORM -> s - dir.half();
                case PASSING -> s - dir.pass();
                case NODE, SIDINGS -> s;
            };
        }

        long end(Dir dir) {
            return switch (kind) {
                case PLATFORM -> s + dir.half();
                case PASSING -> s + dir.pass();
                case NODE -> s;
                case SIDINGS -> s + SIDING_SPAN;
            };
        }
    }

    private record Stop(String name, String key, long x, long z, Kind kind) {
    }

    private record SidingGroup(boolean forward, long x, long z, List<String> depots) {
    }

    private static final class Line {

        private final String code;
        private final boolean ring;
        private final long[][] points;
        private final List<Stop> stops = new ArrayList<>();
        private final List<long[]> forwardNodes = new ArrayList<>();
        private final List<long[]> backwardNodes = new ArrayList<>();
        private final List<SidingGroup> sidingGroups = new ArrayList<>();
        private boolean flatCrossings;
        private boolean startTerminus = true;
        private boolean endTerminus = true;
        private String startName;
        private String endName;

        private Line(String code, boolean ring, long... coordinates) {
            this.code = code;
            this.ring = ring;
            points = new long[coordinates.length / 3][];
            for (int i = 0; i < points.length; i++) {
                points[i] = new long[]{coordinates[i * 3], coordinates[i * 3 + 1], coordinates[i * 3 + 2]};
            }
        }

        private Dir direction(long x, long z) {
            for (int i = 0; i < legCount(); i++) {
                final long[] a = point(i);
                final long[] b = point(i + 1);
                final Dir dir = Dir.of(b[0] - a[0], b[1] - a[1]);
                final long length = Math.max(Math.abs(b[0] - a[0]), Math.abs(b[1] - a[1]));
                final long s = dir.dx != 0 ? (x - a[0]) * dir.dx : (z - a[1]) * dir.dz;
                if (s > 0 && s < length && a[0] + dir.dx * s == x && a[1] + dir.dz * s == z) {
                    return dir;
                }
            }
            throw new IllegalStateException(code + " does not pass " + x + "," + z);
        }

        private void splitAround(int leg, double fraction) {
            final long[] a = point(leg);
            final long[] b = point(leg + 1);
            final Dir dir = Dir.of(b[0] - a[0], b[1] - a[1]);
            final long length = Math.max(Math.abs(b[0] - a[0]), Math.abs(b[1] - a[1]));
            final long center = Math.round(fraction * length);
            final long offset = dir.diagonal() ? 57 : 80;
            for (final long s : new long[]{center - offset, center + offset}) {
                if (s > dir.trim() + 5 && s < length - dir.trim() - 5) {
                    final long[] node = {a[0] + dir.dx * s, a[1] + dir.dz * s};
                    forwardNodes.add(node);
                    backwardNodes.add(node);
                }
            }
        }

        private int legCount() {
            return ring ? points.length : points.length - 1;
        }

        private long[] point(int index) {
            return points[index % points.length];
        }

        private Line stop(String name, long x, long z, Kind kind) {
            stops.add(new Stop(name, "S" + stops.size(), x, z, kind));
            return this;
        }

        private void ends(String start, String end) {
            startName = start;
            endName = end;
        }

        private void sidings(boolean forward, long x, long z, String... depots) {
            sidingGroups.add(new SidingGroup(forward, x, z, List.of(depots)));
        }

        private void sidingsAtStart(String... depots) {
            final Dir dir = Dir.of(points[1][0] - points[0][0], points[1][1] - points[0][1]);
            final long entry = dir.terminus() + 30;
            sidings(true, points[0][0] + dir.dx * entry, points[0][1] + dir.dz * entry, depots);
        }

        private int indexOf(String name) {
            for (int i = 0; i < stops.size(); i++) {
                if (stops.get(i).name.equals(name)) {
                    return i;
                }
            }
            throw new IllegalStateException(code + " has no stop " + name);
        }

        private List<String> forwardKeys(Predicate<Stop> filter) {
            final List<String> keys = new ArrayList<>();
            for (final Stop stop : stops) {
                if (filter.test(stop)) {
                    keys.add(code + stop.key + "a");
                }
            }
            return keys;
        }

        private List<String> backwardKeys(Predicate<Stop> filter) {
            final List<String> keys = new ArrayList<>();
            for (int i = stops.size() - 1; i >= 0; i--) {
                if (filter.test(stops.get(i))) {
                    keys.add(code + stops.get(i).key + "b");
                }
            }
            return keys;
        }

        private List<String> fullKeys(Predicate<Stop> filter) {
            final List<String> keys = new ArrayList<>(forwardKeys(filter));
            keys.add(code + "T2");
            keys.addAll(backwardKeys(filter));
            keys.add(code + "T1");
            return keys;
        }
    }

    private enum Dir {
        E(1, 0, Angle.E), SE(1, 1, Angle.SE), S(0, 1, Angle.S), SW(-1, 1, Angle.SW),
        W(-1, 0, Angle.W), NW(-1, -1, Angle.NW), N(0, -1, Angle.N), NE(1, -1, Angle.NE);

        private final long dx;
        private final long dz;
        private final Angle angle;

        Dir(long dx, long dz, Angle angle) {
            this.dx = dx;
            this.dz = dz;
            this.angle = angle;
        }

        private static Dir of(long dx, long dz) {
            if (dx != 0 && dz != 0 && Math.abs(dx) != Math.abs(dz) || dx == 0 && dz == 0) {
                throw new IllegalStateException("legs must run along an axis or a 45 degree diagonal: " + dx + "," + dz);
            }
            final long sx = Long.signum(dx);
            final long sz = Long.signum(dz);
            for (final Dir dir : values()) {
                if (dir.dx == sx && dir.dz == sz) {
                    return dir;
                }
            }
            throw new IllegalStateException();
        }

        private boolean diagonal() {
            return dx != 0 && dz != 0;
        }

        private Dir reverse() {
            return of(-dx, -dz);
        }

        private Dir left() {
            return of(dz, -dx);
        }

        private long track() {
            return diagonal() ? 2 : 3;
        }

        private long loop() {
            return diagonal() ? 5 : 7;
        }

        private long trim() {
            return diagonal() ? 106 : 150;
        }

        private long half() {
            return diagonal() ? 42 : 60;
        }

        private long pass() {
            return diagonal() ? 113 : 160;
        }

        private long turn() {
            return diagonal() ? 71 : 100;
        }

        private long terminus() {
            return diagonal() ? 424 : 600;
        }
    }
}
