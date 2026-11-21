import cn.jstxjf_.rte.web.core.StaticFiles;

public class StaticFilesTest {

    public static void main(String[] args) {
        check(StaticFiles.resolve("app.js").orElse("").equals("assets/rte/web/app.js"), "plain file resolves");
        check(StaticFiles.resolve("map/camera.mjs").orElse("").equals("assets/rte/web/map/camera.mjs"), "nested file resolves");
        check(StaticFiles.resolve("../RTE.class").isEmpty(), "parent segment rejected");
        check(StaticFiles.resolve("a/../../x").isEmpty(), "inner parent segment rejected");
        check(StaticFiles.resolve("%2e%2e/x").isEmpty(), "encoded parent segment rejected");
        check(StaticFiles.resolve("%252e%252e/x").isEmpty(), "double encoded parent segment rejected");
        check(StaticFiles.resolve("/etc/passwd").isEmpty(), "absolute path rejected");
        check(StaticFiles.resolve("a\\b").isEmpty(), "backslash rejected");
        check(StaticFiles.resolve("a//b").isEmpty(), "empty segment rejected");
        check(StaticFiles.resolve("").isEmpty(), "empty path rejected");
        check(StaticFiles.resolve(null).isEmpty(), "null path rejected");
        check(StaticFiles.contentType("x.mjs").equals("text/javascript; charset=utf-8"), "mjs type");
        check(StaticFiles.contentType("x.js").equals("text/javascript; charset=utf-8"), "js type");
        check(StaticFiles.contentType("index.html").equals("text/html; charset=utf-8"), "html type");
        check(StaticFiles.contentType("a.css").equals("text/css; charset=utf-8"), "css type");
        check(StaticFiles.contentType("i18n/zh_cn.json").equals("application/json; charset=utf-8"), "json type");
        check(StaticFiles.contentType("a.png").equals("image/png"), "png type");
        check(StaticFiles.contentType("a.svg").equals("image/svg+xml"), "svg type");
        check(StaticFiles.contentType("a.bin").equals("application/octet-stream"), "fallback type");
        System.out.println("StaticFilesTest passed");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
