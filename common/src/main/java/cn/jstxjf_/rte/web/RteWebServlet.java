package cn.jstxjf_.rte.web;

import cn.jstxjf_.rte.RTE;
import cn.jstxjf_.rte.RTEConfig;
import cn.jstxjf_.rte.web.core.StaticFiles;
import cn.jstxjf_.rte.web.core.WebAccess;
import cn.jstxjf_.rte.web.core.WebRoute;
import cn.jstxjf_.rte.web.core.WebRouter;
//#if MC>=12101
//$$ import org.mtr.libraries.jakarta.servlet.http.HttpServlet;
//$$ import org.mtr.libraries.jakarta.servlet.http.HttpServletRequest;
//$$ import org.mtr.libraries.jakarta.servlet.http.HttpServletResponse;
//#else
import org.mtr.libraries.javax.servlet.http.HttpServlet;
import org.mtr.libraries.javax.servlet.http.HttpServletRequest;
import org.mtr.libraries.javax.servlet.http.HttpServletResponse;
//#endif

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Optional;

public final class RteWebServlet extends HttpServlet {

    private static final java.util.Set<WebRoute.Kind> PUBLIC_ROUTES = java.util.EnumSet.of(WebRoute.Kind.STATIC, WebRoute.Kind.INFO,
        WebRoute.Kind.REDIRECT, WebRoute.Kind.SESSION, WebRoute.Kind.LOGIN, WebRoute.Kind.LOGOUT, WebRoute.Kind.NOT_FOUND);

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        handle(request, response, false);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        handle(request, response, true);
    }

    private static void handle(HttpServletRequest request, HttpServletResponse response, boolean post) throws IOException {
        if (!WebAccess.isAllowed(request.getRemoteAddr(), RTEConfig.webMapPublic)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        if (!RTEConfig.webMapEnabled) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("X-Frame-Options", "SAMEORIGIN");
        try {
            final WebRoute route = WebRouter.match(request.getPathInfo());
            final boolean postRoute = route.kind() == WebRoute.Kind.LOGIN || route.kind() == WebRoute.Kind.LOGOUT || route.kind() == WebRoute.Kind.DISPATCH;
            if (post != postRoute) {
                response.setHeader("Allow", postRoute ? "POST" : "GET");
                WebEndpoints.writeJson(response, HttpServletResponse.SC_METHOD_NOT_ALLOWED, cn.jstxjf_.rte.web.core.MapJson.error("method_not_allowed"));
                return;
            }
            if (post && !"1".equals(request.getHeader("X-RTE-Request"))) {
                WebEndpoints.writeJson(response, HttpServletResponse.SC_FORBIDDEN, cn.jstxjf_.rte.web.core.MapJson.error("missing_request_header"));
                return;
            }
            final cn.jstxjf_.rte.web.core.WebAuthStore.Session session = WebEndpoints.session(request);
            if (RTEConfig.webMapRequireLogin && session == null && !PUBLIC_ROUTES.contains(route.kind())) {
                WebEndpoints.writeJson(response, HttpServletResponse.SC_UNAUTHORIZED, cn.jstxjf_.rte.web.core.MapJson.error("login_required"));
                return;
            }
            WebSnapshotService.touch();
            switch (route.kind()) {
                case STATIC -> serveStatic(route.resource(), response);
                case INFO -> WebEndpoints.info(response);
                case DATA -> WebEndpoints.data(route.dimension(), route.resource(), request, response);
                case TILE -> WebEndpoints.tile(route.dimension(), route.resource(), request, response);
                case STREAM -> WebEndpoints.stream(route.dimension(), request, response);
                case REDIRECT -> response.sendRedirect(request.getRequestURI() + "/");
                case SESSION -> WebEndpoints.sessionInfo(session, response);
                case LOGIN -> WebEndpoints.login(request, response);
                case LOGOUT -> WebEndpoints.logout(request, response);
                case DISPATCH -> WebEndpoints.dispatch(session, request, response);
                case AUDIT -> WebEndpoints.audit(session, request, response);
                case DISPATCH_STATE -> WebEndpoints.dispatchState(session, route.dimension(), response);
                case SEARCH -> WebEndpoints.search(route.dimension(), request, response);
                case HISTORY -> WebEndpoints.history(route.dimension(), request, response);
                case PLAYERS -> WebEndpoints.players(route.dimension(), response);
                case SWITCHES -> WebEndpoints.switches(route.dimension(), response);
                default -> response.sendError(HttpServletResponse.SC_NOT_FOUND);
            }
        } catch (IOException e) {
            throw e;
        } catch (Exception e) {
            RTE.LOGGER.warn("[WebMap] request failed: {}", request.getPathInfo(), e);
            if (!response.isCommitted()) {
                response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            }
        }
    }

    private static void serveStatic(String resource, HttpServletResponse response) throws IOException {
        final Optional<String> path = StaticFiles.resolve(resource);
        if (path.isEmpty()) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        try (InputStream input = RteWebServlet.class.getClassLoader().getResourceAsStream(path.get())) {
            if (input == null) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
            response.setContentType(StaticFiles.contentType(resource));
            response.setHeader("Cache-Control", "no-cache");
            try (OutputStream output = response.getOutputStream()) {
                input.transferTo(output);
            }
        }
    }
}
