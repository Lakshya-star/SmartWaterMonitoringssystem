package com.smartwater.controller;

import java.io.IOException;

import com.smartwater.dao.BuildingDAO;
import com.smartwater.dao.UserDAO;
import com.smartwater.model.User;
import com.smartwater.util.JsonUtils;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * REST API for user authentication.
 *
 * POST /api/users/login
 *   Params: email, password
 *   Success response (200):
 *     {"id":1,"name":"Admin One","email":"admin@smartwater.local","role":"ADMIN","buildingId":1}
 *   Failure response (401):
 *     {"success":false,"error":"Invalid email or password."}
 *
 * POST /api/users/register
 *   Params: name, email, password, buildingId
 *   Success response (201):
 *     {"success":true,"message":"Registration successful."}
 *   Failure response (409):
 *     {"success":false,"error":"Email already in use."}
 */
@WebServlet("/api/users/*")
public class ApiUserServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final UserDAO userDAO = new UserDAO();
    private final BuildingDAO buildingDAO = new BuildingDAO();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String pathInfo = request.getPathInfo(); // e.g. "/login" or "/register"

        if ("/login".equals(pathInfo)) {
            handleLogin(request, response);
        } else if ("/register".equals(pathInfo)) {
            handleRegister(request, response);
        } else {
            writeJson(response, HttpServletResponse.SC_NOT_FOUND,
                JsonUtils.error("Unknown endpoint. Use /api/users/login or /api/users/register."));
        }
    }

    // ─── POST /api/users/login ────────────────────────────────────────────────

    private void handleLogin(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        String email    = request.getParameter("email");
        String password = request.getParameter("password");

        if (isBlank(email) || isBlank(password)) {
            writeJson(response, HttpServletResponse.SC_BAD_REQUEST,
                JsonUtils.error("email and password are required."));
            return;
        }

        User user = userDAO.login(email, password);
        if (user == null) {
            writeJson(response, HttpServletResponse.SC_UNAUTHORIZED,
                JsonUtils.error("Invalid email or password."));
            return;
        }

        // Store in session so the rest of the app (JSP servlets) also recognizes the user
        HttpSession session = request.getSession();
        session.setAttribute("loggedInUser", user);

        writeJson(response, HttpServletResponse.SC_OK, JsonUtils.toJson(user));
    }

    // ─── POST /api/users/register ─────────────────────────────────────────────

    private void handleRegister(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        String name           = request.getParameter("name");
        String email          = request.getParameter("email");
        String password       = request.getParameter("password");
        String buildingIdParam = request.getParameter("buildingId");

        if (isBlank(name) || isBlank(email) || isBlank(password) || isBlank(buildingIdParam)) {
            writeJson(response, HttpServletResponse.SC_BAD_REQUEST,
                JsonUtils.error("All fields are required: name, email, password, buildingId."));
            return;
        }

        int buildingId;
        try {
            buildingId = Integer.parseInt(buildingIdParam);
        } catch (NumberFormatException e) {
            writeJson(response, HttpServletResponse.SC_BAD_REQUEST,
                JsonUtils.error("buildingId must be a valid integer."));
            return;
        }

        if (buildingDAO.findById(buildingId) == null) {
            writeJson(response, HttpServletResponse.SC_BAD_REQUEST,
                JsonUtils.error("No building found with id " + buildingId + "."));
            return;
        }

        // Role is always USER — never allow API callers to self-assign ADMIN
        User user = new User(0, name, email, password, "USER", buildingId);
        if (userDAO.register(user)) {
            writeJson(response, HttpServletResponse.SC_CREATED,
                JsonUtils.success("Registration successful."));
        } else {
            writeJson(response, HttpServletResponse.SC_CONFLICT,
                JsonUtils.error("Email already in use."));
        }
    }

    // ─── Helper ───────────────────────────────────────────────────────────────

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