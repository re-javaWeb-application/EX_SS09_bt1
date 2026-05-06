package com.re.bt1;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.io.PrintWriter;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@WebServlet(urlPatterns = {"/products", "/add-to-cart", "/checkout", "/pay"})
public class CartServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        String path = request.getServletPath();

        switch (path) {
            case "/products" -> showProducts(response, request.getContextPath());
            case "/add-to-cart" -> addToCart(request, response);
            case "/checkout" -> showCheckout(request, response);
            case "/pay" -> pay(request, response);
            default -> response.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    private void showProducts(HttpServletResponse response, String contextPath) throws IOException {
        response.setContentType("text/html; charset=UTF-8");

        try (PrintWriter out = response.getWriter()) {
            out.println("<!DOCTYPE html>");
            out.println("<html><head><meta charset='UTF-8'><title>RikkeiMall</title></head><body>");
            out.println("<h1>RikkeiMall - Danh sách sản phẩm</h1>");
            renderAddLink(out, contextPath, "Java Core");
            renderAddLink(out, contextPath, "Spring MVC");
            renderAddLink(out, contextPath, "Jakarta Servlet");
            out.println("<p><a href='" + contextPath + "/checkout'>Thanh toán</a></p>");
            out.println("</body></html>");
        }
    }

    private void renderAddLink(PrintWriter out, String contextPath, String productName) {
        String encodedProductName = URLEncoder.encode(productName, StandardCharsets.UTF_8);
        out.println("<p>" + escapeHtml(productName)
                + " - <a href='" + contextPath + "/add-to-cart?product=" + encodedProductName
                + "'>Thêm vào giỏ</a></p>");
    }

    private void addToCart(HttpServletRequest request, HttpServletResponse response) throws IOException {
        HttpSession session = request.getSession();
        List<String> cart = getOrCreateCart(session);

        String productName = request.getParameter("product");
        if (productName == null || productName.isBlank()) {
            productName = "Sản phẩm demo";
        }

        cart.add(productName);
        response.sendRedirect(request.getContextPath() + "/checkout");
    }

    @SuppressWarnings("unchecked")
    private List<String> getOrCreateCart(HttpSession session) {
        List<String> cart = (List<String>) session.getAttribute("cart");
        if (cart == null) {
            cart = new ArrayList<>();
            session.setAttribute("cart", cart);
        }
        return cart;
    }

    private void showCheckout(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setContentType("text/html; charset=UTF-8");

        HttpSession session = request.getSession(false);
        List<String> cart = session == null ? List.of() : getCart(session);

        try (PrintWriter out = response.getWriter()) {
            out.println("<!DOCTYPE html>");
            out.println("<html><head><meta charset='UTF-8'><title>Thanh toán</title></head><body>");
            out.println("<h1>Thanh toán</h1>");
            out.println("<p>Giỏ hàng hiện có size = " + cart.size() + "</p>");

            if (cart.isEmpty()) {
                out.println("<p>Giỏ hàng đang trống.</p>");
            } else {
                out.println("<ul>");
                for (String product : cart) {
                    out.println("<li>" + escapeHtml(product) + "</li>");
                }
                out.println("</ul>");
                out.println("<p><a href='" + request.getContextPath() + "/pay'>Thanh toán xong</a></p>");
            }

            out.println("<p><a href='" + request.getContextPath() + "/products'>Tiếp tục mua hàng</a></p>");
            out.println("</body></html>");
        }
    }

    @SuppressWarnings("unchecked")
    private List<String> getCart(HttpSession session) {
        List<String> cart = (List<String>) session.getAttribute("cart");
        return cart == null ? List.of() : cart;
    }

    private void pay(HttpServletRequest request, HttpServletResponse response) throws IOException {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.removeAttribute("cart");
        }
        response.sendRedirect(request.getContextPath() + "/checkout");
    }

    private String escapeHtml(String value) {
        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
