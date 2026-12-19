import html
import math
import pathlib

OUTPUT = pathlib.Path(__file__).resolve().parent.parent / "docs" / "manual" / "img"

STYLE = """
.b{fill:#fff;stroke:#e6e6e2}text{font-family:"Microsoft YaHei","PingFang SC",sans-serif}
.t{font-size:21px;font-weight:600;fill:#1a1a18}.s{font-size:17px;fill:#5f5f5a}.m{font-size:17px;fill:#9a5518}
.r{fill:none;stroke:#2f6f4e;stroke-width:4;stroke-linecap:round;stroke-linejoin:round}
.o{fill:none;stroke:#c9762b;stroke-width:4;stroke-linecap:round;stroke-linejoin:round}
.u{fill:none;stroke:#2f6fb3;stroke-width:4;stroke-linecap:round;stroke-linejoin:round}
.x{fill:none;stroke:#c6453c;stroke-width:4;stroke-linecap:round;stroke-linejoin:round}
.c{fill:none;stroke:#1f9aa8;stroke-width:3;stroke-linecap:round;stroke-linejoin:round}
.g{fill:none;stroke:#9a9a93;stroke-width:3;stroke-linecap:round;stroke-linejoin:round}
.e{fill:none;stroke:#9a9a93;stroke-width:2.5;stroke-dasharray:6 6}
.d{fill:none;stroke:#9a5518;stroke-width:1.8}.dh{fill:#9a5518}
.n{fill:#fff;stroke:#2f6f4e;stroke-width:3}
.fr{fill:#dcebe2;stroke:#2f6f4e;stroke-width:2}.fo{fill:#f6e3d0;stroke:#c9762b;stroke-width:2}
.fu{fill:#d9e6f4;stroke:#2f6fb3;stroke-width:2}.fx{fill:#f6d9d6;stroke:#c6453c;stroke-width:2}
.fg{fill:#ecece8;stroke:#9a9a93;stroke-width:2}.gd{fill:#e9e4d8;stroke:none}
.pr{fill:#2f6f4e}.po{fill:#c9762b}.pu{fill:#2f6fb3}.px{fill:#c6453c}.pg{fill:#9a9a93}.pc{fill:#1f9aa8}
.road{fill:#4a4b4d}.mw{fill:#fff}.my{fill:#f2b92c}
@media (prefers-color-scheme:dark){
.b{fill:#1b1d1a;stroke:#2a2c28}.t{fill:#e8e8e4}.s{fill:#a8a8a1}.m,.dh{fill:#e0a06a}.d{stroke:#e0a06a}
.r,.n{stroke:#7fc0a0}.n{fill:#1b1d1a}.o{stroke:#e0a06a}.u{stroke:#7fb0e8}.x{stroke:#e8857c}.c{stroke:#5fc7d4}
.fr{fill:#22332a;stroke:#7fc0a0}.fo{fill:#3a2c1e;stroke:#e0a06a}.fu{fill:#1f2d3d;stroke:#7fb0e8}.fx{fill:#3d2422;stroke:#e8857c}
.fg{fill:#2a2c28;stroke:#8a8a83}.gd{fill:#2b2820}
.pr{fill:#7fc0a0}.po{fill:#e0a06a}.pu{fill:#7fb0e8}.px{fill:#e8857c}.pc{fill:#5fc7d4}}
"""


class Figure:
    def __init__(self, name, label, height):
        self.name = name
        self.label = label
        self.height = height
        self.parts = []

    def add(self, text):
        self.parts.append(text)

    def text(self, x, y, value, style="s", anchor="middle"):
        self.add(f'<text class="{style}" x="{x:g}" y="{y:g}" text-anchor="{anchor}">{html.escape(value)}</text>')

    def line(self, style, *points):
        self.add(f'<path class="{style}" d="M' + " L".join(f"{x:.1f} {y:.1f}" for x, y in points) + '"/>')

    def curve(self, style, data):
        self.add(f'<path class="{style}" d="{data}"/>')

    def polygon(self, style, *points):
        self.add(f'<path class="{style}" d="M' + " L".join(f"{x:.1f} {y:.1f}" for x, y in points) + 'Z"/>')

    def rect(self, style, x, y, width, height, radius=0, turn=0):
        rotate = f' transform="rotate({turn:g} {x + width / 2:g} {y + height / 2:g})"' if turn else ""
        self.add(f'<rect class="{style}" x="{x:g}" y="{y:g}" width="{width:g}" height="{height:g}" rx="{radius:g}"{rotate}/>')

    def circle(self, style, x, y, radius=6):
        self.add(f'<circle class="{style}" cx="{x:g}" cy="{y:g}" r="{radius:g}"/>')

    def arrow(self, style, head, start, end, size=11):
        angle = math.atan2(end[1] - start[1], end[0] - start[0])
        base = (end[0] - size * math.cos(angle), end[1] - size * math.sin(angle))
        self.line(style, start, base)
        side = (size * 0.5 * math.sin(angle), -size * 0.5 * math.cos(angle))
        self.polygon(head, end, (base[0] + side[0], base[1] + side[1]), (base[0] - side[0], base[1] - side[1]))

    def dimension(self, start, end, label, dx=0, dy=-8, anchor="middle"):
        middle = ((start[0] + end[0]) / 2, (start[1] + end[1]) / 2)
        self.arrow("d", "dh", middle, start, 9)
        self.arrow("d", "dh", middle, end, 9)
        self.text(middle[0] + dx, middle[1] + dy, label, "m", anchor)

    def train(self, x, y, style="fu", turn=0, width=64):
        self.rect(style, x - width / 2, y - 12, width, 24, 6, turn)

    def svg(self):
        body = "\n".join(self.parts)
        return (f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 960 {self.height}" role="img" aria-label="{html.escape(self.label)}">\n'
                f'<style>{STYLE}</style>\n<rect class="b" x="1" y="1" width="958" height="{self.height - 2}" rx="10"/>\n{body}\n</svg>\n')


def samples(function, start, end, count=60):
    return [(start + (end - start) * i / count, function(i / count)) for i in range(count + 1)]


def ease(value):
    return (1 - math.cos(math.pi * value)) / 2


def rating():
    f = Figure("rating", "线形评级的分界值", 230)
    rows = ((62, "最小水平半径", (("fx", 200, "过急"), ("fo", 220, "较急"), ("fr", 300, "舒适")), ("35 m", "120 m")),
            (158, "最大坡度", (("fr", 300, "舒适"), ("fo", 220, "较急"), ("fx", 200, "过急")), ("45‰", "90‰")))
    for y, name, parts, limits in rows:
        f.text(40, y + 24, name, "t", "start")
        x = 200
        for index, (style, width, label) in enumerate(parts):
            f.rect(style, x, y, width, 36)
            f.text(x + width / 2, y + 25, label)
            x += width
            if index < 2:
                f.text(x, y + 60, limits[index], "m")
        f.text(200, y - 12, "较小", "s", "start")
        f.text(920, y - 12, "较大", "s", "end")
    return f


def path_modes():
    f = Figure("path-modes", "四种路径模式的俯视示意", 270)
    for index, (title, note) in enumerate((("原版", "由节点角度计算"), ("贝塞尔（自动）", "自动平滑"), ("手动贝塞尔", "拖动控制点"), ("曲线拟合", "贴合绘制的路线"))):
        left = 30 + index * 232
        a, b = (left + 10, 205), (left + 190, 75)
        f.text(left + 100, 38, title, "t")
        f.text(left + 100, 248, note)
        if index == 0:
            f.curve("r", f"M{a[0]} {a[1]} H{left + 60} A130 130 0 0 0 {b[0]} {b[1]}")
        elif index == 1:
            f.curve("r", f"M{a[0]} {a[1]} C{left + 110} {a[1]} {left + 90} {b[1]} {b[0]} {b[1]}")
        elif index == 2:
            c, d = (left + 70, 80), (left + 130, 215)
            f.line("e", a, c)
            f.line("e", b, d)
            f.curve("r", f"M{a[0]} {a[1]} C{c[0]} {c[1]} {d[0]} {d[1]} {b[0]} {b[1]}")
            f.circle("po", *c, 7)
            f.circle("po", *d, 7)
        else:
            def route(t):
                return 205 - 130 * ease(t) + 26 * math.sin(2 * math.pi * t)
            f.line("e", *[(x, y + 7 * math.sin(x / 9)) for x, y in samples(route, a[0], b[0])])
            f.line("r", *samples(route, a[0], b[0]))
        f.circle("n", *a)
        f.circle("n", *b)
    return f


def vertical_radius():
    f = Figure("vertical-radius", "纵曲线半径取零、正数和负数时的纵断面", 250)
    low, high, span = 170, 90, 240
    for index, (title, note) in enumerate((("0（默认）", "全程为纵曲线，半径最大"), ("正数", "两端为纵曲线，中部为直线坡"), ("负数", "直线坡，接头处有折角"))):
        left = 40 + index * 320
        right = left + span
        f.text(left + 120, 38, title, "t")
        f.text(left + 120, 228, note)
        f.line("e", (left - 24, low), (left, low))
        f.line("e", (right, high), (right + 24, high))
        rise = low - high
        if index == 2:
            f.line("r", (left, low), (right, high))
        else:
            reach = 0.5 if index == 0 else 0.22
            grade = 1 / (1 - reach)

            def height(t):
                if t < reach:
                    part = grade * t * t / (2 * reach)
                elif t > 1 - reach:
                    part = 1 - grade * (1 - t) ** 2 / (2 * reach)
                else:
                    part = grade * (t - reach / 2)
                return low - rise * part
            points = samples(height, left, right, 100)
            edge = round(reach * 100)
            f.line("o", *points[:edge + 1])
            if edge < 50:
                f.line("r", *points[edge:101 - edge])
            f.line("o", *points[100 - edge:])
        f.circle("n", left, low)
        f.circle("n", right, high)
    f.line("o", (350, 66), (376, 66))
    f.text(384, 72, "纵曲线", "s", "start")
    f.line("r", (458, 66), (484, 66))
    f.text(492, 72, "直线坡", "s", "start")
    return f


def cant():
    f = Figure("cant", "超高的横断面和沿轨道的角度变化", 290)
    for x, turn, title in ((115, 0, "无超高"), (315, -10, "有超高")):
        f.text(x, 38, title, "t")
        f.add(f'<g transform="rotate({turn} {x} 205)">')
        f.rect("fu", x - 38, 92, 76, 96, 10)
        f.rect("fg", x - 26, 106, 52, 32, 4)
        f.rect("pr", x - 34, 188, 10, 14, 2)
        f.rect("pr", x + 24, 188, 10, 14, 2)
        f.rect("fg", x - 62, 202, 124, 12, 2)
        f.add("</g>")
    f.line("e", (235, 208), (395, 208))
    f.text(115, 262, "轨面水平")
    f.text(315, 262, "轨道与列车同步倾斜")
    left, right, base, top = 500, 910, 200, 110
    f.text((left + right) / 2, 38, "角度沿轨道的变化", "t")
    f.arrow("g", "pg", (left, base), (right + 22, base))
    f.arrow("g", "pg", (left, base), (left, 68))
    marks = (left + 8, left + 120, right - 120, right - 8)

    def angle(x):
        if x < marks[1]:
            return base - (base - top) * ease((x - marks[0]) / (marks[1] - marks[0]))
        if x > marks[2]:
            return base - (base - top) * ease((marks[3] - x) / (marks[3] - marks[2]))
        return top
    f.line("r", *[(marks[0] + (marks[3] - marks[0]) * i / 100, angle(marks[0] + (marks[3] - marks[0]) * i / 100)) for i in range(101)])
    for x, value in zip(marks, ("0°", "5°", "5°", "0°")):
        f.circle("n", x, angle(x))
        f.text(x + (16 if x < 700 else -16), angle(x) - 14, value, "m")
    for x, value in ((marks[0] + 56, "缓和段"), ((left + right) / 2, "弯道"), (marks[3] - 56, "缓和段")):
        f.text(x, base + 28, value)
    f.text((left + right) / 2, 262, "圆点为控制点，两点之间平滑过渡")
    return f


def cant_seam():
    f = Figure("cant-seam", "对齐接缝前后的角度变化", 220)
    for left, title, aligned in ((40, "对齐前：角度在接头处突变", False), (510, "对齐后：角度连续", True)):
        f.text(left + 205, 38, title, "t")
        middle = left + 205
        f.line("e", (middle, 62), (middle, 168))
        f.line("r", (left, 92), (middle, 92))
        end = 160
        begin = 92 if aligned else end - 30
        f.line("u", *samples(lambda t: begin + (end - begin) * ease(t), middle, left + 410))
        f.circle("n", middle, 92)
        if not aligned:
            f.circle("px", middle, begin)
        f.text(left + 100, 200, "相邻轨道")
        f.text(left + 310, 200, "当前轨道")
    return f


def node_angles():
    f = Figure("node-angles", "直线节点的水平朝向角和俯仰角", 290)
    cx, cy = 240, 160
    f.text(cx, 38, "水平朝向角（俯视）", "t")
    f.add(f'<circle class="g" cx="{cx}" cy="{cy}" r="82"/>')
    f.arrow("r", "pr", (cx, cy), (cx + 82, cy))
    f.arrow("o", "po", (cx, cy), (cx, cy + 82))
    f.curve("d", f"M{cx + 34} {cy} A34 34 0 0 1 {cx} {cy + 34}")
    f.text(cx + 44, cy + 46, "90°", "m")
    f.circle("n", cx, cy)
    f.text(cx + 94, cy + 6, "东 0°", "s", "start")
    f.text(cx, cy + 108, "南 90°")
    f.text(cx - 94, cy + 6, "西", "s", "end")
    f.text(cx, cy - 92, "北")
    x, y = 560, 190
    f.text(720, 38, "节点俯仰角（侧视）", "t")
    f.line("e", (x - 30, y), (900, y))
    f.curve("r", f"M{x} {y} C{x + 120} {y - 60} {x + 200} {y - 92} {x + 320} {y - 92}")
    f.arrow("o", "po", (x, y), (x + 134, y - 67))
    f.curve("d", f"M{x + 72} {y} A72 72 0 0 0 {x + 64.4:.1f} {y - 32.2:.1f}")
    f.text(x + 84, y - 12, "正值向上", "m", "start")
    f.circle("n", x, y)
    f.text(720, 250, "0° 为水平，负值向下")
    return f


def rail_chain():
    f = Figure("rail-chain", "轨道链的默认范围和可调整的端点", 250)
    y = 130
    f.line("g", (40, y), (200, y))
    f.line("r", (200, y), (760, y))
    f.line("g", (760, y), (920, y))
    f.curve("g", f"M200 {y} C130 {y} 110 {y + 46} 40 {y + 52}")
    f.curve("g", f"M760 {y} C830 {y} 850 {y - 46} 920 {y - 52}")
    f.line("u", (400, y), (560, y))
    for x in (400, 560):
        f.circle("n", x, y)
    f.circle("pc", 200, y, 10)
    f.circle("po", 760, y, 10)
    f.dimension((206, 78), (754, 78), "默认范围：延伸至道岔或线路尽头", dy=-12)
    f.text(480, y + 34, "所选轨道")
    f.text(200, y + 36, "起点（青色）")
    f.text(760, y + 36, "终点（橙色）")
    f.arrow("c", "pc", (222, 206), (382, 206))
    f.text(302, 232, "缩起点")
    f.arrow("o", "po", (738, 206), (578, 206))
    f.text(658, 232, "缩终点")
    return f


def parallel_copy():
    f = Figure("parallel-copy", "平行复制的方向和间距", 290)
    centre = (480, 505)
    for radius, style, label in ((440, "u", "左复制"), (385, "r", "所选轨道"), (330, "o", "右复制")):
        points = [(centre[0] + radius * math.sin(math.radians(a)), centre[1] - radius * math.cos(math.radians(a))) for a in range(-42, 43)]
        f.line(style, *points)
        for point in (points[0], points[-1]):
            f.circle("n", *point)
        f.text(points[-1][0] + 18, points[-1][1] + 8, label, "s", "start")
    f.dimension((480, 69), (480, 116), "间距 2～12 m", dx=16, dy=6, anchor="start")
    f.arrow("d", "dh", (352, 162), (412, 143))
    f.text(396, 172, "轨道方向", "m")
    return f


def array_along():
    f = Figure("array", "沿线阵列交替排列两种样板", 220)
    f.line("r", (40, 150), (920, 150))
    for index in range(6):
        x = 90 + index * 156
        sample = index < 2
        if index % 2 == 0:
            f.rect("fr" if sample else "fg", x - 12, 84, 24, 46, 4)
        else:
            f.polygon("fo" if sample else "fg", (x, 82), (x + 20, 130), (x - 20, 130))
        if sample:
            f.text(x, 66, "样板 " + "AB"[index])
    f.text(636, 66, "按 A、B 的顺序交替排列")
    for index in range(2, 5):
        f.dimension((90 + index * 156, 182), (246 + index * 156, 182), "间距" if index == 3 else "", dy=24)
    return f


def catenary():
    f = Figure("catenary", "接触网的跨距、拉出值、导线高度和预览图例", 330)
    y = 130
    f.text(310, 38, "俯视（与预览图例一致）", "t")
    f.line("g", (30, y), (600, y))
    points = [(60 + 120 * i, y + (-26 if i % 2 == 0 else 26)) for i in range(5)]
    f.line("c", *points[:4])
    f.line("x", points[3], points[4])
    for index, (x, height) in enumerate(points):
        f.rect("fg", x - 12, height - 12, 24, 24, 2)
        f.circle("pr" if index % 2 == 0 else "pu", x, height, 7)
    f.dimension((60, 196), (180, 196), "标准跨距", dy=24)
    f.dimension((240, y), (240, y - 26), "", dy=0)
    f.text(240, y + 26, "拉出值", "m")
    legend = (("g", "轨道"), ("c", "导线"), ("x", "不符合要求，铺设时跳过"))
    x = 50
    for style, label in legend:
        f.line(style, (x, 262), (x + 30, 262))
        f.text(x + 38, 268, label, "s", "start")
        x += 62 + 18 * len(label)
    f.circle("pr", 64, 300, 7)
    f.text(80, 306, "正定位支柱", "s", "start")
    f.circle("pu", 214, 300, 7)
    f.text(230, 306, "反定位支柱", "s", "start")
    f.rect("fg", 352, 288, 24, 24, 2)
    f.text(386, 306, "支柱方块", "s", "start")
    x, rail = 790, 262
    f.text(x, 38, "横断面", "t")
    f.rect("fg", x - 80, rail + 12, 160, 12, 2)
    for offset in (-34, 24):
        f.rect("pr", x + offset, rail, 10, 12, 2)
    f.line("e", (x, 78), (x, rail + 12))
    f.circle("pc", x + 30, 92, 8)
    f.dimension((x, 70), (x + 30, 70), "拉出值", dy=-10)
    f.dimension((x + 30, 104), (x + 30, rail), "导线高度", dx=12, dy=4, anchor="start")
    f.text(x, 312, "高度自轨面起算")
    return f


def collision_boxes():
    f = Figure("collision-boxes", "轨道碰撞箱各参数的含义", 320)
    f.text(270, 38, "俯视", "t")
    f.line("r", (30, 140), (510, 140))
    for x in (90, 210, 330, 450):
        f.rect("fu", x - 40, 100, 80, 80, 2)
        f.circle("pu", x, 140, 4)
    f.line("r", (30, 140), (510, 140))
    f.dimension((170, 82), (250, 82), "单个碰撞箱长度", dy=-12)
    f.dimension((90, 204), (210, 204), "阵列间距", dy=24)
    f.dimension((508, 100), (508, 180), "宽度", dx=10, dy=26, anchor="start")
    f.text(270, 290, "阵列间距为相邻碰撞箱中心之间的距离")
    f.text(770, 38, "横断面：多列横向偏移", "t")
    for x, offsets, label in ((665, (0,), "0"), (850, (-44, 44), "-2,2")):
        f.line("e", (x, 92), (x, 214))
        f.rect("pr", x - 24, 180, 8, 14, 2)
        f.rect("pr", x + 16, 180, 8, 14, 2)
        f.rect("fg", x - 46, 194, 92, 10, 2)
        for offset in offsets:
            f.rect("fu", x + offset - 22, 152, 44, 22, 2)
        f.text(x, 240, label, "m")
    f.text(665, 290, "单列")
    f.text(850, 290, "左右各一列，中间留空")
    return f


def road_markings():
    f = Figure("road-markings", "公路标线的样式", 420)
    scale = 18
    styles = (
        ("白色虚线（2 + 4 米）", "mw", ((0, 2, 4),)), ("白色虚线（6 + 9 米）", "mw", ((0, 6, 9),)),
        ("白色实线", "mw", ((0, 0, 0),)), ("白色双实线", "mw", ((-3, 0, 0), (3, 0, 0))),
        ("黄色虚线", "my", ((0, 4, 6),)), ("黄色单实线", "my", ((0, 0, 0),)),
        ("黄色双实线", "my", ((-3, 0, 0), (3, 0, 0))), ("黄色虚实线", "my", ((-3, 0, 0), (3, 4, 6))))
    for index, (name, style, lines) in enumerate(styles):
        left = 30 + index % 2 * 460
        top = 24 + index // 2 * 70
        f.rect("road", left, top, 440, 28, 3)
        for offset, dash, gap in lines:
            y = top + 14 + offset - 1.5
            if not dash:
                f.rect(style, left, y, 440, 3)
                continue
            x = 0
            while x < 440:
                f.rect(style, left + x, y, min(dash * scale, 440 - x), 3)
                x += (dash + gap) * scale
        f.text(left, top + 50, name, "s", "start")
    f.rect("road", 30, 306, 440, 76, 3)
    f.rect("mw", 246, 306, 8, 76)
    f.text(30, 406, "停止线", "s", "start")
    f.rect("road", 490, 306, 440, 76, 3)
    x = 498
    while x + 8 < 930:
        f.rect("mw", x, 308, 8, 72)
        x += 19
    f.arrow("o", "po", (560, 344), (860, 344), 14)
    f.text(490, 406, "人行横道（箭头为轨道铺设方向）", "s", "start")
    return f


def slice_section():
    f = Figure("slice", "横截面沿轨道连续铺设", 330)
    cell, left, top = 24, 60, 70
    f.text(left + cell * 4.5, 38, "画布中的截面", "t")
    rows = ("..XXXXX..", ".X     X.", "X       X", "X       X", "X       X", "X       X", "XXXXXXXXX")
    for row, values in enumerate(rows):
        for column, value in enumerate(values):
            style = {"X": "fr", " ": "fu", ".": "b"}[value]
            f.rect(style, left + column * cell, top + row * cell, cell, cell)
    f.circle("po", left + 4.5 * cell, top + 5.5 * cell, 6)
    f.text(left + cell * 4.5, 264, "圆点为轨道位置")
    f.rect("fr", 40, 290, 18, 18)
    f.text(64, 305, "衬砌", "s", "start")
    f.rect("fu", 124, 290, 18, 18)
    f.text(148, 305, "空气（启用“替换”）", "s", "start")
    f.arrow("g", "pg", (310, 154), (372, 154), 16)
    f.text(660, 38, "沿轨道铺设的结果", "t")
    size = 17
    for step in range(13, -1, -1):
        x = 430 + step * 25
        y = 152 - step * 6.5
        outline = [(2, 0), (7, 0), (7, 1), (8, 1), (8, 2), (9, 2), (9, 7), (0, 7), (0, 2), (1, 2), (1, 1), (2, 1)]
        f.polygon("fr", *[(x + px * size, y + py * size) for px, py in outline])
    inner = [(2, 1), (7, 1), (7, 2), (8, 2), (8, 6), (1, 6), (1, 2), (2, 2)]
    f.polygon("fu", *[(430 + px * size, 152 + py * size) for px, py in inner])
    f.line("r", (430 + 4.5 * size, 152 + 5.6 * size), (558, 216))
    f.circle("n", 430 + 4.5 * size, 152 + 5.6 * size)
    f.text(680, 305, "截面方向随弯道、坡度和超高变化")
    return f


def slice_parameters():
    f = Figure("slice-parameters", "复合创建器铺设参数的含义", 250)
    y = 120
    f.line("g", (40, y), (920, y))
    f.circle("n", 40, y)
    f.circle("n", 920, y)
    for x in (150, 430, 710):
        f.rect("fr", x, y - 22, 180, 44, 2)
        for tick in range(1, 9):
            f.line("g", (x + tick * 20, y - 22), (x + tick * 20, y + 22))
    f.line("r", (40, y), (920, y))
    f.dimension((40, 70), (150, 70), "Start", dy=-10)
    f.dimension((150, 70), (330, 70), "Length", dy=-10)
    f.dimension((330, 70), (430, 70), "Interval", dy=-10)
    f.dimension((430, 70), (610, 70), "Length", dy=-10)
    f.dimension((490, 166), (510, 166), "", dy=0)
    f.text(500, 192, "Increment", "m")
    f.text(30, 160, "轨道起点", "s", "start")
    f.text(912, 178, "轨道终点", "s", "end")
    f.text(480, 228, "绿色为铺设范围，竖线为每一步放置的截面")
    return f


def segments():
    f = Figure("segments", "分段循环与桥墩", 310)
    ground = [(30, 250), (210, 246), (330, 262), (470, 284), (640, 284), (760, 256), (930, 246)]
    f.polygon("gd", *ground, (930, 296), (30, 296))
    for x, bottom in ((180, 247), (360, 265), (720, 265), (900, 247)):
        f.rect("fg", x - 11, 130, 22, bottom - 130)
    f.rect("fg", 529, 130, 22, 120)
    cell = 22.5
    for index in range(40):
        f.rect("fo" if index % 8 == 7 else "fr", 30 + index * cell, 106, cell, 24)
    f.dimension((30, 84), (187.5, 84), "第 1 段：7 格", dy=-12)
    f.dimension((187.5, 84), (210, 84), "", dy=0)
    f.text(240, 72, "第 2 段：1 格", "m", "start")
    f.text(700, 72, "按顺序循环")
    f.dimension((360, 176), (540, 176), "桥墩间距", dy=-10)
    f.dimension((566, 130), (566, 250), "最大深度", dx=12, dy=4, anchor="start")
    f.text(120, 284, "地面")
    return f


def mechanisms():
    f = Figure("mechanisms", "转车台与开合桥", 300)
    cx, cy, radius = 240, 160, 84
    f.text(cx, 38, "转车台（俯视）", "t")
    f.add(f'<circle class="fg" cx="{cx}" cy="{cy}" r="{radius}"/>')
    f.line("g", (30, cy), (cx - radius, cy))
    for degrees in (-28, 0, 28):
        c, s = math.cos(math.radians(degrees)), math.sin(math.radians(degrees))
        f.line("g", (cx + radius * c, cy + radius * s), (cx + 200 * c, cy + 200 * s))
        if degrees:
            f.line("e", (cx - radius * c, cy - radius * s), (cx + radius * c, cy + radius * s))
    f.line("r", (cx - radius, cy), (cx + radius, cy))
    for degrees in (-28, 0, 28, 152, 180, 208):
        f.circle("n", cx + radius * math.cos(math.radians(degrees)), cy + radius * math.sin(math.radians(degrees)))
    f.text(cx, 280, "虚线为其他对准位置，均须铺设轨道")
    f.text(710, 38, "开合桥（侧视）", "t")
    f.polygon("gd", (500, 190), (610, 190), (610, 250), (500, 250))
    f.polygon("gd", (820, 190), (930, 190), (930, 250), (820, 250))
    f.line("g", (500, 180), (610, 180))
    f.line("g", (820, 180), (930, 180))
    f.line("e", (610, 180), (820, 180))
    tip = (610 + 210 * math.cos(math.radians(27)), 180 - 210 * math.sin(math.radians(27)))
    f.line("r", (610, 180), tip)
    f.curve("d", f"M{610 + 120} 180 A120 120 0 0 0 {610 + 120 * math.cos(math.radians(27)):.1f} {180 - 120 * math.sin(math.radians(27)):.1f}")
    f.circle("n", 610, 180)
    f.circle("n", *tip)
    f.train(552, 164, "fu", 0, 70)
    f.text(556, 136, "列车等待")
    f.text(710, 280, "接收到红石信号时开启")
    return f


def interlock():
    f = Figure("interlock", "道口互锁时的列车等待与区段划分", 310)
    for left, title, short in ((30, "区段较短", True), (500, "区段过长", False)):
        cx, y = left + 215, 150
        f.text(cx, 38, title, "t")
        f.line("g", (cx, 62), (cx, 250))
        f.line("g", (left, y), (left + 430, y))
        low, high = (cx - 62, cx + 62) if short else (left + 6, left + 424)
        f.line("o", (low, y), (high, y))
        f.line("x", (cx, 100), (cx, 200))
        f.circle("n", low, y)
        f.circle("n", high, y)
        f.circle("n", cx, 100)
        f.circle("n", cx, 200)
        f.train(cx - (30 if short else 130), y, "fu", 0, 70)
        f.train(cx, 232, "fx", 90, 50)
        f.text(cx + 28, 238, "等待", "s", "start")
        f.text(cx, 290, "仅锁定道口附近的区段" if short else "整段轨道均被锁定，等待时间较长")
    return f


def overtaking():
    f = Figure("overtaking", "低优先级列车在车站等待高优先级列车越行", 210)
    f.line("g", (40, 130), (920, 130))
    f.curve("g", "M220 130 C290 130 290 80 360 80 H620 C690 80 690 130 760 130")
    f.rect("fg", 370, 42, 240, 18, 2)
    f.text(626, 57, "站台", "s", "start")
    f.train(490, 80, "fo", 0, 150)
    f.text(400, 112, "普通：停站等待")
    f.train(130, 130, "fu", 0, 130)
    f.arrow("u", "pu", (210, 164), (760, 164), 14)
    f.text(485, 192, "特快：由越行轨道先行通过")
    return f


def displacement():
    f = Figure("displacement", "位移工具保持玩家与轨道的相对位置", 230)
    f.curve("r", "M130 170 C330 170 600 80 830 80")
    f.circle("n", 130, 170)
    f.circle("n", 830, 80)
    f.circle("po", 130, 110, 9)
    f.circle("po", 830, 34, 9)
    f.dimension((130, 122), (130, 162), "3 格", dx=12, dy=6, anchor="start")
    f.dimension((830, 44), (830, 73), "3 格", dx=12, dy=6, anchor="start")
    f.curve("e", "M148 106 C340 40 600 24 812 33")
    f.text(130, 92, "移动前")
    f.text(852, 40, "移动后", "s", "start")
    f.text(130, 204, "点击的节点")
    f.text(830, 116, "另一端节点")
    return f


def node_grade():
    f = Figure("node-grade", "节点坡度的三种情形", 250)
    for index, (title, note) in enumerate((("未设置", "接头处有折角"), ("顺接相邻轨道", "以相邻轨道的坡度为准"), ("使相邻轨道顺接本轨道", "以本轨道的坡度为准"))):
        left = 30 + index * 310
        middle, right = left + 140, left + 280
        low, joint, high = 180, 146, 78
        f.text(middle, 38, title, "t")
        f.text(middle, 226, note)
        if index == 0:
            f.line("g", (left, low), (middle, joint))
            f.line("r", (middle, joint), (right, high))
        elif index == 1:
            f.line("g", (left, low), (middle, joint))
            f.curve("r", f"M{middle} {joint} C{middle + 50} {joint - 12.1:.1f} {right - 50} {high + 24.3:.1f} {right} {high}")
        else:
            f.curve("g", f"M{left} {low} C{left + 50} {low - 12.1:.1f} {middle - 50} {joint + 24.3:.1f} {middle} {joint}")
            f.line("r", (middle, joint), (right, high))
        for x, y in ((left, low), (middle, joint), (right, high)):
            f.circle("n", x, y)
    f.line("g", (44, 72), (70, 72))
    f.text(78, 78, "相邻轨道", "s", "start")
    f.line("r", (44, 98), (70, 98))
    f.text(78, 104, "本轨道", "s", "start")
    return f


def node_compromise():
    f = Figure("node-compromise", "节点朝向折中前后的曲线", 300)

    def side(start, heading, end, arrival, pull):
        ax, ay = start[0] + pull * math.cos(heading), start[1] + pull * math.sin(heading)
        bx, by = end[0] - pull * math.cos(arrival), end[1] - pull * math.sin(arrival)
        return f"M{start[0]} {start[1]} C{ax:.1f} {ay:.1f} {bx:.1f} {by:.1f} {end[0]} {end[1]}"

    for left, title, heading, notes in (
            (40, "折中前", math.radians(62), ("较长一段平缓", "较短一段急促")),
            (530, "折中后", math.radians(46), ("较长一段半径减小", "较短一段半径增大"))):
        first, node, last = (left, 84), (left + 240, 204), (left + 340, 240)
        f.text(left + 170, 38, title, "t")
        f.curve("g", side(first, 0, node, heading, 110))
        f.curve("r", side(node, heading, last, 0, 42))
        dx, dy = 46 * math.cos(heading), 46 * math.sin(heading)
        f.line("d", (node[0] - dx, node[1] - dy), (node[0] + dx, node[1] + dy))
        for x, y in (first, node, last):
            f.circle("n", x, y)
        f.text(left + 190, 100, notes[0], "s", "start")
        f.text(left + 300, 278, notes[1], "s")
    return f


def end_straights():
    f = Figure("end-straights", "端部直线对弯道半径的影响", 300)
    for left, title, radius, note in ((90, "一端有直线", 110, "半径受右侧节点限制"), (560, "将右侧节点外移", 210, "弯道占用整段轨道，半径增大")):
        begin, corner, bottom = left, left + 210, 60 + radius
        f.text(left + 130, 34, title, "t")
        if radius < 210:
            f.line("g", (begin, 60), (corner - radius, 60))
            f.dimension((begin, 84), (corner - radius, 84), "直线", dy=24)
        f.curve("r", f"M{corner - radius} 60 A{radius} {radius} 0 0 1 {corner} {bottom}")
        for x, y in ((begin, 60), (corner, bottom)):
            f.circle("n", x, y)
        f.text(left + (60 if radius == 210 else 130), 230, note, "s")
    return f


def bezier_vertical():
    f = Figure("bezier-vertical", "自动贝塞尔曲线的三种纵曲线半径", 270)
    left, right, low, high = 90, 870, 190, 70
    span, rise = right - left, low - high

    def arcs(length):
        grade = rise / (span - length)

        def height(x):
            if x < length:
                return grade * x * x / (2 * length)
            if x > span - length:
                return rise - grade * (span - x) ** 2 / (2 * length)
            return grade * (x - length / 2)
        return [(left + x, low - height(x)) for x in range(0, span + 1, 10)]

    def original(step):
        t = step / 60
        x = 3 * (1 - t) ** 2 * t * 0.5 + 3 * (1 - t) * t * t * 0.5 + t ** 3
        return left + span * x, low - rise * (3 * t * t - 2 * t ** 3)

    f.line("g", *[original(i) for i in range(61)])
    f.line("u", (left, low), (right, high))
    f.line("r", *arcs(130))
    for x, y in ((left, low), (right, high)):
        f.circle("n", x, y)
    f.text(left, low + 34, "节点", "s")
    f.text(right, high - 22, "节点", "s")
    for index, (style, label) in enumerate((("g", "0：保持原有高度"), ("r", "正数：按半径过渡，中间为直线坡"), ("u", "负数：整段为直线坡"))):
        x = 60 + (0, 230, 590)[index]
        f.line(style, (x, 246), (x + 30, 246))
        f.text(x + 40, 252, label, "s", "start")
    return f


def cant_height():
    f = Figure("cant-height", "超高与倾斜角度的换算", 250)
    angle = math.radians(12)
    x0, y0, reach = 250, 190, 460
    x1, y1 = x0 + reach * math.cos(angle), y0 - reach * math.sin(angle)
    f.line("e", (x0, y0), (x1 + 40, y0))
    f.line("r", (x0, y0), (x1, y1))
    for x, y in ((x0, y0), (x1, y1)):
        f.rect("fr", x - 13, y - 11, 26, 22, 4, -12)
    f.dimension((x1 + 26, y0), (x1 + 26, y1), "超高（cm）", dx=12, dy=6, anchor="start")
    f.text((x0 + x1) / 2 - 20, (y0 + y1) / 2 - 24, "轨头中心距 150 cm", "m")
    sweep = [(x0 + 130 * math.cos(angle * i / 10), y0 - 130 * math.sin(angle * i / 10)) for i in range(11)]
    f.line("d", *sweep)
    f.text(x0 + 144, y0 - 8, "角度", "m", "start")
    f.text(x0, y0 + 40, "内轨")
    f.text(x1, y0 + 40, "外轨")
    return f


def speed_protection():
    f = Figure("speed-protection", "超出允许速度时的处理方式", 150)
    for x, width, style, label in ((40, 250, "fr", "正常行驶"), (290, 170, "fg", "报警"), (460, 170, "fo", "常用制动"), (630, 290, "fx", "紧急制动")):
        f.rect(style, x, 56, width, 40)
        f.text(x + width / 2, 82, label)
    f.text(40, 40, "速度较低", "s", "start")
    f.text(920, 40, "速度较高", "s", "end")
    for x, label in ((290, "允许速度"), (460, "超出 5 km/h"), (630, "超出 10 km/h")):
        f.text(x, 124, label, "m")
    return f


def coupling():
    f = Figure("coupling", "自由车组的连挂与解编", 220)
    for left, title in ((30, "连挂"), (500, "解编")):
        f.text(left + 215, 38, title, "t")
        f.line("g", (left, 134), (left + 430, 134))
    for x in (80, 156):
        f.train(x, 120, "fu", 0, 70)
    for x in (326, 402):
        f.train(x, 120, "fo", 0, 70)
    f.arrow("u", "pu", (204, 120), (276, 120))
    f.text(245, 176, "以不超过 5 km/h 的速度接触时自动连挂")
    f.text(245, 202, "速度较高时相互弹开")
    for x in (572, 648):
        f.train(x, 120, "fu", 0, 70)
    for x in (782, 858):
        f.train(x, 120, "fo", 0, 70)
    f.line("x", (706, 98), (724, 142))
    f.text(715, 84, "解钩位置", "m")
    f.text(715, 176, "潜行并右键点击车厢")
    f.text(715, 202, "选择在该车厢前方或后方解钩")
    return f


def slope_joint():
    f = Figure("slope-joint", "两段单侧纵曲线轨道的接头", 260)
    for left, title, note, matched in ((40, "坡度不同", "接头处有折角", False), (510, "坡度相同", "接头处坡度连续", True)):
        middle, right = left + 205, left + 410
        low, joint, high = 190, 140, 76
        f.text(middle, 38, title, "t")
        f.text(middle, 240, note)
        lower, upper = (0.42, 0.42) if matched else (0.3, 0.75)
        f.curve("r", f"M{left} {low} Q{middle - (low - joint) / lower:.1f} {low} {middle} {joint}")
        f.curve("u", f"M{middle} {joint} Q{middle + (joint - high) / upper:.1f} {high} {right} {high}")
        f.circle("n", left, low)
        f.circle("n", right, high)
        f.circle("n" if matched else "px", middle, joint)
        f.text(left + 90, 216, "仅低端")
        f.text(right - 70, 62, "仅高端")
    return f


FIGURES = [rating, path_modes, vertical_radius, cant, cant_seam, node_angles, rail_chain, parallel_copy, array_along, catenary,
           collision_boxes, road_markings, slice_section, slice_parameters, segments, mechanisms, interlock, overtaking, displacement,
           node_grade, node_compromise, end_straights, bezier_vertical, cant_height, speed_protection, coupling, slope_joint]


def main():
    OUTPUT.mkdir(parents=True, exist_ok=True)
    for draw in FIGURES:
        figure = draw()
        (OUTPUT / f"{figure.name}.svg").write_bytes(figure.svg().encode("utf-8"))
    print(f"{len(FIGURES)} figures")


if __name__ == "__main__":
    main()
