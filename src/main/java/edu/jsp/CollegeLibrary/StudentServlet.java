package edu.jsp.CollegeLibrary;

import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@WebServlet("/StudentServlet")
public class StudentServlet extends HttpServlet {

    protected void doGet(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        
        HttpSession session = request.getSession(false);
        if (session == null || !"student".equals(session.getAttribute("role"))) {
            response.sendRedirect("index.html");
            return;
        }

        String rollNo = (String) session.getAttribute("userid");
        String action = request.getParameter("action");

        response.setContentType("text/html;charset=UTF-8");
        PrintWriter out = response.getWriter();

        out.println("<!DOCTYPE html><html><head><meta charset='UTF-8'><link rel='stylesheet' href='style.css'></head><body>");
        out.println("<div class='container'><a href='student.html' class='btn-back'>← Back to Dashboard</a><br><br>");

        try (Connection con = DBConnection.getConnection()) {

            // 1. Search Books
            if ("search".equals(action)) {
                String key = request.getParameter("keyword");
                if (key == null) key = "";

                out.println("<h2>Search Results</h2><table><tr><th>Book ID</th><th>Title</th><th>Author</th><th>Department</th><th>Status</th></tr>");
                PreparedStatement ps = con.prepareStatement(
                    "SELECT * FROM books WHERE title LIKE ? OR author LIKE ? OR department LIKE ?");
                ps.setString(1, "%" + key + "%");
                ps.setString(2, "%" + key + "%");
                ps.setString(3, "%" + key + "%");

                ResultSet rs = ps.executeQuery();
                while (rs.next()) {
                    int copies = rs.getInt("available_copies");
                    String status = (copies > 0) ? "<span style='color:green;'>Available (" + copies + ")</span>" : "<span style='color:red;'>Out of Stock</span>";
                    
                    out.println("<tr><td>" + rs.getInt("book_id") + "</td><td>" + rs.getString("title") + "</td><td>" +
                                rs.getString("author") + "</td><td>" + rs.getString("department") + "</td><td>" + status + "</td></tr>");
                }
                out.println("</table>");
            }

            // 2. My Issued Books & History
            else if ("myBooks".equals(action)) {
                out.println("<h2>My Borrowed Books & History</h2><table><tr><th>Book Title</th><th>Issue Date</th><th>Due Date</th><th>Status</th><th>Fine</th></tr>");
                String sql = "SELECT b.title, t.issue_date, t.due_date, t.status, t.fine FROM transactions t " +
                             "JOIN books b ON t.book_id=b.book_id WHERE t.roll_no=? ORDER BY t.txn_id DESC";
                PreparedStatement ps = con.prepareStatement(sql);
                ps.setString(1, rollNo);
                ResultSet rs = ps.executeQuery();

                Date today = new Date(System.currentTimeMillis());
                while (rs.next()) {
                    String status = rs.getString("status");
                    Date dueDate = rs.getDate("due_date");
                    int fine = rs.getInt("fine");

                    if ("Issued".equals(status) && today.after(dueDate)) {
                        long diff = today.getTime() - dueDate.getTime();
                        fine = (int) (diff / (1000 * 60 * 60 * 24)) * 5;
                    }

                    out.println("<tr><td>" + rs.getString("title") + "</td><td>" + rs.getDate("issue_date") + "</td><td>" +
                                dueDate + "</td><td>" + status + "</td><td>₹" + fine + "</td></tr>");
                }
                out.println("</table>");
            }

            // 3. My Profile
            else if ("profile".equals(action)) {
                PreparedStatement ps = con.prepareStatement("SELECT * FROM students WHERE roll_no=?");
                ps.setString(1, rollNo);
                ResultSet rs = ps.executeQuery();
                if (rs.next()) {
                    out.println("<div class='profile-card'><h2>My Student Profile</h2>" +
                                "<p><b>Roll Number:</b> " + rs.getString("roll_no") + "</p>" +
                                "<p><b>Name:</b> " + rs.getString("name") + "</p>" +
                                "<p><b>Department:</b> " + rs.getString("department") + "</p>" +
                                "<p><b>Year / Sem:</b> " + rs.getString("year_sem") + "</p>" +
                                "<p><b>Email:</b> " + rs.getString("email") + "</p>" +
                                "<p><b>Phone:</b> " + rs.getString("phone") + "</p></div>");
                }
            }

        } catch (Exception e) {
            out.println("Error: " + e.getMessage());
        }
        out.println("</div></body></html>");
    }
}
