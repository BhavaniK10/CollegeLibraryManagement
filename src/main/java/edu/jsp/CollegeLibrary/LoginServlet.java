package edu.jsp.CollegeLibrary;

import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@WebServlet("/LoginServlet")
public class LoginServlet extends HttpServlet {
    
    protected void doPost(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        
        String role = request.getParameter("role");
        String email = request.getParameter("email");
        String password = request.getParameter("password");
        
        response.setContentType("text/html;charset=UTF-8");
        PrintWriter out = response.getWriter();

        try (Connection con = DBConnection.getConnection()) {
            String query = "";
            if ("admin".equals(role)) {
                query = "SELECT staff_id, name FROM admin WHERE email=? AND password=?";
            } else {
                query = "SELECT roll_no, name FROM students WHERE email=? AND password=?";
            }

            PreparedStatement ps = con.prepareStatement(query);
            ps.setString(1, email);
            ps.setString(2, password);
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                HttpSession session = request.getSession();
                session.setAttribute("role", role);
                session.setAttribute("name", rs.getString("name"));

                if ("admin".equals(role)) {
                    session.setAttribute("userid", rs.getString("staff_id"));
                    response.sendRedirect("admin.html");
                } else {
                    session.setAttribute("userid", rs.getString("roll_no"));
                    response.sendRedirect("student.html");
                }
            } else {
                out.println("<script>alert('Invalid Email or Password!'); window.location='index.html';</script>");
            }
        } catch (Exception e) {
            e.printStackTrace();
            out.println("Database Error: " + e.getMessage());
        }
    }

    protected void doGet(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        response.sendRedirect("index.html");
    }
}
