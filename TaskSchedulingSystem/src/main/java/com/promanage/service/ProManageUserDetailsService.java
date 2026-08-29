package com.promanage.service;

import com.promanage.dao.UserDAO;
import com.promanage.model.AppUser;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * ProManageUserDetailsService
 *
 * Bridges our AppUser from the database with Spring Security's
 * authentication system. Spring Security calls loadUserByUsername()
 * during login to verify credentials.
 */
@Service
public class ProManageUserDetailsService implements UserDetailsService {

    private final UserDAO userDAO;

    public ProManageUserDetailsService(UserDAO userDAO) {
        this.userDAO = userDAO;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        AppUser user = userDAO.findByUsername(username);
        if (user == null) {
            throw new UsernameNotFoundException("User not found: " + username);
        }

        // Grant authority as ROLE_ADMIN or ROLE_VIEWER
        String authority = "ROLE_" + user.getRole().toUpperCase();

        return new User(
            user.getUsername(),
            user.getPasswordHash(),
            List.of(new SimpleGrantedAuthority(authority))
        );
    }
}
