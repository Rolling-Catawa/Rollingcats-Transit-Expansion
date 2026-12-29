import json
import re
import subprocess
import sys
from html.parser import HTMLParser
from html import escape
from urllib.parse import unquote, urljoin, urlsplit

from build_manual import REPOSITORY, ROOT, SITE, slug

DOCS = ROOT / "docs"
GROUPS = {"manual": "操作手册", "wiki": "物品与方块", "js": "脚本 API", "preview": "开发预览"}
SEARCH = DOCS / "assets" / "search.json"
SITEMAP = DOCS / "sitemap.xml"
GUIDES = ("README.md", "MANUAL.md", "FEATURES.md")


def compact(parts):
    return " ".join(" ".join(parts).split())


class Page(HTMLParser):
    def __init__(self, path):
        super().__init__()
        self.home = path.parent == DOCS
        self.headings = ("h1", "h2") if self.home else ("h1", "h2", "h3")
        self.section_id = ""
        self.canonical = ""
        self.name = path.relative_to(DOCS).as_posix()
        self.group = GROUPS.get(path.parent.name, "项目主页")
        self.ids = set()
        self.links = []
        self.entries = []
        self.body = []
        self.heading = []
        self.in_title = False
        self.active = False
        self.section = self.anchor = self.title = ""
        self.errors = []
        self.feed(path.read_text(encoding="utf-8"))
        self.close()
        self.emit()
        if not self.title or "content" not in self.ids:
            self.errors.append(f"{self.name}: missing title or main content")
        if self.canonical != (SITE if self.home else SITE + self.name):
            self.errors.append(f"{self.name}: incorrect canonical link")

    def emit(self):
        if not self.title:
            return
        href = self.name + ("#" + self.anchor if self.anchor else "")
        text = compact(self.body)
        if self.home:
            self.entries.append([href, self.group, self.section or self.title, "", text])
        elif not self.section or text:
            self.entries.append([href, self.group, self.title, self.section, text])
        self.body.clear()

    def handle_starttag(self, tag, attrs):
        props = dict(attrs)
        if tag == "html" and props.get("data-edition"):
            self.group = props["data-edition"]
        key = props.get("id", "")
        if key:
            if key in self.ids:
                self.errors.append(f"{self.name}: duplicate id {key}")
            self.ids.add(key)
        for field in ("href", "src"):
            url = props.get(field)
            if url:
                self.links.append(url)
        if tag == "link" and props.get("rel") == "canonical":
            self.canonical = props.get("href")
        if tag == "img" and "alt" not in props:
            self.errors.append(f"{self.name}: missing image description")
        if tag == "main":
            self.active = True
        if not self.active:
            return
        if tag == "footer" or "pager" in props.get("class", "").split():
            self.active = False
        elif self.home and tag == "section":
            self.section_id = key
        elif tag in self.headings:
            self.emit()
            self.anchor = key or self.section_id
            self.in_title = True
            self.heading.clear()
        elif tag == "tr" and key.startswith("config-"):
            self.emit()
            self.anchor = key
            self.section = key.removeprefix("config-")
        elif tag == "img" and props.get("alt"):
            self.body.append(props["alt"])

    def handle_endtag(self, tag):
        if tag == "main":
            self.active = False
        if self.active and tag in self.headings:
            self.in_title = False
            text = compact(self.heading)
            if tag == "h1":
                self.title = text
                self.section = ""
            else:
                self.section = text
                if not self.anchor:
                    self.errors.append(f"{self.name}: missing link target: {text}")

    def handle_data(self, text):
        if not self.active:
            return
        if self.in_title:
            self.heading.append(text)
        elif self.title:
            self.body.append(text)


def check_guides(errors):
    anchors = {}
    for file in GUIDES:
        text = (ROOT / file).read_text(encoding="utf-8")
        for ref in re.findall(r'\[[^\]]*\]\(([^)\s]+)\)|<img src="([^"]+)"', text):
            url = urlsplit(ref[0] or ref[1])
            if url.scheme or url.netloc:
                continue
            target = (ROOT / unquote(url.path or file)).resolve()
            if not target.is_relative_to(ROOT) or not target.is_file():
                errors.append(f"{file}: missing {target.name}")
            elif url.fragment and target.suffix == ".md":
                if target not in anchors:
                    titles = re.findall(r"^#+ (.+)$", target.read_text(encoding="utf-8"), re.M)
                    anchors[target] = {slug(title) for title in titles}
                if unquote(url.fragment) not in anchors[target]:
                    errors.append(f"{file}: missing {url.geturl()}")


def validate(pages):
    errors = []
    check_guides(errors)
    for page in pages.values():
        errors.extend(page.errors)
        for ref in page.links:
            url = urljoin(SITE + page.name, ref)
            if not url.startswith(SITE):
                if urlsplit(url).netloc == urlsplit(SITE).netloc or not url.startswith(("https:", "http:", "mailto:")):
                    errors.append(f"{page.name}: unexpected URL {ref}")
                continue
            target = urlsplit(url[len(SITE):])
            name = unquote(target.path)
            if not name or name.endswith("/"):
                name += "index.html"
            dest = (DOCS / name).resolve()
            if not dest.is_relative_to(DOCS) or not dest.is_file():
                errors.append(f"{page.name}: missing {ref}")
            elif target.fragment and name in pages and unquote(target.fragment) not in pages[name].ids:
                errors.append(f"{page.name}: missing anchor {ref}")
    settings = dict(re.findall(r"^(mod_version|minecraft_versions)=(.+)$", (ROOT / "gradle.properties").read_text(encoding="utf-8"), re.M))
    version = settings["mod_version"].removesuffix("-mr")
    for file in (*GUIDES, "docs/index.html", "docs/assets/site.js", "docs/js/index.html"):
        if version not in (ROOT / file).read_text(encoding="utf-8"):
            errors.append(f"{file}: missing release {version}")
    prefix = f"{REPOSITORY}/releases/download/v{version}/"
    expected = {f"rte-{loader}-{version}+{mc}.jar" for mc in settings["minecraft_versions"].split(",")
                for loader in ("fabric", "neoforge" if mc == "1.21.1" else "forge")}
    actual = [unquote(url[len(prefix):]) for url in pages["index.html"].links if url.startswith(prefix)]
    if sorted(actual) != sorted(expected | {"CHECKSUMS.txt"}):
        errors.append(f"Release links do not match {version}: {actual}")
    if errors:
        raise SystemExit("\n".join(errors))


def output(target, content, check):
    if check:
        if not target.is_file() or target.read_text(encoding="utf-8") != content:
            raise SystemExit(f"Stale {target.name}: run python tools/build_site.py")
    else:
        target.write_text(content, encoding="utf-8", newline="\n")


def main():
    check = "--check" in sys.argv
    subprocess.run([sys.executable, str(ROOT / "tools" / "build_manual.py"), *(["--check"] if check else [])], check=True)
    files = sorted(p for group in GROUPS for p in (DOCS / group).glob("*.html"))
    pages = {page.name: page for page in map(Page, [DOCS / "index.html", *files])}
    validate(pages)
    entries = [row for page in pages.values() for row in page.entries]
    content = ",\n".join(json.dumps(row, ensure_ascii=False, separators=(",", ":")) for row in entries)
    output(SEARCH, "[\n" + content + "\n]\n", check)
    urls = "\n".join(f"  <url><loc>{escape(page.canonical)}</loc></url>" for page in pages.values())
    output(SITEMAP, '<?xml version="1.0" encoding="UTF-8"?>\n'
                    '<urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">\n'
                    f'{urls}\n</urlset>\n', check)
    total = sum(len(page.links) for page in pages.values())
    print(f"{len(pages)} pages, {len(entries)} search entries, {total} page links checked")


if __name__ == "__main__":
    main()
