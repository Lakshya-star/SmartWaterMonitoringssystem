package com.smartwater.controller;

import java.io.IOException;

import com.smartwater.dao.BuildingDAO;
import com.smartwater.model.Building;
import com.smartwater.model.User;
import com.smartwater.util.JsonUtils;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * REST API for buildings.
 *
 * GET  /api/buildings          → returns all buildings as JSON array
 * POST /api/buildings          → adds a new building (ADMIN only)
 *
 * Example GET response:
 * [
 *   {"id":1,"name":"Hostel Block A","type":"Hostel","location":"North Campus","thresholdLiters":25000.0},
 *   ...
 * ]
 *
 * Example POST body (form params or JSON-like params):
 *   name=LibraryBlock&type=Academic&location=West Campus&thresholdLiters=12000
 *
 * Example POST response:
 *   {"success":true,"message":"Building added successfully."}
 */
@WebServlet("/api/buildings")
public class ApiBuildingServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final BuildingDAO buildingDAO = new BuildingDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        writeJson(response, HttpServletResponse.SC_OK,
            JsonUtils.buildingsToJson(buildingDAO.findAll()));
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        // Only ADMIN users may add buildings
        HttpSession session = request.getSession(false);
        User user = session == null ? null : (User) session.getAttribute("loggedInUser");
        if (user == null || !"ADMIN".equalsIgnoreCase(user.getRole())) {
            writeJson(response, HttpServletResponse.SC_FORBIDDEN,
                JsonUtils.error("Access denied. Admin role required."));
            return;
        }

        String name           = request.getParameter("name");
        String type           = request.getParameter("type");
        String location       = request.getParameter("location");
        String thresholdParam = request.getParameter("thresholdLiters");

        if (isBlank(name) || isBlank(type) || isBlank(location) || isBlank(thresholdParam)) {
            writeJson(response, HttpServletResponse.SC_BAD_REQUEST,
                JsonUtils.error("All fields are required: name, type, location, thresholdLiters."));
            return;
        }

        double threshold;
        try {
            threshold = Double.parseDouble(thresholdParam);
            if (threshold <= 0) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            writeJson(response, HttpServletResponse.SC_BAD_REQUEST,
                JsonUtils.error("thresholdLiters must be a positive number."));
            return;
        }

        Building building = new Building(0, name, type, location, threshold);
        if (buildingDAO.addBuilding(building)) {
            writeJson(response, HttpServletResponse.SC_CREATED,
                JsonUtils.success("Building added successfully."));
        } else {
            writeJson(response, HttpServletResponse.SC_CONFLICT,
                JsonUtils.error("Building already exists for this name and location."));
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