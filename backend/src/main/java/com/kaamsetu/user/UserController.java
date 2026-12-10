package com.kaamsetu.user;

import com.kaamsetu.common.StatusResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// Authenticated user profile endpoints matching docs/api-contract.md.
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/me")
    public UserProfileResponse getMyProfile() {
        return userService.getCurrentUserProfile();
    }

    @PutMapping("/me")
    public UserProfileResponse updateMyProfile(@Valid @RequestBody UpdateProfileRequest request) {
        return userService.updateCurrentUserProfile(request);
    }

    @DeleteMapping("/me")
    public StatusResponse deleteMyAccount() {
        return userService.deleteCurrentUserAccount();
    }

    @GetMapping("/{id}")
    public PublicUserResponse getPublicProfile(@PathVariable Long id) {
        return userService.getPublicProfile(id);
    }
}
