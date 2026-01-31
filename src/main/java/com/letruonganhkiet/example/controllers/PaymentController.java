package com.letruonganhkiet.example.controllers;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.*;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import com.letruonganhkiet.example.entity.Order;
import com.letruonganhkiet.example.entity.OrderItem;
import com.letruonganhkiet.example.entity.Product;
import com.letruonganhkiet.example.entity.enums.OrderStatus;
import com.letruonganhkiet.example.security.VNPAYConfig;
import com.letruonganhkiet.example.security.services.OrderService;
import com.letruonganhkiet.example.security.services.UserDetailsImpl;
import com.letruonganhkiet.example.repository.UserRepository; 
import com.letruonganhkiet.example.repository.ProductRepository;
import com.letruonganhkiet.example.model.User;

import jakarta.servlet.http.HttpServletRequest;

@RestController
@RequestMapping("/api/payment")
@CrossOrigin(origins = "http://localhost:5173")
public class PaymentController {

    @Autowired
    private OrderService orderService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ProductRepository productRepository; 

    @PostMapping("/create_payment")
    public ResponseEntity<?> createPayment(@RequestBody Map<String, Object> body, HttpServletRequest req) {
        try {
            // 1. LẤY THÔNG TIN USER
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            User currentUser = null;
            if (auth != null && auth.getPrincipal() instanceof UserDetailsImpl) {
                UserDetailsImpl userDetails = (UserDetailsImpl) auth.getPrincipal();
                currentUser = userRepository.findById(userDetails.getId()).orElse(null);
            }

            // 2. LẤY GHI CHÚ
            String notes = body.getOrDefault("note", "").toString();

            // 3. TẠO ORDER VÀ MAP ITEMS
            Order order = new Order();
            order.setNotes(notes);               
            order.setStatus(OrderStatus.PENDING); 
            order.setUsers(currentUser);      

            List<Map<String, Object>> itemsRaw = (List<Map<String, Object>>) body.get("items");
            List<OrderItem> orderItems = new ArrayList<>();

            if (itemsRaw != null && !itemsRaw.isEmpty()) {
                for (Map<String, Object> itemData : itemsRaw) {
                    Long productId = Long.valueOf(itemData.get("productId").toString());
                    int quantity = Integer.parseInt(itemData.get("quantity").toString());
                    BigDecimal price = new BigDecimal(itemData.get("price").toString());

                    Product product = productRepository.findById(productId).orElse(null);
                    
                    if (product != null) {
                        OrderItem orderItem = new OrderItem();
                        orderItem.setProduct(product);
                        orderItem.setQuantity(quantity);
                        orderItem.setPrice(price); 
                        orderItem.setOrder(order); 
                        orderItems.add(orderItem);
                    }
                }
            }
            order.setItems(orderItems);

            // 4. LƯU ĐƠN HÀNG
            Order savedOrder = orderService.create(order);
            BigDecimal totalAmount = savedOrder.getTotalAmount(); 

            // 5. CẤU HÌNH VNPAY
            String vnp_TxnRef = String.valueOf(savedOrder.getId());
            String vnp_TmnCode = "ID4AMEAN";
            String vnp_HashSecret = "04ZR8Q0TSNFRS65T0J6TEB8AEPX8AGEQ";

            Map<String, String> vnp_Params = new HashMap<>();
            vnp_Params.put("vnp_Version", "2.1.0");
            vnp_Params.put("vnp_Command", "pay");
            vnp_Params.put("vnp_TmnCode", vnp_TmnCode);
            
            // --- [PHẦN CHỈNH SỬA: BỎ NHÂN TỈ GIÁ] ---
            if (totalAmount == null) totalAmount = BigDecimal.ZERO;

            // Nhân với 100 theo yêu cầu của VNPAY (VD: 87.00 -> 8700)
            // Sử dụng setScale để đảm bảo không còn số thập phân trước khi chuyển sang longValue
            long vnpAmount = totalAmount.multiply(new BigDecimal(5000))
                                        .setScale(0, RoundingMode.HALF_UP)
                                        .longValue();
            
            vnp_Params.put("vnp_Amount", String.valueOf(vnpAmount));
            // ----------------------------------------
            
            vnp_Params.put("vnp_CurrCode", "VND");
            vnp_Params.put("vnp_TxnRef", vnp_TxnRef);
            vnp_Params.put("vnp_OrderInfo", "Thanh toan don hang #" + vnp_TxnRef);
            vnp_Params.put("vnp_OrderType", "other");
            vnp_Params.put("vnp_Locale", "vn");
            vnp_Params.put("vnp_ReturnUrl", "http://localhost:5173/order/vnpay-return");
            vnp_Params.put("vnp_IpAddr", VNPAYConfig.getIpAddress(req));

            Calendar cld = Calendar.getInstance(TimeZone.getTimeZone("Etc/GMT+7"));
            SimpleDateFormat formatter = new SimpleDateFormat("yyyyMMddHHmmss");
            vnp_Params.put("vnp_CreateDate", formatter.format(cld.getTime()));
            cld.add(Calendar.MINUTE, 15);
            vnp_Params.put("vnp_ExpireDate", formatter.format(cld.getTime()));

            // 6. TẠO CHỮ KÝ VÀ URL
            List<String> fieldNames = new ArrayList<>(vnp_Params.keySet());
            Collections.sort(fieldNames);
            StringBuilder hashData = new StringBuilder();
            StringBuilder query = new StringBuilder();
            Iterator<String> itr = fieldNames.iterator();
            while (itr.hasNext()) {
                String fieldName = itr.next();
                String fieldValue = vnp_Params.get(fieldName);
                if ((fieldValue != null) && (fieldValue.length() > 0)) {
                    hashData.append(fieldName).append('=').append(URLEncoder.encode(fieldValue, StandardCharsets.US_ASCII));
                    query.append(URLEncoder.encode(fieldName, StandardCharsets.US_ASCII)).append('=').append(URLEncoder.encode(fieldValue, StandardCharsets.US_ASCII));
                    if (itr.hasNext()) {
                        query.append('&');
                        hashData.append('&');
                    }
                }
            }
            
            String vnp_SecureHash = VNPAYConfig.hmacSHA512(vnp_HashSecret, hashData.toString());
            String paymentUrl = "https://sandbox.vnpayment.vn/paymentv2/vpcpay.html?" + query.toString() + "&vnp_SecureHash=" + vnp_SecureHash;

            return ResponseEntity.ok(Map.of("paymentUrl", paymentUrl));

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().body("Lỗi Server: " + e.getMessage());
        }
    }

    @GetMapping("/payment_result")
    public ResponseEntity<?> updateStatus(@RequestParam("vnp_ResponseCode") String responseCode, 
                                          @RequestParam("vnp_TxnRef") String txnRef) {
        if ("00".equals(responseCode)) {
            try {
                Long orderId = Long.parseLong(txnRef);
                Order order = orderService.findById(orderId);
                if (order != null) {
                    order.setStatus(OrderStatus.PAID);
                    orderService.update(orderId, order);
                    return ResponseEntity.ok("Cập nhật trạng thái thành công");
                }
            } catch (Exception e) {
                return ResponseEntity.status(500).body("Lỗi cập nhật: " + e.getMessage());
            }
        }
        return ResponseEntity.badRequest().body("Thanh toán thất bại");
    }
}