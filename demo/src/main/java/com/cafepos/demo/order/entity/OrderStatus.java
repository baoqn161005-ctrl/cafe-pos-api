package com.cafepos.demo.order.entity;



public enum OrderStatus {
    PAID,      // Bấm thanh toán là lưu thẳng trạng thái này
    CANCELLED  // Chỉ dùng khi thu ngân bấm nhầm cần hủy hóa đơn
}
