package io.sourceripple.security;

import io.sourceripple.entity.User;
import io.sourceripple.repository.UserRepository;
import io.sourceripple.service.auth.EmailAddresses;
import java.util.List;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DatabaseUserDetailsService implements UserDetailsService {

    private final UserRepository users;

    public DatabaseUserDetailsService(UserRepository users) {
        this.users = users;
    }

    @Override
    @Transactional(readOnly = true)
    public AuthenticatedUser loadUserByUsername(String email) {
        User user = users.findByEmailIgnoreCase(EmailAddresses.normalize(email))
                .orElseThrow(() -> new UsernameNotFoundException("No account for this email."));
        List<GrantedAuthority> authorities = AuthenticatedUser.authoritiesOf(user.roleNames());
        return new AuthenticatedUser(
                user.getId(), user.getEmail(), user.getPasswordHash(), user.isEnabled(), authorities);
    }
}
