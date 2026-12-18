package com.artisanconnect.service;

import com.artisanconnect.dto.WishlistDTO;
import com.artisanconnect.entity.Customer;
import com.artisanconnect.entity.Wishlist;
import com.artisanconnect.entity.WishlistItem;
import com.artisanconnect.exception.ResourceNotFoundException;
import com.artisanconnect.repository.ProductRepository;
import com.artisanconnect.repository.WishlistItemRepository;
import com.artisanconnect.repository.WishlistRepository;
import com.artisanconnect.security.CurrentUserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class WishlistService {

    private final WishlistRepository wishlistRepository;
    private final WishlistItemRepository wishlistItemRepository;
    private final ProductRepository productRepository;
    private final CurrentUserService currentUser;

    public WishlistService(WishlistRepository wishlistRepository,
                           WishlistItemRepository wishlistItemRepository,
                           ProductRepository productRepository,
                           CurrentUserService currentUser) {
        this.wishlistRepository = wishlistRepository;
        this.wishlistItemRepository = wishlistItemRepository;
        this.productRepository = productRepository;
        this.currentUser = currentUser;
    }

    @Transactional
    public WishlistDTO get() {
        return new WishlistDTO(wishlistItemRepository.findByWishlistId(ensureWishlist().getId())
                .stream().map(i -> i.getProduct().getId()).toList());
    }

    @Transactional
    public WishlistDTO add(Long productId) {
        Wishlist wishlist = ensureWishlist();
        if (wishlistItemRepository.findByWishlistIdAndProductId(wishlist.getId(), productId).isEmpty()) {
            WishlistItem item = new WishlistItem();
            item.setWishlist(wishlist);
            item.setProduct(productRepository.findById(productId)
                    .orElseThrow(() -> new ResourceNotFoundException("Product not found")));
            wishlistItemRepository.save(item);
        }
        return get();
    }

    @Transactional
    public WishlistDTO remove(Long productId) {
        Wishlist wishlist = ensureWishlist();
        wishlistItemRepository.findByWishlistIdAndProductId(wishlist.getId(), productId)
                .ifPresent(wishlistItemRepository::delete);
        return get();
    }

    @Transactional
    public Wishlist ensureWishlist() {
        Customer customer = currentUser.customer();
        return wishlistRepository.findByCustomerId(customer.getId()).orElseGet(() -> {
            Wishlist wishlist = new Wishlist();
            wishlist.setCustomer(customer);
            return wishlistRepository.save(wishlist);
        });
    }

    public List<Long> ids() { return get().productIds(); }
}
