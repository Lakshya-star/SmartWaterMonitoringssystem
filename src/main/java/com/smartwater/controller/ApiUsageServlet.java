package com.smartwater.controller;

import java.io.IOException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.List;

import com.smartwater.dao.BuildingDAO;
import com.smartwater.dao.WaterUsageDAO;
import com.smartwater.model.Building;
import com.smartwater.model.MonthlyUsageSummary;
import com.smartwater.model.User;
import com.smartwater.model.WaterUsage;
import com.smartwater.util.JsonUtils;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * REST API for water usage data.
 *
 * ─── GET /api/usage ───────────────────────────────────────────────────────────
 *   Returns usage entries for the logged-in user's building.
 *   Optional query params: from=YYYY-MM-DD, to=YYYY-MM-DD
 *   Example: GET /api/usage?from=2026-03-01&to=2026-03-31
 *   Response (200):
 *   {
 *     "buildingId": 1,
 *     "from": "2026-03-01",
 *     "to": "2026-03-31",
 *     "total": 2750.0,
 *     "entries": [
 *       {"id":1,"buildingId":1,"userId":2,"usageDate":"2026-03-28","litersUsed":840.0},
 *       ...
 *     ]
 *   }
 *
 * ─── POST /api/usage ──────────────────────────────────────────────────────────
 *   Adds a new water usage entry for the logged-in user.
 *   Params: litersUsed (required), usageDate (optional, defaults to today)
 *   Response (201): {"success":true,"message":"Usage recorded successfully."}
 *
 * ─── GET /api/usage/report ────────────────────────────────────────────────────
 *   Monthly usage report with bill calculation.
 *   Optional query param: month=YYYY-MM (defaults to current month)
 *   Example: GET /api/usage/report?month=2026-03
 *   Response (200):
 *   {
 *     "month": "2026-03",
 *     "buildingId": 1,
 *     "totalLiters": 12500.0,
 *     "estimatedBill": 112.50,
 *     "entries": [ ... ]
 *   }
 *
 * ─── GET /api/usage/history ───────────────────────────────────────────────────
 *   Last 6 months trend + top usage entries for dashboard charts.
 *   Response (200):
 *   {
 *     "buildingId": 1,
 *     "currentMonthTotal": 2750.0,
 *     "weekTotal": 1200.0,
 *     "trend": [
 *       {"monthLabel":"Oct 2025","totalLiters":8400.0},
 *       ...
 *     ],
 *     "topEntries": [ ... ]
 *   }
 */
@WebServlet("/api/usage/*")
public class ApiUsageServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final WaterUsageDAO waterUsageDAO = new WaterUsageDAO();
    private final BuildingDAO buildingDAO     = new BuildingDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        User user = getLoggedInUser(request);
        if (user == null) {
            writeJson(response, HttpServletResponse.SC_UNAUTHORIZED,
                JsonUtils.error("Not logged in. Please authenticate first via POST /api/users/login."));
            return;
        }

        String pathInfo = request.getPathInfo(); // null, "/report", or "/history"

        if ("/report".equals(pathInfo)) {
            handleReport(request, response, user);
        } else if ("/history".equals(pathInfo)) {
            handleHistory(request, response, user);
        } else {
            handleUsageList(request, response, user);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        User user = getLoggedInUser(request);
        if (user == null) {
            writeJson(response, HttpServletResponse.SC_UNAUTHORIZED,
                JsonUtils.error("Not logged in. Please authenticate first via POST /api/users/login."));
            return;
        }

        handleAddUsage(request, response, user);
    }

    // ─── GET /api/usage ───────────────────────────────────────────────────────

    private void handleUsageList(HttpServletRequest request, HttpServletResponse response, User user)
            throws IOException {

        LocalDate today = LocalDate.now();
        LocalDate from  = parseDate(request.getParameter("from"), today.minusDays(14));
        LocalDate to    = parseDate(request.getParameter("to"),   today);

        if (from.isAfter(to)) {
            LocalDate temp = from; from = to; to = temp;
        }

        List<WaterUsage> entries = waterUsageDAO.getByDateRange(user.getBuildingId(), from, to);
        double total = waterUsageDAO.getDateRangeTotal(user.getBuildingId(), from, to);

        String json = "{"
            + "\"buildingId\":" + user.getBuildingId() + ","
            + "\"from\":\"" + from + "\","
            + "\"to\":\"" + to + "\","
            + "\"total\":" + total + ","
            + "\"entries\":" + JsonUtils.usagesToJson(entries)
            + "}";

        writeJson(response, HttpServletResponse.SC_OK, json);
    }

    // ─── POST /api/usage ──────────────────────────────────────────────────────

    private void handleAddUsage(HttpServletRequest request, HttpServletResponse response, User user)
            throws IOException {

        String litersParam = request.getParameter("litersUsed");
        String dateParam   = request.getParameter("usageDate");

        if (isBlank(litersParam)) {
            writeJson(response, HttpServletResponse.SC_BAD_REQUEST,
                JsonUtils.error("litersUsed is required."));
            return;
        }

        double liters;
        try {
            liters = Double.parseDouble(litersParam);
            if (liters <= 0) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            writeJson(response, HttpServletResponse.SC_BAD_REQUEST,
                JsonUtils.error("litersUsed must be a positive number."));
            return;
        }

        LocalDate usageDate = parseDate(dateParam, LocalDate.now());

        WaterUsage usage = waterUsageDAO.buildUsage(user.getBuildingId(), user.getId(), liters, usageDate);
        waterUsageDAO.addUsage(usage);
        writeJson(response, HttpServletResponse.SC_CREATED,
            JsonUtils.success("Usage recorded successfully."));
    }

    // ─── GET /api/usage/report ────────────────────────────────────────────────

    private void handleReport(HttpServletRequest request, HttpServletResponse response, User user)
            throws IOException {

        String monthParam = request.getParameter("month");
        YearMonth month;
        try {
            month = isBlank(monthParam) ? YearMonth.now() : YearMonth.parse(monthParam);
        } catch (DateTimeParseException e) {
            writeJson(response, HttpServletResponse.SC_BAD_REQUEST,
                JsonUtils.error("Invalid month format. Use YYYY-MM, e.g. 2026-03."));
            return;
        }

        List<WaterUsage> entries = waterUsageDAO.getByMonth(user.getBuildingId(), month);
        double total = entries.stream().mapToDouble(WaterUsage::getLitersUsed).sum();
        double bill  = WaterUsageDAO.calculateBill(total);

        String json = "{"
            + "\"month\":\"" + month + "\","
            + "\"buildingId\":" + user.getBuildingId() + ","
            + "\"totalLiters\":" + total + ","
            + "\"estimatedBill\":" + String.format(java.util.Locale.US, "%.2f", bill) + ","
            + "\"entries\":" + JsonUtils.usagesToJson(entries)
            + "}";

        writeJson(response, HttpServletResponse.SC_OK, json);
    }

    // ─── GET /api/usage/history ───────────────────────────────────────────────

    private void handleHistory(HttpServletRequest request, HttpServletResponse response, User user)
            throws IOException {

        int buildingId = user.getBuildingId();
        Building building = buildingDAO.findById(buildingId);

        YearMonth current = YearMonth.now();
        double currentMonthTotal = waterUsageDAO.getMonthTotal(buildingId, current);
        double weekTotal = waterUsageDAO.getDateRangeTotal(
            buildingId, LocalDate.now().minusDays(6), LocalDate.now());

        List<MonthlyUsageSummary> trend    = waterUsageDAO.getLastSixMonths(buildingId);
        List<WaterUsage>          topUsage = waterUsageDAO.getTopUsageEntries(buildingId, 5);

        double threshold = building == null ? 0 : building.getThresholdLiters();
        String tip       = WaterUsageDAO.suggestTip(currentMonthTotal, threshold);

        String json = "{"
            + "\"buildingId\":" + buildingId + ","
            + "\"currentMonthTotal\":" + currentMonthTotal + ","
            + "\"weekTotal\":" + weekTotal + ","
            + "\"thresholdLiters\":" + threshold + ","
            + "\"overUsage\":" + (currentMonthTotal > threshold) + ","
            + "\"tip\":" + "\"" + tip.replace("\"", "\\\"") + "\"" + ","
            + "\"trend\":" + JsonUtils.summariesToJson(trend) + ","
            + "\"topEntries\":" + JsonUtils.usagesToJson(topUsage)
            + "}";

        writeJson(response, HttpServletResponse.SC_OK, json);
    }

    // ─── Helpers ──────────────────────────────────────────────────────────────

    private static User getLoggedInUser(HttpServletRequest request) {
        var session = request.getSession(false);
        return session == null ? null : (User) session.getAttribute("loggedInUser");
    }

    private static LocalDate parseDate(String value, LocalDate fallback) {
        if (value == null || value.isBlank()) return fallback;
        try {
            return LocalDate.parse(value);
        } catch (DateTimeParseException e) {
            return fallback;
        }
    }

    private static void writeJson(HttpServletResponse response, int status, String json)
            throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(json);
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}