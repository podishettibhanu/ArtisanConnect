package com.artisanconnect.security;

import com.artisanconnect.entity.Artisan;
import com.artisanconnect.entity.Customer;
import com.artisanconnect.entity.Role;
import com.artisanconnect.entity.User;
import com.artisanconnect.exception.BadRequestException;
import com.artisanconnect.exception.ForbiddenException;
import com.artisanconnect.exception.ResourceNotFoundException;
import com.artisanconnect.repository.ArtisanRepository;
import com.artisanconnect.repository.CustomerRepository;
import com.artisanconnect.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/** Central helper for resolving the logged-in principal into database entities. */
@Service
public class CurrentUserService {

    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final ArtisanRepository artisanRepository;

    public CurrentUserService(UserRepository userRepository,
                              CustomerRepository customerRepository,
                              ArtisanRepository artisanRepository) {
        this.userRepository = userRepository;
        this.customerRepository = customerRepository;
        this.artisanRepository = artisanRepository;
    }

    public Authentication authentication() {
        return SecurityContextHolder.getContext().getAuthentication();
    }

    public boolean isAuthenticated() {
        Authentication auth = authentication();
        return auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getPrincipal());
    }

    public String email() {
        return isAuthenticated() ? authentication().getName() : null;
    }

    public Role role() {
        if (!isAuthenticated()) return null;
        return authentication().getAuthorities().stream()
                .map(a -> a.getAuthority())
                .filter(a -> a.startsWith("ROLE_"))
                .map(a -> Role.valueOf(a.substring(5)))
                .findFirst().orElse(null);
    }

    public boolean isAdmin() { return role() == Role.ADMIN; }

    /** Human-readable name used for reviews and audit messages. */
    @Transactional(readOnly = true)
    public String displayName() {
        if (!isAuthenticated()) return "Guest";
        Customer customer = customerRepository.findByUserEmail(email()).orElse(null);
        if (customer != null) return customer.getName();
        Artisan artisan = artisanRepository.findByUserEmail(email()).orElse(null);
        if (artisan != null) return artisan.getName();
        if (isAdmin()) return "Administrator";
        return email();
    }

    public User userEntity() {
        String email = email();
        if (email == null) throw new ForbiddenException("Authentication required");
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found"));
    }

    public Customer customer() {
        String email = email();
        if (email == null) throw new ForbiddenException("Please login as a customer");
        return customerRepository.findByUserEmail(email)
                .orElseThrow(() -> new BadRequestException("Customer profile not found for " + email));
    }

    /** Returns the artisan profile of the caller. ADMIN accounts fall back to the first artisan. */
    @Transactional(readOnly = true)
    public Artisan artisan() {
        String email = email();
        if (email == null) throw new ForbiddenException("Please login as an artisan");
        Optional<Artisan> own = artisanRepository.findByUserEmail(email);
        if (own.isPresent()) return own.get();
        if (isAdmin()) {
            return artisanRepository.findAll().stream().findFirst()
                    .orElseThrow(() -> new ResourceNotFoundException("No artisan profile exists yet"));
        }
        throw new BadRequestException("Artisan profile not found for " + email);
    }

    /** Ownership check for product/order writes. */
    public void assertArtisanOwner(Long ownerArtisanId) {
        if (isAdmin()) return;
        Artisan artisan = artisan();
        if (!artisan.getId().equals(ownerArtisanId)) {
            throw new ForbiddenException("You can only manage your own products and orders");
        }
    }
}
