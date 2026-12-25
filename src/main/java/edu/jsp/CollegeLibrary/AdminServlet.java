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

@WebServlet("/AdminServlet")
public class AdminServlet extends HttpServlet {

    protected void doGet(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        
        HttpSession session = request.getSession(false);
        if (session == null || !"admin".equals(session.getAttribute("role"))) {
            response.sendRedirect("index.html");
            return;
        }

        String action = request.getParameter("action");
        response.setContentType("text/html;charset=UTF-8");
        PrintWriter out = response.getWriter();

        out.println("<!DOCTYPE html><html><head><meta charset='UTF-8'><link rel='stylesheet' href='style.css'></head><body>");
        out.println("<div class='container'><a href='admin.html' class='btn-back'>← Back to Dashboard</a><br><br>");

        try (Connection con = DBConnection.getConnection()) {

            // 1. View All Books
            if ("viewBooks".equals(action)) {
                out.println("<h2>All Library Books</h2><table><tr><th>ID</th><th>Title</th><th>Author</th><th>Dept</th><th>Copies</th></tr>");
                ResultSet rs = con.createStatement().executeQuery("SELECT * FROM books");
                while (rs.next()) {
                    out.println("<tr><td>" + rs.getInt("book_id") + "</td><td>" + rs.getString("title") + "</td><td>" +
                                rs.getString("author") + "</td><td>" + rs.getString("department") + "</td><td>" +
                                rs.getInt("available_copies") + "</td></tr>");
                }
                out.println("</table>");
            }

            // 2. View Issued Books & Return Option
            else if ("viewIssued".equals(action)) {
                out.println("<h2>Issued Books List</h2><table><tr><th>Txn ID</th><th>Book</th><th>Roll No</th><th>Student</th><th>Issue Date</th><th>Due Date</th><th>Status</th><th>Action</th></tr>");
                String sql = "SELECT t.*, b.title, s.name FROM transactions t JOIN books b ON t.book_id=b.book_id JOIN students s ON t.roll_no=s.roll_no";
                ResultSet rs = con.createStatement().executeQuery(sql);
                while (rs.next()) {
                    String status = rs.getString("status");
                    String btn = "Issued".equals(status) 
                        ? "<a href='AdminServlet?action=return&txn_id=" + rs.getInt("txn_id") + "&book_id=" + rs.getInt("book_id") + "' class='btn-menu'>Return</a>" 
                        : "Returned (Fine: ₹" + rs.getInt("fine") + ")";
                    
                    out.println("<tr><td>" + rs.getInt("txn_id") + "</td><td>" + rs.getString("title") + "</td><td>" +
                                rs.getString("roll_no") + "</td><td>" + rs.getString("name") + "</td><td>" +
                                rs.getDate("issue_date") + "</td><td>" + rs.getDate("due_date") + "</td><td>" +
                                status + "</td><td>" + btn + "</td></tr>");
                }
                out.println("</table>");
            }

            // 3. Return Book & Fine Calculation
            else if ("return".equals(action)) {
                int txnId = Integer.parseInt(request.getParameter("txn_id"));
                int bookId = Integer.parseInt(request.getParameter("book_id"));
                
                PreparedStatement ps = con.prepareStatement("SELECT due_date FROM transactions WHERE txn_id=?");
                ps.setInt(1, txnId);
                ResultSet rs = ps.executeQuery();
                if (rs.next()) {
                    Date dueDate = rs.getDate("due_date");
                    Date today = new Date(System.currentTimeMillis());
                    long diff = today.getTime() - dueDate.getTime();
                    int fine = (diff > 0) ? (int) (diff / (1000 * 60 * 60 * 24)) * 5 : 0;

                    PreparedStatement up1 = con.prepareStatement("UPDATE transactions SET return_date=?, fine=?, status='Returned' WHERE txn_id=?");
                    up1.setDate(1, today);
                    up1.setInt(2, fine);
                    up1.setInt(3, txnId);
                    up1.executeUpdate();

                    con.createStatement().executeUpdate("UPDATE books SET available_copies = available_copies + 1 WHERE book_id=" + bookId);
                    out.println("<script>alert('Book Returned! Fine: ₹" + fine + "'); window.location='AdminServlet?action=viewIssued';</script>");
                }
            }

            // 4. Admin Profile
            else if ("profile".equals(action)) {
                String staffId = (String) session.getAttribute("userid");
                PreparedStatement ps = con.prepareStatement("SELECT * FROM admin WHERE staff_id=?");
                ps.setString(1, staffId);
                ResultSet rs = ps.executeQuery();
                if (rs.next()) {
                    out.println("<div class='profile-card'><h2>Librarian Profile</h2>" +
                                "<p><b>Staff ID:</b> " + rs.getString("staff_id") + "</p>" +
                                "<p><b>Name:</b> " + rs.getString("name") + "</p>" +
                                "<p><b>Role:</b> " + rs.getString("designation") + "</p>" +
                                "<p><b>Email:</b> " + rs.getString("email") + "</p></div>");
                }
            }

        } catch (Exception e) {
            out.println("Error: " + e.getMessage());
        }
        out.println("</div></body></html>");
    }

    protected void doPost(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        
        String action = request.getParameter("action");
        response.setContentType("text/html;charset=UTF-8");
        PrintWriter out = response.getWriter();

        try (Connection con = DBConnection.getConnection()) {
            if ("addBook".equals(action)) {
                PreparedStatement ps = con.prepareStatement("INSERT INTO books (title, author, department, available_copies) VALUES (?, ?, ?, ?)");
                ps.setString(1, request.getParameter("title"));
                ps.setString(2, request.getParameter("author"));
                ps.setString(3, request.getParameter("department"));
                ps.setInt(4, Integer.parseInt(request.getParameter("copies")));
                ps.executeUpdate();
                out.println("<script>alert('Book Added!'); window.location='admin.html';</script>");

            } else if ("issueBook".equals(action)) {
                String rollNo = request.getParameter("roll_no").trim();
                int bookId = Integer.parseInt(request.getParameter("book_id"));

                PreparedStatement psBook = con.prepareStatement("SELECT available_copies FROM books WHERE book_id=?");
                psBook.setInt(1, bookId);
                ResultSet rs = psBook.executeQuery();
                if (rs.next() && rs.getInt(1) > 0) {
                    long now = System.currentTimeMillis();
                    Date issueDate = new Date(now);
                    Date dueDate = new Date(now + (15L * 24 * 60 * 60 * 1000));

                    PreparedStatement ps = con.prepareStatement("INSERT INTO transactions (roll_no, book_id, issue_date, due_date) VALUES (?, ?, ?, ?)");
                    ps.setString(1, rollNo);
                    ps.setInt(2, bookId);
                    ps.setDate(3, issueDate);
                    ps.setDate(4, dueDate);
                    ps.executeUpdate();

                    con.createStatement().executeUpdate("UPDATE books SET available_copies = available_copies - 1 WHERE book_id=" + bookId);
                    out.println("<script>alert('Book Issued!'); window.location='admin.html';</script>");
                } else {
                    out.println("<script>alert('Book Not Available!'); window.location='admin.html';</script>");
                }
            }
        } catch (Exception e) {
            out.println("<script>alert('Error: Check Roll No or Book ID'); window.location='admin.html';</script>");
        }
    }
}
