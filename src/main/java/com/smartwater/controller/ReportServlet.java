package com.smartwater.controller;

import java.io.IOException;
import java.io.PrintWriter;
import java.time.YearMonth;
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

@WebServlet("/report")
public class ReportServlet extends HttpServlet {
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

        String monthParam = request.getParameter("month");
        YearMonth selectedMonth;
        try {
            selectedMonth = (monthParam == null || monthParam.isBlank())
                ? YearMonth.now()
                : YearMonth.parse(monthParam);
        } catch (DateTimeParseException e) {
            request.setAttribute("error", "Invalid month format. Please use YYYY-MM.");
            request.setAttribute("selectedMonth", YearMonth.now().toString());
            request.setAttribute("rows", java.util.List.of());
            request.setAttribute("total", 0.0d);
            request.setAttribute("bill", 0.0d);
            request.getRequestDispatcher("/WEB-INF/views/report.jsp").forward(request, response);
            return;
        }

        List<WaterUsage> monthlyUsages = waterUsageDAO.getByMonth(user.getBuildingId(), selectedMonth);
        double total = monthlyUsages.stream().mapToDouble(WaterUsage::getLitersUsed).sum();
        double bill = WaterUsageDAO.calculateBill(total);

        if ("csv".equalsIgnoreCase(request.getParameter("export"))) {
            response.setContentType("text/csv");
            response.setHeader("Content-Disposition", "attachment; filename=\"water-report-" + selectedMonth + ".csv\"");
            try (PrintWriter writer = response.getWriter()) {
                writer.println("Date,User ID,Liters Used");
                for (WaterUsage row : monthlyUsages) {
                    writer.println(row.getUsageDate() + "," + row.getUserId() + "," + String.format(java.util.Locale.US, "%.2f", row.getLitersUsed()));
                }
                writer.println();
                writer.println("Total Liters,," + String.format(java.util.Locale.US, "%.2f", total));
                writer.println("Estimated Bill,," + String.format(java.util.Locale.US, "%.2f", bill));
            }
            return;
        }

        request.setAttribute("selectedMonth", selectedMonth.toString());
        request.setAttribute("rows", monthlyUsages);
        request.setAttribute("total", total);
        request.setAttribute("bill", bill);
        request.getRequestDispatcher("/WEB-INF/views/report.jsp").forward(request, response);
    }
}
