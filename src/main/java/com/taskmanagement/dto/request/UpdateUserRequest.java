package com.taskmanagement.dto.request;

import com.taskmanagement.validation.ValidPassword;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Partial profile update; password change requires current password. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateUserRequest {

    @Size(min = 2, max = 50, message = "First name must be 2-50 characters")
    private String firstName;

    @Size(min = 2, max = 50, message = "Last name must be 2-50 characters")
    private String lastName;

    @Email(message = "Must be a valid email")
    @Size(max = 255)
    private String email;

    /** Required when {@code newPassword} is set. */
    private String currentPassword;

    @ValidPassword
    @Size(max = 100)
    private String newPassword;
}
