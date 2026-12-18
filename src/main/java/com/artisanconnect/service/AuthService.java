package com.artisanconnect.service;

import com.artisanconnect.dto.*;
import com.artisanconnect.entity.*;
import com.artisanconnect.exception.BadRequestException;
import com.artisanconnect.repository.ArtisanRepository;
import com.artisanconnect.repository.CustomerRepository;
import com.artisanconnect.repository.UserRepository;
import com.artisanconnect.security.CurrentUserService;
import com.artisanconnect.security.JwtService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final ArtisanRepository artisanRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final CurrentUserService currentUser;

    public AuthService(UserRepository userRepository, CustomerRepository customerRepository,
                       ArtisanRepository artisanRepository, PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager, JwtService jwtService,
                       CurrentUserService currentUser) {
        this.userRepository = userRepository;
        this.customerRepository = customerRepository;
        this.artisanRepository = artisanRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.currentUser = currentUser;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new BadRequestException("An account with this email already exists");
        }
        String roleValue = request.role() == null ? "CUSTOMER" : request.role().trim().toUpperCase(Locale.ROOT);
        Role role;
        try {
            role = Role.valueOf(roleValue);
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Role must be CUSTOMER or ARTISAN");
        }
        if (role == Role.ADMIN) throw new BadRequestException("Admin accounts cannot be self-registered");

        User user = new User();
        user.setEmail(request.email().trim());
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setRole(role);
        user.setEnabled(true);
        user = userRepository.save(user);

        if (role == Role.CUSTOMER) {
            Customer customer = new Customer();
            customer.setUser(user);
            customer.setName(request.name());
            customer.setPhone(request.phone());
            customerRepository.save(customer);
        } else {
            Artisan artisan = new Artisan();
            artisan.setUser(user);
            artisan.setName(request.name());
            artisan.setStudio(request.studio());
            artisan.setLocation(request.location());
            artisan.setSpecialty(request.specialty());
            artisan.setBio(request.bio());
            artisan.setPhone(request.phone());
            artisan.setApproved(false);
            artisanRepository.save(artisan);
        }
        return new AuthResponse(jwtService.generateToken(
                org.springframework.security.core.userdetails.User.builder()
                        .username(user.getEmail())
                        .password(user.getPassword())
                        .authorities("ROLE_" + role.name())
                        .build()), toUserDTO(user));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(AuthRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email(), request.password()));
        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new BadRequestException("Invalid email or password"));
        if (!user.isEnabled()) throw new BadRequestException("This account has been disabled by the administrator");
        String token = jwtService.generateToken((UserDetails) authentication.getPrincipal());
        return new AuthResponse(token, toUserDTO(user));
    }

    @Transactional(readOnly = true)
    public UserDTO me() {
        return toUserDTO(currentUser.userEntity());
    }

    public MessageResponse logout() {
        // JWT is stateless - the frontend discards the token.
        return new MessageResponse("Logged out successfully");
    }

    @Transactional(readOnly = true)
    public UserDTO toUserDTO(User user) {
        String name = user.getEmail().split("@")[0];
        String studio = null, location = null, specialty = null, bio = null, phone = null;
        Customer customer = customerRepository.findByUserId(user.getId()).orElse(null);
        if (customer != null) {
            name = customer.getName();
            phone = customer.getPhone();
        }
        Artisan artisan = artisanRepository.findByUserId(user.getId()).orElse(null);
        if (artisan != null) {
            name = artisan.getName();
            studio = artisan.getStudio();
            location = artisan.getLocation();
            specialty = artisan.getSpecialty();
            bio = artisan.getBio();
            phone = artisan.getPhone();
        }
        if (user.getRole() == Role.ADMIN) name = "Administrator";
        return new UserDTO(user.getId(), user.getEmail(), name, user.getRole().name(),
                studio, location, specialty, bio, phone, user.isEnabled());
    }
}
