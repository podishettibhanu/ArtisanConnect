package com.artisanconnect.config;

import com.artisanconnect.entity.*;
import com.artisanconnect.repository.*;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Seeds a working demo catalogue when the database is empty.
 * If MySQL was initialised with database/sample-data.sql this runner does nothing.
 */
@Component
public class DataSeeder implements ApplicationRunner {

    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final ArtisanRepository artisanRepository;
    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final ReviewRepository reviewRepository;
    private final OrderRepository orderRepository;
    private final CartRepository cartRepository;
    private final WishlistRepository wishlistRepository;
    private final AddressRepository addressRepository;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(UserRepository userRepository, CustomerRepository customerRepository,
                      ArtisanRepository artisanRepository, CategoryRepository categoryRepository,
                      ProductRepository productRepository, ReviewRepository reviewRepository,
                      OrderRepository orderRepository, CartRepository cartRepository,
                      WishlistRepository wishlistRepository, AddressRepository addressRepository,
                      PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.customerRepository = customerRepository;
        this.artisanRepository = artisanRepository;
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
        this.reviewRepository = reviewRepository;
        this.orderRepository = orderRepository;
        this.cartRepository = cartRepository;
        this.wishlistRepository = wishlistRepository;
        this.addressRepository = addressRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (userRepository.count() > 0) {
            System.out.println("[Artisan Connect] Database already populated - skipping demo seed.");
            return;
        }
        System.out.println("[Artisan Connect] Empty database detected - seeding demo catalogue.");

        User admin = user("admin@artisanconnect.in", "Admin@123", Role.ADMIN);
        User artisanUser = user("rameshwar@artisanconnect.in", "Artisan@123", Role.ARTISAN);
        User customerUser = user("ananya@example.com", "Customer@123", Role.CUSTOMER);

        Customer customer = new Customer();
        customer.setUser(customerUser);
        customer.setName("Ananya Sharma");
        customer.setPhone("+91 98490 11223");
        customer = customerRepository.save(customer);

        Artisan artisan = new Artisan();
        artisan.setUser(artisanUser);
        artisan.setName("Rameshwar Kumhar");
        artisan.setStudio("Sanganer Blue Art Pottery");
        artisan.setLocation("Jaipur, Rajasthan");
        artisan.setSpecialty("GI-Tagged Jaipur Blue Pottery & Terracotta");
        artisan.setBio("Third-generation master potter specialising in traditional Persian-influenced Jaipur Blue Pottery using natural quartz and mineral pigments.");
        artisan.setPhone("+91 94142 55678");
        artisan.setApproved(true);
        artisan = artisanRepository.save(artisan);

        Category pottery = category("Pottery", "Jaipur blue pottery, Khurja & black clay", 3);
        Category paintings = category("Paintings", "Madhubani, Warli, Pattachitra & Tanjore", 4);
        Category jewellery = category("Handmade Jewellery", "Tribal silver, terracotta & Kundan ornaments", 2);
        Category textiles = category("Handloom and Textiles", "Banarasi silk, Pashmina, Ikat & Chikankari", 6);
        Category wooden = category("Wooden Crafts", "Channapatna lacquerware & walnut carvings", 5);
        Category handicrafts = category("Handicrafts", "Dokra brass, bamboo & regional folk artifacts", 1);

        product(artisan, pottery, "Jaipur Hand-Painted Blue Pottery Vase", 1850, "4.9", true,
                "https://images.unsplash.com/photo-1610701596007-11502861dcfa?auto=format&fit=crop&w=800&q=80",
                "Crafted using quartz stone powder, raw glaze, and Multani Mitti without clay. Hand-painted with cobalt blue floral motifs inspired by Mughal architecture.");
        product(artisan, paintings, "Mithila Madhubani Tree of Life Painting", 3200, "5.0", true,
                "https://images.unsplash.com/photo-1579783902614-a3fb3927b6a5?auto=format&fit=crop&w=800&q=80",
                "Authentic hand-painted Madhubani artwork on handmade cotton paper using natural mineral and vegetable pigments applied with bamboo nibs.");
        product(artisan, jewellery, "Dokra Lost-Wax Tribal Brass Necklace", 1450, "4.8", true,
                "https://images.unsplash.com/photo-1535632066927-ab7c9ab60908?auto=format&fit=crop&w=800&q=80",
                "Hand-cast using the 4,000-year-old lost-wax Dokra metal casting technique. Paired with hand-spun organic cotton thread and brass beads.");
        product(artisan, textiles, "Banarasi Katan Silk Handloom Stole", 4200, "4.9", true,
                "https://images.unsplash.com/photo-1610832958506-aa56368176cf?auto=format&fit=crop&w=800&q=80",
                "Woven over 6 days on a traditional pit loom using pure mulberry silk and antique gold zari motifs. Soft drape with timeless heirloom elegance.");
        product(artisan, wooden, "Channapatna Lacquered Wooden Spice Box", 1650, "4.7", false,
                "https://images.unsplash.com/photo-1513519245088-0e12902e5a38?auto=format&fit=crop&w=800&q=80",
                "Turned from seasoned ivory wood and colored with 100% natural, non-toxic vegetable dyes and shellac polish. Features 7 removable spice cups.");
        product(artisan, handicrafts, "Kutch Rogan & Mirror Work Wall Tapestry", 2750, "4.8", false,
                "https://images.unsplash.com/photo-1528459801416-a9e53bbf4e17?auto=format&fit=crop&w=800&q=80",
                "Intricate hand-embroidery featuring tiny Abhla mirrors and vibrant desert hues stitched by women artisans of the Rabari community.");
        product(artisan, pottery, "Longpi Black Stoneware Tea Kettle", 2400, "4.9", false,
                "https://images.unsplash.com/photo-1578749556568-bc2c40e68b61?auto=format&fit=crop&w=800&q=80",
                "Hand-molded without a potter's wheel from weathered serpentine rock and black clay, finished with cane handle wrapping.");
        product(artisan, jewellery, "Hand-Painted Terracotta Jhumka Earrings", 650, "4.6", false,
                "https://images.unsplash.com/photo-1630019852942-f89202989a59?auto=format&fit=crop&w=800&q=80",
                "Feather-light kiln-fired clay jhumkas hand-painted in terracotta red, turmeric yellow, and gold accents with hypoallergenic hooks.");
        product(artisan, wooden, "Kashmiri Carved Walnut Wood Jewellery Box", 3600, "4.9", false,
                "https://images.unsplash.com/photo-1589939705384-5185137a7f0f?auto=format&fit=crop&w=800&q=80",
                "Deep relief Chinar leaf carving on seasoned Kashmiri walnut wood with a velvet-lined interior for heirloom keepsakes.");
        product(artisan, paintings, "Warli Tribal Harvest Canvas Scroll", 1950, "4.7", false,
                "https://images.unsplash.com/photo-1582555172866-f73bb12a2ab3?auto=format&fit=crop&w=800&q=80",
                "Traditional geometric Tarpa dance motif painted in rice paste white over earthy geru (red ochre) hand-treated canvas.");
        product(artisan, textiles, "Pochampally Double Ikat Cotton Saree", 5400, "5.0", false,
                "https://images.unsplash.com/photo-1610832958506-aa56368176cf?auto=format&fit=crop&w=800&q=80",
                "GI-tagged Telangana handloom saree crafted using resist-dyeing of both warp and weft threads before weaving.");
        product(artisan, handicrafts, "Sikki Golden Grass Handwoven Basket", 1150, "4.8", false,
                "https://images.unsplash.com/photo-1595408076683-5d0c633e7b6b?auto=format&fit=crop&w=800&q=80",
                "Eco-friendly hand-coiled basket woven from wild golden Sikki river grass dyed in natural madder and indigo shades.");

        List<Product> products = productRepository.findAll();
        review(products.get(0), "Priya Nair", 5, "The cobalt blue glaze looks stunning on my living room console. Arrived safely in zero-plastic honeycomb packaging!");
        review(products.get(0), "Vikramaditya Rao", 5, "Genuine Jaipur craftsmanship. Knowing it came straight from Rameshwar ji's studio makes it even more special.");
        review(products.get(1), "Sneha Kulkarni", 5, "The fine brushwork and natural earthy tones are museum quality. Framed it immediately!");

        order(customer, "ORD-8492", "Ananya Verma", "+91 98490 11223",
                "Flat 402, Banjara Hills Road No. 12, Hyderabad, Telangana",
                products.get(0).getName(), 1, new BigDecimal("1850"), new BigDecimal("1850"),
                OrderStatus.SHIPPED, LocalDateTime.of(2026, 12, 10, 10, 30));
        order(customer, "ORD-8510", "Rohan Deshmukh", "+91 97654 33210",
                "18 Koregaon Park, Pune, Maharashtra",
                products.get(2).getName(), 2, new BigDecimal("1450"), new BigDecimal("2900"),
                OrderStatus.PENDING, LocalDateTime.of(2026, 12, 13, 15, 45));

        Cart cart = new Cart();
        cart.setCustomer(customer);
        cart = cartRepository.save(cart);
        CartItem cartItem = new CartItem();
        cartItem.setCart(cart);
        cartItem.setProduct(products.get(3));
        cartItem.setQuantity(1);
        cart.getItems().add(cartItem);
        cartRepository.save(cart);

        Wishlist wishlist = new Wishlist();
        wishlist.setCustomer(customer);
        wishlist = wishlistRepository.save(wishlist);
        for (int index : new int[]{0, 3}) {
            WishlistItem item = new WishlistItem();
            item.setWishlist(wishlist);
            item.setProduct(products.get(index));
            wishlist.getItems().add(item);
        }
        wishlistRepository.save(wishlist);

        Address address = new Address();
        address.setCustomer(customer);
        address.setFullName("Ananya Sharma");
        address.setPhone("+91 98490 11223");
        address.setAddressLine("Flat 402, Banjara Hills Road No. 12");
        address.setCity("Hyderabad");
        address.setState("Telangana");
        address.setPincode("500034");
        address.setDefaultAddress(true);
        addressRepository.save(address);
    }

    private User user(String email, String rawPassword, Role role) {
        User user = new User();
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(rawPassword));
        user.setRole(role);
        user.setEnabled(true);
        return userRepository.save(user);
    }

    private Category category(String name, String description, int order) {
        Category category = new Category();
        category.setName(name);
        category.setDescription(description);
        category.setDisplayOrder(order);
        return categoryRepository.save(category);
    }

    private Product product(Artisan artisan, Category category, String name, int price, String rating,
                            boolean featured, String image, String description) {
        Product product = new Product();
        product.setArtisan(artisan);
        product.setCategory(category);
        product.setName(name);
        product.setPrice(new BigDecimal(price));
        product.setRating(new BigDecimal(rating));
        product.setFeatured(featured);
        product.setStock(15);
        product.setStatus(ProductStatus.ACTIVE);
        product.setDescription(description);
        ProductImage productImage = new ProductImage();
        productImage.setImageUrl(image);
        productImage.setPrimary(true);
        productImage.setSortOrder(0);
        product.addImage(productImage);
        return productRepository.save(product);
    }

    private void review(Product product, String userName, int rating, String comment) {
        Review review = new Review();
        review.setProduct(product);
        review.setUserName(userName);
        review.setRating(rating);
        review.setComment(comment);
        review.setCreatedAt(LocalDateTime.of(2026, 12, 12, 9, 0));
        reviewRepository.save(review);
    }

    private void order(Customer customer, String number, String name, String phone, String address,
                       String productName, int quantity, BigDecimal unitPrice, BigDecimal total,
                       OrderStatus status, LocalDateTime date) {
        Order order = new Order();
        order.setOrderNumber(number);
        order.setCustomer(customer);
        order.setCustomerName(name);
        order.setPhone(phone);
        order.setAddress(address);
        order.setSubtotal(total);
        order.setShipping(BigDecimal.ZERO);
        order.setTotalAmount(total);
        order.setStatus(status);
        order.setCreatedAt(date);
        OrderItem item = new OrderItem();
        item.setProductName(productName);
        item.setQuantity(quantity);
        item.setUnitPrice(unitPrice);
        order.addItem(item);
        orderRepository.save(order);
    }
}
