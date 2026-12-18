package com.artisanconnect.service;

import com.artisanconnect.dto.*;
import com.artisanconnect.entity.Address;
import com.artisanconnect.entity.Customer;
import com.artisanconnect.security.CurrentUserService;
import com.artisanconnect.repository.AddressRepository;
import com.artisanconnect.repository.CustomerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final AddressRepository addressRepository;
    private final CurrentUserService currentUser;
    private final AuthService authService;
    private final OrderService orderService;

    public CustomerService(CustomerRepository customerRepository, AddressRepository addressRepository,
                           CurrentUserService currentUser, AuthService authService, OrderService orderService) {
        this.customerRepository = customerRepository;
        this.addressRepository = addressRepository;
        this.currentUser = currentUser;
        this.authService = authService;
        this.orderService = orderService;
    }

    @Transactional(readOnly = true)
    public CustomerDTO me() {
        Customer customer = currentUser.customer();
        return new CustomerDTO(customer.getId(), customer.getName(),
                customer.getUser().getEmail(), customer.getPhone());
    }

    @Transactional
    public UserDTO update(CustomerProfileRequest request) {
        Customer customer = currentUser.customer();
        customer.setName(request.name());
        customer.setPhone(request.phone());
        customerRepository.save(customer);
        return authService.toUserDTO(customer.getUser());
    }

    @Transactional(readOnly = true)
    public List<OrderDTO> orders() {
        return orderService.list();
    }

    @Transactional(readOnly = true)
    public List<AddressDTO> addresses() {
        return addressRepository.findByCustomerId(currentUser.customer().getId())
                .stream().map(this::toDTO).toList();
    }

    @Transactional
    public AddressDTO addAddress(AddressRequest request) {
        Address address = new Address();
        address.setCustomer(currentUser.customer());
        address.setFullName(request.fullName());
        address.setPhone(request.phone());
        address.setAddressLine(request.addressLine());
        address.setCity(request.city());
        address.setState(request.state());
        address.setPincode(request.pincode());
        address.setDefaultAddress(request.isDefault());
        return toDTO(addressRepository.save(address));
    }

    private AddressDTO toDTO(Address a) {
        return new AddressDTO(a.getId(), a.getFullName(), a.getPhone(), a.getAddressLine(),
                a.getCity(), a.getState(), a.getPincode(), a.isDefaultAddress());
    }
}
