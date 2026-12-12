package com.rental.modules.user.service;

import com.rental.modules.user.domain.entity.User;
import com.rental.modules.user.domain.entity.UserPreference;
import com.rental.modules.user.dto.request.UpdateAvatarRequest;
import com.rental.modules.user.dto.request.UpdateProfileRequest;
import com.rental.modules.user.dto.request.UserPreferenceDto;
import com.rental.modules.user.dto.response.UserProfileResponse;
import com.rental.modules.user.repository.UserPreferenceRepository;
import com.rental.modules.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.rental.modules.subscription.domain.entity.UserSubscription;
import com.rental.modules.subscription.repository.UserSubscriptionRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class UserService {

    private final UserRepository userRepository;
    private final UserPreferenceRepository userPreferenceRepository;

    private final UserSubscriptionRepository userSubscriptionRepository;

    public UserService(UserRepository userRepository, UserPreferenceRepository userPreferenceRepository, UserSubscriptionRepository userSubscriptionRepository) {
        this.userSubscriptionRepository = userSubscriptionRepository;
        this.userRepository = userRepository;
        this.userPreferenceRepository = userPreferenceRepository;
    }

    public UserProfileResponse getMyProfile(String email) {
        java.util.Optional<User> userResult = userRepository.findByEmail(email);
        if (userResult.isEmpty()) {
            throw new IllegalArgumentException("User not found with email: " + email);
        }
        User user = userResult.get();

        return mapToUserProfileResponse(user);
    }

    public UserProfileResponse updateMyProfile(String email, UpdateProfileRequest request) {
        java.util.Optional<User> userResult = userRepository.findByEmail(email);
        if (userResult.isEmpty()) {
            throw new IllegalArgumentException("User not found with email: " + email);
        }
        User user = userResult.get();

        if (StringUtils.hasText(request.getFullName())) {
            user.setFullName(request.getFullName());
        }
        String phone = request.getPhoneNumber();
        boolean updatingPhone = StringUtils.hasText(phone);
        if (updatingPhone) {
            phone = phone.trim();
            if (phone.length() > 15 || !phone.matches("\\+?[0-9]{9,15}")) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nhập ít nhất 9 chữ số, tối đa 15 ký tự kể cả dấu +.");
            }
            userRepository.findByPhoneNumber(phone)
                    .filter(existing -> !existing.getUserId().equals(user.getUserId()))
                    .ifPresent(existing -> {
                        throw new ResponseStatusException(HttpStatus.CONFLICT, "Số điện thoại đã được sử dụng.");
                    });
            user.setPhoneNumber(phone);
        }
        if (StringUtils.hasText(request.getAvatarUrl())) {
            user.setAvatarUrl(request.getAvatarUrl());
        }

        try {
            return mapToUserProfileResponse(userRepository.saveAndFlush(user));
        } catch (DataIntegrityViolationException exception) {
            if (!updatingPhone) throw exception;
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Số điện thoại đã được sử dụng.", exception);
        }
    }

    public UserProfileResponse updateAvatar(String email, UpdateAvatarRequest request) {
        java.util.Optional<User> userResult = userRepository.findByEmail(email);
        if (userResult.isEmpty()) {
            throw new IllegalArgumentException("User not found with email: " + email);
        }
        User user = userResult.get();

        user.setAvatarUrl(request.getAvatarUrl());

        User updatedUser = userRepository.save(user);

        return mapToUserProfileResponse(updatedUser);
    }

    private UserProfileResponse mapToUserProfileResponse(User user) {
        UserProfileResponse response = new UserProfileResponse();
        response.setId(user.getUserId());
        response.setFullName(user.getFullName());
        response.setEmail(user.getEmail());
        response.setPhoneNumber(user.getPhoneNumber());
        response.setAvatarUrl(user.getAvatarUrl());
        response.setListingCount(userRepository.countListingsForUser(user.getUserId()));
        response.setContractCount(userRepository.countContractsForUser(user.getUserId()));
        response.setSavedListingCount(userRepository.countSavedListingsForUser(user.getUserId()));
        if (user.getRole() != null) {
            response.setRole(user.getRole().name());
        }
        if (user.getStatus() != null) {
            response.setStatus(user.getStatus().name());
        }
        UserSubscription subscription = userSubscriptionRepository.findByUser(user).orElse(null);
        if (subscription != null) {
            boolean expired = !"ACTIVE".equals(subscription.getStatus()) || (subscription.getQuotaResetAt() != null
                    && !subscription.getQuotaResetAt().isAfter(java.time.LocalDateTime.now()));
            response.setSubscriptionStatus(expired ? "EXPIRED" : "ACTIVE");
            if (subscription.getPackageNameSnapshot() != null) {
                response.setMembershipPackageName(subscription.getPackageNameSnapshot());
            } else if (subscription.getMembershipPackage() != null) {
                response.setMembershipPackageName(subscription.getMembershipPackage().getPackageName());
            }
            response.setRemainingStandardQuota(expired ? 0 : subscription.getRemainingStandardQuota());
            response.setRemainingVipQuota(expired ? 0 : subscription.getRemainingVipQuota());
            response.setRemainingRefreshQuota(expired ? 0 : subscription.getRemainingRefreshQuota());
        }
        UserPreference preference = userPreferenceRepository.findByUser_Email(user.getEmail()).orElse(null);
        if (preference != null) response.setInterests(new java.util.ArrayList<>(preference.getInterests()));
        return response;
    }

    public UserPreferenceDto getMyPreferences(String email) {
        if (userRepository.findByEmail(email).isEmpty()) {
            throw new IllegalArgumentException("User not found with email: " + email);
        }

        UserPreference preference = userPreferenceRepository.findByUser_Email(email).orElse(null);

        if (preference == null) {
            UserPreferenceDto empty = new UserPreferenceDto();
            empty.setInterests(java.util.List.of());
            return empty;
        }

        UserPreferenceDto response = new UserPreferenceDto();
        response.setInterests(new java.util.ArrayList<>(preference.getInterests()));
        response.setMinBudget(preference.getMinBudget());
        response.setMaxBudget(preference.getMaxBudget());
        response.setHasPet(preference.getHasPet());
        response.setPreferredArea(preference.getPreferredArea());
        return response;
    }

    public UserPreferenceDto updateMyPreferences(String email, UserPreferenceDto request) {
        java.util.Optional<User> userResult = userRepository.findByEmail(email);
        if (userResult.isEmpty()) {
            throw new IllegalArgumentException("User not found with email: " + email);
        }
        User user = userResult.get();

        UserPreference preference = userPreferenceRepository.findByUser_Email(email).orElse(null);

        if (preference == null) {
            preference = new UserPreference();
            preference.setUser(user);
        }

        if (request.getInterests() != null) {
            preference.setInterests(new java.util.ArrayList<>(new java.util.LinkedHashSet<>(request.getInterests())));
        }
        preference.setMinBudget(request.getMinBudget());
        preference.setMaxBudget(request.getMaxBudget());
        preference.setHasPet(request.getHasPet());
        preference.setPreferredArea(request.getPreferredArea());

        UserPreference updatedPreference = userPreferenceRepository.save(preference);

        UserPreferenceDto response = new UserPreferenceDto();
        response.setInterests(new java.util.ArrayList<>(updatedPreference.getInterests()));
        response.setMinBudget(updatedPreference.getMinBudget());
        response.setMaxBudget(updatedPreference.getMaxBudget());
        response.setHasPet(updatedPreference.getHasPet());
        response.setPreferredArea(updatedPreference.getPreferredArea());
        return response;
    }
}
