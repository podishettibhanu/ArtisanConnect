package com.artisanconnect.service;

import com.artisanconnect.dto.*;
import com.artisanconnect.entity.Artisan;
import com.artisanconnect.entity.Order;
import com.artisanconnect.entity.OrderStatus;
import com.artisanconnect.entity.Product;
import com.artisanconnect.exception.ResourceNotFoundException;
import com.artisanconnect.repository.ArtisanRepository;
import com.artisanconnect.repository.OrderRepository;
import com.artisanconnect.repository.ProductRepository;
import com.artisanconnect.security.CurrentUserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
public class ArtisanService {

    private final ArtisanRepository artisanRepository;
    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final CurrentUserService currentUser;
    private final CatalogService catalogService;
    private final OrderService orderService;
    private final AuthService authService;

    public ArtisanService(ArtisanRepository artisanRepository, ProductRepository productRepository,
                          OrderRepository orderRepository, CurrentUserService currentUser,
                          CatalogService catalogService, OrderService orderService, AuthService authService) {
        this.artisanRepository = artisanRepository;
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
        this.currentUser = currentUser;
        this.catalogService = catalogService;
        this.orderService = orderService;
        this.authService = authService;
    }

    @Transactional(readOnly = true)
    public List<ArtisanDTO> all() {
        return artisanRepository.findAll().stream().map(this::toDTO).toList();
    }

    @Transactional(readOnly = true)
    public ArtisanDTO byId(Long id) {
        return toDTO(artisanRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Artisan not found: " + id)));
    }

    @Transactional(readOnly = true)
    public ArtisanDTO me() {
        return toDTO(currentUser.artisan());
    }

    @Transactional
    public UserDTO updateProfile(ArtisanProfileRequest request) {
        Artisan artisan = currentUser.artisan();
        artisan.setName(request.name());
        artisan.setStudio(request.studio());
        artisan.setLocation(request.location());
        artisan.setSpecialty(request.specialty());
        artisan.setBio(request.bio());
        artisan.setPhone(request.phone());
        artisanRepository.save(artisan);
        return authService.toUserDTO(artisan.getUser());
    }

    @Transactional(readOnly = true)
    public List<ProductDTO> myProducts() {
        return productRepository.findByArtisanId(currentUser.artisan().getId())
                .stream().map(catalogService::toDTO).toList();
    }

    @Transactional(readOnly = true)
    public ArtisanStatsDTO stats() {
        Long artisanId = currentUser.artisan().getId();
        BigDecimal revenue = BigDecimal.ZERO;
        long pending = 0;
        for (Order order : orderRepository.findAll()) {
            boolean mine = order.getItems().stream().anyMatch(i -> artisanId.equals(i.getArtisanId()));
            if (!mine) continue;
            if (order.getStatus() != OrderStatus.CANCELLED) {
                for (var item : order.getItems()) {
                    if (artisanId.equals(item.getArtisanId())) {
                        revenue = revenue.add(item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity())));
                    }
                }
            }
            if (order.getStatus() == OrderStatus.PENDING) pending++;
        }
        List<Product> products = productRepository.findByArtisanId(artisanId);
        BigDecimal rating = products.isEmpty() ? BigDecimal.ZERO
                : products.stream().map(Product::getRating)
                        .reduce(BigDecimal.ZERO, BigDecimal::add)
                        .divide(BigDecimal.valueOf(products.size()), 1, RoundingMode.HALF_UP);
        return new ArtisanStatsDTO(revenue, pending, products.size(), rating);
    }

    @Transactional(readOnly = true)
    public List<OrderDTO> myOrders() {
        return orderService.list();
    }

    private ArtisanDTO toDTO(Artisan artisan) {
        return new ArtisanDTO(artisan.getId(), artisan.getName(), artisan.getStudio(),
                artisan.getLocation(), artisan.getSpecialty(), artisan.getBio(), artisan.getPhone(),
                artisan.isApproved(), artisan.getUser().getId(), artisan.getUser().getEmail());
    }
}
