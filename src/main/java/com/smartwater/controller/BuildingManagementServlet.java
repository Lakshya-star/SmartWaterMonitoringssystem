package com.smartwater.controller;

import java.io.IOException;
import java.util.List;

import com.smartwater.dao.BuildingDAO;
import com.smartwater.model.Building;
import com.smartwater.model.User;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@WebServlet("/buildings")
public class BuildingManagementServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final BuildingDAO buildingDAO = new BuildingDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        User user = session == null ? null : (User) session.getAttribute("loggedInUser");
        if (user == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }
        if (!"ADMIN".equalsIgnoreCase(user.getRole())) {
            response.sendRedirect(request.getContextPath() + "/dashboard");
            return;
        }

        List<Building> buildings = buildingDAO.findAll();
        request.setAttribute("buildings", buildings);
        request.getRequestDispatcher("/WEB-INF/views/buildings.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        User user = session == null ? null : (User) session.getAttribute("loggedInUser");
        if (user == null || !"ADMIN".equalsIgnoreCase(user.getRole())) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }

        String name      = request.getParameter("name");
        String type      = request.getParameter("type");
        String location  = request.getParameter("location");
        String thresholdParam = request.getParameter("thresholdLiters");

        // FIX #5: Validate all fields before parsing — prevents HTTP 500 on bad input.
        if (name == null || name.isBlank()
                || type == null || type.isBlank()
                || location == null || location.isBlank()
                || thresholdParam == null || thresholdParam.isBlank()) {
            request.setAttribute("error", "All fields are required.");
            doGet(request, response);
            return;
        }

        double threshold;
        try {
            threshold = Double.parseDouble(thresholdParam);
            if (threshold <= 0) {
                throw new NumberFormatException("Must be positive");
            }
        } catch (NumberFormatException e) {
            request.setAttribute("error", "Threshold must be a valid positive number.");
            doGet(request, response);
            return;
        }

        Building building = new Building(0, name, type, location, threshold);
        boolean saved = buildingDAO.addBuilding(building);
        if (!saved) {
            request.setAttribute("error", "Building already exists for this location.");
        } else {
            request.setAttribute("success", "Building added successfully.");
        }
        doGet(request, response);
    }
}