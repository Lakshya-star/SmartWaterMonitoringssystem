package com.smartwater.controller;

import java.io.IOException;
import java.util.List;

import com.smartwater.dao.BuildingDAO;
import com.smartwater.dao.UserDAO;
import com.smartwater.model.Building;
import com.smartwater.model.User;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet("/register")
public class RegisterServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final UserDAO userDAO = new UserDAO();
    private final BuildingDAO buildingDAO = new BuildingDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        List<Building> buildings = buildingDAO.findAll();
        request.setAttribute("buildings", buildings);
        request.getRequestDispatcher("/WEB-INF/views/register.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        String name  = request.getParameter("name");
        String email = request.getParameter("email");
        String password = request.getParameter("password");
        String buildingIdParam = request.getParameter("buildingId");

        // FIX #5: Validate required fields and numeric input before parsing.
        if (name == null || name.isBlank()
                || email == null || email.isBlank()
                || password == null || password.isBlank()
                || buildingIdParam == null || buildingIdParam.isBlank()) {
            request.setAttribute("error", "All fields are required.");
            doGet(request, response);
            return;
        }

        int buildingId;
        try {
            buildingId = Integer.parseInt(buildingIdParam);
        } catch (NumberFormatException e) {
            request.setAttribute("error", "Invalid building selection.");
            doGet(request, response);
            return;
        }

        // FIX #4: Role is always set to USER server-side.
        // Never trust a role value from the form — a malicious user could POST role=ADMIN.
        String role = "USER";

        User user = new User(0, name, email, password, role, buildingId);
        if (userDAO.register(user)) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }

        request.setAttribute("error", "Registration failed. Email already in use.");
        doGet(request, response);
    }
}