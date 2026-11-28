package com.service;

import com.model.User;
import com.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * Resolves the logged-in user from the JWT-authenticated request.
 *
 * Before the refactor every controller repeated
 *     userRepo.findByEmail(auth.getName()).orElse(null)
 * and its own role check. This service is now the single place for it (SRP / DRY),
 * and controllers no longer need a UserRepository at all.
 */
@Service
public class CurrentUserService {

    private final UserRepository userRepository;

    public CurrentUserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /** The user behind this Authentication, if any. */
    public Optional<User> find(Authentication auth) {
        if (auth == null) return Optional.empty();
        return userRepository.findByEmail(auth.getName());
    }

    /** The user from the security context (for endpoints without an Authentication parameter). */
    public Optional<User> fromContext() {
        return find(SecurityContextHolder.getContext().getAuthentication());
    }

    /** The user, but only if they have the given role. */
    public Optional<User> findWithRole(Authentication auth, User.UserType role) {
        return find(auth).filter(u -> u.getUserType() == role);
    }

    /** True when the authentication carries ROLE_Admin (no DB lookup needed). */
    public boolean isAdmin(Authentication auth) {
        return auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_Admin"));
    }

    /** Guard used by every /api/admin/** endpoint → 403 {"message": "Forbidden: Admin only"}. */
    public void requireAdmin(Authentication auth) {
        if (!isAdmin(auth)) throw com.exceptionhandling.ApiException.forbidden("Forbidden: Admin only");
    }
}
