package com.KejaPay.service;

import com.KejaPay.model.User;
import com.KejaPay.repository.UserRepository;
import com.walter.toolkit.security_starter.user.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class KejaPayUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    @Override
    public UserDetails loadUserByUsername(String emailAddress) throws UsernameNotFoundException {
        User user = userRepository.findByEmailAddress(emailAddress)
                .orElseThrow(()-> new UsernameNotFoundException("user not found with email: " + emailAddress));
        return new CustomUserDetails(user);
    }
}
