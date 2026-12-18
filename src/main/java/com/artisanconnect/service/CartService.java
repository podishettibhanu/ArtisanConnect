package com.artisanconnect.service;

import com.artisanconnect.dto.CartDTO;
import com.artisanconnect.dto.CartItemDTO;
import com.artisanconnect.dto.CartItemRequest;
import com.artisanconnect.dto.QuantityRequest;
import com.artisanconnect.entity.*;
import com.artisanconnect.exception.BadRequestException;
import com.artisanconnect.exception.ForbiddenException;
import com.artisanconnect.exception.ResourceNotFoundException;
import com.artisanconnect.repository.CartItemRepository;
import com.artisanconnect.repository.CartRepository;
import com.artisanconnect.repository.ProductRepository;
import com.artisanconnect.security.CurrentUserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class CartService {

    private static final BigDecimal FREE_SHIPPING_THRESHOLD = new BigDecimal("999");
    private static final BigDecimal SHIPPING_FEE = new BigDecimal("80");
    private static final String PLACEHOLDER = "https://placehold.co/150x150/FAF6F0/3E2723?text=Craft";

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final CurrentUserService currentUser;

    public CartService(CartRepository cartRepository, CartItemRepository cartItemRepository,
                       ProductRepository productRepository, CurrentUserService currentUser) {
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.productRepository = productRepository;
        this.currentUser = currentUser;
    }

    @Transactional
    public CartDTO getCart() {
        return toDTO(ensureCart());
    }

    @Transactional
    public CartDTO addItem(CartItemRequest request) {
        Product product = productRepository.findById(request.productId())
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
        if (product.getStatus() != ProductStatus.ACTIVE) throw new BadRequestException("This product is not available");
        int quantity = request.quantity() == null ? 1 : request.quantity();
        if (quantity < 1) throw new BadRequestException("Quantity must be at least 1");
        if (quantity > product.getStock()) throw new BadRequestException("Only " + product.getStock() + " items in stock");

        Cart cart = ensureCart();
        CartItem item = cartItemRepository.findByCartIdAndProductId(cart.getId(), product.getId()).orElse(null);
        if (item == null) {
            item = new CartItem();
            item.setCart(cart);
            item.setProduct(product);
            item.setQuantity(quantity);
        } else {
            item.setQuantity(item.getQuantity() + quantity);
        }
        if (item.getQuantity() > product.getStock()) {
            throw new BadRequestException("Only " + product.getStock() + " items in stock");
        }
        cartItemRepository.save(item);
        return toDTO(cart);
    }

    @Transactional
    public CartDTO updateItem(Long itemId, QuantityRequest request) {
        CartItem item = cartItemRepository.findById(itemId)
                .orElseThrow(() -> new ResourceNotFoundException("Cart item not found"));
        assertOwnership(item);
        if (request.quantity() <= 0) {
            cartItemRepository.delete(item);
        } else {
            if (request.quantity() > item.getProduct().getStock()) {
                throw new BadRequestException("Only " + item.getProduct().getStock() + " items in stock");
            }
            item.setQuantity(request.quantity());
            cartItemRepository.save(item);
        }
        return toDTO(item.getCart());
    }

    @Transactional
    public CartDTO removeItem(Long itemId) {
        CartItem item = cartItemRepository.findById(itemId)
                .orElseThrow(() -> new ResourceNotFoundException("Cart item not found"));
        assertOwnership(item);
        cartItemRepository.delete(item);
        return toDTO(item.getCart());
    }

    @Transactional
    public void clear(Cart cart) {
        cart.getItems().clear();
        cartRepository.save(cart);
    }

    @Transactional
    public Cart ensureCart() {
        Customer customer = currentUser.customer();
        return cartRepository.findByCustomerId(customer.getId()).orElseGet(() -> {
            Cart cart = new Cart();
            cart.setCustomer(customer);
            return cartRepository.save(cart);
        });
    }

    private void assertOwnership(CartItem item) {
        if (!item.getCart().getCustomer().getId().equals(currentUser.customer().getId())) {
            throw new ForbiddenException("This cart item belongs to another customer");
        }
    }

    private CartDTO toDTO(Cart cart) {
        BigDecimal subtotal = BigDecimal.ZERO;
        int count = 0;
        List<CartItemDTO> items = new java.util.ArrayList<>();
        for (CartItem item : cartItemRepository.findByCartId(cart.getId())) {
            Product p = item.getProduct();
            BigDecimal lineTotal = p.getPrice().multiply(BigDecimal.valueOf(item.getQuantity()));
            subtotal = subtotal.add(lineTotal);
            count += item.getQuantity();
            String image = p.getImages().stream().filter(ProductImage::isPrimary)
                    .map(ProductImage::getImageUrl).findFirst()
                    .orElse(p.getImages().isEmpty() ? PLACEHOLDER : p.getImages().get(0).getImageUrl());
            items.add(new CartItemDTO(item.getId(), p.getId(), p.getName(), p.getPrice(),
                    item.getQuantity(), image, p.getArtisan().getName(), lineTotal));
        }
        BigDecimal shipping = subtotal.compareTo(FREE_SHIPPING_THRESHOLD) >= 0 || subtotal.compareTo(BigDecimal.ZERO) == 0
                ? BigDecimal.ZERO : SHIPPING_FEE;
        return new CartDTO(items, subtotal, shipping, subtotal.add(shipping), count);
    }
}
