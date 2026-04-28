package com.smartwater.controller;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

import com.smartwater.dao.WaterUsageDAO;
import com.smartwater.model.User;
import com.smartwater.model.WaterUsage;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@WebServlet("/usage-entry")
public class UsageEntryServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final WaterUsageDAO waterUsageDAO = new WaterUsageDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        // FIX #1: Auth check was missing entirely from doGet — unauthenticated users
        // could open the usage entry page directly without logging in.
        HttpSession session = request.getSession(false);
        User user = session == null ? null : (User) session.getAttribute("loggedInUser");
        if (user == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }
        request.getRequestDispatcher("/WEB-INF/views/usage-entry.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        User user = session == null ? null : (User) session.getAttribute("loggedInUser");
        if (user == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }

        String litersParam = request.getParameter("litersUsed");
        String dateValue   = request.getParameter("usageDate");

        // FIX #5: Validate and parse liters safely — bad input no longer causes HTTP 500.
        if (litersParam == null || litersParam.isBlank()) {
            request.setAttribute("error", "Liters used is required.");
            request.getRequestDispatcher("/WEB-INF/views/usage-entry.jsp").forward(request, response);
            return;
        }

        double liters;
        try {
            liters = Double.parseDouble(litersParam);
            if (liters <= 0) {
                throw new NumberFormatException("Must be positive");
            }
        } catch (NumberFormatException e) {
            request.setAttribute("error", "Please enter a valid positive number for liters used.");
            request.getRequestDispatcher("/WEB-INF/views/usage-entry.jsp").forward(request, response);
            return;
        }

        LocalDate usageDate;
        try {
            usageDate = (dateValue == null || dateValue.isBlank())
                ? LocalDate.now()
                : LocalDate.parse(dateValue);
        } catch (DateTimeParseException e) {
            request.setAttribute("error", "Invalid date format. Please use YYYY-MM-DD.");
            request.getRequestDispatcher("/WEB-INF/views/usage-entry.jsp").forward(request, response);
            return;
        }

        WaterUsage usage = waterUsageDAO.buildUsage(user.getBuildingId(), user.getId(), liters, usageDate);
        if (waterUsageDAO.addUsage(usage)) {
            response.sendRedirect(request.getContextPath() + "/dashboard");
            return;
        }

        request.setAttribute("error", "Unable to save usage. Please retry.");
        request.getRequestDispatcher("/WEB-INF/views/usage-entry.jsp").forward(request, response);
    }
}