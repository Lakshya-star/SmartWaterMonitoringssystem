package com.smartwater;

import java.io.File;

import org.apache.catalina.Context;
import org.apache.catalina.startup.Tomcat;

import jakarta.servlet.Servlet;

public final class AppLauncher {
    private AppLauncher() {
    }

    public static void main(String[] args) throws Exception {
        int port = parsePort(System.getenv("PORT"), 8080);
        String webAppDir = "src/main/webapp";
        String contextPath = normalizeContextPath(System.getenv("CONTEXT_PATH"));

        Tomcat tomcat = new Tomcat();
        tomcat.setPort(port);
        tomcat.getConnector();

        File baseDir = new File(System.getProperty("java.io.tmpdir"), "smartwater-embedded-tomcat");
        if (!baseDir.exists() && !baseDir.mkdirs()) {
            throw new IllegalStateException("Unable to create embedded Tomcat base directory.");
        }
        tomcat.setBaseDir(baseDir.getAbsolutePath());

        Context context = tomcat.addWebapp(contextPath, new File(webAppDir).getAbsolutePath());
        context.setParentClassLoader(AppLauncher.class.getClassLoader());

        // ── Existing JSP-backed servlets ──────────────────────────────────────
        registerServlet(context, "loginServlet",            "/login",           "com.smartwater.controller.LoginServlet");
        registerServlet(context, "registerServlet",         "/register",        "com.smartwater.controller.RegisterServlet");
        registerServlet(context, "logoutServlet",           "/logout",          "com.smartwater.controller.LogoutServlet");
        registerServlet(context, "dashboardServlet",        "/dashboard",       "com.smartwater.controller.DashboardServlet");
        registerServlet(context, "usageEntryServlet",       "/usage-entry",     "com.smartwater.controller.UsageEntryServlet");
        registerServlet(context, "reportServlet",           "/report",          "com.smartwater.controller.ReportServlet");
        registerServlet(context, "usageHistoryServlet",     "/usage-history",   "com.smartwater.controller.UsageHistoryServlet");
        registerServlet(context, "buildingManagementServlet", "/buildings",     "com.smartwater.controller.BuildingManagementServlet");

        // ── REST API servlets (return JSON) ───────────────────────────────────
        registerServlet(context, "apiBuildingServlet",      "/api/buildings",   "com.smartwater.controller.ApiBuildingServlet");
        registerServlet(context, "apiUserServlet",          "/api/users/*",     "com.smartwater.controller.ApiUserServlet");
        registerServlet(context, "apiUsageServlet",         "/api/usage/*",     "com.smartwater.controller.ApiUsageServlet");

        tomcat.start();

        System.out.println("Smart Water app running at : http://localhost:" + port + contextPath + "/");
        System.out.println("REST API available at      : http://localhost:" + port + contextPath + "/api/");
        System.out.println();
        System.out.println("  POST " + contextPath + "/api/users/login");
        System.out.println("  POST " + contextPath + "/api/users/register");
        System.out.println("  GET  " + contextPath + "/api/buildings");
        System.out.println("  POST " + contextPath + "/api/buildings  (ADMIN only)");
        System.out.println("  GET  " + contextPath + "/api/usage");
        System.out.println("  POST " + contextPath + "/api/usage");
        System.out.println("  GET  " + contextPath + "/api/usage/report");
        System.out.println("  GET  " + contextPath + "/api/usage/history");

        tomcat.getServer().await();
    }

    private static void registerServlet(Context context, String name, String path, String className) {
        try {
            Class<?> clazz = Class.forName(className);
            Servlet servlet = (Servlet) clazz.getDeclaredConstructor().newInstance();
            Tomcat.addServlet(context, name, servlet);
            context.addServletMappingDecoded(path, name);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to register required servlet: " + className, e);
        }
    }

    private static int parsePort(String portValue, int fallback) {
        if (portValue == null || portValue.isBlank()) {
            return fallback;
        }
        try {
            return Integer.parseInt(portValue);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static String normalizeContextPath(String value) {
        if (value == null || value.isBlank() || "/".equals(value)) {
            return "";
        }
        return value.startsWith("/") ? value : "/" + value;
    }
}
