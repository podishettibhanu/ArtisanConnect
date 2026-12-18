package com.artisanconnect.service;

import com.artisanconnect.dto.CartDTO;
import com.artisanconnect.dto.OrderDTO;
import com.artisanconnect.dto.OrderItemDTO;
import com.artisanconnect.dto.OrderRequest;
import com.artisanconnect.entity.*;
import com.artisanconnect.exception.BadRequestException;
import com.artisanconnect.exception.ForbiddenException;
import com.artisanconnect.exception.ResourceNotFoundException;
import com.artisanconnect.repository.OrderRepository;
import com.artisanconnect.security.CurrentUserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

@Service
public class OrderService {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);

    private final OrderRepository orderRepository;
    private final CartService cartService;
    private final CurrentUserService currentUser;

    public OrderService(OrderRepository orderRepository, CartService cartService, CurrentUserService currentUser) {
        this.orderRepository = orderRepository;
        this.cartService = cartService;
        this.currentUser = currentUser;
    }

    @Transactional
    public OrderDTO placeOrder(OrderRequest request) {
        CartDTO cart = cartService.getCart();
        if (cart.items().isEmpty()) throw new BadRequestException("Your cart is empty");

        Cart cartEntity = cartService.ensureCart();
        Order order = new Order();
        order.setOrderNumber(generateOrderNumber());
        order.setCustomer(cartEntity.getCustomer());
        order.setCustomerName(request.customerName());
        order.setPhone(request.phone());
        order.setAddress(request.address());
        order.setSubtotal(cart.subtotal());
        order.setShipping(cart.shipping());
        order.setTotalAmount(cart.total());
        order.setStatus(OrderStatus.PENDING);
        order.setCreatedAt(LocalDateTime.now());

        for (CartItem cartItem : new ArrayList<>(cartEntity.getItems())) {
            Product product = cartItem.getProduct();
            if (product.getStock() < cartItem.getQuantity()) {
                throw new BadRequestException("Not enough stock for " + product.getName());
            }
            product.setStock(product.getStock() - cartItem.getQuantity());
            OrderItem item = new OrderItem();
            item.setProduct(product);
            item.setProductName(product.getName());
            item.setQuantity(cartItem.getQuantity());
            item.setUnitPrice(product.getPrice());
            item.setArtisanId(product.getArtisan().getId());
            order.addItem(item);
        }
        Order saved = orderRepository.save(order);
        cartService.clear(cartEntity);
        return toDTO(saved);
    }

    @Transactional(readOnly = true)
    public List<OrderDTO> list() {
        List<Order> orders;
        if (currentUser.isAdmin()) {
            orders = orderRepository.findAllByOrderByCreatedAtDesc();
        } else if (currentUser.role() == Role.ARTISAN) {
            Long artisanId = currentUser.artisan().getId();
            orders = orderRepository.findAllByOrderByCreatedAtDesc().stream()
                    .filter(o -> o.getItems().stream().anyMatch(i -> artisanId.equals(i.getArtisanId())))
                    .toList();
        } else {
            orders = orderRepository.findByCustomerIdOrderByCreatedAtDesc(currentUser.customer().getId());
        }
        return orders.stream().map(this::toDTO).toList();
    }

    @Transactional(readOnly = true)
    public OrderDTO get(Long id) {
        return toDTO(authorised(id));
    }

    @Transactional
    public OrderDTO cancel(Long id) {
        Order order = authorised(id);
        if (currentUser.isAdmin()) {
            // Admin may cancel any order.
        } else if (currentUser.role() == Role.CUSTOMER) {
            if (!order.getCustomer().getId().equals(currentUser.customer().getId())) {
                throw new ForbiddenException("This order does not belong to you");
            }
        } else {
            throw new ForbiddenException("Only customers or admins can cancel an order");
        }
        if (order.getStatus() != OrderStatus.PENDING) {
            throw new BadRequestException("Only pending orders can be cancelled");
        }
        order.setStatus(OrderStatus.CANCELLED);
        order.setCancelledAt(LocalDateTime.now());
        return toDTO(orderRepository.save(order));
    }

    @Transactional
    public OrderDTO updateStatus(Long id, String statusValue) {
        Order order;
        if (currentUser.isAdmin()) {
            order = find(id);
        } else if (currentUser.role() == Role.ARTISAN) {
            order = find(id);
            Long artisanId = currentUser.artisan().getId();
            if (order.getItems().stream().noneMatch(i -> artisanId.equals(i.getArtisanId()))) {
                throw new ForbiddenException("This order contains none of your products");
            }
        } else {
            throw new ForbiddenException("Only artisans and admins can update order status");
        }
        OrderStatus status;
        try {
            status = OrderStatus.valueOf(statusValue.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Invalid order status: " + statusValue);
        }
        order.setStatus(status);
        if (status == OrderStatus.CANCELLED) order.setCancelledAt(LocalDateTime.now());
        return toDTO(orderRepository.save(order));
    }

    private Order find(Long id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + id));
    }

    private Order authorised(Long id) {
        Order order = find(id);
        if (currentUser.isAdmin()) return order;
        if (currentUser.role() == Role.CUSTOMER
                && order.getCustomer().getId().equals(currentUser.customer().getId())) return order;
        if (currentUser.role() == Role.ARTISAN) {
            Long artisanId = currentUser.artisan().getId();
            if (order.getItems().stream().anyMatch(i -> artisanId.equals(i.getArtisanId()))) return order;
        }
        throw new ForbiddenException("You are not allowed to view this order");
    }

    private String generateOrderNumber() {
        Random random = new Random();
        String number;
        do {
            number = "ORD-" + (1000 + random.nextInt(9000));
        } while (orderRepository.findByOrderNumber(number).isPresent());
        return number;
    }

    public OrderDTO toDTO(Order order) {
        List<OrderItemDTO> items = order.getItems().stream()
                .map(i -> new OrderItemDTO(i.getProduct() == null ? null : i.getProduct().getId(),
                        i.getProductName(), i.getQuantity(), i.getUnitPrice())).toList();
        return new OrderDTO(
                order.getId(), order.getOrderNumber(), order.getCustomerName(), order.getPhone(),
                order.getAddress(), order.getCity(), order.getState(), order.getPincode(),
                order.getSubtotal(), order.getShipping(), order.getTotalAmount(),
                order.getStatus().name(),
                order.getCreatedAt() == null ? "" : order.getCreatedAt().format(DATE_FORMAT),
                items, order.getStatus() == OrderStatus.PENDING);
    }
}
