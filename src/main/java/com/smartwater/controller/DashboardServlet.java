package com.smartwater.controller;

import java.io.IOException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import com.smartwater.dao.BuildingDAO;
import com.smartwater.dao.WaterUsageDAO;
import com.smartwater.model.Building;
import com.smartwater.model.MonthlyUsageSummary;
import com.smartwater.model.User;
import com.smartwater.model.WaterUsage;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@WebServlet("/dashboard")
public class DashboardServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final WaterUsageDAO waterUsageDAO = new WaterUsageDAO();
    private final BuildingDAO buildingDAO = new BuildingDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        User user = session == null ? null : (User) session.getAttribute("loggedInUser");
        if (user == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }

        Building building = buildingDAO.findById(user.getBuildingId());
        YearMonth current = YearMonth.now();
        YearMonth previous = current.minusMonths(1);

        double currentTotal = waterUsageDAO.getMonthTotal(user.getBuildingId(), current);
        double previousTotal = waterUsageDAO.getMonthTotal(user.getBuildingId(), previous);
        double weekTotal = waterUsageDAO.getDateRangeTotal(user.getBuildingId(), LocalDate.now().minusDays(6), LocalDate.now());
        List<MonthlyUsageSummary> trend = waterUsageDAO.getLastSixMonths(user.getBuildingId());
        List<WaterUsage> topUsage = waterUsageDAO.getTopUsageEntries(user.getBuildingId(), 5);

        boolean overUsage = building != null && currentTotal > building.getThresholdLiters();
        double avgDaily = currentTotal / Math.max(1, LocalDate.now().getDayOfMonth());
        double changePct = previousTotal == 0 ? 100 : ((currentTotal - previousTotal) / previousTotal) * 100;
        request.setAttribute("building", building);
        request.setAttribute("currentTotal", currentTotal);
        request.setAttribute("previousTotal", previousTotal);
        request.setAttribute("weekTotal", weekTotal);
        request.setAttribute("avgDaily", avgDaily);
        request.setAttribute("changePct", changePct);
        request.setAttribute("overUsage", overUsage);
        request.setAttribute("trend", trend);
        request.setAttribute("topUsage", topUsage);
        request.setAttribute("tip", WaterUsageDAO.suggestTip(currentTotal, building == null ? 0 : building.getThresholdLiters()));

        request.getRequestDispatcher("/WEB-INF/views/dashboard.jsp").forward(request, response);
    }
}
