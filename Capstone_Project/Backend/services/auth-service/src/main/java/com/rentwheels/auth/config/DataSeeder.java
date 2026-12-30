package com.rentwheels.auth.config;

import com.rentwheels.auth.entity.Role;
import com.rentwheels.auth.entity.User;
import com.rentwheels.auth.repository.RoleRepository;
import com.rentwheels.auth.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.seed.enabled:true}")
    private boolean seedEnabled;

    @Value("${app.seed.admin-email:admin@rentwheels.com}")
    private String adminEmail;

    @Value("${app.seed.admin-password:Admin@12345}")
    private String adminPassword;

    @Value("${app.seed.staff-email:staff@rentwheels.com}")
    private String staffEmail;

    @Value("${app.seed.staff-password:Staff@12345}")
    private String staffPassword;

    @Value("${app.seed.customer-email:customer@rentwheels.com}")
    private String customerEmail;

    @Value("${app.seed.customer-password:Customer@12345}")
    private String customerPassword;

    public DataSeeder(UserRepository userRepository, RoleRepository roleRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (!seedEnabled) {
            return;
        }
        seedUser("RentWheels Admin", adminEmail, "+91-9000000001", adminPassword, "ADMIN");
        seedUser("Arjun Staff", staffEmail, "+91-9000000002", staffPassword, "STAFF");
        seedUser("Priya Sharma", customerEmail, "+91-9000000003", customerPassword, "CUSTOMER");
    }

    private void seedUser(String fullName, String email, String phone, String rawPassword, String roleName) {
        if (userRepository.existsByEmailIgnoreCase(email)) {
            return;
        }
        Role role = roleRepository.findByName(roleName).orElse(null);
        if (role == null) {
            return;
        }
        User user = new User();
        user.setFullName(fullName);
        user.setEmail(email.toLowerCase());
        user.setPhone(phone);
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        user.setRole(role);
        user.setActive(true);
        user.setEmailVerified(true);
        userRepository.save(user);
    }
}
