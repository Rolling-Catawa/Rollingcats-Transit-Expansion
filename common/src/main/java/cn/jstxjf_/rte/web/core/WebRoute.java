package cn.jstxjf_.rte.web.core;

public record WebRoute(Kind kind, String dimension, String resource) {

    public enum Kind {STATIC, INFO, DATA, STREAM, TILE, REDIRECT, SESSION, LOGIN, LOGOUT, DISPATCH, AUDIT, DISPATCH_STATE, SEARCH, HISTORY, PLAYERS, SWITCHES, NOT_FOUND}

    static WebRoute staticFile(String resource) {
        return new WebRoute(Kind.STATIC, "", resource);
    }

    static WebRoute notFound() {
        return new WebRoute(Kind.NOT_FOUND, "", "");
    }
}
