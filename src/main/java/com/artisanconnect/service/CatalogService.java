package com.artisanconnect.service;

import com.artisanconnect.dto.*;
import com.artisanconnect.entity.*;
import com.artisanconnect.exception.BadRequestException;
import com.artisanconnect.exception.ForbiddenException;
import com.artisanconnect.exception.ResourceNotFoundException;
import com.artisanconnect.repository.*;
import com.artisanconnect.security.CurrentUserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

@Service
public class CatalogService {

    private static final String PLACEHOLDER = "https://placehold.co/600x450/C85A32/FFFFFF?text=Handmade+Craft";

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final ProductImageRepository productImageRepository;
    private final ReviewRepository reviewRepository;
    private final CartItemRepository cartItemRepository;
    private final WishlistItemRepository wishlistItemRepository;
    private final OrderItemRepository orderItemRepository;
    private final CurrentUserService currentUser;
    private final FileStorageService fileStorage;

    public CatalogService(ProductRepository productRepository, CategoryRepository categoryRepository,
                          ProductImageRepository productImageRepository, ReviewRepository reviewRepository,
                          CartItemRepository cartItemRepository, WishlistItemRepository wishlistItemRepository,
                          OrderItemRepository orderItemRepository, CurrentUserService currentUser,
                          FileStorageService fileStorage) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.productImageRepository = productImageRepository;
        this.reviewRepository = reviewRepository;
        this.cartItemRepository = cartItemRepository;
        this.wishlistItemRepository = wishlistItemRepository;
        this.orderItemRepository = orderItemRepository;
        this.currentUser = currentUser;
        this.fileStorage = fileStorage;
    }

    @Transactional(readOnly = true)
    public List<ProductDTO> products(String category, String query, BigDecimal maxPrice,
                                     String sort, Boolean featured) {
        List<ProductDTO> result = new ArrayList<>();
        for (Product product : productRepository.findByStatus(ProductStatus.ACTIVE)) {
            if (category != null && !category.isBlank() && !"All".equalsIgnoreCase(category)
                    && !product.getCategory().getName().equalsIgnoreCase(category)) continue;
            if (maxPrice != null && product.getPrice().compareTo(maxPrice) > 0) continue;
            if (featured != null && product.isFeatured() != featured) continue;
            if (query != null && !query.isBlank()) {
                String q = query.toLowerCase(Locale.ROOT);
                String haystack = (product.getName() + " " + product.getArtisan().getName() + " "
                        + product.getArtisan().getStudio() + " " + product.getArtisan().getLocation() + " "
                        + product.getCategory().getName()).toLowerCase(Locale.ROOT);
                if (!haystack.contains(q)) continue;
            }
            result.add(toDTO(product));
        }
        if ("price-asc".equals(sort)) result.sort(Comparator.comparing(ProductDTO::price));
        else if ("price-desc".equals(sort)) result.sort(Comparator.comparing(ProductDTO::price).reversed());
        else if ("rating".equals(sort)) result.sort(Comparator.comparing(ProductDTO::rating).reversed());
        else result.sort(Comparator.comparing(ProductDTO::featured).reversed());
        return result;
    }

    @Transactional(readOnly = true)
    public ProductDTO product(Long id) {
        return toDTO(findProduct(id));
    }

    @Transactional
    public ProductDTO create(ProductRequest request) {
        Artisan artisan = currentUser.artisan();
        Category category = categoryRepository.findByName(request.category())
                .orElseThrow(() -> new BadRequestException("Unknown category: " + request.category()));
        Product product = new Product();
        applyRequest(product, request, category);
        product.setArtisan(artisan);
        product.setStatus(ProductStatus.ACTIVE);
        String image = fileStorage.storeBase64(request.image());
        addPrimaryImage(product, image == null || image.isBlank() ? PLACEHOLDER : image);
        return toDTO(productRepository.save(product));
    }

    @Transactional
    public ProductDTO update(Long id, ProductRequest request) {
        Product product = findProduct(id);
        currentUser.assertArtisanOwner(product.getArtisan().getId());
        Category category = categoryRepository.findByName(request.category())
                .orElseThrow(() -> new BadRequestException("Unknown category: " + request.category()));
        applyRequest(product, request, category);

        String image = fileStorage.storeBase64(request.image());
        if (image != null && !image.isBlank() && !image.equals(primaryImage(product))) {
            product.getImages().clear();
            addPrimaryImage(product, image);
        }
        return toDTO(productRepository.save(product));
    }

    @Transactional
    public void delete(Long id) {
        Product product = findProduct(id);
        currentUser.assertArtisanOwner(product.getArtisan().getId());
        cartItemRepository.findByProductId(id).forEach(cartItemRepository::delete);
        wishlistItemRepository.findByProductId(id).forEach(wishlistItemRepository::delete);
        orderItemRepository.findByProductId(id).forEach(item -> {
            item.setProduct(null);
            orderItemRepository.save(item);
        });
        product.getImages().forEach(image -> fileStorage.delete(image.getImageUrl()));
        productRepository.delete(product);
    }

    @Transactional
    public ProductImageDTO addImage(Long productId, MultipartFile file) {
        Product product = findProduct(productId);
        currentUser.assertArtisanOwner(product.getArtisan().getId());
        String url = fileStorage.store(file);
        ProductImage image = new ProductImage();
        image.setImageUrl(url);
        image.setPrimary(product.getImages().isEmpty());
        image.setSortOrder(product.getImages().size());
        product.addImage(image);
        productRepository.save(product);
        return new ProductImageDTO(image.getId(), image.getImageUrl(), image.isPrimary());
    }

    @Transactional
    public void deleteImage(Long productId, Long imageId) {
        Product product = findProduct(productId);
        currentUser.assertArtisanOwner(product.getArtisan().getId());
        ProductImage image = product.getImages().stream()
                .filter(i -> i.getId().equals(imageId)).findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Image not found"));
        fileStorage.delete(image.getImageUrl());
        product.getImages().remove(image);
        if (image.isPrimary() && !product.getImages().isEmpty()) {
            product.getImages().get(0).setPrimary(true);
        }
        productRepository.save(product);
    }

    @Transactional(readOnly = true)
    public List<ReviewDTO> reviews(Long productId) {
        findProduct(productId);
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd MMM yyyy");
        return reviewRepository.findByProductIdOrderByCreatedAtDesc(productId).stream()
                .map(r -> new ReviewDTO(r.getId(), r.getUserName(), r.getRating(), r.getComment(),
                        r.getCreatedAt().format(formatter)))
                .toList();
    }

    @Transactional
    public ReviewDTO addReview(Long productId, ReviewRequest request) {
        Product product = findProduct(productId);
        Review review = new Review();
        review.setProduct(product);
        review.setRating(request.rating());
        review.setComment(request.comment());
        review.setUserName(currentUser.displayName());
        try {
            review.setCustomer(currentUser.customer());
        } catch (RuntimeException ignored) {
            // Artisans/admins may also leave a review without a customer profile.
        }
        review = reviewRepository.save(review);
        return new ReviewDTO(review.getId(), review.getUserName(), review.getRating(),
                review.getComment(), review.getCreatedAt().format(DateTimeFormatter.ofPattern("dd MMM yyyy")));
    }

    @Transactional(readOnly = true)
    public List<CategoryDTO> categories() {
        return categoryRepository.findAll().stream()
                .sorted(Comparator.comparing(c -> c.getDisplayOrder() == null ? 0 : c.getDisplayOrder()))
                .map(this::toDTO).toList();
    }

    @Transactional
    public CategoryDTO createCategory(CategoryRequest request) {
        if (categoryRepository.existsByName(request.name())) {
            throw new BadRequestException("Category already exists: " + request.name());
        }
        return toDTO(categoryRepository.save(categoryFrom(request)));
    }

    @Transactional
    public CategoryDTO updateCategory(Long id, CategoryRequest request) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
        category.setName(request.name());
        category.setDescription(request.description());
        category.setIcon(request.icon());
        return toDTO(categoryRepository.save(category));
    }

    @Transactional
    public void deleteCategory(Long id) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
        if (!productRepository.findByCategoryId(id).isEmpty()) {
            throw new BadRequestException("Cannot delete a category that still has products");
        }
        categoryRepository.delete(category);
    }

    private Product findProduct(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + id));
    }

    private void applyRequest(Product product, ProductRequest request, Category category) {
        product.setName(request.name());
        product.setDescription(request.description());
        product.setPrice(request.price());
        product.setStock(request.stock() == null ? 0 : request.stock());
        product.setFeatured(Boolean.TRUE.equals(request.featured()));
        product.setCategory(category);
    }

    private void addPrimaryImage(Product product, String url) {
        ProductImage image = new ProductImage();
        image.setImageUrl(url);
        image.setPrimary(true);
        image.setSortOrder(0);
        product.addImage(image);
    }

    private String primaryImage(Product product) {
        return product.getImages().stream().filter(ProductImage::isPrimary)
                .map(ProductImage::getImageUrl).findFirst()
                .orElse(product.getImages().isEmpty() ? null : product.getImages().get(0).getImageUrl());
    }

    public ProductDTO toDTO(Product p) {
        List<ProductImageDTO> images = p.getImages().stream()
                .map(i -> new ProductImageDTO(i.getId(), i.getImageUrl(), i.isPrimary())).toList();
        String image = images.isEmpty() ? PLACEHOLDER
                : images.stream().filter(ProductImageDTO::isPrimary)
                        .map(ProductImageDTO::imageUrl).findFirst().orElse(images.get(0).imageUrl());
        return new ProductDTO(
                p.getId(), p.getName(), p.getCategory().getName(), p.getCategory().getId(),
                p.getPrice(), p.getStock(), p.getRating(), p.isFeatured(),
                p.getStatus().name(), image, images,
                p.getArtisan().getId(), p.getArtisan().getName(), p.getArtisan().getStudio(),
                p.getArtisan().getLocation(), p.getDescription(), reviewRepository.countByProductId(p.getId()));
    }

    private CategoryDTO toDTO(Category c) {
        return new CategoryDTO(c.getId(), c.getName(), c.getDescription(), c.getIcon());
    }

    private Category categoryFrom(CategoryRequest request) {
        Category category = new Category();
        category.setName(request.name());
        category.setDescription(request.description());
        category.setIcon(request.icon());
        category.setDisplayOrder(0);
        return category;
    }
}
