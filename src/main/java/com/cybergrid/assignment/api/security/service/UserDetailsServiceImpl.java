package com.cybergrid.assignment.api.security.service;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;



@Service
public class UserDetailsServiceImpl implements UserDetailsService {


    @Autowired
    private PasswordEncoder passwordEncoder;

    // For simplicity, we're using a hardcoded in-memory user store
    // In a real application, we would retrieve user data from a database
    private final Map<String, UserInfo> users = new HashMap<>();

    public UserDetailsServiceImpl() {

    }

    private static class UserInfo {
        private final String password;
        private final List<String> roles;

        public UserInfo(String password, List<String> roles) {
            this.password = password;
            this.roles = roles;
        }

        public String getPassword() {
            return password;
        }

        public List<String> getRoles() {
            return roles;
        }
    }

    @PostConstruct
    public void init() {
        // Initialize users with roles
        users.put("admin", new UserInfo(
                "$2a$10$dgcCWmQPJHFhzBId0rA0XOqQjmC.HjamBASzvucqDQ4D5nSi.ph66",
                List.of("ROLE_ADMIN", "ROLE_USER")
        ));

        users.put("user", new UserInfo( //
                "$2a$10$YPk4gjB8fRml9TD3nBqbUemHbV5Y47fJ70pZgCdqPbTGQpqLgiSKe",
                List.of("ROLE_USER")
        ));
    }



    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        if (!users.containsKey(username)) {
            throw new UsernameNotFoundException("User not found: " + username);
        }

        UserInfo userInfo = users.get(username);

        // Convert roles to SimpleGrantedAuthority objects
        List<SimpleGrantedAuthority> authorities = userInfo.getRoles().stream()
                .map(SimpleGrantedAuthority::new)
                .toList();

        // Return User with username, password, and authorities
        return new User(username, userInfo.getPassword(), authorities);
    }



}


