package com.sentinelai.backend.auth.oauth2;

import com.sentinelai.backend.common.security.UserPrincipal;
import com.sentinelai.backend.user.model.RoleDefaults;
import com.sentinelai.backend.user.model.User;
import com.sentinelai.backend.user.model.UserRole;
import com.sentinelai.backend.user.model.UserStatus;
import com.sentinelai.backend.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class CustomOAuth2UserService extends DefaultOAuth2UserService {

    private final UserRepository userRepository;

    @Override
    public OAuth2User loadUser(OAuth2UserRequest oAuth2UserRequest) throws OAuth2AuthenticationException {
        OAuth2User oAuth2User = super.loadUser(oAuth2UserRequest);

        try {
            return processOAuth2User(oAuth2UserRequest, oAuth2User);
        } catch (AuthenticationException ex) {
            throw ex;
        } catch (Exception ex) {
            // Throwing an instance of AuthenticationException will trigger the OAuth2AuthenticationFailureHandler
            throw new InternalAuthenticationServiceException(ex.getMessage(), ex.getCause());
        }
    }

    private OAuth2User processOAuth2User(OAuth2UserRequest oAuth2UserRequest, OAuth2User oAuth2User) {
        String registrationId = oAuth2UserRequest.getClientRegistration().getRegistrationId();
        AuthProvider authProvider = AuthProvider.valueOf(registrationId.toUpperCase());

        String email = getEmailFromOAuth2User(registrationId, oAuth2User);
        if (!StringUtils.hasText(email)) {
            throw new OAuth2AuthenticationException("Email not found from OAuth2 provider");
        }

        if ("google".equalsIgnoreCase(registrationId)) {
            Object emailVerifiedAttr = oAuth2User.getAttribute("email_verified");
            if (!Boolean.TRUE.equals(emailVerifiedAttr)) {
                throw new OAuth2AuthenticationException("Google email address is not verified");
            }
        }

        Optional<User> userOptional = userRepository.findByEmailLowerAndDeletedFalse(email.toLowerCase());
        User user;
        if (userOptional.isPresent()) {
            user = userOptional.get();
            if (user.getRole() != UserRole.EMPLOYEE || user.getStatus() != UserStatus.ACTIVE) {
                throw new OAuth2AuthenticationException("No active employee account found for this Google email.");
            }
            if (user.getProvider() != authProvider && user.getProvider() != AuthProvider.LOCAL) {
                user.setProvider(authProvider);
            }
            user = updateExistingUser(user, registrationId, oAuth2User);
        } else {
            throw new OAuth2AuthenticationException("No active employee account found for this Google email.");
        }

        UserPrincipal principal = new UserPrincipal(user, Instant.now());
        principal.setAttributes(oAuth2User.getAttributes());
        return principal;
    }

    private String getEmailFromOAuth2User(String registrationId, OAuth2User oAuth2User) {
        if ("google".equalsIgnoreCase(registrationId)) {
            return oAuth2User.getAttribute("email");
        } else if ("microsoft".equalsIgnoreCase(registrationId)) {
            String email = oAuth2User.getAttribute("email");
            if (email == null) {
                email = oAuth2User.getAttribute("mail");
            }
            if (email == null) {
                email = oAuth2User.getAttribute("userPrincipalName");
            }
            return email;
        }
        return oAuth2User.getAttribute("email");
    }

    private String getNameFromOAuth2User(String registrationId, OAuth2User oAuth2User) {
        if ("google".equalsIgnoreCase(registrationId)) {
            return oAuth2User.getAttribute("name");
        } else if ("microsoft".equalsIgnoreCase(registrationId)) {
            return oAuth2User.getAttribute("displayName");
        }
        return oAuth2User.getAttribute("name");
    }
    
    private String getIdFromOAuth2User(String registrationId, OAuth2User oAuth2User) {
        if ("google".equalsIgnoreCase(registrationId)) {
            return oAuth2User.getAttribute("sub");
        } else if ("microsoft".equalsIgnoreCase(registrationId)) {
            return oAuth2User.getAttribute("id") != null ? oAuth2User.getAttribute("id") : oAuth2User.getAttribute("sub");
        }
        return oAuth2User.getAttribute("sub");
    }

    private User registerNewUser(OAuth2UserRequest oAuth2UserRequest, String registrationId, OAuth2User oAuth2User, String email) {
        User user = new User();
        user.setProvider(AuthProvider.valueOf(registrationId.toUpperCase()));
        user.setProviderId(getIdFromOAuth2User(registrationId, oAuth2User));
        user.setName(getNameFromOAuth2User(registrationId, oAuth2User));
        user.setEmail(email);
        user.setRole(UserRole.READ_ONLY);
        user.setPermissions(RoleDefaults.forRole(UserRole.READ_ONLY));
        user.setStatus(UserStatus.ACTIVE);
        return userRepository.save(user);
    }

    private User updateExistingUser(User existingUser, String registrationId, OAuth2User oAuth2User) {
        existingUser.setName(getNameFromOAuth2User(registrationId, oAuth2User));
        return userRepository.save(existingUser);
    }
}
