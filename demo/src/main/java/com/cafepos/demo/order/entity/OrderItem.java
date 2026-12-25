package com.cafepos.demo.order.entity;

import com.cafepos.demo.drink.entity.Drink;
import com.cafepos.demo.drinksize.entity.DrinkSize;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.hibernate.annotations.BatchSize;

@Entity
@Table(name = "order_items")
public class OrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "drink_id", nullable = false)
    private Drink drink;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "size_id")
    private DrinkSize size;

    @Column(name = "size_name_snapshot", length = 50)
    private String sizeNameSnapshot;

    @Column(name = "topping_unit_total", nullable = false, precision = 14, scale = 2)
    private BigDecimal toppingUnitTotal = BigDecimal.ZERO;

    @OneToMany(mappedBy = "orderItem", cascade = CascadeType.ALL, orphanRemoval = true)
    @BatchSize(size = 50)
    @OrderBy("id ASC")
    private List<OrderItemTopping> toppings = new ArrayList<>();

    // Chép cứng tên và đơn giá tại thời điểm bán để đổi giá sau này không làm lệch bill cũ
    @Column(name = "drink_name_snapshot", nullable = false, length = 120)
    private String drinkNameSnapshot;

    @Column(name = "unit_price_snapshot", nullable = false, precision = 12, scale = 2)
    private BigDecimal unitPriceSnapshot;

    @Column(nullable = false)
    private int quantity;

    @Column(name = "line_total", nullable = false, precision = 14, scale = 2)
    private BigDecimal lineTotal;

    @Column(length = 150)
    private String note;

    public OrderItem() {}

    public Long getId() { return id; }
    public Order getOrder() { return order; }
    public void setOrder(Order order) { this.order = order; }
    public Drink getDrink() { return drink; }
    public void setDrink(Drink drink) { this.drink = drink; }
    public void addTopping(OrderItemTopping itemTopping) {
        toppings.add(itemTopping);
        itemTopping.setOrderItem(this);
    }
    public DrinkSize getSize() { return size; }
    public void setSize(DrinkSize size) { this.size = size; }
    public String getSizeNameSnapshot() { return sizeNameSnapshot; }
    public void setSizeNameSnapshot(String sizeNameSnapshot) { this.sizeNameSnapshot = sizeNameSnapshot; }
    public BigDecimal getToppingUnitTotal() { return toppingUnitTotal; }
    public void setToppingUnitTotal(BigDecimal toppingUnitTotal) {
        this.toppingUnitTotal = toppingUnitTotal != null ? toppingUnitTotal : BigDecimal.ZERO;
    }
    public List<OrderItemTopping> getToppings() { return toppings; }
    public String getDrinkNameSnapshot() { return drinkNameSnapshot; }
    public void setDrinkNameSnapshot(String drinkNameSnapshot) { this.drinkNameSnapshot = drinkNameSnapshot; }
    public BigDecimal getUnitPriceSnapshot() { return unitPriceSnapshot; }
    public void setUnitPriceSnapshot(BigDecimal unitPriceSnapshot) { this.unitPriceSnapshot = unitPriceSnapshot; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
    public BigDecimal getLineTotal() { return lineTotal; }
    public void setLineTotal(BigDecimal lineTotal) { this.lineTotal = lineTotal; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
}
