package com.artisanconnect.service;

import com.artisanconnect.config.DataSeeder;
import com.artisanconnect.dto.*;
import com.artisanconnect.entity.*;
import com.artisanconnect.exception.BadRequestException;
import com.artisanconnect.exception.ResourceNotFoundException;
import com.artisanconnect.repository.*;
import com.artisanconnect.security.CurrentUserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class AdminService {

    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final ArtisanRepository artisanRepository;
    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final ReviewRepository reviewRepository;
    private final CartItemRepository cartItemRepository;
    private final CartRepository cartRepository;
    private final WishlistItemRepository wishlistItemRepository;
    private final WishlistRepository wishlistRepository;
    private final ProductImageRepository productImageRepository;
    private final AddressRepository addressRepository;
    private final CurrentUserService currentUser;
    private final OrderService orderService;
    private final ArtisanService artisanService;
    private final DataSeeder dataSeeder;

    public AdminService(UserRepository userRepository, CustomerRepository customerRepository,
                        ArtisanRepository artisanRepository, ProductRepository productRepository,
                        CategoryRepository categoryRepository, OrderRepository orderRepository,
                        OrderItemRepository orderItemRepository, ReviewRepository reviewRepository,
                        CartItemRepository cartItemRepository, CartRepository cartRepository,
                        WishlistItemRepository wishlistItemRepository, WishlistRepository wishlistRepository,
                        ProductImageRepository productImageRepository, AddressRepository addressRepository,
                        CurrentUserService currentUser, OrderService orderService,
                        ArtisanService artisanService, DataSeeder dataSeeder) {
        this.userRepository = userRepository;
        this.customerRepository = customerRepository;
        this.artisanRepository = artisanRepository;
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.reviewRepository = reviewRepository;
        this.cartItemRepository = cartItemRepository;
        this.cartRepository = cartRepository;
        this.wishlistItemRepository = wishlistItemRepository;
        this.wishlistRepository = wishlistRepository;
        this.productImageRepository = productImageRepository;
        this.addressRepository = addressRepository;
        this.currentUser = currentUser;
        this.orderService = orderService;
        this.artisanService = artisanService;
        this.dataSeeder = dataSeeder;
    }

    @Transactional(readOnly = true)
    public AdminDashboardDTO dashboard() {
        BigDecimal sales = BigDecimal.ZERO;
        long pending = 0;
        Map<String, BigDecimal> monthly = new LinkedHashMap<>();
        DateTimeFormatter monthFormat = DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH);
        for (Order order : orderRepository.findAll()) {
            if (order.getStatus() != OrderStatus.CANCELLED) sales = sales.add(order.getTotalAmount());
            if (order.getStatus() == OrderStatus.PENDING) pending++;
            String month = order.getCreatedAt() == null ? "Unknown" : order.getCreatedAt().format(monthFormat);
            monthly.merge(month, order.getTotalAmount(), BigDecimal::add);
        }
        List<MonthlySalesDTO> monthlySales = monthly.entrySet().stream()
                .map(e -> new MonthlySalesDTO(e.getKey(), e.getValue())).toList();

        List<OrderDTO> recentOrders = orderRepository.findAllByOrderByCreatedAtDesc().stream()
                .limit(5).map(orderService::toDTO).toList();

        return new AdminDashboardDTO(
                customerRepository.count(), artisanRepository.count(), productRepository.count(),
                orderRepository.count(), sales, pending, monthlySales, recentOrders, activity());
    }

    @Transactional(readOnly = true)
    public List<AdminUserDTO> users() {
        List<AdminUserDTO> result = new ArrayList<>();
        for (User user : userRepository.findAll()) {
            String name = user.getEmail().split("@")[0];
            String studio = null, location = null;
            Customer customer = customerRepository.findByUserId(user.getId()).orElse(null);
            if (customer != null) name = customer.getName();
            Artisan artisan = artisanRepository.findByUserId(user.getId()).orElse(null);
            if (artisan != null) {
                name = artisan.getName();
                studio = artisan.getStudio();
                location = artisan.getLocation();
            }
            if (user.getRole() == Role.ADMIN) name = "Administrator";
            result.add(new AdminUserDTO(user.getId(), name, user.getEmail(), user.getRole().name(),
                    user.isEnabled(), user.isEnabled() ? "ACTIVE" : "DISABLED",
                    user.getCreatedAt() == null ? "" : user.getCreatedAt().format(DateTimeFormatter.ofPattern("dd MMM yyyy")),
                    studio, location));
        }
        return result;
    }

    @Transactional(readOnly = true)
    public List<ArtisanDTO> artisans() { return artisanService.all(); }

    @Transactional(readOnly = true)
    public List<OrderDTO> orders() { return orderService.list(); }

    @Transactional(readOnly = true)
    public List<ActivityDTO> activity() {
        List<ActivityDTO> activity = new ArrayList<>();
        DateTimeFormatter format = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");
        for (Order order : orderRepository.findAllByOrderByCreatedAtDesc().stream().limit(5).toList()) {
            activity.add(new ActivityDTO("New order " + order.getOrderNumber() + " from " + order.getCustomerName(),
                    order.getCreatedAt() == null ? "" : order.getCreatedAt().format(format)));
        }
        for (Artisan artisan : artisanRepository.findAll().stream().limit(3).toList()) {
            activity.add(new ActivityDTO("Artisan " + artisan.getName() + " joined the marketplace",
                    artisan.getCreatedAt() == null ? "" : artisan.getCreatedAt().format(format)));
        }
        activity.sort(Comparator.comparing(ActivityDTO::date).reversed());
        return activity;
    }

    @Transactional
    public AdminUserDTO setUserStatus(Long userId, boolean enabled) {
        if (currentUser.userEntity().getId().equals(userId)) {
            throw new BadRequestException("You cannot disable your own admin account");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
        user.setEnabled(enabled);
        userRepository.save(user);
        return users().stream().filter(u -> u.id().equals(userId)).findFirst().orElseThrow();
    }

    /** Deletes all demo data and restores the original catalogue. Admin only. */
    @Transactional
    public MessageResponse resetDemo() {
        reviewRepository.deleteAllInBatch();
        cartItemRepository.deleteAllInBatch();
        cartRepository.deleteAllInBatch();
        wishlistItemRepository.deleteAllInBatch();
        wishlistRepository.deleteAllInBatch();
        orderItemRepository.deleteAllInBatch();
        orderRepository.deleteAllInBatch();
        productImageRepository.deleteAllInBatch();
        productRepository.deleteAllInBatch();
        addressRepository.deleteAllInBatch();
        customerRepository.deleteAllInBatch();
        artisanRepository.deleteAllInBatch();
        userRepository.deleteAllInBatch();
        categoryRepository.deleteAllInBatch();
        dataSeeder.run(null);
        return new MessageResponse("Demo data restored to its original state");
    }
}
