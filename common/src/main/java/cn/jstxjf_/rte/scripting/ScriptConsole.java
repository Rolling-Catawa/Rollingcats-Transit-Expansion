package cn.jstxjf_.rte.scripting;

public final class ScriptConsole {

    public static final String SOURCE = "var console = typeof console === 'object' && console ? console : (function (write) {"
        + " var level = function (prefix) { return function () {"
        + "   var parts = prefix ? [prefix] : [];"
        + "   for (var i = 0; i < arguments.length; i++) { parts.push(String(arguments[i])); }"
        + "   write(parts.join(' ')); }; };"
        + " return {log: level(''), info: level(''), debug: level('[debug]'), warn: level('[warn]'), error: level('[error]'), trace: level('[trace]')};"
        + " })(print);";

    private ScriptConsole() {
    }
}
