package com.smartwater.controller;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

import com.smartwater.dao.WaterUsageDAO;
import com.smartwater.model.User;
import com.smartwater.model.WaterUsage;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@WebServlet("/usage-history")
public class UsageHistoryServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final WaterUsageDAO waterUsageDAO = new WaterUsageDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        User user = session == null ? null : (User) session.getAttribute("loggedInUser");
        if (user == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }

        LocalDate today = LocalDate.now();
        String fromParam = request.getParameter("from");
        String toParam = request.getParameter("to");

        LocalDate from;
        LocalDate to;
        try {
            from = (fromParam == null || fromParam.isBlank()) ? today.minusDays(14) : LocalDate.parse(fromParam);
            to = (toParam == null || toParam.isBlank()) ? today : LocalDate.parse(toParam);
        } catch (DateTimeParseException e) {
            request.setAttribute("error", "Invalid date format. Please use YYYY-MM-DD.");
            request.setAttribute("from", today.minusDays(14).toString());
            request.setAttribute("to", today.toString());
            request.setAttribute("rows", java.util.List.of());
            request.setAttribute("total", 0.0d);
            request.getRequestDispatcher("/WEB-INF/views/usage-history.jsp").forward(request, response);
            return;
        }

        if (from.isAfter(to)) {
            LocalDate temp = from;
            from = to;
            to = temp;
        }

        List<WaterUsage> rows = waterUsageDAO.getByDateRange(user.getBuildingId(), from, to);
        double total = waterUsageDAO.getDateRangeTotal(user.getBuildingId(), from, to);

        request.setAttribute("from", from.toString());
        request.setAttribute("to", to.toString());
        request.setAttribute("rows", rows);
        request.setAttribute("total", total);
        request.getRequestDispatcher("/WEB-INF/views/usage-history.jsp").forward(request, response);
    }
}
