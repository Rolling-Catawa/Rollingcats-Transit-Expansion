import html
import pathlib
import re
import sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
SOURCE = ROOT / "MANUAL.md"
OUTPUT = ROOT / "docs" / "manual"
SITE = "https://rolling-catawa.github.io/Rollingcats-Transit-Expansion/"
REPOSITORY = "https://github.com/Rolling-Catawa/Rollingcats-Transit-Expansion"

GROUPS = [
    ("开始使用", [("安装", "install"), ("快速入门", "quickstart"), ("键位与命令", "keys")]),
    ("轨道编辑", [("轨道设置", "rail-settings"), ("路径模式", "path-modes"), ("坡度与纵曲线", "vertical-curves"),
              ("超高", "cant"), ("轨道节点", "nodes"), ("轨道线形工具", "alignment-tools"),
              ("接触网规划器", "catenary"), ("轨道碰撞箱", "rail-collision"), ("公路标线", "road-markings")]),
    ("施工与线路", [("复合创建器", "compound-creator"), ("路线路径创建器", "route-creator"),
               ("位移工具", "displacement"), ("装饰物件", "decorations"), ("轨道机构", "mechanisms")]),
    ("列车与运营", [("手动驾驶", "manual-driving"), ("自由车组", "free-consists"), ("列车灯光", "train-lights"), ("列车外部碰撞箱", "train-collision"), ("列车数据写入", "train-data"),
               ("在线线路图", "web-map"), ("铁路仪表板地图", "dashboard")]),
    ("资源包与配置", [("旧版资源包兼容", "legacy-packs"), ("资源包工作台", "workbench"), ("配置参考", "configuration"),
                ("常见问题", "faq"), ("资源包开发参考", "developers")]),
]


def slug(text):
    return re.sub(r"[^\w\- ]", "", text.replace("`", "").lower()).strip().replace(" ", "-")


def split_chapters(text):
    chapters = []
    current = ("", [])
    fenced = False
    for line in text.split("\n"):
        if line.startswith("```"):
            fenced = not fenced
        if not fenced and line.startswith("## "):
            chapters.append(current)
            current = (line[3:].strip(), [])
        elif fenced or line.strip() != "---":
            current[1].append(line)
    chapters.append(current)
    return chapters


class Renderer:
    def __init__(self, anchors, page):
        self.anchors = anchors
        self.page = page

    def link(self, label, target):
        if target.startswith("#"):
            page, anchor = self.anchors[target[1:]]
            href = ("" if page == self.page else page + ".html") + ("#" + anchor if anchor else "")
            return f'<a href="{href or page + ".html"}">{label}</a>'
        if target.startswith(SITE + "manual/"):
            target = target[len(SITE + "manual/"):] or "index.html"
        elif target.startswith(SITE):
            target = "../" + target[len(SITE):]
            if target.endswith("/"):
                target += "index.html"
        if target.startswith("../#"):
            target = "../index.html" + target[3:]
        return f'<a href="{html.escape(target)}">{label}</a>'

    def inline(self, text):
        parts = re.split(r"(`[^`]+`)", text)
        tokens = []
        masked = ""
        for part in parts:
            if len(part) > 2 and part.startswith("`") and part.endswith("`"):
                masked += f"\x00{len(tokens)}\x00"
                tokens.append(f"<code>{html.escape(part[1:-1], quote=False)}</code>")
            else:
                masked += html.escape(part, quote=False)
        masked = re.sub(r"\[([^\]]+)\]\(([^)]+)\)", lambda m: self.link(m[1], m[2]), masked)
        masked = re.sub(r"\*\*(.+?)\*\*", r"<strong>\1</strong>", masked)
        return re.sub(r"\x00(\d+)\x00", lambda m: tokens[int(m[1])], masked)

    def table(self, rows):
        cells = [[cell.strip() for cell in re.split(r"(?<!\\)\|", row.strip().strip("|"))] for row in rows]
        head = "".join(f'<th scope="col">{self.inline(cell)}</th>' for cell in cells[0])
        rows = []
        for row in cells[2:]:
            key = re.fullmatch(r"`([a-zA-Z][a-zA-Z0-9]+)`", row[0]) if self.page == "configuration" else None
            anchor = f' id="config-{key[1]}"' if key else ""
            rows.append(f"<tr{anchor}>" + "".join(f"<td>{self.inline(cell)}</td>" for cell in row) + "</tr>\n")
        body = "".join(rows)
        return f'<div class="tw"><table>\n<thead><tr>{head}</tr></thead>\n<tbody>\n{body}</tbody></table></div>'

    def list(self, lines):
        ordered = re.match(r"\d+\. ", lines[0]) is not None
        tag = "ol" if ordered else "ul"
        items = []
        for line in lines:
            if re.match(r"(\d+\.|-) ", line):
                items.append([line.split(" ", 1)[1], []])
            else:
                items[-1][1].append(line.strip())
        body = "".join(f"<li>{self.inline(text)}{self.list(nested) if nested else ''}</li>\n" for text, nested in items)
        return f"<{tag}>\n{body}</{tag}>"

    def render(self, lines):
        result = []
        index = 0
        while index < len(lines):
            line = lines[index]
            if not line.strip():
                index += 1
                continue
            end = index + 1
            heading = re.match(r"(#{3,4}) (.+)", line)
            image = re.match(r"!\[([^\]]*)\]\(docs/manual/([^)]+)\)$", line)
            if line.startswith("```"):
                while not lines[end].startswith("```"):
                    end += 1
                code = html.escape("\n".join(lines[index + 1:end]), quote=False)
                result.append(f"<pre><code>{code}</code></pre>")
                end += 1
            elif heading:
                level = len(heading[1]) - 1
                result.append(f'<h{level} id="{slug(heading[2])}">{self.inline(heading[2])}</h{level}>')
            elif image:
                result.append(f'<p class="figure"><img src="{image[2]}" alt="{html.escape(image[1])}"></p>')
            elif line.startswith("|"):
                while end < len(lines) and lines[end].startswith("|"):
                    end += 1
                result.append(self.table(lines[index:end]))
            elif line.startswith("> "):
                while end < len(lines) and lines[end].startswith("> "):
                    end += 1
                text = " ".join(part[2:] for part in lines[index:end])
                result.append(f'<div class="warn">{self.inline(text)}</div>')
            elif re.match(r"(\d+\.|-) ", line):
                while end < len(lines) and re.match(r"(\d+\.|-) |\s+\S", lines[end]):
                    end += 1
                result.append(self.list(lines[index:end]))
            else:
                while end < len(lines) and lines[end].strip() and not re.match(r"[#|>`!]|(\d+\.|-) ", lines[end]):
                    end += 1
                result.append(f"<p>{self.inline(''.join(lines[index:end]))}</p>")
            index = end
        return "\n".join(result)


def navigation(active):
    result = [f'<a class="brand" href="../index.html">Rollingcats Transit Expansion</a>\n<div class="sub">操作手册</div>']
    home = ' class="on"' if active == "index" else ""
    result.append(f'<ul><li><a href="index.html"{home}>手册首页</a></li></ul>')
    for group, chapters in GROUPS:
        links = "\n".join(
            f'<li><a href="{page}.html"{" class=" + chr(34) + "on" + chr(34) if page == active else ""}>{title}</a></li>'
            for title, page in chapters)
        result.append(f'<div class="grp">{group}</div><ul>\n{links}\n</ul>')
    result.append('<div class="grp">相关文档</div><ul>\n<li><a href="../wiki/index.html">物品 Wiki</a></li>\n'
                  '<li><a href="../js/index.html">JS 脚本手册</a></li>\n</ul>')
    return "\n".join(result)


def document(page, title, body, description, pager):
    crumb = '<a href="../index.html">首页</a> / ' + ("操作手册" if page == "index" else f'<a href="index.html">操作手册</a> / {title}')
    return f"""<!doctype html>
<html lang="zh-CN">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>{title + " · " if page != "index" else ""}RTE 操作手册</title>
<meta name="description" content="{html.escape(description)}">
<link rel="canonical" href="{SITE}manual/{page}.html">
<link rel="icon" href="../assets/rte.png">
<link rel="stylesheet" href="../js/style.css">
<script src="../assets/site.js"></script>
</head>
<body>
<div class="layout">
<nav class="side">
{navigation(page)}
</nav>
<main id="content">
<div class="crumb">{crumb}</div>
<h1>{title}</h1>
{body}
{pager}
<footer>Rollingcats Transit Expansion 以 GPL-3.0-or-later 许可发布 · <a href="{REPOSITORY}/issues">问题反馈</a></footer>
</main>
</div>
</body>
</html>
"""


def plain(text):
    return re.sub(r"[`*]|\[([^\]]+)\]\([^)]+\)", lambda m: m[1] or "", text)


def build():
    text = SOURCE.read_text(encoding="utf-8").replace("\r\n", "\n")
    chapters = split_chapters(text)
    pages = {title: page for _, group in GROUPS for title, page in group}
    order = [entry for _, group in GROUPS for entry in group]
    content = dict(chapters[1:])
    if set(content) != set(pages):
        raise SystemExit(f"chapters and navigation differ: {sorted(set(content) ^ set(pages))}")
    anchors = {}
    for title, lines in content.items():
        anchors[slug(title)] = (pages[title], "")
        for line in lines:
            heading = re.match(r"#{3,4} (.+)", line)
            if heading:
                anchors.setdefault(slug(heading[1]), (pages[title], slug(heading[1])))
    files = {}
    intro = [line for line in chapters[0][1] if not line.startswith("# ")]
    intro = [line.replace("，网页版见[在线操作手册](" + SITE + "manual/)", "") for line in intro]
    renderer = Renderer(anchors, "index")
    leads = {
        title: next((plain(line) for line in content[title] if line.strip() and not re.match(r"[#|>`!\d-]", line)), title)
        for title in pages
    }
    sections = []
    for group, entries in GROUPS:
        rows = []
        for title, page in entries:
            headings = [line[4:] for line in content[title] if line.startswith("### ")]
            summary = "、".join(
                f'<a href="{page}.html#{slug(heading)}">{renderer.inline(heading)}</a>' for heading in headings
            ) or html.escape(leads[title].split("。", 1)[0])
            rows.append(f'<tr><td><a href="{page}.html">{title}</a></td><td>{summary}</td></tr>\n')
        rows = "".join(rows)
        sections.append(f'<h2 id="{slug(group)}">{group}</h2>\n<div class="tw"><table>\n<thead><tr><th>章节</th><th>内容</th></tr></thead>\n<tbody>\n{rows}</tbody></table></div>')
    files["index.html"] = document("index", "操作手册", renderer.render(intro) + "\n" + "\n".join(sections),
                                   "RTE 的安装、轨道编辑、工程施工、列车驾驶、路网调度与配置说明。", "")
    for position, (title, page) in enumerate(order):
        previous = order[position - 1] if position else ("手册首页", "index")
        following = order[position + 1] if position + 1 < len(order) else None
        pager = f'<div class="pager"><a href="{previous[1]}.html">← {previous[0]}</a>' \
                + (f'<a href="{following[1]}.html">{following[0]} →</a>' if following else "<span></span>") + "</div>"
        files[page + ".html"] = document(page, title, Renderer(anchors, page).render(content[title]), leads[title], pager)
    return files


def main():
    files = build()
    existing = {path.name for path in OUTPUT.glob("*.html")}
    if "--check" in sys.argv:
        stale = [name for name, body in files.items()
                 if name not in existing or (OUTPUT / name).read_text(encoding="utf-8") != body]
        stale += sorted(existing - set(files))
        if stale:
            raise SystemExit("docs/manual is out of date, run tools/build_manual.py: " + ", ".join(stale))
        return
    OUTPUT.mkdir(parents=True, exist_ok=True)
    for name in existing - set(files):
        (OUTPUT / name).unlink()
    for name, body in files.items():
        (OUTPUT / name).write_text(body, encoding="utf-8", newline="\n")
    print(f"{len(files)} pages")


if __name__ == "__main__":
    main()
