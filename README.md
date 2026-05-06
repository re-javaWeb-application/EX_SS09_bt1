# Bài 1: Lưu giỏ hàng qua nhiều request bằng HttpSession

## Bối cảnh

Khách hàng truy cập RikkeiMall, xem nhiều trang sản phẩm và bấm **Thêm vào giỏ**. Sau đó khách hàng chuyển sang trang **Thanh toán**. Theo nghiệp vụ, giỏ hàng phải còn nguyên các sản phẩm đã thêm trong suốt thời gian khách hàng còn dùng trình duyệt, và chỉ bị xóa khi khách đóng trình duyệt hoặc thanh toán xong.

## Phần 1 - Phân tích logic

Hiện tượng giỏ hàng bị "mất trí nhớ" thường xảy ra khi developer lưu giỏ hàng bằng `HttpServletRequest`, ví dụ:

```java
request.setAttribute("cart", cart);
response.sendRedirect(request.getContextPath() + "/checkout");
```

Trace luồng chạy:

1. Khách gọi request thứ nhất: `GET /add-to-cart`.
2. Server tạo một object `HttpServletRequest` riêng cho request này.
3. Code tạo hoặc lấy `cart`, thêm sản phẩm, rồi lưu vào `request.setAttribute("cart", cart)`.
4. Code gọi `sendRedirect(...)`.
5. Trình duyệt nhận redirect và tự gửi request thứ hai: `GET /checkout`.
6. Server tạo một object `HttpServletRequest` mới cho `/checkout`.
7. Attribute `cart` nằm trong request cũ nên không còn tồn tại. Vì vậy `/checkout` đọc giỏ hàng ra `null` hoặc size `0`.

Kết luận: lỗi chính nằm ở việc dùng sai nơi lưu trữ. `HttpServletRequest` chỉ sống trong một request duy nhất. Lệnh `redirect` không tự làm mất dữ liệu; nó chỉ khiến trình duyệt tạo một request mới, từ đó làm lộ ra việc dữ liệu đã bị lưu sai scope.

## Phần 2 - Sửa code đúng

Cần dùng `HttpSession` để lưu giỏ hàng vì session sống qua nhiều request của cùng một người dùng.

### Code sai

```java
@WebServlet("/add-to-cart")
public class AddToCartServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        List<String> cart = new ArrayList<>();
        cart.add(request.getParameter("product"));

        request.setAttribute("cart", cart);
        response.sendRedirect(request.getContextPath() + "/checkout");
    }
}
```

### Code đúng

```java
@WebServlet("/add-to-cart")
public class AddToCartServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        HttpSession session = request.getSession();

        List<String> cart = (List<String>) session.getAttribute("cart");
        if (cart == null) {
            cart = new ArrayList<>();
            session.setAttribute("cart", cart);
        }

        cart.add(request.getParameter("product"));
        response.sendRedirect(request.getContextPath() + "/checkout");
    }
}
```

```java
@WebServlet("/checkout")
public class CheckoutServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        HttpSession session = request.getSession(false);
        List<String> cart = session == null
                ? List.of()
                : (List<String>) session.getAttribute("cart");

        int cartSize = cart == null ? 0 : cart.size();

        response.setContentType("text/html; charset=UTF-8");
        response.getWriter().println("Giỏ hàng hiện có size = " + cartSize);
    }
}
```

Khi thanh toán xong, có thể xóa giỏ hàng khỏi session:

```java
@WebServlet("/pay")
public class PayServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.removeAttribute("cart");
        }

        response.sendRedirect(request.getContextPath() + "/checkout");
    }
}

"# EX_SS09_bt1" 
